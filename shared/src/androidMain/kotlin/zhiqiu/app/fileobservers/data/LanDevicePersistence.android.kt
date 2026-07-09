package zhiqiu.app.fileobservers.data

import zhiqiu.app.fileobservers.data.room.LanDeviceEntity
import zhiqiu.app.fileobservers.data.room.getDatabaseBuilder

actual object LanDevicePersistence {
    private val database by lazy {
        getDatabaseBuilder().build()
    }

    actual suspend fun getAll(): List<LanDeviceEntity> {
        return database.lanDeviceDao().getAll()
    }

    actual suspend fun getFavorites(): List<LanDeviceEntity> {
        return database.lanDeviceDao().getFavorites()
    }

    actual suspend fun getByDeviceId(deviceId: String): LanDeviceEntity? {
        return database.lanDeviceDao().getByDeviceId(deviceId)
    }

    actual suspend fun getById(id: Long): LanDeviceEntity? {
        return database.lanDeviceDao().getById(id)
    }

    actual suspend fun insert(entity: LanDeviceEntity): Long {
        return database.lanDeviceDao().insert(entity)
    }

    actual suspend fun update(entity: LanDeviceEntity) {
        database.lanDeviceDao().update(entity)
    }

    actual suspend fun deleteById(id: Long) {
        database.lanDeviceDao().deleteById(id)
    }

    actual suspend fun deleteByDeviceId(deviceId: String) {
        database.lanDeviceDao().deleteByDeviceId(deviceId)
    }
}