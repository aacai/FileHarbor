package zhiqiu.app.fileobservers.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface FtpMountDao {
    @Query("SELECT * FROM ftp_mounts ORDER BY id ASC")
    suspend fun getAll(): List<FtpMountEntity>

    @Query("SELECT * FROM ftp_mounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FtpMountEntity?

    @Insert
    suspend fun insert(entity: FtpMountEntity): Long

    @Query("DELETE FROM ftp_mounts WHERE id = :id")
    suspend fun deleteById(id: Long)
}
