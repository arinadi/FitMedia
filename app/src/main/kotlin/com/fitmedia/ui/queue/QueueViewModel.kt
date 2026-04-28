package com.fitmedia.ui.queue

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitmedia.data.model.ConversionJob
import com.fitmedia.data.repository.QueueRepository
import com.fitmedia.data.repository.SettingsRepository
import com.fitmedia.domain.parser.ShareIntentParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QueueViewModel @Inject constructor(
    private val queueRepository: QueueRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val jobs: StateFlow<List<ConversionJob>> = queueRepository.jobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun loadFromIntent(intent: Intent, context: Context) {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val parsedJobs = ShareIntentParser.parse(intent, context, settings.defaultTargetMb)

            if (parsedJobs.isEmpty()) {
                _snackbarMessage.value = "No supported audio or video files found."
            } else {
                queueRepository.addJobs(parsedJobs)
            }
        }
    }

    fun updateTargetMbForAll(targetMb: Float) {
        queueRepository.updateAllTargetMb(targetMb)
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
