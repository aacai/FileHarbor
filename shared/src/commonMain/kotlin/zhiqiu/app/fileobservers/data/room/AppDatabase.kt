package zhiqiu.app.fileobservers.data.room

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor

@Database(entities = [SettingsEntity::class, FtpMountEntity::class, LanDeviceEntity::class, TransferRecordEntity::class], version = 4, exportSchema = false)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
    abstract fun ftpMountDao(): FtpMountDao
    abstract fun lanDeviceDao(): LanDeviceDao
    abstract fun transferRecordDao(): TransferRecordDao
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
