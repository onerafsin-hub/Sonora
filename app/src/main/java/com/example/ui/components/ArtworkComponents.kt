package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import java.io.File

@Composable
fun TrackArtwork(
    coverKey: String,
    accentStart: Long,
    accentEnd: Long,
    contentDescription: String,
    modifier: Modifier = Modifier,
    embeddedArtPath: String? = null,
    artworkUrl: String? = null,
    cornerRadius: Dp = 12.dp,
    iconSize: Dp = 28.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val startColor = Color(accentStart)
    val endColor = Color(accentEnd)

    if (!embeddedArtPath.isNullOrBlank() && File(embeddedArtPath).exists()) {
        AsyncImage(
            model = File(embeddedArtPath),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape)
        )
        return
    }

    if (!artworkUrl.isNullOrBlank()) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(Brush.linearGradient(listOf(startColor, endColor))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(iconSize)
            )
            AsyncImage(
                model = artworkUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(shape)
            )
        }
        return
    }

    val drawableRes = when (coverKey) {
        "lofi" -> R.drawable.img_cover_lofi
        "synth" -> R.drawable.img_cover_synth
        "acoustic" -> R.drawable.img_cover_acoustic
        "hero" -> R.drawable.img_hero_midnight
        else -> null
    }

    if (drawableRes != null) {
        val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
        AsyncImage(
            model = drawableRes,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape)
        )
    } else {
        // Handcrafted procedural album sleeve for gradient keys
        Box(
            modifier = modifier
                .clip(shape)
                .background(Brush.linearGradient(listOf(startColor, endColor))),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.42f
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = r,
                    center = Offset(size.width * 0.78f, size.height * 0.24f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = r * 0.65f,
                    center = Offset(size.width * 0.22f, size.height * 0.80f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = r * 0.45f,
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = size.minDimension * 0.025f)
                )
            }
            Icon(
                imageVector = if (coverKey == "grad_emerald") Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun LiveVisualizer(
    levels: List<Float>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary,
) {
    Canvas(modifier = modifier) {
        if (levels.isEmpty()) return@Canvas
        val count = levels.size
        val spacing = size.width / (count * 1.65f)
        val barWidth = (size.width - spacing * (count - 1)) / count
        val brush = Brush.verticalGradient(listOf(secondaryColor, barColor))

        for (i in 0 until count) {
            val raw = levels[i].coerceIn(0.06f, 1.0f)
            val amplitude = if (isPlaying) raw else 0.10f
            val h = (size.height * amplitude).coerceAtLeast(4.dp.toPx())
            val x = i * (barWidth + spacing)
            val y = (size.height - h) / 2f
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth.coerceAtLeast(2.dp.toPx()), h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

fun formatMinutesLabel(totalSeconds: Long): String {
    val mins = totalSeconds / 60L
    return if (mins < 60) "$mins dk" else "${mins / 60} sa ${mins % 60} dk"
}
