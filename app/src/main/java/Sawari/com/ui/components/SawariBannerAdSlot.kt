package Sawari.com.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import Sawari.com.model.BannerAd
import Sawari.com.model.filterActiveBannerAdsForScreen
import Sawari.com.model.resolveSafeBannerActionUri
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.util.ImageCompressor
import kotlinx.coroutines.delay

/**
 * Smart Admin-controlled Local Banner Ad Slot.
 *
 * Strictly renders ZERO height, ZERO padding, and ZERO empty placeholder space whenever no ad
 * is toggled Active (ON) for [screenTarget]. As soon as Admin enables a banner for this screen,
 * it renders a crisp rounded banner card and opens the configured Website / WhatsApp / Phone link on tap.
 */
@Composable
fun SawariBannerAdSlot(
    bannerAds: List<BannerAd>,
    screenTarget: String,
    modifier: Modifier = Modifier,
    bannerHeight: Dp = 118.dp
) {
    val activeAds = remember(bannerAds, screenTarget) {
        filterActiveBannerAdsForScreen(bannerAds, screenTarget)
    }
    if (activeAds.isEmpty()) return

    val strings = LocalSawariStrings.current
    val context = LocalContext.current
    var currentIndex by remember(activeAds.size) { mutableIntStateOf(0) }
    LaunchedEffect(activeAds) {
        currentIndex = 0
        if (activeAds.size > 1) {
            while (true) {
                delay(6_000L)
                currentIndex = (currentIndex + 1) % activeAds.size
            }
        }
    }

    val currentAd = activeAds[currentIndex.coerceIn(0, activeAds.lastIndex)]
    val safeUriString = remember(currentAd.actionLink) {
        resolveSafeBannerActionUri(currentAd.actionLink)
    }
    val decodedBitmap = remember(currentAd.imageBase64) {
        if (currentAd.imageBase64.isNotBlank()) {
            ImageCompressor.decodeBase64ToBitmap(currentAd.imageBase64)
        } else {
            null
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (safeUriString != null) {
                    Modifier.clickable {
                        val action = if (safeUriString.startsWith("tel:")) {
                            Intent.ACTION_DIAL
                        } else {
                            Intent.ACTION_VIEW
                        }
                        runCatching {
                            context.startActivity(Intent(action, Uri.parse(safeUriString)))
                        }.onFailure {
                            Toast.makeText(
                                context,
                                strings.tr("No app found to open this link.", "इस लिंक को खोलने के लिए कोई ऐप नहीं मिला।"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                } else {
                    Modifier
                }
            )
            .testTag("sawari_banner_ad_slot_${screenTarget.lowercase()}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                decodedBitmap != null -> {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = currentAd.title.ifBlank { strings.tr("Sponsored local banner", "प्रायोजित स्थानीय बैनर") },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                currentAd.imageUrl.isNotBlank() -> {
                    AsyncImage(
                        model = currentAd.imageUrl,
                        contentDescription = currentAd.title.ifBlank { strings.tr("Sponsored local banner", "प्रायोजित स्थानीय बैनर") },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Top-left subtle Ad badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.58f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = strings.tr("Ad", "विज्ञापन"),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            // Pager dots if multiple active ads exist for this screen
            if (activeAds.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    activeAds.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .size(if (idx == currentIndex) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(if (idx == currentIndex) SawariAmber else Color.White.copy(alpha = 0.65f))
                        )
                    }
                }
            }

            // Bottom title / link CTA scrim (only shown when title or action link is set)
            if (currentAd.title.isNotBlank() || safeUriString != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentAd.title.ifBlank {
                            if (safeUriString?.startsWith("tel:") == true) {
                                strings.tr("Tap to Call", "कॉल करने के लिए टैप करें")
                            } else {
                                strings.tr("Tap to Learn More", "अधिक जानने के लिए टैप करें")
                            }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (safeUriString != null) {
                        Icon(
                            imageVector = if (safeUriString.startsWith("tel:")) Icons.Rounded.Call else Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = strings.tr("Open Banner Link", "बैनर लिंक खोलें"),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
