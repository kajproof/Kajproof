package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "work_submissions")
data class WorkSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workerName: String,
    val workerId: String,
    val categoryKey: String,
    val note: String,
    val bossPhone: String,
    val imagePaths: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val deliveryChannel: String = "WHATSAPP"
) {
    fun parsedImagePaths(): List<String> =
        imagePaths.split("|").map { it.trim() }.filter { it.isNotEmpty() }
}
