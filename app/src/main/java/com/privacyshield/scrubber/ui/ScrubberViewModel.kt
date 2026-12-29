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
    val options: ScrubOptions = ScrubOptions(),
    val isPickerVisible: Boolean = true,
    val errorMessage: String? = null,
) {
    val activeResult: ScrubbedPhotoResult?
        get() = results.getOrNull(selectedIndex)

    val totalWipedFields: Int
        get() = results.sumOf { it.wipedCount }

    val totalGpsClearedCount: Int
        get() = results.count { it.hadGpsLocation }
}

class ScrubberViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = ExifScrubberEngine(application.applicationContext)

    private val _uiState = MutableStateFlow(ScrubberUiState())
    val uiState: StateFlow<ScrubberUiState> = _uiState.asStateFlow()

    fun onPhotosSelected(uris: List<Uri>, collapsePicker: Boolean = false) {
        if (uris.isEmpty()) return

        // Avoid duplicating already-scrubbed source URIs in the same session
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
                errorMessage = null,
                isPickerVisible = if (collapsePicker) false else it.isPickerVisible,
            )
        }

        viewModelScope.launch {
            val newlyScrubbed = mutableListOf<ScrubbedPhotoResult>()
            var lastError: String? = null

            for (uri in newUris) {
                runCatching {
                    engine.scrubPhoto(uri, currentOptions)
                }.onSuccess { result ->
                    newlyScrubbed += result
                }.onFailure { throwable ->
                    lastError = throwable.message ?: "Failed to scrub photo."
                }
            }

            _uiState.update { state ->
                val merged = state.results + newlyScrubbed
                state.copy(
                    results = merged,
                    selectedIndex = if (newlyScrubbed.isNotEmpty()) merged.lastIndex else state.selectedIndex,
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
        val currentUris = _uiState.value.results.map { it.sourceUri }
        _uiState.update { it.copy(options = newOptions) }

        if (currentUris.isEmpty()) return

        _uiState.update {
            it.copy(
                isScrubbing = true,
                scrubbingCount = currentUris.size,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            val rescubbed = mutableListOf<ScrubbedPhotoResult>()
            var lastError: String? = null
            for (uri in currentUris) {
                runCatching {
                    engine.scrubPhoto(uri, newOptions)
                }.onSuccess { result ->
                    rescubbed += result
                }.onFailure { throwable ->
                    lastError = throwable.message ?: "Failed to re-scrub photo."
                }
            }

            _uiState.update { state ->
                state.copy(
                    results = rescubbed,
                    selectedIndex = state.selectedIndex.coerceIn(0, (rescubbed.size - 1).coerceAtLeast(0)),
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
