package com.example.data.repository

import com.example.BuildConfig
import com.example.data.database.Campaign
import com.example.data.database.EkotaDao
import com.example.data.database.FinancialTransaction
import com.example.data.database.Member
import com.example.data.database.Notice
import com.example.data.database.MemberContribution
import com.example.data.database.MeetingAttendance
import com.example.data.network.Content
import com.example.data.network.GenerateContentRequest
import com.example.data.network.GenerationConfig
import com.example.data.network.Part
import com.example.data.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class EkotaRepository(private val dao: EkotaDao) {

    // --- Database getters ---
    val allMembers: Flow<List<Member>> = dao.getAllMembers()
    val allNotices: Flow<List<Notice>> = dao.getAllNotices()
    val allCampaigns: Flow<List<Campaign>> = dao.getAllCampaigns()
    val allTransactions: Flow<List<FinancialTransaction>> = dao.getAllTransactions()
    val allMemberContributions: Flow<List<MemberContribution>> = dao.getAllMemberContributions()
    val allMeetingAttendance: Flow<List<MeetingAttendance>> = dao.getAllMeetingAttendance()

    // --- Members Operations ---
    suspend fun insertMember(member: Member) = withContext(Dispatchers.IO) {
        dao.insertMember(member)
    }

    suspend fun deleteMember(member: Member) = withContext(Dispatchers.IO) {
        dao.deleteMember(member)
    }

    fun searchMembersByBloodGroup(bloodGroup: String): Flow<List<Member>> {
        return dao.searchMembersByBloodGroup(bloodGroup)
    }

    // --- Notices Operations ---
    suspend fun insertNotice(notice: Notice) = withContext(Dispatchers.IO) {
        dao.insertNotice(notice)
    }

    suspend fun deleteNotice(notice: Notice) = withContext(Dispatchers.IO) {
        dao.deleteNotice(notice)
    }

    // --- Campaigns Operations ---
    suspend fun insertCampaign(campaign: Campaign) = withContext(Dispatchers.IO) {
        dao.insertCampaign(campaign)
    }

    suspend fun deleteCampaign(campaign: Campaign) = withContext(Dispatchers.IO) {
        dao.deleteCampaign(campaign)
    }

    // --- Financial transactions Operations ---
    suspend fun insertTransaction(transaction: FinancialTransaction) = withContext(Dispatchers.IO) {
        dao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: FinancialTransaction) = withContext(Dispatchers.IO) {
        dao.deleteTransaction(transaction)
    }

    // --- Member Contributions Operations ---
    suspend fun insertMemberContribution(contribution: MemberContribution) = withContext(Dispatchers.IO) {
        dao.insertMemberContribution(contribution)
    }

    suspend fun deleteMemberContribution(contribution: MemberContribution) = withContext(Dispatchers.IO) {
        dao.deleteMemberContribution(contribution)
    }

    // --- Meeting Attendance Operations ---
    suspend fun insertMeetingAttendance(attendance: MeetingAttendance) = withContext(Dispatchers.IO) {
        dao.insertMeetingAttendance(attendance)
    }

    suspend fun deleteMeetingAttendance(attendance: MeetingAttendance) = withContext(Dispatchers.IO) {
        dao.deleteMeetingAttendance(attendance)
    }

    // --- Gemini AI Assist Operation ---
    suspend fun generateWithGemini(prompt: String, systemInstruction: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "ত্রুটি: এআই এপিআই কি (API Key) সেট আপ করা নেই। দয়া করে AI Studio Secrets প্যানেলে GEMINI_API_KEY সেট করুন।"
        }

        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            generationConfig = GenerationConfig(
                temperature = 0.7f
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "এআই কোনো উত্তর দিতে পারেনি। দয়া করে আবার চেষ্টা করুন।"
        } catch (e: Exception) {
            "ত্রুটি ঘটেছে: ${e.localizedMessage ?: "নেটওয়ার্ক কানেকশন চেক করুন।"}"
        }
    }
}
