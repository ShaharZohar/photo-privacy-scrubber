package com.privacyshield.scrubber.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.privacyshield.scrubber.domain.ScrubOptions
import com.privacyshield.scrubber.domain.ScrubbedPhotoResult
import com.privacyshield.scrubber.domain.ScrubberRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScrubberViewModel @Inject constructor(
    private val scrubberRepository: ScrubberRepository
) : ViewModel() {

    private var isWipeDataSelected = false

    fun scrubPhoto(sourceUri: Uri, options: ScrubOptions) {
        viewModelScope.launch {
            val result = scrubberRepository.scrubPhoto(sourceUri, options)
            if (isWipeDataSelected) {
                scrubberRepository.clearData()
            }
            // Handle result
        }
    }

    fun toggleWipeData() {
        isWipeDataSelected = !isWipeDataSelected
    }
}
