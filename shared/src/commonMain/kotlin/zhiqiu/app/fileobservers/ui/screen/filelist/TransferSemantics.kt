package zhiqiu.app.fileobservers.ui.screen.filelist

import fileobserverskm.shared.generated.resources.Res
import fileobserverskm.shared.generated.resources.copy
import fileobserverskm.shared.generated.resources.download
import fileobserverskm.shared.generated.resources.move
import fileobserverskm.shared.generated.resources.move_download
import fileobserverskm.shared.generated.resources.move_upload
import fileobserverskm.shared.generated.resources.transfer_copy_done
import fileobserverskm.shared.generated.resources.transfer_copy_failed
import fileobserverskm.shared.generated.resources.transfer_copying
import fileobserverskm.shared.generated.resources.transfer_download_done
import fileobserverskm.shared.generated.resources.transfer_download_failed
import fileobserverskm.shared.generated.resources.transfer_downloading
import fileobserverskm.shared.generated.resources.transfer_move_done
import fileobserverskm.shared.generated.resources.transfer_move_failed
import fileobserverskm.shared.generated.resources.transfer_moving
import fileobserverskm.shared.generated.resources.transfer_upload_done
import fileobserverskm.shared.generated.resources.transfer_upload_failed
import fileobserverskm.shared.generated.resources.transfer_uploading
import fileobserverskm.shared.generated.resources.upload
import org.jetbrains.compose.resources.StringResource
import zhiqiu.app.fileobservers.core.util.FtpPathUtils

/** 左右面板（或源→目标）传输方向，用于文案语义。 */
enum class TransferDirection {
    /** 两侧都是本地 */
    Local,

    /** 本地 → FTP/SFTP */
    Upload,

    /** FTP/SFTP → 本地 */
    Download,

    /** FTP/SFTP → FTP/SFTP（同挂载或跨挂载经本地中转） */
    Remote,
}

fun transferDirection(sourcePath: String, targetDirectoryPath: String): TransferDirection {
    val srcFtp = FtpPathUtils.isFtpPath(sourcePath)
    val dstFtp = FtpPathUtils.isFtpPath(targetDirectoryPath)
    return when {
        !srcFtp && dstFtp -> TransferDirection.Upload
        srcFtp && !dstFtp -> TransferDirection.Download
        srcFtp && dstFtp -> TransferDirection.Remote
        else -> TransferDirection.Local
    }
}

/** 操作网格里「复制」按钮文案。 */
fun transferCopyActionLabel(direction: TransferDirection): StringResource =
    when (direction) {
        TransferDirection.Upload -> Res.string.upload
        TransferDirection.Download -> Res.string.download
        TransferDirection.Local, TransferDirection.Remote -> Res.string.copy
    }

/** 操作网格里「移动」按钮文案。 */
fun transferMoveActionLabel(direction: TransferDirection): StringResource =
    when (direction) {
        TransferDirection.Upload -> Res.string.move_upload
        TransferDirection.Download -> Res.string.move_download
        TransferDirection.Local, TransferDirection.Remote -> Res.string.move
    }

data class TransferProgressCopy(
    val running: StringResource,
    val done: StringResource,
    val failed: StringResource,
)

fun transferProgressCopy(direction: TransferDirection, isCopy: Boolean): TransferProgressCopy {
    if (!isCopy) {
        return when (direction) {
            TransferDirection.Upload ->
                TransferProgressCopy(
                    Res.string.transfer_uploading,
                    Res.string.transfer_upload_done,
                    Res.string.transfer_upload_failed,
                )
            TransferDirection.Download ->
                TransferProgressCopy(
                    Res.string.transfer_downloading,
                    Res.string.transfer_download_done,
                    Res.string.transfer_download_failed,
                )
            TransferDirection.Local, TransferDirection.Remote ->
                TransferProgressCopy(
                    Res.string.transfer_moving,
                    Res.string.transfer_move_done,
                    Res.string.transfer_move_failed,
                )
        }
    }
    return when (direction) {
        TransferDirection.Upload ->
            TransferProgressCopy(
                Res.string.transfer_uploading,
                Res.string.transfer_upload_done,
                Res.string.transfer_upload_failed,
            )
        TransferDirection.Download ->
            TransferProgressCopy(
                Res.string.transfer_downloading,
                Res.string.transfer_download_done,
                Res.string.transfer_download_failed,
            )
        TransferDirection.Local, TransferDirection.Remote ->
            TransferProgressCopy(
                Res.string.transfer_copying,
                Res.string.transfer_copy_done,
                Res.string.transfer_copy_failed,
            )
    }
}
