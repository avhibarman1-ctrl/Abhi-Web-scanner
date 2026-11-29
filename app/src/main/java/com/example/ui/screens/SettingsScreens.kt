package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.security.SecurityAndAppPreferences
import com.example.data.security.ThemePreference
import com.example.ui.components.AbhiTopBar
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun SettingsScreen(
    preferences: SecurityAndAppPreferences,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    Scaffold(
        topBar = {
            AbhiTopBar(title = stringResource(R.string.settings_title))
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Brightness6,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.settings_appearance),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            val options = listOf(
                                ThemePreference.SYSTEM to stringResource(R.string.settings_theme_system),
                                ThemePreference.LIGHT to stringResource(R.string.settings_theme_light),
                                ThemePreference.DARK to stringResource(R.string.settings_theme_dark),
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                options.forEachIndexed { index, (pref, label) ->
                                    SegmentedButton(
                                        selected = preferences.themePreference == pref,
                                        onClick = { onSelectTheme(pref) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = options.size,
                                        ),
                                        modifier = Modifier.testTag("theme_option_${pref.name.lowercase()}"),
                                    ) {
                                        Text(label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.settings_language),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            val languages = listOf(
                                "en" to "English",
                                "hi" to "हिन्दी (Hindi)",
                                "es" to "Español (Spanish)",
                            )
                            languages.forEach { (tag, name) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectLanguage(tag) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("language_option_$tag"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = preferences.languageTag == tag,
                                        onClick = { onSelectLanguage(tag) },
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = name, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }

                item {
                    SettingsNavItem(
                        icon = Icons.Rounded.Security,
                        title = stringResource(R.string.card_security_title),
                        subtitle = stringResource(R.string.card_security_desc),
                        testTag = "settings_nav_security",
                        onClick = onOpenSecurity,
                    )
                }

                item {
                    SettingsNavItem(
                        icon = Icons.Rounded.Policy,
                        title = stringResource(R.string.settings_privacy_policy),
                        subtitle = "Data protection, permissions & zero-collection commitment",
                        testTag = "settings_nav_privacy",
                        onClick = onOpenPrivacyPolicy,
                    )
                }

                item {
                    SettingsNavItem(
                        icon = Icons.Rounded.Info,
                        title = stringResource(R.string.settings_about),
                        subtitle = "${stringResource(R.string.settings_version)} ${BuildConfig.VERSION_NAME}",
                        testTag = "settings_nav_about",
                        onClick = onOpenAbout,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsNavItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun PrivacyPolicyScreen(onBackClick: () -> Unit) {
    Scaffold(
        topBar = {
            AbhiTopBar(
                title = stringResource(R.string.settings_privacy_policy),
                onBackClick = onBackClick,
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    PolicySectionCard(
                        title = "1. Zero Personal Message Collection",
                        body = "Abhi Web Scanner does not collect, read, intercept, upload, or store your WhatsApp messages, contacts, call logs, or chat backups. All WhatsApp Web sessions run directly inside your chosen official mobile browser.",
                    )
                }
                item {
                    PolicySectionCard(
                        title = "2. Camera & On-Device QR Processing",
                        body = "Camera permission is used exclusively for live QR code scanning with Google ML Kit Vision on your device. Camera frames are never recorded or transmitted to external servers.",
                    )
                }
                item {
                    PolicySectionCard(
                        title = "3. Storage & Status Media Access",
                        body = "Status Saver uses Android's Storage Access Framework (SAF) and Photo Picker so you explicitly choose which accessible media folder or files to view. Saved files are written to your device's standard Pictures or Movies directory using MediaStore.",
                    )
                }
                item {
                    PolicySectionCard(
                        title = "4. Local PIN & Biometric Security",
                        body = "Your App PIN is salted, hashed with PBKDF2-HMAC-SHA256, and encrypted with an AES-256-GCM key stored in the hardware-backed Android Keystore. Biometric verification is handled directly by Android's BiometricPrompt.",
                    )
                }
                item {
                    PolicySectionCard(
                        title = "5. Independence Disclaimer",
                        body = "Abhi Web Scanner is an independent companion utility created under original branding and is not affiliated with, endorsed by, or sponsored by WhatsApp LLC or Meta Platforms, Inc.",
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySectionCard(title: String, body: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AboutScreen(onBackClick: () -> Unit) {
    Scaffold(
        topBar = {
            AbhiTopBar(
                title = stringResource(R.string.settings_about),
                onBackClick = onBackClick,
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_app_icon),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(24.dp)),
                    )
                }

                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = RoundedCornerShape(50),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                item {
                    PolicySectionCard(
                        title = "About the Application",
                        body = "Abhi Web Scanner brings together an on-device ML Kit QR scanner, browser-isolated WhatsApp Web session launcher, SAF-compliant Status Saver, Direct Chat tool, Media3 video/image gallery, and Keystore-encrypted PIN & biometric lock in one clean Material Design 3 app.",
                    )
                }

                item {
                    PolicySectionCard(
                        title = "Official Linking & Legal Notice",
                        body = "WhatsApp, WhatsApp Web, and WhatsApp Business are trademarks of WhatsApp LLC. Abhi Web Scanner uses official browser Custom Tabs, standard Android Intents, and wa.me links without unauthorized APIs or WebView workarounds.",
                    )
                }
            }
        }
    }
}
