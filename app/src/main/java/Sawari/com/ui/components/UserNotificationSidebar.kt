package Sawari.com.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import Sawari.com.model.UserNotificationItem
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariBlueSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.SubtleDivider
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NotificationBadgeRed = Color(0xFFEF4444)

/**
 * Top bar notification bell button with a crisp red unread count badge (1, 2, 3, 4...).
 * The red count badge automatically hides when unreadCount == 0.
 */
@Composable
fun NotificationBellTopButton(
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonTestTag: String = "user_top_notification_button",
    badgeTestTag: String = "user_notification_unread_badge"
) {
    val strings = LocalSawariStrings.current
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(buttonTestTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = ElevatedCard,
            border = BorderStroke(
                width = 1.dp,
                color = if (unreadCount > 0) NotificationBadgeRed.copy(alpha = 0.65f) else GlassBorder
            ),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (unreadCount > 0) Icons.Rounded.Notifications else Icons.Rounded.NotificationsNone,
                    contentDescription = if (unreadCount > 0) {
                        strings.tr("Notifications, $unreadCount unread", "सूचनाएं, $unreadCount अपठित")
                    } else {
                        strings.tr("Notifications", "सूचनाएं")
                    },
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (unreadCount > 0) {
            val badgeText = if (unreadCount > 99) "99+" else unreadCount.toString()
            Surface(
                shape = CircleShape,
                color = NotificationBadgeRed,
                border = BorderStroke(1.5.dp, CharcoalSurface),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                    .testTag(badgeTestTag)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Right-side sliding Notification Sidebar displaying each notification in its own card
 * with a bottom-right Remove option so the user can dismiss individual notifications.
 */
@Composable
fun UserNotificationSidebarOverlay(
    visible: Boolean,
    notifications: List<UserNotificationItem>,
    unreadSupportCount: Int = 0,
    onDismissSidebar: () -> Unit,
    onRemoveNotification: (String) -> Unit,
    onNotificationClick: (UserNotificationItem) -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = "Your latest Sawari updates",
    emptyBody: String = "You're all caught up! New ride alerts, offers, and updates will appear here.",
    sidebarTestTag: String = "user_notification_sidebar",
    unseenChallengesCount: Int = 0,
    onOpenChallenges: (() -> Unit)? = null
) {
    val strings = LocalSawariStrings.current
    val resolvedSubtitle = if (subtitle == "Your latest Sawari updates") {
        strings.tr("Your latest Sawari updates", "सवारी के ताज़ा अपडेट्स")
    } else {
        subtitle
    }
    val resolvedEmptyBody = if (emptyBody == "You're all caught up! New ride alerts, offers, and updates will appear here.") {
        strings.tr(
            "You're all caught up! New ride alerts, offers, and updates will appear here.",
            "सब पढ़ लिया! नई राइड सूचनाएं, ऑफ़र और अपडेट्स यहाँ दिखेंगे।"
        )
    } else {
        emptyBody
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Box(modifier = modifier.fillMaxSize()) {
        // Dimmed backdrop scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissSidebar
                    )
                    .testTag("notification_sidebar_scrim")
            )
        }

        // Right-anchored sliding Notification Sidebar
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                color = ObsidianBg,
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.86f)
                    .widthIn(max = 360.dp)
                    .testTag(sidebarTestTag)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // Sidebar Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CharcoalSurface)
                            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SawariBlueSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = SawariBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = strings.tr("Notifications", "सूचनाएं"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (notifications.isNotEmpty()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = SawariBlueSurface
                                        ) {
                                            Text(
                                                text = "${notifications.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SawariBlue,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = resolvedSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismissSidebar,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("notification_sidebar_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.tr("Close Notifications", "सूचनाएं बंद करें"),
                                tint = TextPrimary
                            )
                        }
                    }

                    HorizontalDivider(color = SubtleDivider)

                    // Sidebar Body: Notification Cards or Empty State
                    val hasChallengesAlert = unseenChallengesCount > 0 && onOpenChallenges != null
                    if (notifications.isEmpty() && unreadSupportCount == 0 && !hasChallengesAlert) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.testTag("notification_sidebar_empty")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(ElevatedCard),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsNone,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Text(
                                    text = strings.tr("No Notifications", "कोई सूचना नहीं"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = resolvedEmptyBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("notification_sidebar_list"),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (unreadSupportCount > 0) {
                                item(key = "sidebar_support_alert") {
                                    Surface(
                                        onClick = {
                                            onDismissSidebar()
                                            onOpenSupport()
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = SawariCoralSurface,
                                        border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SupportAgent,
                                                contentDescription = null,
                                                tint = SawariCoral,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = strings.tr("Support Reply ($unreadSupportCount)", "सपोर्ट उत्तर ($unreadSupportCount)"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = SawariCoral,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = strings.tr(
                                                        "Tap to view your support ticket messages.",
                                                        "अपने सपोर्ट टिकट संदेश देखने के लिए टैप करें।"
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = strings.tr("Open Support", "सपोर्ट खोलें"),
                                                tint = SawariCoral,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (hasChallengesAlert) {
                                item(key = "sidebar_challenges_alert") {
                                    Surface(
                                        onClick = {
                                            onDismissSidebar()
                                            onOpenChallenges?.invoke()
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = SawariAmberSurface,
                                        border = BorderStroke(1.dp, SawariAmberBright.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EmojiEvents,
                                                contentDescription = null,
                                                tint = SawariAmberBright,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = strings.tr("New Captain Challenges ($unseenChallengesCount)", "नए कैप्टन चैलेंज ($unseenChallengesCount)"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = SawariAmberBright,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = strings.tr(
                                                        "Tap to view active incentive targets and earn bonus rewards.",
                                                        "सक्रिय लक्ष्य देखने और बोनस इनाम कमाने के लिए टैप करें।"
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = strings.tr("Open Challenges", "चैलेंज खोलें"),
                                                tint = SawariAmberBright,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            items(notifications, key = { it.id }) { notif ->
                                val accent = when {
                                    notif.type.contains("cancel", ignoreCase = true) -> SawariCoral
                                    notif.type.contains("referral", ignoreCase = true) ||
                                        notif.type.contains("spin", ignoreCase = true) -> SawariAmberBright
                                    notif.type.contains("complete", ignoreCase = true) ||
                                        notif.type.contains("accept", ignoreCase = true) -> SawariEmeraldBright
                                    else -> SawariBlue
                                }
                                val iconBg = when (accent) {
                                    SawariCoral -> SawariCoralSurface
                                    SawariAmberBright -> SawariAmberSurface
                                    SawariEmeraldBright -> SawariEmeraldSurface
                                    else -> SawariBlueSurface
                                }

                                Surface(
                                    onClick = { onNotificationClick(notif) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = CharcoalSurface,
                                    border = BorderStroke(1.dp, GlassBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sidebar_notification_card_${notif.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(iconBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (notif.type.contains("ride", ignoreCase = true)) {
                                                        Icons.Rounded.DirectionsCar
                                                    } else {
                                                        Icons.Rounded.NotificationsActive
                                                    },
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = notif.title.ifBlank { strings.tr("Sawari Notification", "सवारी सूचना") },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (notif.body.isNotBlank()) {
                                                    Text(
                                                        text = notif.body,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = SubtleDivider)

                                        // Bottom row: Timestamp on left, Remove option on bottom-right
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (notif.createdAt > 0L) {
                                                    dateFmt.format(Date(notif.createdAt))
                                                } else {
                                                    strings.tr("Just now", "अभी")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                onClick = { onRemoveNotification(notif.id) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = SawariCoralSurface,
                                                border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 36.dp)
                                                    .testTag("sidebar_remove_notification_${notif.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = strings.tr("Remove notification", "सूचना हटाएं"),
                                                        tint = SawariCoral,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = strings.tr("Remove", "हटाएं"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = SawariCoral,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "sidebar_bottom_spacer") {
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
