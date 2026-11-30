package Sawari.com.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import Sawari.com.model.SAWARI_PRIVACY_POLICY_URL
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.TextMuted
import Sawari.com.ui.theme.TextPrimary

private const val TAG_PRIVACY_URL = "PRIVACY_POLICY_URL"

/**
 * Opens Sawari's official Privacy Policy webpage in the device browser.
 */
fun openSawariPrivacyPolicy(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SAWARI_PRIVACY_POLICY_URL)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            "Unable to open browser. Visit: $SAWARI_PRIVACY_POLICY_URL",
            Toast.LENGTH_LONG
        ).show()
    }
}

/**
 * Mandatory Privacy Policy consent checkbox with blue, underlined, clickable "Privacy Policy" link.
 * Used above the Login / Sign-Up OTP button on both Passenger and Captain auth screens.
 */
@Suppress("DEPRECATION")
@Composable
fun PrivacyPolicyConsentRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    checkboxTestTag: String,
    linkTestTag: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = Sawari.com.ui.i18n.LocalSawariStrings.current
    val annotated = buildAnnotatedString {
        append(strings.iAgreeToPrefix)
        pushStringAnnotation(tag = TAG_PRIVACY_URL, annotation = SAWARI_PRIVACY_POLICY_URL)
        withStyle(
            SpanStyle(
                color = SawariBlue,
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline
            )
        ) {
            append(strings.privacyPolicy)
        }
        pop()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = SawariEmerald,
                    uncheckedColor = TextMuted
                ),
                modifier = Modifier.testTag(checkboxTestTag)
            )
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp)
                    .testTag(linkTestTag),
                onClick = { offset ->
                    val hit = annotated
                        .getStringAnnotations(tag = TAG_PRIVACY_URL, start = offset, end = offset)
                        .firstOrNull()
                    if (hit != null) {
                        openSawariPrivacyPolicy(context)
                    } else {
                        onCheckedChange(!checked)
                    }
                }
            )
        }
        if (!checked) {
            Text(
                text = strings.privacyPolicyConsentPrompt,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier
                    .padding(start = 14.dp)
                    .clickable { onCheckedChange(true) }
            )
        }
    }
}
