package zhiqiu.app.fileobservers.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface LanDeviceDao {
    @Query("SELECT * FROM lan_devices ORDER BY last_seen_time DESC")
    suspend fun getAll(): List<LanDeviceEntity>

    @Query("SELECT * FROM lan_devices WHERE is_favorite = 1 ORDER BY last_seen_time DESC")
    suspend fun getFavorites(): List<LanDeviceEntity>

    @Query("SELECT * FROM lan_devices WHERE device_id = :deviceId LIMIT 1")
    suspend fun getByDeviceId(deviceId: String): LanDeviceEntity?

    @Query("SELECT * FROM lan_devices WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): LanDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LanDeviceEntity): Long

    @Update
    suspend fun update(entity: LanDeviceEntity)

    @Query("DELETE FROM lan_devices WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM lan_devices WHERE device_id = :deviceId")
    suspend fun deleteByDeviceId(deviceId: String)
}
