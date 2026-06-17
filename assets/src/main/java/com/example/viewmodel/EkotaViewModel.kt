package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.Campaign
import com.example.data.database.EkotaDatabase
import com.example.data.database.FinancialTransaction
import com.example.data.database.Member
import com.example.data.database.Notice
import com.example.data.database.MemberContribution
import com.example.data.database.MeetingAttendance
import com.example.data.repository.EkotaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EkotaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: EkotaRepository

    // --- State flows initialized ---
    val members: StateFlow<List<Member>>
    val notices: StateFlow<List<Notice>>
    val campaigns: StateFlow<List<Campaign>>
    val transactions: StateFlow<List<FinancialTransaction>>
    val memberContributions: StateFlow<List<MemberContribution>>
    val meetingAttendance: StateFlow<List<MeetingAttendance>>

    // --- Search & Filter states ---
    private val _selectedBloodGroup = MutableStateFlow("সবগুলো") // "সবগুলো" is All
    val selectedBloodGroup: StateFlow<String> = _selectedBloodGroup.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Combined members search and filter
    val filteredMembers: StateFlow<List<Member>>

    // --- Financial Ledger States ---
    val totalDonations: StateFlow<Double>
    val totalExpenses: StateFlow<Double>
    val netBalance: StateFlow<Double>

    // --- Gemini state ---
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    // --- Admin Security State ---
    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    fun setAdminUnlocked(unlocked: Boolean) {
        _isAdminUnlocked.value = unlocked
    }

    // --- Deep Link State ---
    private val _deepLinkData = MutableStateFlow<Map<String, String>?>(null)
    val deepLinkData: StateFlow<Map<String, String>?> = _deepLinkData.asStateFlow()

    fun handleDeepLink(uriString: String?) {
        if (uriString == null || uriString.isEmpty()) return
        try {
            val uri = android.net.Uri.parse(uriString)
            val params = mutableMapOf<String, String>()
            
            // Extract query parameters
            uri.queryParameterNames?.forEach { name ->
                uri.getQueryParameter(name)?.let { value ->
                    params[name] = value
                }
            }
            
            // Add metadata fields
            params["_path"] = uri.path ?: ""
            params["_scheme"] = uri.scheme ?: ""
            params["_host"] = uri.host ?: ""
            params["_uri"] = uriString
            
            _deepLinkData.value = params
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun clearDeepLink() {
        _deepLinkData.value = null
    }

    init {
        val database = EkotaDatabase.getDatabase(application)
        repository = EkotaRepository(database.dao)

        members = repository.allMembers.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        notices = repository.allNotices.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        campaigns = repository.allCampaigns.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        transactions = repository.allTransactions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        memberContributions = repository.allMemberContributions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        meetingAttendance = repository.allMeetingAttendance.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Combine filter + search + members
        filteredMembers = combine(members, _selectedBloodGroup, _searchQuery) { list, group, query ->
            list.filter { member ->
                val matchesBlood = group == "সবগুলো" || member.bloodGroup.trim() == group.trim()
                val matchesSearch = query.isEmpty() || 
                        member.name.contains(query, ignoreCase = true) || 
                        member.role.contains(query, ignoreCase = true) || 
                        member.phone.contains(query, ignoreCase = true) ||
                        member.address.contains(query, ignoreCase = true)
                matchesBlood && matchesSearch
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        // Calculate financials from transactions flow
        totalDonations = transactions.combine(transactions) { list, _ ->
            list.filter { it.type == "DONATION" }.sumOf { it.amount }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

        totalExpenses = transactions.combine(transactions) { list, _ ->
            list.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

        netBalance = combine(totalDonations, totalExpenses) { donations, expenses ->
            donations - expenses
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

        // Seed some initial demo data exactly ONCE on first launch using SharedPreferences
        val prefs = application.getSharedPreferences("GauchiaPrefs", android.content.Context.MODE_PRIVATE)
        val hasSeeded = prefs.getBoolean("has_seeded_v1", false)
        if (!hasSeeded) {
            viewModelScope.launch {
                seedInitialData()
                prefs.edit().putBoolean("has_seeded_v1", true).apply()
            }
        }
    }

    fun setBloodGroupFilter(bloodGroup: String) {
        _selectedBloodGroup.value = bloodGroup
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Insert Operations ---
    fun addMember(name: String, role: String, bloodGroup: String, phone: String, joinDate: String, address: String = "") {
        viewModelScope.launch {
            repository.insertMember(
                Member(name = name, role = role, bloodGroup = bloodGroup, phone = phone, joinDate = joinDate, address = address)
            )
        }
    }

    fun deleteMember(member: Member) {
        viewModelScope.launch {
            repository.deleteMember(member)
        }
    }

    fun addNotice(title: String, content: String, isHighPriority: Boolean, creatorName: String) {
        viewModelScope.launch {
            repository.insertNotice(
                Notice(title = title, content = content, isHighPriority = isHighPriority, creatorName = creatorName)
            )
        }
    }

    fun deleteNotice(notice: Notice) {
        viewModelScope.launch {
            repository.deleteNotice(notice)
        }
    }

    fun addCampaign(name: String, description: String, location: String, dateStr: String, requiredVolunteers: Int, targetFund: Double) {
        viewModelScope.launch {
            repository.insertCampaign(
                Campaign(
                    name = name,
                    description = description,
                    location = location,
                    dateStr = dateStr,
                    requiredVolunteers = requiredVolunteers,
                    targetFund = targetFund
                )
            )
        }
    }

    fun deleteCampaign(campaign: Campaign) {
        viewModelScope.launch {
            repository.deleteCampaign(campaign)
        }
    }

    fun updateCampaign(campaign: Campaign) {
        viewModelScope.launch {
            repository.insertCampaign(campaign)
        }
    }

    fun addTransaction(type: String, amount: Double, name: String, description: String, dateStr: String) {
        viewModelScope.launch {
            repository.insertTransaction(
                FinancialTransaction(type = type, amount = amount, name = name, description = description, dateStr = dateStr)
            )
        }
    }

    fun deleteTransaction(transaction: FinancialTransaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    // --- Member Contribution Operations ---
    fun addMemberContribution(
        memberId: Int,
        memberName: String,
        type: String, // "MONTHLY" or "PROGRAM"
        amount: Double,
        year: String,
        month: String,
        programId: Int?,
        programName: String?,
        dateStr: String
    ) {
        viewModelScope.launch {
            repository.insertMemberContribution(
                MemberContribution(
                    memberId = memberId,
                    memberName = memberName,
                    type = type,
                    amount = amount,
                    year = year,
                    month = month,
                    programId = programId,
                    programName = programName,
                    dateStr = dateStr
                )
            )
            // also insert general transaction for income calculations
            val desc = if (type == "MONTHLY") {
                "সদস্য মাসিক ফি: $month $year"
            } else {
                "কর্মসূচি অনুদান (${programName ?: ""})"
            }
            repository.insertTransaction(
                FinancialTransaction(
                    type = "DONATION",
                    amount = amount,
                    name = memberName,
                    description = desc,
                    dateStr = dateStr
                )
            )
        }
    }

    fun deleteMemberContribution(contribution: MemberContribution) {
        viewModelScope.launch {
            repository.deleteMemberContribution(contribution)
        }
    }

    // --- Meeting Attendance Operations ---
    fun addMeetingAttendance(
        id: Int = 0,
        memberId: Int,
        memberName: String,
        year: String,
        month: String,
        isPresent: Boolean,
        remarks: String = ""
    ) {
        viewModelScope.launch {
            repository.insertMeetingAttendance(
                MeetingAttendance(
                    id = id,
                    memberId = memberId,
                    memberName = memberName,
                    year = year,
                    month = month,
                    isPresent = isPresent,
                    remarks = remarks
                )
            )
        }
    }

    fun deleteMeetingAttendance(attendance: MeetingAttendance) {
        viewModelScope.launch {
            repository.deleteMeetingAttendance(attendance)
        }
    }

    // --- Gemini AI writing generation ---
    fun generateAINotice(taskDescription: String, systemPrompt: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            _isGenerating.value = true
            val result = repository.generateWithGemini(taskDescription, systemPrompt)
            onResult(result)
            _isGenerating.value = false
        }
    }

    private suspend fun seedInitialData() {
        // Sample members
        repository.insertMember(Member(name = "মোহাম্মদ ইমরান", role = "সভাপতি ও সমাজসেবক", bloodGroup = "A+", phone = "01819876543", joinDate = "১২ জানুয়ারি ২০২৩", address = "আন্দরকিল্লাহ, চট্টগ্রাম"))
        repository.insertMember(Member(name = "মাহমুদুল হাসান", role = "সাধারণ সম্পাদক", bloodGroup = "O+", phone = "01712345678", joinDate = "১৫ জানুয়ারি ২০২৩", address = "লালখান বাজার, চট্টগ্রাম"))
        repository.insertMember(Member(name = "আবিদ উল্লাহ", role = "রক্তদান সমন্বয়ক", bloodGroup = "B-", phone = "01945678901", joinDate = "০৫ মার্চ ২০২৩", address = "হালিশহর, চট্টগ্রাম"))
        repository.insertMember(Member(name = "ফারহান আহমেদ", role = "স্বেচ্ছাসেবক", bloodGroup = "AB+", phone = "01555667788", joinDate = "১০ জুন ২০২৩", address = "ষোলশহর, চট্টগ্রাম"))

        // Sample notices
        repository.insertNotice(Notice(title = "জরুরী সাধারণ মিটিং", content = "আগামী শুক্রবার বিকেল ৪ ঘটিকায় সংগঠনের কার্যালয়ে একটি জরুরী সাধারণ মিটিং আহ্বান করা হয়েছে। সকল সদস্যকে যথাসময়ে উপস্থিত থাকার জন্য অনুরোধ করা হলো।", isHighPriority = true, creatorName = "সাধারণ সম্পাদক"))
        repository.insertNotice(Notice(title = "রক্তদান ক্যাম্পেইন সফল", content = "গত সপ্তাহের ফ্রি রক্ত গ্রুপিং ও রক্তদান ক্যাম্পেইনে ১০০ ব্যাগ রক্ত সংগ্রহ করা হয়েছে। সকল স্বেচ্ছাসেবীদের আন্তরিক শুভেচ্ছা!", isHighPriority = false, creatorName = "সভাপতি"))

        // Sample campaigns
        repository.insertCampaign(Campaign(name = "বন্যাদুর্গতদের ত্রাণ বিতরণ", description = "সিলেটের প্লাবিত অঞ্চলের ১০০০ পরিবারের মাঝে খাদ্য ও প্রয়োজনীয় ঔষধ বিতরণ ক্যাম্পেইন।", location = "সুনামগঞ্জ সদর", dateStr = "২৫ জুন ২০২৬", requiredVolunteers = 15, currentVolunteersCount = 8, targetFund = 50000.0, collectedFund = 42000.0))
        repository.insertCampaign(Campaign(name = "শীতবস্ত্র বিতরণ ২০২৬", description = "অসহায় ও শীতার্ত মানুষের মাঝে কম্বল বিতরণ কর্মসূচি।", location = "পঞ্চগড় উপজেলা", dateStr = "১০ ডিসেম্বর ২০২৬", requiredVolunteers = 10, currentVolunteersCount = 3, targetFund = 30000.0, collectedFund = 12000.0))

        // Sample transactions
        repository.insertTransaction(FinancialTransaction(type = "DONATION", amount = 25000.0, name = "হাসান আহমেদ (প্রবাসী)", description = "ত্রাণ বিতরণ তহবিলে অনুদান", dateStr = "১২ মে ২০২৬"))
        repository.insertTransaction(FinancialTransaction(type = "DONATION", amount = 17000.0, name = "জনকল্যাণ ট্রাস্ট", description = "সাধারণ অনুদান", dateStr = "১৪ মে ২০২৬"))
        repository.insertTransaction(FinancialTransaction(type = "EXPENSE", amount = 15000.0, name = "মেসার্স হাকিম ফুড", description = "ত্রাণ বিতরণের জন্য ফুড প্যাকেজ ক্রয়", dateStr = "১৫ মে ২০২৬"))
    }

    // Generate comprehensive comma-separated/text database backup
    fun generateBackupFileContent(): String {
        val sb = StringBuilder()
        
        // Header
        sb.append("--- গাউছিয়া কমিটি বাংলাদেশ কোলাগাঁও ২নং (খ) শাঁখা ---\n")
        sb.append("--- ডাটাবেজ ব্যাকআপ ও ডাউনলোডেড রিপোর্ট ---\n\n")
        
        // 1. Members
        sb.append("=== সদস্য তালিকা (MEMBERS LIST) ===\n")
        sb.append("আইডি, নাম, পদবী, মোবাইল, রক্তের গ্রুপ, যোগদানের তারিখ, ঠিকানা\n")
        members.value.forEach { m ->
            sb.append("${m.id}, \"${m.name}\", \"${m.role}\", \"${m.phone}\", \"${m.bloodGroup}\", \"${m.joinDate}\", \"${m.address}\"\n")
        }
        sb.append("\n")
        
        // 2. Transactions
        sb.append("=== হিসাব-নিকাশ লেনদেন (FINANCIAL TRANSACTIONS) ===\n")
        sb.append("আইডি, ধরন (আয়/ব্যয়), বিবরণ, নাম (দাতা/গ্রহীতা), পরিমাণ, তারিখ\n")
        transactions.value.forEach { t ->
            val typeStr = if (t.type == "DONATION") "আয়/অনুদান" else "ব্যয়"
            sb.append("${t.id}, \"$typeStr\", \"${t.description}\", \"${t.name}\", ${t.amount}, \"${t.dateStr}\"\n")
        }
        sb.append("\n")
        
        // 3. Member contributions
        sb.append("=== মাসিক ফি ও কর্মসূচি অনুদান (MEMBER CONTRIBUTIONS) ===\n")
        sb.append("আইডি, সদস্য আইডি, সদস্যর নাম, ধরন, পরিমাণ, মাস, বছর, কর্মসূচির নাম, তারিখ\n")
        memberContributions.value.forEach { c ->
            val typeStr = if (c.type == "MONTHLY") "মাসিক ফি" else "কর্মসূচি অনুদান"
            sb.append("${c.id}, ${c.memberId}, \"${c.memberName}\", \"$typeStr\", ${c.amount}, \"${c.month}\", \"${c.year}\", \"${c.programName ?: ""}\", \"${c.dateStr}\"\n")
        }
        sb.append("\n")
        
        // 4. Meeting Attendance
        sb.append("=== মিটিং উপস্থিতি রেকর্ড (MEETING ATTENDANCE) ===\n")
        sb.append("আইডি, সদস্য আইডি, নাম, বছর, মাস, উপস্থিতি, মন্তব্য\n")
        meetingAttendance.value.forEach { a ->
            val statusStr = if (a.isPresent) "উপস্থিত" else "অনুপস্থিত"
            sb.append("${a.id}, ${a.memberId}, \"${a.memberName}\", \"${a.year}\", \"${a.month}\", \"$statusStr\", \"${a.remarks}\"\n")
        }
        
        return sb.toString()
    }
}
