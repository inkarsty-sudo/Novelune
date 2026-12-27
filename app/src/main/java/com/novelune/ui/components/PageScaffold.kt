package com.novelune.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.novelune.ui.illustration.sparklePath
import com.novelune.ui.theme.NoveluneColors
import com.novelune.ui.theme.NoveluneTypography

/**
 * Shared page surface: the midnight base, a barely-there vertical wash from the
 * surface tone into the background (so screens have depth without shadows), and
 * an optional aurora glow drifting near the top.
 */
@Composable
fun PageBackground(
    modifier: Modifier = Modifier,
    glow: Boolean = true,
    glowHeight: Dp = 520.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NoveluneColors.Background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NoveluneColors.SurfaceContainer.copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = 780f
                    )
                )
        )
        if (glow) {
            AuroraBackdrop(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(glowHeight)
                    .align(Alignment.TopCenter)
            )
        }
        content()
    }
}

/**
 * Consistent editorial page header: a small accented eyebrow, a big title and an
 * optional one-line subtitle, with room for a trailing action (sort, add, …).
 */
@Composable
fun PageHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SectionLabel(eyebrow, accent = true)
            Spacer(Modifier.height(6.dp))
            Text(title, style = NoveluneTypography.headlineLarge, color = NoveluneColors.OnBackground)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = NoveluneTypography.bodyMedium,
                    color = NoveluneColors.TextSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Section heading inside a page: a small sparkle, then the title in the display
 * face. Used where the section name itself is the heading (books, chapters, …).
 */
@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(11.dp)) {
            drawPath(
                path = sparklePath(size.width / 2f, size.height / 2f, size.minDimension / 2f),
                color = NoveluneColors.Primary
            )
        }
        Text(
            title,
            style = NoveluneTypography.titleMedium,
            color = NoveluneColors.OnBackground,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}
