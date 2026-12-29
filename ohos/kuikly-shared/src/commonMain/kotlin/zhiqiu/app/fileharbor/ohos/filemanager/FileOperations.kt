package zhiqiu.app.fileharbor.ohos.filemanager

import fileharbor.shared.generated.resources.Res
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import zhiqiu.app.fileharbor.ui.screen.filelist.*

internal enum class Operation(val method: String, val label: StringResource) {
    Copy("copy", Res.string.copy),
    Move("move", Res.string.move),
    Rename("rename", Res.string.rename),
    Delete("delete", Res.string.delete),
}

internal data class FileRequest(
    val operation: Operation,
    val files: List<FileEntry>,
    val destination: String,
    val batch: Boolean,
) {
    val source = files.first().path.substringBeforeLast('/')
    fun nameAt(index: Int, template: String): String = when {
        operation != Operation.Rename -> files[index].name
        batch -> batchFileName(files[index].name, index, template)
        else -> template
    }

    fun valid(template: String): Boolean = when (operation) {
        Operation.Rename -> template.isNotBlank() && files.indices.all { isChildName(nameAt(it, template)) }
        Operation.Delete -> true
        else -> destination.isNotBlank() && files.none { it.isDir && isSameOrDescendant(destination, it.path) }
    }
}

internal enum class ConflictChoice { KeepBoth, Skip, Replace, Cancel }

internal data class ChangedPath(val old: String, val new: String?)

/** Run one native operation at a time. Only a completed move changes the source path. */
internal class FileOperationQueue(
    private val module: FileManagerNativeModule,
    private val request: FileRequest,
    private val template: String,
    private val update: (FileMenu) -> Unit,
    private val complete: (List<ChangedPath>, String) -> Unit,
    initialPolicy: ConflictChoice? = null,
) {
    private var cursor = 0
    private var skipped = 0
    private val failed = mutableListOf<String>()
    private val changes = mutableListOf<ChangedPath>()
    private var stopped = false
    private var conflictPolicy: ConflictChoice? = initialPolicy
    private val total get() = request.files.size

    fun stop() { stopped = true }

    fun next() {
        if (stopped || cursor == total) {
            val done = cursor - skipped - failed.size
            val summary = getString(MenuLabels.operationSummary, request.operation.label.resolve(), done, total)
            val message = buildList {
                add(summary)
                if (skipped > 0) add(getString(Res.string.transfer_conflict_skipped_count, skipped))
                if (failed.isNotEmpty()) add(failed.first())
            }.joinToString(" · ")
            complete(changes, message)
            return
        }
        val title = request.operation.label.resolve()
        update(FileMenu.Running(title, request.files[cursor].name, cursor + 1, total, ::stop))
        attempt(0, conflictPolicy == ConflictChoice.Replace)
    }

    private fun attempt(number: Int, forceOverwrite: Boolean = false) {
        val file = request.files[cursor]
        val original = request.nameAt(cursor, template)
        val name = if (number == 0) original else numberedSibling(original, file.isDir, number)
        val overwrite = forceOverwrite || conflictPolicy == ConflictChoice.Replace
        module.operate(request.operation.method, file.path, request.destination, name, { result ->
            when {
                result?.optBoolean("ok") == true -> {
                    when (request.operation) {
                        Operation.Delete -> changes.add(ChangedPath(file.path, null))
                        Operation.Move, Operation.Rename -> changes.add(ChangedPath(file.path, result.optString("target")))
                        else -> Unit
                    }
                    cursor++
                    next()
                }
                result?.optBoolean("conflict") == true -> {
                    when {
                        stopped -> next()
                        number > 0 && number < 10000 -> attempt(number + 1)
                        number > 0 -> fail(file, Res.string.transfer_conflict_message.resolve())
                        conflictPolicy != null -> resolve(conflictPolicy!!, false)
                        else -> update(FileMenu.Conflict(original, request.destination, cursor + 1 < total,
                            canReplace = true, ::resolve))
                    }
                }
                else -> fail(file, result?.optString("message").orEmpty())
            }
        }, overwrite)
    }

    private fun fail(file: FileEntry, reason: String) {
        failed.add(getString(Res.string.transfer_failed_single, file.name, reason))
        cursor++
        next()
    }

    private fun resolve(choice: ConflictChoice, remaining: Boolean) {
        if (remaining) conflictPolicy = choice
        when (choice) {
            ConflictChoice.KeepBoth -> {
                update(FileMenu.Running(request.operation.label.resolve(), request.files[cursor].name, cursor + 1, total, ::stop))
                attempt(1)
            }
            ConflictChoice.Skip -> { skipped++; cursor++; next() }
            ConflictChoice.Replace -> {
                update(FileMenu.Running(request.operation.label.resolve(), request.files[cursor].name, cursor + 1, total, ::stop))
                attempt(0, forceOverwrite = true)
            }
            ConflictChoice.Cancel -> { stop(); next() }
        }
    }
}
