package zhiqiu.app.fileharbor.ui.screen.filelist

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import zhiqiu.app.fileharbor.core.util.AppLogger
import zhiqiu.app.fileharbor.core.util.FileUtils
import zhiqiu.app.fileharbor.currentTimeMillis

/** 与主页同生命周期，系统返回与物理返回键共用上次按键时间。 */
internal class FileListKeyState {
    var isPathEditing by mutableStateOf(false)
    var isCtrlOrMetaPressed by mutableStateOf(false)
        private set
    var isShiftPressed by mutableStateOf(false)
        private set
    var lastBackPressedAt by mutableStateOf(0L)

    fun handle(
        keyEvent: KeyEvent,
        activePanel: Int,
        activePanelState: PanelState,
        viewModel: FileManagerViewModel,
        dispatchers: List<FileActionDispatcher>,
        isDesktop: Boolean,
        pressBackAgainMsg: String,
    ): Boolean {
        isCtrlOrMetaPressed = keyEvent.isCtrlPressed || keyEvent.isMetaPressed
        isShiftPressed = keyEvent.isShiftPressed
        AppLogger.logger.d(tag = "FileListScreen") {
            "onPreviewKeyEvent: type=${keyEvent.type}, key=${keyEvent.key}, isCtrl=${keyEvent.isCtrlPressed}, isMeta=${keyEvent.isMetaPressed}, isShift=${keyEvent.isShiftPressed}"
        }
        if (keyEvent.type != KeyEventType.KeyDown)
                return false

        // 路径输入态：Esc 交给输入框取消，方向键/回车等交给输入框，
        // 不触发文件列表的全局快捷键（避免误删/误导航）
        if (isPathEditing &&
                keyEvent.key in
                setOf(
                    Key.Escape,
                    Key.Backspace,
                    Key.Delete,
                    Key.DirectionUp,
                    Key.DirectionDown,
                    Key.Enter,
                    Key.NumPadEnter,
                    Key.Spacebar,
                )
        ) {
            return false
        }

        return when (keyEvent.key) {
            Key.Backspace -> {
                // Backspace 仅处理清选择/上一级，不参与退出，避免误退
                when (decideBackAction(
                    drawerOpen = false,
                    hasSelection = activePanelState.selectedFiles.isNotEmpty(),
                    canNavigateUp = true,
                    lastBackPressedAt = 0L,
                    now = 0L,
                    handleDrawer = false,
                    handleExit = false,
                )) {
                    BackDecision.ClearSelection -> {
                        AppLogger.logger.d(tag = "FileListScreen") {
                            "Backspace -> clearSelection"
                        }
                        viewModel.clearSelection(activePanel)
                    }
                    BackDecision.NavigateUp -> {
                        AppLogger.logger.d(tag = "FileListScreen") {
                            "Backspace -> navigateUp"
                        }
                        viewModel.navigateUp(activePanel)
                    }
                    else -> Unit
                }
                lastBackPressedAt = 0
                true
            }
            Key.Back -> {
                val now = currentTimeMillis()
                when (decideBackAction(
                    drawerOpen = false,
                    hasSelection = activePanelState.selectedFiles.isNotEmpty(),
                    canNavigateUp = activePanelState.archivePreview !=
                        null ||
                        FileUtils.hasParentPath(
                            activePanelState.path
                        ),
                    lastBackPressedAt = lastBackPressedAt,
                    now = now,
                    handleDrawer = false,
                )) {
                    BackDecision.ClearSelection -> {
                        AppLogger.logger.d(tag = "FileListScreen") {
                            "Back -> clearSelection"
                        }
                        viewModel.clearSelection(activePanel)
                        lastBackPressedAt = 0
                        true
                    }
                    BackDecision.NavigateUp -> {
                        AppLogger.logger.d(tag = "FileListScreen") {
                            "Back -> navigateUp"
                        }
                        viewModel.navigateUp(activePanel)
                        lastBackPressedAt = 0
                        true
                    }
                    BackDecision.FinishApp -> {
                        AppLogger.logger.d(
                                tag = "FileListScreen"
                        ) { "Back -> exit app" }
                        false
                    }
                    BackDecision.ShowExitToast -> {
                        lastBackPressedAt = now
                        viewModel.toastState.show(pressBackAgainMsg)
                        true
                    }
                    else -> false
                }
            }
            Key.Delete -> {
                // 直接删除当前选中的文件；无选中时不响应，避免误触删除
                if (activePanelState.selectedFiles.isNotEmpty()) {
                    AppLogger.logger.d(tag = "FileListScreen") {
                        "Delete -> onBatchDelete"
                    }
                    dispatchers[activePanel].onBatchDelete()
                    true
                } else {
                    false
                }
            }
            Key.F5 -> {
                AppLogger.logger.d(tag = "FileListScreen") {
                    "F5 -> refreshPanel"
                }
                viewModel.refreshPanel(activePanel)
                true
            }
            Key.Escape -> {
                // Escape 仅处理清选择/上一级，不参与退出，避免误退
                when (decideBackAction(
                    drawerOpen = false,
                    hasSelection = activePanelState.selectedFiles.isNotEmpty(),
                    canNavigateUp = true,
                    lastBackPressedAt = 0L,
                    now = 0L,
                    handleDrawer = false,
                    handleExit = false,
                )) {
                    BackDecision.ClearSelection -> {
                        AppLogger.logger.d(tag = "FileListScreen") {
                            "Escape -> clearSelection"
                        }
                        viewModel.clearSelection(activePanel)
                    }
                    BackDecision.NavigateUp -> {
                        AppLogger.logger.d(tag = "FileListScreen") {
                            "Escape -> navigateUp"
                        }
                        viewModel.navigateUp(activePanel)
                    }
                    else -> Unit
                }
                lastBackPressedAt = 0
                true
            }
            Key.DirectionUp -> {
                AppLogger.logger.d(tag = "FileListScreen") {
                    "DirectionUp -> moveSelection(-1)"
                }
                viewModel.moveSelection(activePanel, -1)
                true
            }
            Key.DirectionDown -> {
                AppLogger.logger.d(tag = "FileListScreen") {
                    "DirectionDown -> moveSelection(+1)"
                }
                viewModel.moveSelection(activePanel, 1)
                true
            }
            Key.Enter, Key.NumPadEnter -> {
                AppLogger.logger.d(tag = "FileListScreen") {
                    "Enter -> openSelectedFile"
                }
                viewModel.openSelectedFile(activePanel) { file ->
                    dispatchers[activePanel].onFileClick(file)
                }
                true
            }
            Key.Spacebar -> {
                if (isDesktop) {
                    AppLogger.logger.d(tag = "FileListScreen") {
                        "Space -> openFocusedFile"
                    }
                    dispatchers[activePanel].onOpenFocusedWithSpace()
                    true
                } else {
                    false
                }
            }
            else -> {
                if (keyEvent.key == Key.A &&
                                (keyEvent.isCtrlPressed ||
                                        keyEvent.isMetaPressed)
                ) {
                    AppLogger.logger.d(tag = "FileListScreen") {
                        "Ctrl/Cmd+A -> selectAllFiles"
                    }
                    viewModel.selectAllFiles(activePanel)
                    true
                } else if (keyEvent.key == Key.L &&
                        (keyEvent.isCtrlPressed ||
                                keyEvent.isMetaPressed)
                ) {
                    // Ctrl/Cmd+L：文件管理器惯例，聚焦顶栏中的活跃窗口路径输入框
                    AppLogger.logger.d(tag = "FileListScreen") {
                        "Ctrl/Cmd+L -> editPath"
                    }
                    isPathEditing = true
                    true
                } else {
                    false
                }
            }
        }
    }
}
