package zhiqiu.app.fileharbor.data.room

import androidx.room.Room
import androidx.room.RoomDatabase
import zhiqiu.app.fileharbor.getApplicationContext

actual fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val context = getApplicationContext()
        ?: throw IllegalStateException("Application context not initialized. Call initPlatformContext() first.")
    val dbFile = context.getDatabasePath("settings.db")
    return Room.databaseBuilder<AppDatabase>(
        context = context,
        name = dbFile.absolutePath
    ).fallbackToDestructiveMigration(dropAllTables = true)
}
