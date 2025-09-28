package com.amine.application.ui.player

import android.net.Uri

data class Video(
    val id: Long,
    val title: String,
    val contentUri: Uri,
    val dateAdded: Long,
    val totalDurationMs: Long = 0,
    var lastWatchedPositionMs: Long = 0,
    val size: Long,
)
