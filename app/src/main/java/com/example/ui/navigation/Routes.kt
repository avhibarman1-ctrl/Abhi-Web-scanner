package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object WebSessionsRoute

@Serializable
data object QrScannerRoute

@Serializable
data object StatusSaverRoute

@Serializable
data object DirectChatRoute

@Serializable
data object DownloadManagerRoute

@Serializable
data object SecuritySettingsRoute

@Serializable
data object SettingsRoute

@Serializable
data object PrivacyPolicyRoute

@Serializable
data object AboutRoute

@Serializable
data class MediaViewerRoute(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val savedMediaId: Long = -1L,
)
