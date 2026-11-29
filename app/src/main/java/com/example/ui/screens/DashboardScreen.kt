package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.security.SecurityAndAppPreferences
import com.example.ui.components.ConnectivityBadge
import com.example.util.NetworkStatus

data class DashboardFeatureCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val containerColor: Color,
    val accentColor: Color,
    val badgeText: String? = null,
    val onClick: () -> Unit,
)

@Composable
fun DashboardScreen(
    preferences: SecurityAndAppPreferences,
    networkStatus: NetworkStatus,
    sessionCount: Int,
    savedMediaCount: Int,
    onOpenQrScanner: () -> Unit,
    onOpenWebSessions: () -> Unit,
    onOpenStatusSaver: () -> Unit,
    onOpenDirectChat: () -> Unit,
    onOpenDownloadManager: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val cards = listOf(
        DashboardFeatureCard(
            id = "dashboard_card_scan_qr",
            title = stringResource(R.string.card_scan_qr_title),
            subtitle = stringResource(R.string.card_scan_qr_desc),
            icon = Icons.Rounded.QrCodeScanner,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            accentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onOpenQrScanner,
        ),
        DashboardFeatureCard(
            id = "dashboard_card_whatsapp_web",
            title = stringResource(R.string.card_whatsapp_web_title),
            subtitle = stringResource(R.string.card_whatsapp_web_desc),
            icon = Icons.Rounded.LaptopMac,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            accentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            badgeText = "$sessionCount",
            onClick = onOpenWebSessions,
        ),
        DashboardFeatureCard(
            id = "dashboard_card_status_saver",
            title = stringResource(R.string.card_status_saver_title),
            subtitle = stringResource(R.string.card_status_saver_desc),
            icon = Icons.Rounded.PermMedia,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            accentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = onOpenStatusSaver,
        ),
        DashboardFeatureCard(
            id = "dashboard_card_direct_chat",
            title = stringResource(R.string.card_direct_chat_title),
            subtitle = stringResource(R.string.card_direct_chat_desc),
            icon = Icons.AutoMirrored.Rounded.Chat,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            accentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onOpenDirectChat,
        ),
        DashboardFeatureCard(
            id = "dashboard_card_downloads",
            title = stringResource(R.string.card_downloads_title),
            subtitle = stringResource(R.string.card_downloads_desc),
            icon = Icons.Rounded.Download,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            accentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            badgeText = if (savedMediaCount > 0) "$savedMediaCount" else null,
            onClick = onOpenDownloadManager,
        ),
        DashboardFeatureCard(
            id = "dashboard_card_security",
            title = stringResource(R.string.card_security_title),
            subtitle = stringResource(R.string.card_security_desc),
            icon = Icons.Rounded.Security,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            accentColor = MaterialTheme.colorScheme.primary,
            badgeText = if (preferences.isPinEnabled) "ON" else null,
            onClick = onOpenSecuritySettings,
        ),
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        val columns = if (maxWidth >= 600.dp) 3 else 2

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dashboard_subtitle),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.dashboard_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    ConnectivityBadge(networkStatus = networkStatus)
                }
            }

            item {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn() + slideInVertically { it / 6 },
                ) {
                    HeroBannerCard(
                        isPinProtected = preferences.isPinEnabled,
                        sessionCount = sessionCount,
                        savedMediaCount = savedMediaCount,
                        onPrimaryClick = onOpenWebSessions,
                    )
                }
            }

            item {
                val rows = cards.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowCards ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowCards.forEach { card ->
                                FeatureGridCard(
                                    card = card,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowCards.size < columns) {
                                repeat(columns - rowCards.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            item {
                QuickComplianceFooter(onOpenSecuritySettings = onOpenSecuritySettings)
            }
        }
    }
}

@Composable
private fun HeroBannerCard(
    isPinProtected: Boolean,
    sessionCount: Int,
    savedMediaCount: Int,
    onPrimaryClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF064E3B)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onPrimaryClick)
            .testTag("dashboard_hero_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_dashboard_hero),
                contentDescription = stringResource(R.string.hero_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC042F24),
                                Color(0xEE053B2D),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = Color(0x332EE59D),
                        contentColor = Color(0xFFA7F3D0),
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = if (isPinProtected) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPinProtected) {
                                    stringResource(R.string.hero_badge_protected)
                                } else {
                                    stringResource(R.string.hero_badge_unprotected)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Text(
                        text = "$sessionCount Web · $savedMediaCount Saved",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD1FAE5),
                    )
                }

                Column {
                    Text(
                        text = stringResource(R.string.hero_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.hero_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD1FAE5),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.web_launch_session),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF6EE7B7),
                    )
                    Surface(
                        color = Color(0xFF10B981),
                        contentColor = Color(0xFF022C22),
                        shape = CircleShape,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(R.string.web_launch_session),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureGridCard(
    card: DashboardFeatureCard,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_scale",
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(22.dp))
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = card.onClick,
            )
            .testTag(card.id),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = card.containerColor,
                    contentColor = card.accentColor,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = card.icon,
                            contentDescription = card.title,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                if (card.badgeText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = card.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = card.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = card.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickComplianceFooter(onOpenSecuritySettings: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenSecuritySettings)
            .testTag("dashboard_privacy_footer"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Zero-collection local utility. Messages are never read or stored. Independent of WhatsApp LLC.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
