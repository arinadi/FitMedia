package com.fitmedia.data.repository

import com.fitmedia.data.model.ConversionJob
import com.fitmedia.data.model.JobStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QueueRepository @Inject constructor() {

    private val _jobs = MutableStateFlow<List<ConversionJob>>(emptyList())
    val jobs: StateFlow<List<ConversionJob>> = _jobs.asStateFlow()

    fun addJobs(newJobs: List<ConversionJob>) {
        _jobs.update { current -> current + newJobs }
    }

    fun clearJobs() {
        _jobs.value = emptyList()
    }

    fun updateJob(jobId: String, transform: (ConversionJob) -> ConversionJob) {
        _jobs.update { current ->
            current.map { if (it.id == jobId) transform(it) else it }
        }
    }

    fun updateAllTargetMb(targetMb: Float) {
        _jobs.update { current ->
            current.map { it.copy(targetSizeMb = targetMb) }
        }
    }

    fun getJobsByStatus(status: JobStatus): List<ConversionJob> {
        return _jobs.value.filter { it.status == status }
    }
}
