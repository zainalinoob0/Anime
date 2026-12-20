package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.AnimeParser
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVaultDecorations
import com.example.ui.theme.LocalVaultPalette
import kotlin.math.abs

@Composable
fun SectionHeader(
    tag: String,
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val palette = LocalVaultPalette.current
    val showDecor = LocalVaultDecorations.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (showDecor && tag.isNotBlank()) {
                Text(
                    text = if (palette.isManga) "/// $tag" else tag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = palette.chipText,
                    maxLines = 1
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun PosterArt(
    title: String,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    badgeText: String? = null
) {
    val palette = LocalVaultPalette.current
    val showDecor = LocalVaultDecorations.current
    val gradients = listOf(
        Pair(Color(0xFF4F245E), Color(0xFF281838)),
        Pair(Color(0xFF1F4B5C), Color(0xFF122836)),
        Pair(Color(0xFF6B2A43), Color(0xFF311622)),
        Pair(Color(0xFF245448), Color(0xFF112924)),
        Pair(Color(0xFF5D4624), Color(0xFF2B2113)),
        Pair(Color(0xFF303269), Color(0xFF1A1B38))
    )
    val pair = gradients[abs(title.hashCode()) % gradients.size]
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(pair.first, pair.second)))
            .border(1.dp, palette.border, shape)
    ) {
        if (showDecor) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 1.dp.toPx())
                val tint = Color.White.copy(alpha = 0.14f)
                drawCircle(tint, radius = size.minDimension * 0.42f, center = Offset(size.width * 0.62f, size.height * 0.56f), style = stroke)
                drawCircle(tint, radius = size.minDimension * 0.30f, center = Offset(size.width * 0.44f, size.height * 0.48f), style = stroke)
                drawCircle(tint, radius = size.minDimension * 0.22f, center = Offset(size.width * 0.56f, size.height * 0.36f), style = stroke)
            }
        }
        Text(
            text = AnimeParser.initialsFor(title),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            ),
            color = Color.White.copy(alpha = 0.92f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        )
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = "$title cover artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (!badgeText.isNullOrBlank()) {
            Surface(
                color = Color(0xCC0D0E12),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.success)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: Color? = null,
    outlined: Boolean = false
) {
    val palette = LocalVaultPalette.current
    val fg = tone ?: palette.textSecondary
    val bg = if (outlined) Color.Transparent else palette.bgRaised
    val borderColor = if (tone != null) tone.copy(alpha = 0.5f) else palette.border
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun VaultPanel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalVaultPalette.current
    val shape = RoundedCornerShape(16.dp)
    val base = modifier
        .clip(shape)
        .background(palette.bgCard)
        .border(1.dp, borderColor ?: palette.border, shape)
    val finalModifier = if (onClick != null) base.clickable(onClick = onClick) else base
    Box(modifier = finalModifier) {
        content()
    }
}

@Composable
fun VaultPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null
) {
    val palette = LocalVaultPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent,
            disabledContainerColor = palette.bgRaised,
            disabledContentColor = palette.textMuted
        ),
        modifier = modifier.height(48.dp)
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun VaultSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: Color? = null,
    icon: (@Composable () -> Unit)? = null
) {
    val palette = LocalVaultPalette.current
    val fg = tone ?: palette.textPrimary
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tone?.copy(alpha = 0.6f) ?: palette.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.bgRaised,
            contentColor = fg
        ),
        modifier = modifier.height(48.dp)
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null
) {
    val palette = LocalVaultPalette.current
    val borderColor = if (selected) palette.accent else palette.border
    val bgColor = if (selected) palette.accent.copy(alpha = 0.16f) else palette.bgCard
    val fg = if (selected) (if (palette.isManga && !palette.isDark) palette.chipText else palette.textPrimary) else palette.textSecondary

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .height(48.dp)
            .semantics { contentDescription = if (count != null) "$label ($count)" else label }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1
            )
            if (count != null) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) palette.chipText else palette.textMuted
                )
            }
        }
    }
}

@Composable
fun BrandMonogram(size: Dp = 36.dp) {
    val palette = LocalVaultPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.accent)
    ) {
        Text(
            text = "ア",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = palette.onAccent
        )
    }
}

fun watchStatusLabel(status: String): String = when (status) {
    "WATCHED" -> "Watched"
    "WATCHING" -> "Watching"
    "PLAN_TO_WATCH" -> "Plan to watch"
    "DROPPED" -> "Dropped"
    else -> status
}

fun storageStateLabel(state: String): String = when (state) {
    "ON_DISK" -> "On disk"
    "PARTIALLY_ON_DISK" -> "Partial"
    "WATCHED_REMOVED" -> "Removed"
    else -> "Not on disk"
}
