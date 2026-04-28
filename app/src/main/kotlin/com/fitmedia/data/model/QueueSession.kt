package com.fitmedia.data.model

data class QueueSession(
    val id: String,
    val jobs: List<ConversionJob>,
    val createdAt: Long,
    val status: JobStatus = JobStatus.PENDING
)
