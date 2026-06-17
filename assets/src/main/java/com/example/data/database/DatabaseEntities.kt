package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "members")
data class Member(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val role: String, // e.g. সভাপতি, সাধারণ সম্পাদক, ভলান্টিয়ার, সদস্য
    val bloodGroup: String, // e.g. A+, O-, B+, etc.
    val phone: String,
    val joinDate: String,
    val address: String = ""
)

@Entity(tableName = "notices")
data class Notice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val isHighPriority: Boolean = false,
    val creatorName: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "campaigns")
data class Campaign(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val location: String,
    val dateStr: String,
    val requiredVolunteers: Int,
    val currentVolunteersCount: Int = 0,
    val targetFund: Double = 0.0,
    val collectedFund: Double = 0.0,
    val expenseFund: Double = 0.0
)

@Entity(tableName = "transactions")
data class FinancialTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "DONATION" (আয়/অনুদান) or "EXPENSE" (ব্যয়)
    val amount: Double,
    val name: String, // Donor or receiver
    val description: String,
    val dateStr: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "member_contributions")
data class MemberContribution(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val memberId: Int,
    val memberName: String,
    val type: String, // "MONTHLY" or "PROGRAM"
    val amount: Double,
    val year: String, // e.g. "২০২৬", "২০২৭", "২০২৫" (Bangla Year strings represent months perfectly)
    val month: String, // e.g. "জানুয়ারি", "ফেব্রুয়ারি", etc.
    val programId: Int? = null,
    val programName: String? = null,
    val dateStr: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "meeting_attendance")
data class MeetingAttendance(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val memberId: Int,
    val memberName: String,
    val year: String, // e.g., "২০২৬", "২০২৫"
    val month: String, // e.g. "জানুয়ারি", "ফেব্রুয়ারি"
    val isPresent: Boolean,
    val remarks: String = "",
    val timestamp: Long = System.currentTimeMillis()
)


