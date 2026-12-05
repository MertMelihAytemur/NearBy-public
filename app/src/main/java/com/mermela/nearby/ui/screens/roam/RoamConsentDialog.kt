package com.mermela.nearby.ui.screens.roam

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.mermela.nearby.R

private val DialogBg = Color.White
private val PrimaryBlue = Color(0xFF4285F4)
private val TextPrimary = Color(0xFF1A1A2E)
private val TextSecondary = Color(0xFF444452)
private val TextMuted = Color(0xFF717171)
private val BulletDot = Color(0xFF4285F4)

private const val PRIVACY_POLICY_URL = "https://nearbyplaces.tech/privacy-policy/"

@Composable
fun RoamConsentDialog(
    isGranting: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = {
            Text(
                text = stringResource(R.string.roam_consent_title),
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.roam_consent_intro),
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Bullet(stringResource(R.string.roam_consent_bullet_data))
                Bullet(stringResource(R.string.roam_consent_bullet_purpose))
                Bullet(stringResource(R.string.roam_consent_bullet_retention))
                Bullet(stringResource(R.string.roam_consent_bullet_thirdparty))
                Bullet(stringResource(R.string.roam_consent_bullet_withdraw))
                Bullet(stringResource(R.string.roam_consent_bullet_rights))
                Spacer(modifier = Modifier.height(12.dp))
                LegalFooter()
                Spacer(modifier = Modifier.height(8.dp))
                ControllerLine()
            }
        },
        confirmButton = {
            TextButton(
                onClick = onAccept,
                enabled = !isGranting,
            ) {
                Text(
                    text = stringResource(R.string.roam_consent_accept),
                    color = PrimaryBlue,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text(
                    text = stringResource(R.string.roam_consent_decline),
                    color = TextMuted,
                )
            }
        },
        containerColor = DialogBg,
        shape = RoundedCornerShape(20.dp),
    )
}

@Composable
private fun Bullet(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(BulletDot),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = TextSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun ControllerLine() {
    Text(
        text = stringResource(R.string.roam_consent_controller),
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = TextMuted,
    )
}

@Composable
private fun LegalFooter() {
    val context = LocalContext.current
    val body = stringResource(R.string.roam_consent_legal_footer)
    val link = stringResource(R.string.roam_consent_legal_link)
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = TextMuted)) { append(body) }
        append(' ')
        val start = length
        append(link)
        addLink(
            LinkAnnotation.Url(
                url = PRIVACY_POLICY_URL,
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = PrimaryBlue,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                    ),
                ),
                linkInteractionListener = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri())
                        )
                    }
                },
            ),
            start = start,
            end = length,
        )
    }
    Text(
        text = text,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = TextMuted,
    )
}
