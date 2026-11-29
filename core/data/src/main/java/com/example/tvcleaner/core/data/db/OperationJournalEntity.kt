package com.example.tvcleaner.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "operation_journals")
data class OperationJournalEntity(
    @PrimaryKey(autoGenerate = true)
    val journalId: Long = 0,
    val snapshotId: String,
    val timestamp: Long,
    val packageName: String,
    val action: String,
    val preState: String,
    val postState: String,
    val status: String
)
