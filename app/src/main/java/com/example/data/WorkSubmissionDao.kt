package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkSubmissionDao {
    @Query("SELECT * FROM work_submissions ORDER BY createdAtMillis DESC")
    fun getAllSubmissions(): Flow<List<WorkSubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubmission(submission: WorkSubmissionEntity): Long

    @Query("DELETE FROM work_submissions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
