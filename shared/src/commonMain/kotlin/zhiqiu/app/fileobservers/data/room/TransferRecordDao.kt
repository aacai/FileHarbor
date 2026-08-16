package zhiqiu.app.fileobservers.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface TransferRecordDao {
    @Query("SELECT * FROM transfer_records ORDER BY start_time DESC")
    suspend fun getAll(): List<TransferRecordEntity>

    @Query("SELECT * FROM transfer_records WHERE session_id = :sessionId LIMIT 1")
    suspend fun getBySessionId(sessionId: String): TransferRecordEntity?

    @Query("SELECT * FROM transfer_records WHERE status = :status ORDER BY start_time DESC")
    suspend fun getByStatus(status: String): List<TransferRecordEntity>

    @Query("SELECT * FROM transfer_records WHERE status IN ('PENDING', 'IN_PROGRESS') ORDER BY start_time DESC")
    suspend fun getActiveSessions(): List<TransferRecordEntity>

    @Query("SELECT * FROM transfer_records WHERE status = 'FAILED' AND retry_count < :maxRetryCount ORDER BY start_time DESC")
    suspend fun getRetryableSessions(maxRetryCount: Int): List<TransferRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TransferRecordEntity): Long

    @Update
    suspend fun update(entity: TransferRecordEntity)

    @Query("DELETE FROM transfer_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transfer_records WHERE session_id = :sessionId")
    suspend fun deleteBySessionId(sessionId: String)

    @Query("DELETE FROM transfer_records WHERE end_time < :threshold AND status IN ('COMPLETED', 'CANCELLED', 'FAILED')")
    suspend fun deleteOldRecords(threshold: Long)

    @Query("DELETE FROM transfer_records WHERE status IN ('COMPLETED', 'CANCELLED', 'FAILED')")
    suspend fun clearCompletedRecords()
}
