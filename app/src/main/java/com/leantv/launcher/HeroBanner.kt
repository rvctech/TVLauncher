package com.leantv.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType

@Composable
fun HeroBanner(
    greeting: String,
    dateText: String,
    accent: Color,
    temperatureLabel: String?,
    description: String?,
    onRefresh: () -> Unit,
    isLoading: Boolean = false,
    lastFetchedAt: Long = 0L,
) {
    val tagline = buildAnnotatedString {
        append("Everything you need. ")
        withStyle(style = SpanStyle(color = accent)) {
            append("Nothing you don't.")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), Color(0x12FFFFFF))),
                shape = RoundedCornerShape(26.dp),
            )
            .background(
                brush = Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.24f),
                        LeanTvColors.Surface.copy(alpha = 0.92f),
                        LeanTvColors.Background.copy(alpha = 0.96f),
                    ),
                ),
                shape = RoundedCornerShape(26.dp),
            ),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 36.dp, y = (-56).dp)
                .size(280.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.10f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-50).dp, y = 66.dp)
                .size(170.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.07f)),
        )

        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "YOUR TV",
                    style = LeanTvType.Eyebrow.copy(color = accent, fontSize = 11.sp),
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = greeting,
                style = LeanTvType.Greeting.copy(fontSize = 24.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dateText,
                style = LeanTvType.Date.copy(fontSize = 13.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tagline,
                style = LeanTvType.Hero.copy(fontSize = 19.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (temperatureLabel != null) {
            TvFocusable(
                onClick = onRefresh,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(22.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Icon(
                        imageVector = weatherIcon(description),
                        contentDescription = "Weather",
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isLoading) "Updating…" else temperatureLabel,
                            style = LeanTvType.TileLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (description != null) {
                            Text(
                                text = description,
                                style = LeanTvType.Caption,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (lastFetchedAt > 0L && !isLoading) {
                            Text(
                                text = weatherAge(lastFetchedAt),
                                style = LeanTvType.Caption.copy(fontSize = 10.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun weatherIcon(description: String?): ImageVector = when {
    description == null -> Icons.Filled.Cloud
    description.contains("Clear", true) || description.contains("Mainly", true) -> Icons.Filled.WbSunny
    description.contains("Rain", true) || description.contains("Drizzle", true) || description.contains("Shower", true) -> Icons.Filled.Cloud
    description.contains("Snow", true) -> Icons.Filled.AcUnit
    description.contains("Thunder", true) -> Icons.Filled.Bolt
    else -> Icons.Filled.Cloud
}

private fun weatherAge(lastFetchedAt: Long): String {
    val mins = ((System.currentTimeMillis() - lastFetchedAt) / 60_000L).coerceAtLeast(0L)
    return when {
        mins < 1 -> "just now"
        mins < 60 -> "$mins min ago"
        else -> "${mins / 60}h ${mins % 60}m ago"
    }
}
