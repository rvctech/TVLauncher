package com.leantv.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.leantv.ui.components.TvFocusable
import com.leantv.ui.theme.LeanTvColors
import com.leantv.ui.theme.LeanTvType
import com.leantv.ui.theme.LocalLeanTvAccent

@Composable
fun SystemTab(
    onOpenCpu: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenOptimiser: () -> Unit,
    entryFocusRequester: FocusRequester? = null,
) {
    val accent = LocalLeanTvAccent.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = "SYSTEM", style = LeanTvType.Eyebrow.copy(color = accent))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = "System overview", style = LeanTvType.Title)
        Text(text = "Read-only information and maintenance", style = LeanTvType.Body)
        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SystemFeatureCard(
                    title = "CPU",
                    subtitle = "Usage monitor",
                    icon = Icons.Filled.Memory,
                    accent = accent,
                    onClick = onOpenCpu,
                    focusRequester = entryFocusRequester,
                )
                SystemFeatureCard("App manager", "Installed apps", Icons.Filled.Apps, LeanTvColors.AccentTeal, onOpenAppManager)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SystemFeatureCard("Memory", "RAM monitor", Icons.Filled.Storage, LeanTvColors.AccentPurple, onOpenMemory)
                SystemFeatureCard("Optimiser", "System maintenance", Icons.Filled.Bolt, LeanTvColors.AccentOrange, onOpenOptimiser)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(Color(0x33FFFFFF), Color(0x0DFFFFFF))),
                    RoundedCornerShape(18.dp),
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            LeanTvColors.Surface.copy(alpha = 0.85f),
                            LeanTvColors.Background.copy(alpha = 0.6f),
                        ),
                    ),
                    RoundedCornerShape(18.dp),
                )
                .padding(18.dp),
        ) {
            Text(text = "Safe by design", style = LeanTvType.CardTitle)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "LeanTV never kills processes or disables packages. Package changes are a separate, " +
                    "deliberate ADB workflow from a computer, with confirmation and recovery instructions.",
                style = LeanTvType.Body,
            )
        }
    }
}

@Composable
private fun SystemFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    TvFocusable(
        onClick = onClick,
        focusColor = accent,
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = LeanTvType.CardTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = LeanTvType.Caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = LeanTvColors.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
