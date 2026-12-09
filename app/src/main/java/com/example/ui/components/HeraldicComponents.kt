package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.BannerSigil
import com.example.ui.theme.*

@Composable
fun HeraldicBannerIcon(
    sigil: BannerSigil,
    bannerColorHex: Long,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val bgColor = Color(bannerColorHex)
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Kite shield silhouette
        val shieldPath = Path().apply {
            moveTo(w * 0.14f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.94f)
            lineTo(w * 0.14f, h * 0.54f)
            close()
        }
        drawPath(shieldPath, color = bgColor)
        drawPath(shieldPath, color = BurnishedGold, style = Stroke(width = w * 0.07f))

        // Sigil emblem inside shield
        val gold = PaleGold
        when (sigil) {
            BannerSigil.CROWN -> {
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.56f)
                    lineTo(w * 0.28f, h * 0.34f)
                    lineTo(w * 0.40f, h * 0.44f)
                    lineTo(w * 0.50f, h * 0.28f)
                    lineTo(w * 0.60f, h * 0.44f)
                    lineTo(w * 0.72f, h * 0.34f)
                    lineTo(w * 0.72f, h * 0.56f)
                    close()
                }
                drawPath(p, color = gold)
            }
            BannerSigil.LION -> {
                drawCircle(color = gold, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.44f))
                drawCircle(color = bgColor, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.44f))
            }
            BannerSigil.DRAGON -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.24f)
                    lineTo(w * 0.70f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.68f)
                    lineTo(w * 0.30f, h * 0.46f)
                    close()
                }
                drawPath(p, color = gold)
            }
            BannerSigil.AXE -> {
                drawLine(gold, Offset(w * 0.32f, h * 0.28f), Offset(w * 0.68f, h * 0.64f), strokeWidth = w * 0.09f)
                drawLine(gold, Offset(w * 0.68f, h * 0.28f), Offset(w * 0.32f, h * 0.64f), strokeWidth = w * 0.09f)
            }
            BannerSigil.CRESCENT -> {
                drawCircle(color = gold, radius = w * 0.19f, center = Offset(w * 0.50f, h * 0.45f))
                drawCircle(color = bgColor, radius = w * 0.14f, center = Offset(w * 0.56f, h * 0.42f))
            }
            BannerSigil.STAG -> {
                drawLine(gold, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.50f, h * 0.32f), strokeWidth = w * 0.08f)
                drawLine(gold, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.30f, h * 0.26f), strokeWidth = w * 0.07f)
                drawLine(gold, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.70f, h * 0.26f), strokeWidth = w * 0.07f)
            }
        }
    }
}

@Composable
fun WarPanelCard(
    modifier: Modifier = Modifier,
    borderColor: Color = IronBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SmokedBronze,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(SmokedBronze, ForgedIron)
                    )
                )
                .padding(14.dp),
            content = content
        )
    }
}

@Composable
fun ResourcePill(
    icon: ImageVector,
    value: String,
    label: String? = null,
    tint: Color = BurnishedGold,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianNight.copy(alpha = 0.80f))
            .border(1.dp, IronBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label ?: value, tint = tint, modifier = Modifier.size(15.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = WarmParchment,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AgedScroll,
                maxLines = 1
            )
        }
    }
}
