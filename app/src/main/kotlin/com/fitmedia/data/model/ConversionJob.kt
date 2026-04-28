package com.fitmedia.data.model

import android.net.Uri
import java.util.UUID

data class ConversionJob(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val fileName: String,
    val originalSizeMb: Float,
    val mimeType: String = "",
    val targetSizeMb: Float,
    val status: JobStatus = JobStatus.PENDING,
    val stepDownRound: Int = 0,
    val outputPath: String? = null,
    val outputSizeMb: Float? = null,
    val errorMessage: String? = null
)
