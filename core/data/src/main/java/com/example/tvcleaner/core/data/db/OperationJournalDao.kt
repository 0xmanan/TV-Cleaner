package com.example.tvcleaner.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface OperationJournalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournal(journal: OperationJournalEntity): Long

    @Update
    suspend fun updateJournal(journal: OperationJournalEntity)

    @Query("SELECT * FROM operation_journals WHERE snapshotId = :snapshotId ORDER BY timestamp ASC")
    suspend fun getJournalsBySnapshot(snapshotId: String): List<OperationJournalEntity>

    @Query("SELECT * FROM operation_journals WHERE status = 'PENDING'")
    suspend fun getPendingJournals(): List<OperationJournalEntity>
}
