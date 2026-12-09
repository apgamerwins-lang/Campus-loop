package com.example.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.theme.LocalCampusColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SakuraPetalSpec(
  val startXFrac: Float,
  val yPhase: Float,
  val fallSpeedFracPerSec: Float,
  val sizeDp: Float,
  val swayAmplitudeDp: Float,
  val swayFreqRadPerSec: Float,
  val rotDegPerSec: Float,
  val flutterPhase: Float,
  val tintIndex: Int,
  val isBackground: Boolean,
)

@Composable
fun SakuraTreeArtwork(
  isCompactScreen: Boolean,
  modifier: Modifier = Modifier,
) {
  val campusColors = LocalCampusColors.current
  val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

  var elapsedSeconds by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(Unit) {
    val startNanos = withInfiniteAnimationFrameNanos { it }
    while (true) {
      withInfiniteAnimationFrameNanos { frameNanos ->
        elapsedSeconds = (frameNanos - startNanos) / 1_000_000_000f
      }
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    // Painterly Japanese Sakura campus illustration matching the reference scene
    Image(
      painter = painterResource(id = R.drawable.img_sakura_campus_bg),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      alignment = if (isCompactScreen) Alignment.Center else Alignment.TopEnd,
      modifier = Modifier.fillMaxSize(),
    )

    // Subtle sunlit shimmer & gentle dark-mode veil so UI text stays legible in all themes
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = if (isDarkTheme) {
              listOf(
                campusColors.sakuraWarmCanvas.copy(alpha = 0.68f),
                campusColors.sakuraWarmCanvas.copy(alpha = 0.74f),
                campusColors.sakuraWarmCanvas.copy(alpha = 0.68f),
              )
            } else {
              listOf(
                Color.Transparent,
                campusColors.sakuraWarmCanvas.copy(alpha = 0.14f),
                Color.Transparent,
              )
            },
          ),
        ),
    )

    // Gentle filtered sunlight & soft blossom highlights drifting across the upper-right canopy
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val breeze = sin(elapsedSeconds * 0.9f)
      val shimmerAlpha = (0.08f + 0.04f * sin(elapsedSeconds * 0.65f)).coerceIn(0.04f, 0.14f)

      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            campusColors.sakuraLightBlush.copy(alpha = shimmerAlpha * 1.4f),
            Color.Transparent,
          ),
          center = Offset(w * (0.72f + breeze * 0.02f), h * 0.14f),
          radius = w * 0.42f,
        ),
        radius = w * 0.42f,
        center = Offset(w * (0.72f + breeze * 0.02f), h * 0.14f),
      )

      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            campusColors.sakuraWarmCanvas.copy(alpha = if (isDarkTheme) 0.12f else 0.18f),
            Color.Transparent,
          ),
          center = Offset(w * 0.46f, h * 0.52f),
          radius = w * 0.55f,
        ),
        radius = w * 0.55f,
        center = Offset(w * 0.46f, h * 0.52f),
      )
    }
  }
}

@Composable
fun FallingSakuraPetalsOverlay(
  isCompactScreen: Boolean,
  foregroundOnly: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val campusColors = LocalCampusColors.current
  val petalCount = when {
    foregroundOnly && isCompactScreen -> 14
    foregroundOnly -> 20
    isCompactScreen -> 32
    else -> 50
  }

  val specs = remember(petalCount, foregroundOnly) {
    val rng = Random(if (foregroundOnly) 9012 else 2026)
    List(petalCount) { index ->
      val isBg = !foregroundOnly && (index % 3 == 0)
      SakuraPetalSpec(
        startXFrac = 0.04f + rng.nextFloat() * 1.06f,
        yPhase = rng.nextFloat(),
        fallSpeedFracPerSec = 0.095f + rng.nextFloat() * 0.095f,
        sizeDp = if (isBg) 10.5f + rng.nextFloat() * 6.5f else 7.5f + rng.nextFloat() * 6f,
        swayAmplitudeDp = 22f + rng.nextFloat() * 34f,
        swayFreqRadPerSec = 1.35f + rng.nextFloat() * 1.35f,
        rotDegPerSec = (40f + rng.nextFloat() * 58f) * if (index % 2 == 0) 1f else -1f,
        flutterPhase = rng.nextFloat() * (2f * PI.toFloat()),
        tintIndex = index % 3,
        isBackground = isBg,
      )
    }
  }

  val palette = remember(campusColors) {
    listOf(
      campusColors.sakuraSoftPink,
      campusColors.sakuraCherryPink,
      campusColors.sakuraLightBlush,
    )
  }

  // Real 60fps continuous frame-clock timer (invalidates only Draw pass, never pauses)
  var elapsedSeconds by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(Unit) {
    val startNanos = withInfiniteAnimationFrameNanos { it }
    while (true) {
      withInfiniteAnimationFrameNanos { frameNanos ->
        elapsedSeconds = (frameNanos - startNanos) / 1_000_000_000f
      }
    }
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val t = elapsedSeconds
    val w = size.width
    val h = size.height
    val densityPx = density

    specs.forEach { p ->
      val yFrac = (p.yPhase + t * p.fallSpeedFracPerSec) % 1f
      val yPos = -48f + yFrac * (h + 96f)

      val breezeAngle = t * p.swayFreqRadPerSec + p.flutterPhase
      val swayPx = sin(breezeAngle) * p.swayAmplitudeDp * densityPx
      // Continuous gentle breeze from upper-right sakura canopy toward lower-left
      val windDrift = -t * w * 0.030f
      val rawX = p.startXFrac * w + swayPx + windDrift
      val xPos = ((rawX % (w + 90f)) + (w + 90f)) % (w + 90f) - 45f

      val rotDeg = (t * p.rotDegPerSec) + (sin(breezeAngle) * 24f)
      val flutterScaleX = 0.42f + 0.58f * abs(cos(breezeAngle * 1.25f))
      val petalSize = p.sizeDp * densityPx

      val baseColor = palette[p.tintIndex]
      val alpha = when {
        p.isBackground -> 0.34f
        foregroundOnly -> 0.78f
        else -> 0.88f
      }

      withTransform({
        translate(xPos, yPos)
        rotate(rotDeg)
        scale(scaleX = flutterScaleX, scaleY = 1f, pivot = Offset.Zero)
      }) {
        if (p.isBackground) {
          drawCircle(
            color = baseColor.copy(alpha = 0.18f),
            radius = petalSize * 0.96f,
            center = Offset.Zero,
          )
        }
        // Notched authentic sakura petal silhouette
        val petalPath = Path().apply {
          moveTo(0f, petalSize * 0.62f)
          cubicTo(
            -petalSize * 0.48f, petalSize * 0.32f,
            -petalSize * 0.52f, -petalSize * 0.32f,
            -petalSize * 0.16f, -petalSize * 0.56f,
          )
          lineTo(0f, -petalSize * 0.40f)
          lineTo(petalSize * 0.16f, -petalSize * 0.56f)
          cubicTo(
            petalSize * 0.52f, -petalSize * 0.32f,
            petalSize * 0.48f, petalSize * 0.32f,
            0f, petalSize * 0.62f,
          )
          close()
        }
        drawPath(petalPath, color = baseColor.copy(alpha = alpha))
      }
    }
  }
}
