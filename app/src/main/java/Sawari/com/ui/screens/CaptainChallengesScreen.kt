package Sawari.com.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import Sawari.com.model.CaptainChallengeProgress
import Sawari.com.model.RideChallenge
import Sawari.com.model.formatChallengeDurationPrimary
import Sawari.com.model.formatChallengeRewardPrimary
import Sawari.com.model.formatChallengeRewardSub
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.InputBorderColor
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.viewmodel.CaptainChallengesTab
import kotlinx.coroutines.delay

@Composable
fun CaptainChallengesScreen(
    allChallenges: List<RideChallenge>,
    joinedChallenges: List<CaptainChallengeProgress>,
    initialTab: CaptainChallengesTab,
    isCaptainOnDuty: Boolean = false,
    isBusy: Boolean,
    onAcceptChallenge: (RideChallenge) -> Unit,
    onMarkSeen: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current

    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        onMarkSeen()
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val expiredChallengeIds = remember(joinedChallenges, nowMillis) {
        joinedChallenges
            .filter { it.isExpired(nowMillis) }
            .map { it.challengeId }
            .toSet()
    }
    val activeChallenges = remember(allChallenges, expiredChallengeIds) {
        allChallenges.filter { it.isActive && it.id !in expiredChallengeIds }
    }
    val visibleJoinedChallenges = remember(joinedChallenges, nowMillis) {
        joinedChallenges.filter { !it.isExpired(nowMillis) }
    }
    val joinedMap = remember(visibleJoinedChallenges) {
        visibleJoinedChallenges.associateBy { it.challengeId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // High-Contrast Header
        Surface(
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 2.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("captain_challenges_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = TextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(SawariAmberSurface, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = SawariAmberDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.challengesTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${activeChallenges.size} ${strings.liveBadge} • ${visibleJoinedChallenges.size} ${strings.joinedBadge}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }

                // Distinct Clickable Tab Containers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChallengeTabChip(
                        label = "${strings.allChallengesTab} (${activeChallenges.size})",
                        selected = selectedTab == CaptainChallengesTab.ALL,
                        onClick = { selectedTab = CaptainChallengesTab.ALL },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("captain_challenges_tab_all")
                    )
                    ChallengeTabChip(
                        label = "${strings.myChallengesTab} (${visibleJoinedChallenges.size})",
                        selected = selectedTab == CaptainChallengesTab.MY,
                        onClick = { selectedTab = CaptainChallengesTab.MY },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("captain_challenges_tab_my")
                    )
                }
            }
        }

        if (selectedTab == CaptainChallengesTab.ALL) {
            if (activeChallenges.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Sawari3DGlassCard(highlighted = false) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = SawariAmberDark,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = strings.noActiveChallengesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.noActiveChallengesBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (!isCaptainOnDuty) {
                        item(key = "onduty_gate_banner") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SawariCoral.copy(alpha = 0.12f),
                                border = BorderStroke(1.5.dp, SawariCoral),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("captain_challenges_offline_gate_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = strings.challengeOnDutyRequiredTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SawariCoral,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = strings.challengeOnDutyRequiredBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                    items(activeChallenges, key = { it.id }) { chal ->
                        val existingProgress = joinedMap[chal.id]
                        AllChallengeCard(
                            challenge = chal,
                            joinedProgress = existingProgress,
                            isCaptainOnDuty = isCaptainOnDuty,
                            isBusy = isBusy,
                            onAccept = { onAcceptChallenge(chal) },
                            onViewMyProgress = { selectedTab = CaptainChallengesTab.MY }
                        )
                    }
                }
            }
        } else {
            if (visibleJoinedChallenges.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Sawari3DGlassCard(highlighted = true, accentColor = SawariAmber) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = SawariAmberDark,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = strings.noJoinedChallengesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.noJoinedChallengesBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Button(
                                onClick = { selectedTab = CaptainChallengesTab.ALL },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SawariAmber,
                                    contentColor = OnAmberText
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("captain_browse_all_challenges_button")
                            ) {
                                Text(strings.browseAllChallenges, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(visibleJoinedChallenges, key = { it.challengeId }) { progress ->
                        MyChallengeProgressCard(
                            progress = progress,
                            nowMillis = nowMillis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SawariAmber else ElevatedCard,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) SawariAmberDark else InputBorderColor
        ),
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) OnAmberText else TextSecondary,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun AllChallengeCard(
    challenge: RideChallenge,
    joinedProgress: CaptainChallengeProgress?,
    isCaptainOnDuty: Boolean,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onViewMyProgress: () -> Unit
) {
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
    val isJoined = joinedProgress != null
    Sawari3DGlassCard(
        highlighted = true,
        accentColor = if (isJoined) SawariEmerald else SawariAmber
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (isJoined) SawariEmeraldSurface else SawariAmberSurface,
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isJoined) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (isJoined) SawariEmerald else SawariAmberDark,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = challenge.title.ifBlank { strings.tr("Captain Ride Challenge", "कैप्टन राइड चैलेंज") },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (challenge.description.isNotBlank()) {
                            Text(
                                text = challenge.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (isJoined) SawariEmeraldSurface else SawariAmberSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isJoined) SawariEmerald else SawariAmberDark
                    )
                ) {
                    Text(
                        text = if (isJoined) strings.joinedBadge else strings.liveBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isJoined) SawariEmeraldBright else SawariAmberBright,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Metrics Summary Box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ChallengeMetricColumn(
                        label = strings.targetLabel,
                        value = "${challenge.targetRides} ${strings.ridesGaugeLabel}",
                        subValue = strings.tr("Complete", "पूरा करें"),
                        valueColor = TextPrimary,
                        modifier = Modifier.weight(0.9f)
                    )
                    ChallengeMetricColumn(
                        label = strings.timeLimitLabel,
                        value = strings.tr(
                            formatChallengeDurationPrimary(challenge.durationHours, isHindi = false),
                            formatChallengeDurationPrimary(challenge.durationHours, isHindi = true)
                        ),
                        subValue = strings.tr("${challenge.durationHours} hrs", "${challenge.durationHours} घंटे"),
                        valueColor = TextPrimary,
                        modifier = Modifier.weight(0.9f)
                    )
                    ChallengeMetricColumn(
                        label = strings.rewardLabel,
                        value = strings.tr(
                            formatChallengeRewardPrimary(challenge.rewardHours, challenge.rewardCashInr, isHindi = false),
                            formatChallengeRewardPrimary(challenge.rewardHours, challenge.rewardCashInr, isHindi = true)
                        ),
                        subValue = strings.tr(
                            formatChallengeRewardSub(challenge.rewardHours, isHindi = false),
                            formatChallengeRewardSub(challenge.rewardHours, isHindi = true)
                        ),
                        valueColor = SawariEmeraldBright,
                        modifier = Modifier.weight(1.35f)
                    )
                }
            }

            if (isJoined) {
                OutlinedButton(
                    onClick = onViewMyProgress,
                    border = BorderStroke(1.5.dp, SawariEmerald),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("captain_view_joined_challenge_${challenge.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SawariEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${strings.joinedBadge} (${joinedProgress.completedRides}/${joinedProgress.targetRides}) • ${strings.viewProgressAction}",
                        color = SawariEmeraldBright,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else {
                Button(
                    onClick = onAccept,
                    enabled = isCaptainOnDuty && !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCaptainOnDuty) SawariAmber else ElevatedCard,
                        contentColor = if (isCaptainOnDuty) OnAmberText else TextSecondary,
                        disabledContainerColor = ElevatedCard,
                        disabledContentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("captain_join_challenge_${challenge.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isCaptainOnDuty) strings.acceptAndJoinChallenge else strings.goOnDutyToAccept,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun MyChallengeProgressCard(
    progress: CaptainChallengeProgress,
    nowMillis: Long
) {
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
    val isCompleted = progress.isCompleted
    val isExpired = progress.isExpired(nowMillis)
    val remaining = progress.remainingMs(nowMillis)
    val accent = when {
        isCompleted -> SawariEmerald
        isExpired -> SawariCoral
        else -> SawariAmber
    }
    val statusBg = when {
        isCompleted -> SawariEmeraldSurface
        isExpired -> SawariCoralSurface
        else -> SawariAmberSurface
    }
    val statusLabel = when {
        isCompleted -> strings.tr("REWARD UNLOCKED", "रिवॉर्ड अनलॉक")
        isExpired -> strings.tr("EXPIRED", "समाप्त")
        else -> strings.tr("IN PROGRESS", "प्रगति पर")
    }
    val statusTextColor = when {
        isCompleted -> SawariEmeraldBright
        isExpired -> SawariCoral
        else -> SawariAmberBright
    }

    Sawari3DGlassCard(highlighted = !isExpired, accentColor = accent) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = progress.title.ifBlank { strings.tr("Captain Ride Challenge", "कैप्टन राइड चैलेंज") },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (progress.description.isNotBlank()) {
                        Text(
                            text = progress.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = statusBg,
                    border = BorderStroke(1.dp, accent)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusTextColor,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Progress Bar & Ride Count
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.tr(
                            "${progress.completedRides} / ${progress.targetRides} Rides Completed",
                            "${progress.completedRides} / ${progress.targetRides} राइड्स पूरी हुईं"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${(progress.progressFraction() * 100f).toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = statusTextColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.progressFraction() },
                    color = accent,
                    trackColor = ElevatedCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                )
            }

            // Timer & Reward Footer
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = statusTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                isCompleted -> strings.tr(
                                    "${formatChallengeRewardPrimary(progress.rewardHours, progress.rewardCashInr, isHindi = false)} Credited!",
                                    "${formatChallengeRewardPrimary(progress.rewardHours, progress.rewardCashInr, isHindi = true)} क्रेडिट हो गया!"
                                )
                                isExpired -> strings.tr("Deadline Ended", "समय-सीमा समाप्त")
                                else -> strings.tr(
                                    "Time Left: ${formatChallengeCountdown(remaining)}",
                                    "शेष समय: ${formatChallengeCountdown(remaining)}"
                                )
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = statusTextColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!isCompleted && !isExpired) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = SawariEmeraldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.tr(
                                    "Win ${formatChallengeRewardPrimary(progress.rewardHours, progress.rewardCashInr, isHindi = false)}",
                                    "${formatChallengeRewardPrimary(progress.rewardHours, progress.rewardCashInr, isHindi = true)} जीतें"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeMetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    subValue: String = "",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 2
        )
        if (subValue.isNotBlank()) {
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

private fun formatChallengeCountdown(ms: Long): String {
    val totalSecs = (ms / 1_000L).coerceAtLeast(0L)
    val hrs = totalSecs / 3_600L
    val mins = (totalSecs % 3_600L) / 60L
    val secs = totalSecs % 60L
    return String.format("%02dh %02dm %02ds", hrs, mins, secs)
}
