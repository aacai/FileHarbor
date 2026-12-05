package zhiqiu.app.fileobservers.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import zhiqiu.app.fileobservers.data.room.FtpMountEntity

class FtpMountRepository {

    private val _mounts = MutableStateFlow<List<FtpMountEntity>>(emptyList())
    val mounts: StateFlow<List<FtpMountEntity>> = _mounts.asStateFlow()

    suspend fun load() {
        _mounts.value = FtpMountPersistence.getAll()
    }

    suspend fun add(entity: FtpMountEntity): Long = withContext(Dispatchers.IO) {
        val id = FtpMountPersistence.insert(entity)
        load()
        id
    }

    suspend fun update(entity: FtpMountEntity) = withContext(Dispatchers.IO) {
        FtpMountPersistence.update(entity)
        load()
    }

    suspend fun remove(id: Long) = withContext(Dispatchers.IO) {
        FtpMountPersistence.deleteById(id)
        load()
    }

    suspend fun getById(id: Long): FtpMountEntity? = withContext(Dispatchers.IO) {
        FtpMountPersistence.getById(id)
    }
}
