package zhiqiu.app.fileobservers.data

import zhiqiu.app.fileobservers.data.room.FtpMountEntity

expect object FtpMountPersistence {
    suspend fun getAll(): List<FtpMountEntity>
    suspend fun getById(id: Long): FtpMountEntity?
    suspend fun insert(entity: FtpMountEntity): Long
    suspend fun update(entity: FtpMountEntity)
    suspend fun deleteById(id: Long)
}
