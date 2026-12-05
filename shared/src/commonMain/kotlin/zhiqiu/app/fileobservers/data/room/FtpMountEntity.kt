package zhiqiu.app.fileobservers.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ftp_mounts")
data class FtpMountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "host") val host: String,
    @ColumnInfo(name = "port") val port: Int = 21,
    @ColumnInfo(name = "username") val username: String = "",
    @ColumnInfo(name = "password") val password: String = "",
    @ColumnInfo(name = "root_path") val rootPath: String = "/",
    @ColumnInfo(name = "protocol") val protocol: String = "ftp",
    @ColumnInfo(name = "share_with_lan") val shareWithLan: Boolean = false,
    @ColumnInfo(name = "share_read_only") val shareReadOnly: Boolean = true
)
