package zhiqiu.app.fileharbor.ui.screen.lan.model

import zhiqiu.app.fileharbor.domain.model.FileTransfer
import zhiqiu.app.fileharbor.domain.model.LanDevice
import zhiqiu.app.fileharbor.domain.model.TextMessage
import zhiqiu.app.fileharbor.domain.model.TransferProgress

/**
 * 局域网功能效果
 */
sealed interface LanEffect {
    data class ShowReceiveRequest(val transfer: FileTransfer) : LanEffect
    data class ShowTransferProgress(val progress: TransferProgress) : LanEffect
    data class ShowMessage(val message: TextMessage) : LanEffect
    data class ShowError(val message: String) : LanEffect
    object NavigateToSettings : LanEffect
    data class NavigateToChat(val device: LanDevice) : LanEffect
    object NavigateBack : LanEffect
    data class ShowPinInputDialog(val sessionId: String) : LanEffect
}
