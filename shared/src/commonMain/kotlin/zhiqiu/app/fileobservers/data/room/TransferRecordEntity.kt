package zhiqiu.app.fileobservers.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transfer_records")
data class TransferRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "file_size") val fileSize: Long,
    @ColumnInfo(name = "source_device_id") val sourceDeviceId: String,
    @ColumnInfo(name = "source_device_name") val sourceDeviceName: String,
    @ColumnInfo(name = "target_device_id") val targetDeviceId: String,
    @ColumnInfo(name = "target_device_name") val targetDeviceName: String,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "start_time") val startTime: Long,
    @ColumnInfo(name = "end_time") val endTime: Long? = null,
    @ColumnInfo(name = "error_message") val errorMessage: String? = null,
    @ColumnInfo(name = "transferred_bytes") val transferredBytes: Long = 0,
    @ColumnInfo(name = "retry_count") val retryCount: Int = 0
)
