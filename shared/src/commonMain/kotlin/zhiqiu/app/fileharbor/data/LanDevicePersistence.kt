package zhiqiu.app.fileharbor.data

import zhiqiu.app.fileharbor.data.room.LanDeviceEntity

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
