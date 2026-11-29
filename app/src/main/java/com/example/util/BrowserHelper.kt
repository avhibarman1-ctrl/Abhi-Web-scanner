package com.example.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.ContextCompat
import com.example.R

data class InstalledBrowser(
    val packageName: String,
    val displayName: String,
)

object BrowserHelper {
    const val WHATSAPP_WEB_URL = "https://web.whatsapp.com"
    const val WHATSAPP_PACKAGE = "com.whatsapp"
    const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"

    fun getInstalledBrowsers(context: Context): List<InstalledBrowser> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm).toString().ifBlank { pkg }
                InstalledBrowser(packageName = pkg, displayName = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.displayName.lowercase() }
    }

    fun launchWhatsAppWebSession(
        context: Context,
        preferredBrowserPackage: String?,
    ): Result<String> {
        val uri = Uri.parse(WHATSAPP_WEB_URL)
        return runCatching {
            if (!preferredBrowserPackage.isNullOrBlank()) {
                val explicitIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(preferredBrowserPackage)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (explicitIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(explicitIntent)
                    return@runCatching "Opened in $preferredBrowserPackage"
                }
            }

            val toolbarColor = ContextCompat.getColor(context, R.color.emerald_primary)
            val colorParams = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(toolbarColor)
                .build()
            val customTabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorParams)
                .setShowTitle(true)
                .setUrlBarHidingEnabled(false)
                .build()
            customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabsIntent.launchUrl(context, uri)
            "Opened in Custom Tab"
        }
    }

    fun openUrlSafely(context: Context, rawUrl: String): Result<Unit> {
        return runCatching {
            val normalized = if (
                rawUrl.startsWith("http://", ignoreCase = true) ||
                rawUrl.startsWith("https://", ignoreCase = true) ||
                rawUrl.startsWith("whatsapp://", ignoreCase = true)
            ) {
                rawUrl
            } else {
                "https://$rawUrl"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    fun openOfficialWhatsAppApp(context: Context, business: Boolean = false): Result<Unit> {
        val pkg = if (business) WHATSAPP_BUSINESS_PACKAGE else WHATSAPP_PACKAGE
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
            } else {
                throw IllegalStateException("WhatsApp app not installed")
            }
        }
    }

    fun openDirectChat(
        context: Context,
        fullDigits: String,
        message: String,
        useBusiness: Boolean = false,
    ): Result<Unit> {
        val cleanDigits = fullDigits.filter { it.isDigit() }
        val encodedMsg = Uri.encode(message.trim())
        val waUri = if (encodedMsg.isNotBlank()) {
            Uri.parse("https://wa.me/$cleanDigits?text=$encodedMsg")
        } else {
            Uri.parse("https://wa.me/$cleanDigits")
        }
        return runCatching {
            val targetPkg = if (useBusiness) WHATSAPP_BUSINESS_PACKAGE else WHATSAPP_PACKAGE
            val targeted = Intent(Intent.ACTION_VIEW, waUri).apply {
                if (isPackageInstalled(context, targetPkg)) {
                    setPackage(targetPkg)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(targeted)
        }
    }
}
