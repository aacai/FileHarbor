package zhiqiu.app.fileobservers.data

import zhiqiu.app.fileobservers.data.room.FtpMountEntity
import zhiqiu.app.fileobservers.data.room.getDatabaseBuilder

actual object FtpMountPersistence {
    private val database by lazy {
        getDatabaseBuilder().build()
    }

    private fun FtpMountEntity.encode() = copy(
        username = encodeCredential(username),
        password = encodeCredential(password),
    )

    private fun FtpMountEntity.decode() = copy(
        username = decodeCredential(username),
        password = decodeCredential(password),
    )

    actual suspend fun getAll(): List<FtpMountEntity> {
        return database.ftpMountDao().getAll().map { it.decode() }
    }

    actual suspend fun getById(id: Long): FtpMountEntity? {
        return database.ftpMountDao().getById(id)?.decode()
    }

    actual suspend fun insert(entity: FtpMountEntity): Long {
        return database.ftpMountDao().insert(entity.encode())
    }

    actual suspend fun update(entity: FtpMountEntity) {
        database.ftpMountDao().update(entity.encode())
    }

    actual suspend fun deleteById(id: Long) {
        database.ftpMountDao().deleteById(id)
    }
}
