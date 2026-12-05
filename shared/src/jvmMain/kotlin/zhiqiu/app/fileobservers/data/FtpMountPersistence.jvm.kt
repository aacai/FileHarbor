package zhiqiu.app.fileobservers.data

import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.data.room.getDatabaseBuilder

actual object FtpMountPersistence {
    private val database by lazy {
        getDatabaseBuilder().build()
    }

    actual suspend fun getAll(): List<FtpMountEntity> {
        return database.ftpMountDao().getAll()
    }

    actual suspend fun getById(id: Long): FtpMountEntity? {
        return database.ftpMountDao().getById(id)
    }

    actual suspend fun insert(entity: FtpMountEntity): Long {
        return database.ftpMountDao().insert(entity)
    }

    actual suspend fun update(entity: FtpMountEntity) {
        database.ftpMountDao().update(entity)
    }

    actual suspend fun deleteById(id: Long) {
        database.ftpMountDao().deleteById(id)
    }
}
