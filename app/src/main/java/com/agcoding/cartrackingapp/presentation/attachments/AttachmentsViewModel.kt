package com.agcoding.cartrackingapp.presentation.attachments

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.CarAttachment
import com.agcoding.cartrackingapp.domain.usecase.attachment.AddCarAttachmentUseCase
import com.agcoding.cartrackingapp.domain.usecase.attachment.DeleteCarAttachmentUseCase
import com.agcoding.cartrackingapp.domain.usecase.attachment.GetAttachmentFileUseCase
import com.agcoding.cartrackingapp.domain.usecase.attachment.GetCarAttachmentsUseCase
import com.agcoding.cartrackingapp.domain.usecase.attachment.RenameCarAttachmentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AttachmentsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getCarAttachments: GetCarAttachmentsUseCase,
    private val addCarAttachment: AddCarAttachmentUseCase,
    private val deleteCarAttachment: DeleteCarAttachmentUseCase,
    private val renameCarAttachment: RenameCarAttachmentUseCase,
    private val getAttachmentFile: GetAttachmentFileUseCase,
) : ViewModel() {

    private val carId: Long = savedStateHandle["carId"] ?: 0L

    /** Null while the first answer is on its way. */
    val files: StateFlow<List<CarAttachment>?> = getCarAttachments(carId)
        .map<List<CarAttachment>, List<CarAttachment>?> { list -> list.sortedByDescending { it.dateAdded } }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _adding = MutableStateFlow(false)
    val adding: StateFlow<Boolean> = _adding.asStateFlow()

    /** What to tell them, once. */
    private val _message = MutableStateFlow<Int?>(null)
    val message: StateFlow<Int?> = _message.asStateFlow()

    fun say(@StringRes text: Int?) {
        _message.value = text
    }

    fun add(uri: Uri, fileName: String, mimeType: String?, size: Long) {
        viewModelScope.launch {
            _adding.value = true
            val result = runCatching {
                addCarAttachment(carId, uri, fileName, mimeType, size)
            }.getOrDefault(AddCarAttachmentUseCase.Result.Failed)
            _adding.value = false
            say(
                when (result) {
                    is AddCarAttachmentUseCase.Result.Success -> null
                    is AddCarAttachmentUseCase.Result.UnsupportedFileType -> R.string.files_wrong_type
                    is AddCarAttachmentUseCase.Result.FileTooLarge -> R.string.files_too_large
                    is AddCarAttachmentUseCase.Result.InvalidFile -> R.string.files_empty_file
                    is AddCarAttachmentUseCase.Result.Failed -> R.string.files_add_failed
                }
            )
        }
    }

    fun rename(file: CarAttachment, name: String) {
        viewModelScope.launch {
            if (renameCarAttachment(file, name.trim()) == null) say(R.string.files_rename_failed)
        }
    }

    fun delete(file: CarAttachment) {
        viewModelScope.launch { if (!deleteCarAttachment(file)) say(R.string.files_delete_failed) }
    }

    /** Null, with a word about it, when it is not on the phone any more. */
    suspend fun open(file: CarAttachment): File? =
        getAttachmentFile(file)?.takeIf { it.exists() } ?: null.also { say(R.string.files_missing) }
}
