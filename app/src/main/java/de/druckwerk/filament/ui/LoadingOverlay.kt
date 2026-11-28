package de.druckwerk.filament.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.druckwerk.filament.BuildConfig
import de.druckwerk.filament.R

/** Vollflächiger Ladebildschirm mit zentriertem NextLayerLines-Logo. */
@Composable
fun LoadingOverlay(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "loading-logo")
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "loading-logo-alpha",
    )

    val glowAlpha = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        0.22f
    } else {
        0.10f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .glassBackdrop(),
        contentAlignment = Alignment.Center,
    ) {
        // Dezenter Farbschein passend zum gewählten Design hinter dem Logo.
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .aspectRatio(1f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        val painter = painterResource(R.drawable.logo_loading)
        val intrinsic = painter.intrinsicSize
        val ratio = if (intrinsic.height > 0f) intrinsic.width / intrinsic.height else 0.67f

        val versionText = buildString {
            append("Version ")
            append(BuildConfig.VERSION_NAME)
            append(" (")
            append(BuildConfig.VERSION_CODE)
            append(")")
            if (BuildConfig.DEBUG) {
                append(" · Debug · ")
                append(BuildConfig.GIT_COMMIT)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painter,
                contentDescription = "Aktueller Bestand wird geladen",
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .aspectRatio(ratio)
                    .alpha(pulse),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(
                    color = MaterialTheme.colorScheme.primary,
                    blendMode = BlendMode.SrcIn,
                ),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = versionText,
                modifier = Modifier.padding(horizontal = 24.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
