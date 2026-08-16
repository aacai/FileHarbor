package zhiqiu.app.fileobservers.data

import zhiqiu.app.fileobservers.data.room.LanDeviceEntity

expect object LanDevicePersistence {
    suspend fun getAll(): List<LanDeviceEntity>
    suspend fun getFavorites(): List<LanDeviceEntity>
    suspend fun getByDeviceId(deviceId: String): LanDeviceEntity?
    suspend fun getById(id: Long): LanDeviceEntity?
    suspend fun insert(entity: LanDeviceEntity): Long
    suspend fun update(entity: LanDeviceEntity)
    suspend fun deleteById(id: Long)
    suspend fun deleteByDeviceId(deviceId: String)
}
