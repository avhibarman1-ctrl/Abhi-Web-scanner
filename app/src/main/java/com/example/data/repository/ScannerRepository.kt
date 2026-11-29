package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.AppDatabase
import com.example.data.local.DirectChatLogEntity
import com.example.data.local.ScanHistoryEntity
import com.example.data.local.WebSessionEntity
import com.example.data.security.CryptoStorage
import kotlinx.coroutines.flow.Flow

class ScannerRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val cryptoStorage: CryptoStorage,
) {
    private val sessionDao = database.webSessionDao()
    private val scanDao = database.scanHistoryDao()
    private val directChatDao = database.directChatLogDao()

    val webSessions: Flow<List<WebSessionEntity>> = sessionDao.observeAll()
    val scanHistory: Flow<List<ScanHistoryEntity>> = scanDao.observeRecent()
    val directChatLogs: Flow<List<DirectChatLogEntity>> = directChatDao.observeRecent()

    suspend fun ensureDefaultSessions() {
        if (sessionDao.count() == 0) {
            sessionDao.insert(
                WebSessionEntity(
                    label = "Primary Web Session",
                    browserPackage = null,
                    browserName = "Custom Tab (Default Browser)",
                    accentIndex = 0,
                )
            )
            sessionDao.insert(
                WebSessionEntity(
                    label = "Dual / Work Session",
                    browserPackage = null,
                    browserName = "Isolated Browser Selection",
                    accentIndex = 1,
                )
            )
        }
    }

    suspend fun createSession(
        label: String,
        browserPackage: String?,
        browserName: String,
        accentIndex: Int,
    ) {
        sessionDao.insert(
            WebSessionEntity(
                label = label.trim().ifBlank { "Web Session" },
                browserPackage = browserPackage,
                browserName = browserName,
                accentIndex = accentIndex,
            )
        )
    }

    suspend fun markSessionLaunched(
        id: Long,
        browserPackage: String?,
        browserName: String,
    ) {
        sessionDao.updateLaunchInfo(
            id = id,
            timestamp = System.currentTimeMillis(),
            pkg = browserPackage,
            browserName = browserName,
        )
    }

    suspend fun deleteSession(id: Long) {
        sessionDao.deleteById(id)
    }

    suspend fun logScan(rawValue: String, category: String) {
        scanDao.insert(ScanHistoryEntity(rawValue = rawValue, category = category))
    }

    suspend fun deleteScan(id: Long) {
        scanDao.deleteById(id)
    }

    suspend fun logDirectChat(
        countryName: String,
        dialCode: String,
        phoneNumber: String,
        messagePreview: String,
    ) {
        directChatDao.insert(
            DirectChatLogEntity(
                countryName = countryName,
                dialCode = dialCode,
                phoneNumber = phoneNumber,
                messagePreview = messagePreview.take(80),
            )
        )
    }

    suspend fun deleteDirectChatLog(id: Long) {
        directChatDao.deleteById(id)
    }

    suspend fun clearAllSessionsAndHistory(currentFolderUri: String?) {
        sessionDao.resetAllLaunchTimestamps()
        scanDao.clearAll()
        directChatDao.clearAll()
        if (!currentFolderUri.isNullOrBlank()) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(currentFolderUri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        cryptoStorage.clearSessionSensitivePrefs()
        runCatching { context.cacheDir.deleteRecursively() }
    }
}
