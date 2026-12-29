package Sawari.com.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import Sawari.com.model.RideChatMessage
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HeaderActionYellow = Color(0xFFFACC15)
private val ChatBubbleSentYellow = Color(0xFFFEF08A)
private val ChatBubbleSentInk = Color(0xFF1F2937)

@Composable
fun SawariPhoneMessageCircleButton(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    contentDescription: String = LocalSawariStrings.current.tr("Order Contact and Help", "ऑर्डर संपर्क और सहायता")
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0xFF111827)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = contentDescription,
                tint = HeaderActionYellow,
                modifier = Modifier
                    .size(18.dp)
                    .offset(x = (-2).dp, y = 2.dp)
            )
            Icon(
                imageVector = Icons.Rounded.ChatBubble,
                contentDescription = null,
                tint = HeaderActionYellow,
                modifier = Modifier
                    .size(9.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = (-7).dp, y = 7.dp)
            )
        }
    }
}

@Composable
fun CaptainOrderOptionsScreen(
    canCancelOrder: Boolean,
    onBack: () -> Unit,
    onContactCustomer: () -> Unit,
    onCancelOrder: () -> Unit,
    onCallPolice: () -> Unit,
    onGetHelp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    BackHandler {
        onBack()
    }

    Surface(
        color = ObsidianBg,
        modifier = modifier
            .fillMaxSize()
            .testTag("captain_order_options_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        Surface(
            color = CharcoalSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("order_options_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = TextPrimary
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = strings.tr("Order", "ऑर्डर"),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.tr("Contact", "संपर्क"),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            OrderOptionRowCard(
                label = strings.tr("Contact Customer", "ग्राहक से संपर्क करें"),
                onClick = onContactCustomer,
                testTag = "order_menu_contact_customer",
                leadingIcon = {
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier
                                .size(18.dp)
                                .offset(x = (-2).dp, y = 2.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChatBubble,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier
                                .size(9.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = (-1).dp, y = 1.dp)
                        )
                    }
                }
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = strings.tr("Need Help?", "मदद चाहिए?"),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = strings.cancel,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            OrderOptionRowCard(
                label = if (canCancelOrder) strings.tr("Cancel My order", "मेरा ऑर्डर रद्द करें") else strings.tr("Emergency End Trip", "आपातकालीन ट्रिप समाप्त करें"),
                onClick = onCancelOrder,
                testTag = "order_menu_cancel_order",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )

            Text(
                text = strings.tr("Call Police", "पुलिस को कॉल करें"),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            OrderOptionRowCard(
                label = strings.tr("Call Police", "पुलिस को कॉल करें"),
                onClick = onCallPolice,
                testTag = "order_menu_call_police",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalSurface)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            OutlinedButton(
                onClick = onGetHelp,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, TextPrimary.copy(alpha = 0.72f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("order_menu_get_help_button")
            ) {
                Text(
                    text = strings.tr("Get help", "सहायता लें"),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        }
    }
}

@Composable
private fun OrderOptionRowCard(
    label: String,
    onClick: () -> Unit,
    testTag: String,
    leadingIcon: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            leadingIcon()
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun CaptainCustomerChatScreen(
    customerName: String,
    messages: List<RideChatMessage>,
    canCallPassenger: Boolean,
    captainLat: Double,
    captainLng: Double,
    cleanPickupLabel: String,
    onBack: () -> Unit,
    onCallPassenger: () -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    val strings = LocalSawariStrings.current
    val context = LocalContext.current
    var draft by rememberSaveable { mutableStateOf("") }
    var quickChatExpanded by rememberSaveable { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val quickReplies = remember(strings.language) {
        if (strings.language == SawariLanguage.HINDI) {
            listOf(
                "नमस्ते, मैं आ गया हूँ \u2705",
                "आप कॉल पर उपलब्ध नहीं हैं \uD83D\uDCDE",
                "कृपया पिकअप पॉइंट पर आएं \uD83D\uDCCD",
                "पिकअप लोकेशन नहीं मिल रही है \u2753",
                "क्या आप पिकअप पॉइंट पर हैं?"
            )
        } else {
            listOf(
                "Hi, I have arrived \u2705",
                "You're not reachable on call \uD83D\uDCDE",
                "Pls come to pick up point \uD83D\uDCCD",
                "Can't find pickup location \u2753",
                "Are you at pickup point?"
            )
        }
    }

    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                draft = if (draft.isBlank()) spoken else "${draft.trim()} $spoken"
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Surface(
        color = CharcoalSurface,
        modifier = modifier
            .fillMaxSize()
            .testTag("captain_customer_chat_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
        Surface(
            color = CharcoalSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("customer_chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                        tint = TextPrimary
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = customerName.ifBlank { strings.tr("Customer", "ग्राहक") },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onCallPassenger,
                    enabled = canCallPassenger,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("customer_chat_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = strings.tr("Call Customer", "ग्राहक को कॉल करें"),
                        tint = if (canCallPassenger) TextPrimary else TextSecondary.copy(alpha = 0.5f)
                    )
                }
            }
        }

        HorizontalDivider(color = GlassBorder)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "chat_day_header") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ElevatedCard,
                        border = BorderStroke(0.5.dp, GlassBorder)
                    ) {
                        Text(
                            text = strings.tr("Today", "आज"),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (messages.isEmpty()) {
                item(key = "chat_empty_hint") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.tr(
                                "Send a message or tap a Quick Chat below to contact the customer.",
                                "ग्राहक से संपर्क करने के लिए संदेश भेजें या नीचे क्विक चैट पर टैप करें।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                items(
                    items = messages,
                    key = { it.id.ifBlank { "${it.createdAt}_${it.senderRole}_${it.text.hashCode()}" } }
                ) { msg ->
                    val isCaptain = msg.senderRole.equals("CAPTAIN", ignoreCase = true)
                    val timeLabel = if (msg.createdAt > 0L) timeFmt.format(Date(msg.createdAt)) else ""

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isCaptain) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 12.dp,
                                topEnd = 12.dp,
                                bottomStart = if (isCaptain) 12.dp else 4.dp,
                                bottomEnd = if (isCaptain) 4.dp else 12.dp
                            ),
                            color = if (isCaptain) ChatBubbleSentYellow else ElevatedCard,
                            border = if (isCaptain) null else BorderStroke(0.8.dp, GlassBorder),
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isCaptain) ChatBubbleSentInk else TextPrimary,
                                    fontWeight = FontWeight.Normal
                                )
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (timeLabel.isNotBlank()) {
                                        Text(
                                            text = timeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.sp,
                                            color = if (isCaptain) ChatBubbleSentInk.copy(alpha = 0.65f) else TextSecondary
                                        )
                                    }
                                    if (isCaptain) {
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = strings.tr("Sent", "भेजा गया"),
                                            tint = SawariBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = CharcoalSurface,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, GlassBorder),
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { quickChatExpanded = !quickChatExpanded }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("quick_chat_toggle_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(Modifier.width(24.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SawariAmber.copy(alpha = 0.22f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ElectricBolt,
                                contentDescription = null,
                                tint = SawariAmber,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(15.dp)
                            )
                        }
                        Text(
                            text = strings.tr("Quick Chat", "क्विक चैट"),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = if (quickChatExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (quickChatExpanded) strings.tr("Collapse Quick Chat", "क्विक चैट बंद करें") else strings.tr("Expand Quick Chat", "क्विक चैट खोलें"),
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                AnimatedVisibility(visible = quickChatExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        quickReplies.forEachIndexed { idx, reply ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onSendMessage(reply) }
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                                    .testTag("quick_chat_reply_$idx"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = reply,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = strings.tr("Send quick reply", "त्वरित उत्तर भेजें"),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (idx < quickReplies.lastIndex) {
                                HorizontalDivider(
                                    color = GlassBorder.copy(alpha = 0.55f),
                                    modifier = Modifier.padding(horizontal = 18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = CharcoalSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (draft.isEmpty()) {
                                Text(
                                    text = strings.tr("Type here", "यहाँ लिखें"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            BasicTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                cursorBrush = SolidColor(SawariAmber),
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("customer_chat_input_field")
                            )
                        }

                        if (draft.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val clean = draft.trim()
                                    if (clean.isNotEmpty()) {
                                        onSendMessage(clean)
                                        draft = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("customer_chat_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = strings.tr("Send Message", "संदेश भेजें"),
                                    tint = SawariBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE,
                                if (strings.language == SawariLanguage.HINDI) "hi-IN" else "en-IN"
                            )
                            putExtra(
                                RecognizerIntent.EXTRA_PROMPT,
                                strings.tr("Speak your message", "अपना संदेश बोलें")
                            )
                        }
                        runCatching { voiceInputLauncher.launch(intent) }
                            .onFailure {
                                Toast.makeText(
                                    context,
                                    strings.tr("Voice input not supported on this device", "इस डिवाइस पर वॉइस इनपुट समर्थित नहीं है"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    },
                    shape = CircleShape,
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("customer_chat_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = strings.tr("Voice Message", "वॉइस संदेश"),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        val locMsg = if (captainLat != 0.0 && captainLng != 0.0) {
                            val latStr = String.format(Locale.US, "%.5f", captainLat)
                            val lngStr = String.format(Locale.US, "%.5f", captainLng)
                            strings.tr(
                                "I am at $cleanPickupLabel ($latStr, $lngStr) \uD83D\uDCCD",
                                "मैं $cleanPickupLabel ($latStr, $lngStr) पर हूँ \uD83D\uDCCD"
                            )
                        } else {
                            strings.tr(
                                "I am near $cleanPickupLabel \uD83D\uDCCD",
                                "मैं $cleanPickupLabel के पास हूँ \uD83D\uDCCD"
                            )
                        }
                        onSendMessage(locMsg)
                    },
                    shape = CircleShape,
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("customer_chat_share_location_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = strings.tr("Share Current Location", "वर्तमान लोकेशन साझा करें"),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        }
    }
}
