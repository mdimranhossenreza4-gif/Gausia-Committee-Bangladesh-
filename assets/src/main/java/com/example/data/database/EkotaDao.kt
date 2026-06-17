package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EkotaDao {

    // --- Members queries ---
    @Query("SELECT * FROM members ORDER BY name ASC")
    fun getAllMembers(): Flow<List<Member>>

    @Query("SELECT * FROM members WHERE bloodGroup = :bloodGroup ORDER BY name ASC")
    fun searchMembersByBloodGroup(bloodGroup: String): Flow<List<Member>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: Member)

    @Delete
    suspend fun deleteMember(member: Member)

    // --- Notices queries ---
    @Query("SELECT * FROM notices ORDER BY timestamp DESC")
    fun getAllNotices(): Flow<List<Notice>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotice(notice: Notice)

    @Delete
    suspend fun deleteNotice(notice: Notice)

    // --- Campaigns queries ---
    @Query("SELECT * FROM campaigns ORDER BY id DESC")
    fun getAllCampaigns(): Flow<List<Campaign>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampaign(campaign: Campaign)

    @Delete
    suspend fun deleteCampaign(campaign: Campaign)

    // --- Financial transactions queries ---
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<FinancialTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: FinancialTransaction)

    @Delete
    suspend fun deleteTransaction(transaction: FinancialTransaction)

    // --- Member Contributions queries ---
    @Query("SELECT * FROM member_contributions ORDER BY timestamp DESC")
    fun getAllMemberContributions(): Flow<List<MemberContribution>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemberContribution(contribution: MemberContribution)

    @Delete
    suspend fun deleteMemberContribution(contribution: MemberContribution)

    // --- Meeting Attendance queries ---
    @Query("SELECT * FROM meeting_attendance ORDER BY timestamp DESC")
    fun getAllMeetingAttendance(): Flow<List<MeetingAttendance>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeetingAttendance(attendance: MeetingAttendance)

    @Delete
    suspend fun deleteMeetingAttendance(attendance: MeetingAttendance)
}
