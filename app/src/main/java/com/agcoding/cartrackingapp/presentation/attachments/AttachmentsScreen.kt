package com.agcoding.cartrackingapp.presentation.attachments

import androidx.compose.material3.ExperimentalMaterial3Api
import android.widget.Toast
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.AttachmentType
import com.agcoding.cartrackingapp.domain.model.CarAttachment
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.ActionRow
import com.agcoding.cartrackingapp.presentation.components.AppBottomSheet
import com.agcoding.cartrackingapp.presentation.components.AppConfirmDialog
import com.agcoding.cartrackingapp.presentation.components.AppTextField
import com.agcoding.cartrackingapp.presentation.components.EmptyMessage
import com.agcoding.cartrackingapp.presentation.components.LinkRow
import com.agcoding.cartrackingapp.presentation.components.Page
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.SheetHeader
import com.agcoding.cartrackingapp.presentation.components.SkeletonBlock
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.components.detail
import com.agcoding.cartrackingapp.presentation.components.title
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.FileDownloader
import com.agcoding.cartrackingapp.util.FileOpener
import com.agcoding.cartrackingapp.util.FileSizeFormatter
import kotlinx.coroutines.launch

/** The papers of a car, to have them along. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentsScreen(onNavigateBack: () -> Unit, viewModel: AttachmentsViewModel = hiltViewModel()) {
    val files by viewModel.files.collectAsStateWithLifecycle()
    val adding by viewModel.adding.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var chosen by remember { mutableStateOf<CarAttachment?>(null) }
    var renaming by remember { mutableStateOf<CarAttachment?>(null) }
    var deleting by remember { mutableStateOf<CarAttachment?>(null) }
    var waiting by remember { mutableStateOf<CarAttachment?>(null) }

    fun download(attachment: CarAttachment) {
        scope.launch {
            val file = viewModel.open(attachment) ?: return@launch
            val done = FileDownloader.saveToDownloads(context, file, attachment)
            viewModel.say(if (done) R.string.files_downloaded else R.string.files_download_failed)
        }
    }

    // Only Android 9 and older ask before writing to Downloads.
    val askStorage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val attachment = waiting
        waiting = null
        if (granted && attachment != null) download(attachment) else viewModel.say(R.string.files_no_permission)
    }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    cursor.moveToFirst()
                    val name = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val size = cursor.getColumnIndex(OpenableColumns.SIZE)
                    viewModel.add(
                        uri,
                        if (name >= 0) cursor.getString(name) else "file",
                        context.contentResolver.getType(uri),
                        if (size >= 0) cursor.getLong(size) else 0L,
                    )
                } ?: viewModel.say(R.string.files_add_failed)
            }.onFailure { viewModel.say(R.string.files_add_failed) }
        }
    }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.say(null)
        }
    }

    AttachmentsContent(
        files = files,
        adding = adding,
        onBack = onNavigateBack,
        onAdd = { pick.launch(arrayOf("application/pdf", "image/*")) },
        onFile = { chosen = it },
    )

    chosen?.let { file ->
        AppBottomSheet(onDismissRequest = { chosen = null }) {
            FileActions(
                file = file,
                onClose = { chosen = null },
                onOpen = {
                    chosen = null
                    scope.launch {
                        val onDisk = viewModel.open(file) ?: return@launch
                        if (!FileOpener.openAttachment(context, onDisk, file)) viewModel.say(R.string.files_no_app)
                    }
                },
                onRename = {
                    chosen = null
                    renaming = file
                },
                onDownload = {
                    chosen = null
                    val mustAsk = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                        context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
                        PackageManager.PERMISSION_GRANTED
                    if (mustAsk) {
                        waiting = file
                        askStorage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        download(file)
                    }
                },
                onDelete = {
                    chosen = null
                    deleting = file
                },
            )
        }
    }

    renaming?.let { file ->
        AppBottomSheet(onDismissRequest = { renaming = null }) {
            RenameForm(
                name = file.fileName,
                onClose = { renaming = null },
                onSave = {
                    viewModel.rename(file, it)
                    renaming = null
                },
            )
        }
    }

    deleting?.let { file ->
        AppConfirmDialog(
            title = stringResource(R.string.files_delete_title, file.fileName),
            message = stringResource(R.string.files_delete_text),
            confirmLabel = stringResource(R.string.files_delete),
            destructive = true,
            onConfirm = {
                viewModel.delete(file)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
fun AttachmentsContent(
    files: List<CarAttachment>?,
    adding: Boolean = false,
    onBack: () -> Unit = {},
    onAdd: () -> Unit = {},
    onFile: (CarAttachment) -> Unit = {},
) {
    Page(title = stringResource(R.string.car_files), onBack = onBack) {
        when {
            files == null -> items(3) { SkeletonBlock(Modifier.fillMaxWidth().height(64.dp)) }
            files.isEmpty() && !adding -> item {
                EmptyMessage(
                    icon = AppIcons.Paperclip,
                    title = stringResource(R.string.files_none),
                    body = stringResource(R.string.files_none_body),
                    actionLabel = stringResource(R.string.files_add),
                    onAction = onAdd,
                )
            }
            else -> {
                items(files, key = { it.id }) { file ->
                    LinkRow(
                        icon = file.icon,
                        title = file.fileName,
                        detail = file.about(),
                        onClick = { onFile(file) },
                        horizontalPadding = 0,
                    )
                }
                if (adding) item { SkeletonBlock(Modifier.fillMaxWidth().height(64.dp)) }
                item { AddFile(onAdd, enabled = !adding) }
                item {
                    Text(
                        stringResource(R.string.files_limit),
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalAppColorScheme.current.contentSecondary,
                    )
                }
            }
        }
    }
}

private val CarAttachment.icon: ImageVector
    get() = if (fileType == AttachmentType.PDF) AppIcons.FilePdf else AppIcons.Image

@Composable
private fun CarAttachment.about(): String = stringResource(
    if (fileType == AttachmentType.PDF) R.string.files_pdf else R.string.files_photo,
    FileSizeFormatter.format(fileSizeBytes),
    dateAdded.toLocalDate().asDay(),
)

@Composable
private fun AddFile(onClick: () -> Unit, enabled: Boolean) {
    val scheme = LocalAppColorScheme.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        border = BorderStroke(1.dp, scheme.borderStrong),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.actionPrimary),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp),
    ) {
        Icon(AppIcons.Plus, null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.files_add), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun FileActions(
    file: CarAttachment,
    onClose: () -> Unit = {},
    onOpen: () -> Unit = {},
    onRename: () -> Unit = {},
    onDownload: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        SheetHeader(
            title = file.fileName,
            subtitle = file.about(),
            onClose = onClose,
            modifier = Modifier.padding(start = 20.dp, end = 12.dp),
        )
        Column(Modifier.padding(horizontal = 8.dp)) {
            ActionRow(AppIcons.ArrowSquareOut, stringResource(R.string.files_open), onOpen)
            ActionRow(AppIcons.PencilSimple, stringResource(R.string.files_rename), onRename)
            ActionRow(AppIcons.DownloadSimple, stringResource(R.string.files_download), onDownload)
            ActionRow(AppIcons.Trash, stringResource(R.string.files_delete), onDelete, destructive = true)
        }
    }
}

@Composable
private fun RenameForm(name: String, onClose: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(name) }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
    ) {
        SheetHeader(title = stringResource(R.string.files_rename), onClose = onClose)
        AppTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.files_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        PrimaryButton(
            label = stringResource(R.string.entry_save),
            onClick = { onSave(text) },
            enabled = text.isNotBlank() && text.trim() != name,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
