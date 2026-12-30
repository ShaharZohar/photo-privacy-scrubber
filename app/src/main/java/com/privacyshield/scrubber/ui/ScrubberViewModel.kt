package com.privacyshield.scrubber.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.privacyshield.scrubber.data.ExifScrubberEngine
import com.privacyshield.scrubber.domain.ScrubOptions
import com.privacyshield.scrubber.domain.ScrubbedPhotoResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScrubberUiState(
    val results: List<ScrubbedPhotoResult> = emptyList(),
    val selectedIndex: Int = 0,
    val isScrubbing: Boolean = false,
    val scrubbingCount: Int = 0,
    val operationLabel: String = "Inspecting",
    val options: ScrubOptions = ScrubOptions(),
    val isPickerVisible: Boolean = true,
    val errorMessage: String? = null,
) {
    val activeResult: ScrubbedPhotoResult?
        get() = results.getOrNull(selectedIndex)

    val totalWipedFields: Int
        get() = results.sumOf { it.wipedCount }

    val totalPendingWipeFields: Int
        get() = results.sumOf { it.pendingWipeCount }

    val wipedPhotoCount: Int
        get() = results.count { it.isWiped }

    val unwipedPhotoCount: Int
        get() = results.count { !it.isWiped }

    val totalGpsClearedCount: Int
        get() = results.count { it.isWiped && it.hadGpsLocation }
}

class ScrubberViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = ExifScrubberEngine(application.applicationContext)

    private val _uiState = MutableStateFlow(ScrubberUiState())
    val uiState: StateFlow<ScrubberUiState> = _uiState.asStateFlow()

    fun onPhotosSelected(uris: List<Uri>, collapsePicker: Boolean = false) {
        if (uris.isEmpty()) return

        // Avoid duplicating already-loaded source URIs in the same session
        val existingUris = _uiState.value.results.map { it.sourceUri }.toSet()
        val newUris = uris.filterNot { it in existingUris }
        if (newUris.isEmpty()) {
            if (collapsePicker) {
                _uiState.update { it.copy(isPickerVisible = false) }
            }
            return
        }

        val currentOptions = _uiState.value.options
        _uiState.update {
            it.copy(
                isScrubbing = true,
                scrubbingCount = newUris.size,
                operationLabel = "Inspecting",
                errorMessage = null,
                isPickerVisible = if (collapsePicker) false else it.isPickerVisible,
            )
        }

        viewModelScope.launch {
            val newlyInspected = mutableListOf<ScrubbedPhotoResult>()
            var lastError: String? = null

            for (uri in newUris) {
                runCatching {
                    engine.inspectPhoto(uri, currentOptions)
                }.onSuccess { result ->
                    newlyInspected += result
                }.onFailure { throwable ->
                    lastError = throwable.message ?: "Failed to inspect photo."
                }
            }

            _uiState.update { state ->
                val merged = state.results + newlyInspected
                state.copy(
                    results = merged,
                    selectedIndex = if (newlyInspected.isNotEmpty()) merged.lastIndex else state.selectedIndex,
                    isScrubbing = false,
                    scrubbingCount = 0,
                    errorMessage = lastError,
                )
            }
        }
    }

    fun toggleFieldSelection(tagKey: String) {
        _uiState.update { state ->
            val active = state.activeResult ?: return@update state
            if (active.isWiped) return@update state
            val updatedKeys = if (tagKey in active.selectedKeysToWipe) {
                active.selectedKeysToWipe - tagKey
            } else {
                active.selectedKeysToWipe + tagKey
            }
            state.copy(
                results = state.results.map { item ->
                    if (item.id == active.id) item.copy(selectedKeysToWipe = updatedKeys) else item
                },
            )
        }
    }

    fun toggleCategorySelection(category: com.privacyshield.scrubber.domain.MetadataCategory) {
        _uiState.update { state ->
            val active = state.activeResult ?: return@update state
            if (active.isWiped) return@update state
            val categoryKeys = active.diffs
                .filter { it.category == category }
                .map { it.tagKey }
                .toSet()
            if (categoryKeys.isEmpty()) return@update state
            val allSelected = categoryKeys.all { it in active.selectedKeysToWipe }
            val updatedKeys = if (allSelected) {
                active.selectedKeysToWipe - categoryKeys
            } else {
                active.selectedKeysToWipe + categoryKeys
            }
            state.copy(
                results = state.results.map { item ->
                    if (item.id == active.id) item.copy(selectedKeysToWipe = updatedKeys) else item
                },
            )
        }
    }

    fun selectAllFieldsToWipe() {
        _uiState.update { state ->
            val active = state.activeResult ?: return@update state
            if (active.isWiped) return@update state
            state.copy(
                results = state.results.map { item ->
                    if (item.id == active.id) item.copy(selectedKeysToWipe = item.allTagKeys) else item
                },
            )
        }
    }

    fun clearFieldSelection() {
        _uiState.update { state ->
            val active = state.activeResult ?: return@update state
            if (active.isWiped) return@update state
            state.copy(
                results = state.results.map { item ->
                    if (item.id == active.id) item.copy(selectedKeysToWipe = emptySet()) else item
                },
            )
        }
    }

    fun wipeSelectedActivePhoto() {
        val state = _uiState.value
        val active = state.activeResult ?: return
        if (active.isWiped || active.selectedKeysToWipe.isEmpty()) return

        val currentOptions = state.options
        val keysToWipe = active.selectedKeysToWipe
        _uiState.update {
            it.copy(
                isScrubbing = true,
                scrubbingCount = 1,
                operationLabel = "Wiping",
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            var lastError: String? = null
            val wipedResult = runCatching {
                engine.scrubPhoto(
                    sourceUri = active.sourceUri,
                    options = currentOptions,
                    existingId = active.id,
                    selectedKeys = keysToWipe,
                )
            }.onFailure { throwable ->
                lastError = throwable.message ?: "Failed to wipe selected metadata."
            }.getOrNull()

            _uiState.update { current ->
                val updatedList = if (wipedResult != null) {
                    current.results.map { item ->
                        if (item.id == active.id) wipedResult else item
                    }
                } else {
                    current.results
                }
                current.copy(
                    results = updatedList,
                    isScrubbing = false,
                    scrubbingCount = 0,
                    errorMessage = lastError,
                )
            }
        }
    }

    fun wipeActivePhoto() {
        val state = _uiState.value
        val active = state.activeResult ?: return

        val currentOptions = state.options
        _uiState.update {
            it.copy(
                isScrubbing = true,
                scrubbingCount = 1,
                operationLabel = "Wiping",
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            var lastError: String? = null
            val wipedResult = runCatching {
                engine.scrubPhoto(
                    sourceUri = active.sourceUri,
                    options = currentOptions,
                    existingId = active.id,
                    selectedKeys = null,
                )
            }.onFailure { throwable ->
                lastError = throwable.message ?: "Failed to wipe photo metadata."
            }.getOrNull()

            _uiState.update { current ->
                val updatedList = if (wipedResult != null) {
                    current.results.map { item ->
                        if (item.id == active.id) wipedResult else item
                    }
                } else {
                    current.results
                }
                current.copy(
                    results = updatedList,
                    isScrubbing = false,
                    scrubbingCount = 0,
                    errorMessage = lastError,
                )
            }
        }
    }

    fun wipeAllPendingPhotos() {
        val state = _uiState.value
        val pending = state.results.filter { !it.isWiped }
        if (pending.isEmpty()) return

        val currentOptions = state.options
        _uiState.update {
            it.copy(
                isScrubbing = true,
                scrubbingCount = pending.size,
                operationLabel = "Wiping",
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            val wipedById = mutableMapOf<String, ScrubbedPhotoResult>()
            var lastError: String? = null

            for (item in pending) {
                runCatching {
                    engine.scrubPhoto(
                        sourceUri = item.sourceUri,
                        options = currentOptions,
                        existingId = item.id,
                    )
                }.onSuccess { result ->
                    wipedById[item.id] = result
                }.onFailure { throwable ->
                    lastError = throwable.message ?: "Failed to wipe photo metadata."
                }
            }

            _uiState.update { current ->
                val updated = current.results.map { item -> wipedById[item.id] ?: item }
                current.copy(
                    results = updated,
                    isScrubbing = false,
                    scrubbingCount = 0,
                    errorMessage = lastError,
                )
            }
        }
    }

    fun onPhotosRevoked(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val revokedSet = uris.toSet()
        _uiState.update { state ->
            val remaining = state.results.filterNot { it.sourceUri in revokedSet }
            state.copy(
                results = remaining,
                selectedIndex = remaining.lastIndex.coerceAtLeast(0),
                isPickerVisible = if (remaining.isEmpty()) true else state.isPickerVisible,
            )
        }
    }

    fun onSelectionComplete() {
        if (_uiState.value.results.isNotEmpty()) {
            _uiState.update { it.copy(isPickerVisible = false) }
        }
    }

    fun selectPhotoAt(index: Int) {
        _uiState.update { state ->
            if (index in state.results.indices) {
                state.copy(selectedIndex = index)
            } else {
                state
            }
        }
    }

    fun togglePickerVisibility(visible: Boolean) {
        _uiState.update { it.copy(isPickerVisible = visible) }
    }

    fun updateOptions(newOptions: ScrubOptions) {
        val currentResults = _uiState.value.results
        _uiState.update { it.copy(options = newOptions) }

        if (currentResults.isEmpty()) return

        val hasWiped = currentResults.any { it.isWiped }
        _uiState.update {
            it.copy(
                isScrubbing = true,
                scrubbingCount = currentResults.size,
                operationLabel = if (hasWiped) "Updating" else "Inspecting",
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            val refreshed = mutableListOf<ScrubbedPhotoResult>()
            var lastError: String? = null
            for (item in currentResults) {
                runCatching {
                    if (item.isWiped) {
                        engine.scrubPhoto(item.sourceUri, newOptions, existingId = item.id)
                    } else {
                        engine.inspectPhoto(item.sourceUri, newOptions, existingId = item.id)
                    }
                }.onSuccess { result ->
                    refreshed += result
                }.onFailure { throwable ->
                    refreshed += item
                    lastError = throwable.message ?: "Failed to update photo metadata."
                }
            }

            _uiState.update { state ->
                state.copy(
                    results = refreshed,
                    selectedIndex = state.selectedIndex.coerceIn(0, (refreshed.size - 1).coerceAtLeast(0)),
                    isScrubbing = false,
                    scrubbingCount = 0,
                    errorMessage = lastError,
                )
            }
        }
    }

    fun clearSession() {
        engine.clearScrubbedCache()
        _uiState.update {
            ScrubberUiState(
                options = it.options,
                isPickerVisible = true,
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        engine.clearScrubbedCache()
    }
}
