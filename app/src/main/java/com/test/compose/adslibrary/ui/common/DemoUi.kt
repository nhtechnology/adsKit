package com.test.compose.adslibrary.ui.common

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared look for the demo screens (same palette as the main screen). */
object DemoColors {
    val Indigo = Color(0xFF5B5FEF)
    val IndigoDark = Color(0xFF2E2F6E)
    val Ink = Color(0xFF1F2047)
    val Muted = Color(0xFF6B6F9A)
    val Line = Color(0xFFECEEFA)
    val Background = Brush.verticalGradient(listOf(Color(0xFFF4F6FF), Color(0xFFE9ECFF)))
    val Header = Brush.linearGradient(listOf(Indigo, IndigoDark))
}

// Material "arrow back", mirrored automatically for RTL (Urdu)
private val BackArrow: ImageVector by lazy {
    ImageVector.Builder(
        name = "Back",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
        autoMirror = true
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(20f, 11f)
            horizontalLineTo(7.83f)
            lineToRelative(5.59f, -5.59f)
            lineTo(12f, 4f)
            lineToRelative(-8f, 8f)
            lineToRelative(8f, 8f)
            lineToRelative(1.41f, -1.41f)
            lineTo(7.83f, 13f)
            horizontalLineTo(20f)
            close()
        }
    }.build()
}

/**
 * A demo screen: gradient header with a back button, optional pinned [top] and [bottom]
 * slots (e.g. collapsible banners), and a padded body that scrolls unless [scrollable] is false.
 */
@Composable
fun DemoScreen(
    title: String,
    subtitle: String? = null,
    showBack: Boolean = true,
    scrollable: Boolean = true,
    top: (@Composable () -> Unit)? = null,
    bottom: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DemoColors.Background)
    ) {
        DemoHeader(title, subtitle, showBack)
        top?.invoke()

        val body = Modifier
            .fillMaxWidth()
            .weight(1f)
        Column(
            modifier = (if (scrollable) body.verticalScroll(rememberScrollState()) else body)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            content = content
        )

        bottom?.invoke()
    }
}

@Composable
fun DemoHeader(title: String, subtitle: String? = null, showBack: Boolean = true) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(DemoColors.Header)
            .padding(start = 12.dp, end = 20.dp, top = 14.dp, bottom = 18.dp)
    ) {
        if (showBack && dispatcher != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable { dispatcher.onBackPressed() }
            ) {
                Icon(BackArrow, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
        } else {
            Spacer(Modifier.width(8.dp))
        }

        Column {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DemoSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = DemoColors.Muted,
        modifier = modifier.padding(start = 4.dp, bottom = 10.dp)
    )
}

@Composable
fun DemoCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth(),
        content = content
    )
}

/** A tappable row with a tinted emoji badge, a title, a caption and a chevron. */
@Composable
fun DemoActionRow(
    emoji: String,
    title: String,
    caption: String? = null,
    tint: Color = DemoColors.Indigo,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.12f))
        ) {
            Text(emoji, fontSize = 18.sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DemoColors.Ink)
            if (caption != null) {
                Text(caption, fontSize = 12.sp, color = DemoColors.Muted)
            }
        }
        Text("›", fontSize = 24.sp, color = DemoColors.Muted)
    }
}

@Composable
fun DemoDivider(startIndent: Int = 70) {
    HorizontalDivider(color = DemoColors.Line, modifier = Modifier.padding(start = startIndent.dp))
}

@Composable
fun DemoPrimaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = DemoColors.Indigo, contentColor = Color.White),
        modifier = modifier.height(50.dp)
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun DemoSecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DemoColors.Indigo.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = DemoColors.Indigo),
        modifier = modifier.height(50.dp)
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A small status line with a colored dot: red for failures, amber while loading, green once shown. */
@Composable
fun DemoStatus(status: String, modifier: Modifier = Modifier) {
    val dot = when {
        status.startsWith("Failed") -> Color(0xFFEB5757)
        status.startsWith("Loading") -> Color(0xFFF2994A)
        status.startsWith("Ad shown") || status.startsWith("Ad clicked") -> Color(0xFF27AE60)
        else -> DemoColors.Muted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(dot.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Spacer(Modifier.width(8.dp))
        Text(status, fontSize = 13.sp, color = DemoColors.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** A labeled ad slot: section label, placement key chip, then the ad itself. */
@Composable
fun DemoAdSlot(
    label: String,
    placementKey: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            DemoSectionTitle(label, Modifier.weight(1f))
            Text(
                text = placementKey,
                fontSize = 11.sp,
                color = DemoColors.Indigo,
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(DemoColors.Indigo.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
        content()
    }
}

/** Placeholder article card, used as content for floating / squeezing ads to sit on. */
@Composable
fun DemoArticleCard(title: String, body: String, tint: Color = DemoColors.Indigo) {
    DemoCard {
        Row(Modifier.padding(14.dp)) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.35f), tint.copy(alpha = 0.10f))))
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = DemoColors.Ink)
                Text(body, fontSize = 13.sp, color = DemoColors.Muted, lineHeight = 18.sp)
            }
        }
    }
}
