package com.example.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.*

fun DrawScope.drawBattleGroundDetailed(battle: BattleState) {
    val brush = when (battle.battleType) {
        BattleType.TOURNAMENT -> Brush.radialGradient(
            colors = listOf(Color(0xFF7D6A4E), Color(0xFF5A4B37)),
            center = Offset(battle.arenaWidth / 2f, battle.arenaHeight / 2f),
            radius = 950f
        )
        BattleType.SIEGE_ASSAULT -> Brush.verticalGradient(
            colors = listOf(Color(0xFF43463A), Color(0xFF36452E), Color(0xFF2D3924))
        )
        else -> Brush.verticalGradient(
            colors = listOf(Color(0xFF394E2E), Color(0xFF304427), Color(0xFF2B3D22))
        )
    }
    drawRect(brush = brush, topLeft = Offset.Zero, size = Size(battle.arenaWidth, battle.arenaHeight))

    // Textured mud patches, grass tufts & arena sand rings
    if (battle.battleType == BattleType.TOURNAMENT) {
        drawOval(
            color = Color(0xFF8C7758).copy(alpha = 0.45f),
            topLeft = Offset(180f, 110f),
            size = Size(battle.arenaWidth - 360f, battle.arenaHeight - 220f),
            style = Stroke(width = 18f)
        )
        drawCircle(
            color = CrimsonBanner.copy(alpha = 0.16f),
            radius = 120f,
            center = Offset(battle.arenaWidth / 2f, battle.arenaHeight / 2f)
        )
    } else {
        for (i in 0 until 22) {
            val px = ((i * 239 + 110) % (battle.arenaWidth.toInt() - 160)) + 80f
            val py = ((i * 173 + 90) % (battle.arenaHeight.toInt() - 140)) + 70f
            drawOval(
                color = if (i % 2 == 0) Color(0xFF4E3E29).copy(alpha = 0.24f) else Color(0xFF4B683A).copy(alpha = 0.22f),
                topLeft = Offset(px - 45f, py - 22f),
                size = Size(90f, 44f)
            )
        }
    }

    // Subtle tactical grid
    val gridColor = Color.White.copy(alpha = 0.045f)
    for (x in 0..battle.arenaWidth.toInt() step 200) {
        drawLine(gridColor, Offset(x.toFloat(), 0f), Offset(x.toFloat(), battle.arenaHeight), strokeWidth = 2f)
    }
    for (y in 0..battle.arenaHeight.toInt() step 200) {
        drawLine(gridColor, Offset(0f, y.toFloat()), Offset(battle.arenaWidth, y.toFloat()), strokeWidth = 2f)
    }

    if (battle.isDeploymentPhase) {
        drawLine(
            color = BurnishedGold.copy(alpha = 0.72f),
            start = Offset(30f, 495f),
            end = Offset(battle.arenaWidth - 30f, 495f),
            strokeWidth = 4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
        )
    }

    drawRect(
        color = BurnishedGold.copy(alpha = 0.55f),
        topLeft = Offset.Zero,
        size = Size(battle.arenaWidth, battle.arenaHeight),
        style = Stroke(width = 6f)
    )
}

fun DrawScope.drawHoldFlagsDetailed(battle: BattleState) {
    battle.holdPoints.forEach { (formation, pos) ->
        val ord = battle.orders[formation]
        val hasUnitsInFormation = battle.units.any { it.isPlayerTeam && it.alive && !it.isHero && it.formation == formation }
        if (!hasUnitsInFormation && !battle.isDeploymentPhase) return@forEach

        val flagColor = when (formation) {
            TroopFormation.INFANTRY -> PaleGold
            TroopFormation.ARCHERS -> ForestEmerald
            TroopFormation.CAVALRY -> AmberTorch
            TroopFormation.HORSE_ARCHERS -> FrostCyan
        }

        if (battle.isDeploymentPhase || ord == FormationOrder.HOLD_POSITION || ord == FormationOrder.SHIELD_WALL) {
            drawCircle(
                color = flagColor.copy(alpha = 0.35f),
                radius = 22f,
                center = Offset(pos.first, pos.second),
                style = Stroke(width = 3f)
            )
            drawLine(
                color = flagColor,
                start = Offset(pos.first, pos.second),
                end = Offset(pos.first, pos.second - 30f),
                strokeWidth = 3f
            )
            val pennant = Path().apply {
                moveTo(pos.first, pos.second - 30f)
                lineTo(pos.first + 16f, pos.second - 24f)
                lineTo(pos.first, pos.second - 18f)
                close()
            }
            drawPath(pennant, color = flagColor)
        }

        if (ord == FormationOrder.FLANK_LEFT || ord == FormationOrder.FLANK_RIGHT) {
            val targetFlankX = if (ord == FormationOrder.FLANK_LEFT) 220f else battle.arenaWidth - 220f
            val flankPath = Path().apply {
                moveTo(pos.first, pos.second)
                cubicTo(targetFlankX, pos.second - 90f, targetFlankX, 270f, battle.arenaWidth / 2f + (if (ord == FormationOrder.FLANK_LEFT) -120f else 120f), 255f)
            }
            drawPath(
                flankPath,
                color = flagColor.copy(alpha = 0.72f),
                style = Stroke(width = 4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
            )
            drawCircle(color = flagColor, radius = 8f, center = Offset(targetFlankX, 280f))
        }
    }
}

fun DrawScope.drawObstaclesAndSiegeDetailed(battle: BattleState) {
    battle.obstacles.forEach { obs ->
        when (obs.kind) {
            ObstacleKind.TREE -> {
                // Ground shadow + dark trunk + layered Battle Brothers-style pine/oak canopy
                drawOval(color = ObsidianNight.copy(alpha = 0.45f), topLeft = Offset(obs.x - obs.radius + 4f, obs.y + 4f), size = Size(obs.radius * 2f, obs.radius * 1.4f))
                drawCircle(color = Color(0xFF1A3017), radius = obs.radius + 4f, center = Offset(obs.x, obs.y))
                drawCircle(color = Color(0xFF284B22), radius = obs.radius, center = Offset(obs.x, obs.y))
                drawCircle(color = Color(0xFF38642E), radius = obs.radius * 0.65f, center = Offset(obs.x - 4f, obs.y - 4f))
                drawCircle(color = Color(0xFF4D321B), radius = 5f, center = Offset(obs.x, obs.y + 4f))
            }
            ObstacleKind.ROCK -> {
                drawOval(color = ObsidianNight.copy(alpha = 0.48f), topLeft = Offset(obs.x - obs.radius + 3f, obs.y + 5f), size = Size(obs.radius * 2f, obs.radius * 1.3f))
                drawCircle(color = Color(0xFF4A4540), radius = obs.radius, center = Offset(obs.x, obs.y))
                drawCircle(color = Color(0xFF6B645D), radius = obs.radius * 0.78f, center = Offset(obs.x - 3f, obs.y - 3f))
                drawCircle(color = Color(0xFF8C847A).copy(alpha = 0.6f), radius = obs.radius * 0.42f, center = Offset(obs.x - 6f, obs.y - 6f))
            }
            ObstacleKind.CASTLE_WALL -> {
                val left = obs.x - obs.radius
                val top = obs.y - 24f
                val w = obs.radius * 2f
                // Wall shadow
                drawRect(color = ObsidianNight.copy(alpha = 0.5f), topLeft = Offset(left + 4f, top + 8f), size = Size(w, 48f))
                // Stone masonry body
                drawRect(color = Color(0xFF6F685F), topLeft = Offset(left, top), size = Size(w, 46f))
                drawRect(color = Color(0xFF8C847A), topLeft = Offset(left, top), size = Size(w, 12f))
                // Crenellation merlons along wall top
                for (mx in 0..2) {
                    drawRect(
                        color = Color(0xFFA29A8E),
                        topLeft = Offset(left + 4f + mx * (w / 3f), top - 4f),
                        size = Size(w / 4f, 10f)
                    )
                }
                drawRect(color = ObsidianNight, topLeft = Offset(left, top), size = Size(w, 46f), style = Stroke(width = 3f))
            }
            else -> {}
        }
    }

    battle.siegeGate?.let { gate ->
        val left = gate.x - gate.width / 2f
        if (!gate.isBreached) {
            drawRect(color = Color(0xFF4E2F1A), topLeft = Offset(left, gate.y - 16f), size = Size(gate.width, 32f))
            // Iron reinforcement bands on oak double gate
            drawLine(color = Color(0xFF8A8E94), start = Offset(left + 8f, gate.y - 6f), end = Offset(left + gate.width - 8f, gate.y - 6f), strokeWidth = 4f)
            drawLine(color = Color(0xFF8A8E94), start = Offset(left + 8f, gate.y + 6f), end = Offset(left + gate.width - 8f, gate.y + 6f), strokeWidth = 4f)
            drawLine(color = ObsidianNight, start = Offset(gate.x, gate.y - 16f), end = Offset(gate.x, gate.y + 16f), strokeWidth = 3f)
            drawRect(color = ObsidianNight, topLeft = Offset(left, gate.y - 16f), size = Size(gate.width, 32f), style = Stroke(width = 2.5f))

            val pct = (gate.hp / gate.maxHp).coerceIn(0f, 1f)
            drawRect(color = ObsidianNight, topLeft = Offset(left, gate.y - 30f), size = Size(gate.width, 8f))
            drawRect(color = AmberTorch, topLeft = Offset(left, gate.y - 30f), size = Size(gate.width * pct, 8f))
        } else {
            drawRect(color = Color(0xFF2B1E14).copy(alpha = 0.55f), topLeft = Offset(left, gate.y - 12f), size = Size(gate.width, 24f))
        }
    }
}

fun DrawScope.drawBattleUnitsDetailed(battle: BattleState) {
    val sorted = battle.units.filter { it.alive }.sortedBy { it.y }
    val wavePhase = battle.elapsedSeconds * 7f

    sorted.forEach { u ->
        val surcoat = if (u.hitFlashTimer > 0f) Color.White else Color(u.colorHex)
        val radius = when {
            u.isHero -> 18f
            u.isCompanion -> 15.5f
            u.isMounted -> 14.5f
            else -> 12f
        }

        // 1. Ground Shadow Base (Battle Brothers tabletop stand feel)
        drawOval(
            color = ObsidianNight.copy(alpha = 0.52f),
            topLeft = Offset(u.x - radius * 1.15f, u.y + radius * 0.35f),
            size = Size(radius * 2.3f, radius * 0.9f)
        )

        if (u.isHero) {
            drawCircle(color = PaleGold.copy(alpha = 0.28f), radius = radius + 11f, center = Offset(u.x, u.y))
        } else if (u.isCompanion) {
            drawCircle(color = BurnishedGold.copy(alpha = 0.24f), radius = radius + 8f, center = Offset(u.x, u.y))
        }

        // 2. Armored Warhorse with caparison cloth if mounted
        if (u.isMounted) {
            withTransform({
                rotate(degrees = Math.toDegrees(u.facingAngle.toDouble()).toFloat(), pivot = Offset(u.x, u.y))
            }) {
                // Horse flank + saddlecloth
                drawOval(
                    color = if (u.hitFlashTimer > 0f) Color.White else Color(0xFF4A2E1A),
                    topLeft = Offset(u.x - 21f, u.y - 10f),
                    size = Size(42f, 20f)
                )
                drawOval(
                    color = surcoat.copy(alpha = 0.85f),
                    topLeft = Offset(u.x - 13f, u.y - 8.5f),
                    size = Size(24f, 17f)
                )
                // Horse head/champron steel plate
                drawOval(
                    color = if (u.tier >= 4) Color(0xFFB0B7BD) else Color(0xFF3E2615),
                    topLeft = Offset(u.x + 14f, u.y - 5.5f),
                    size = Size(11f, 11f)
                )
            }
        }

        // 3. Battle Brothers Bust: Armored Shoulders + Surcoat
        val shoulderW = radius * 1.95f
        val shoulderH = radius * 1.35f
        drawRoundRect(
            color = ObsidianNight,
            topLeft = Offset(u.x - shoulderW / 2f - 2f, u.y - shoulderH / 2f - 2f),
            size = Size(shoulderW + 4f, shoulderH + 4f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Chainmail / Plate Pauldrons
        val armorTone = when {
            u.hitFlashTimer > 0f -> Color.White
            u.tier >= 4 -> Color(0xFFA9B0B8)
            u.tier >= 2 -> Color(0xFF7B8086)
            else -> Color(0xFF5D4B38)
        }
        drawRoundRect(
            color = armorTone,
            topLeft = Offset(u.x - shoulderW / 2f, u.y - shoulderH / 2f),
            size = Size(shoulderW, shoulderH),
            cornerRadius = CornerRadius(7f, 7f)
        )
        // Tabard / Surcoat center tunic
        drawRoundRect(
            color = surcoat,
            topLeft = Offset(u.x - radius * 0.65f, u.y - shoulderH * 0.46f),
            size = Size(radius * 1.3f, shoulderH * 0.92f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // 4. Culture-Distinct Helmet
        val headY = u.y - radius * 0.55f
        val helmRadius = radius * 0.54f
        drawCircle(color = ObsidianNight, radius = helmRadius + 1.8f, center = Offset(u.x, headY))
        when (u.culture) {
            CultureId.EMPIRE -> {
                drawCircle(color = Color(0xFFB8BFC4), radius = helmRadius, center = Offset(u.x, headY))
                // Crimson/Gold centurion crest
                drawRect(color = if (u.isHero) PaleGold else CrimsonBanner, topLeft = Offset(u.x - 2f, headY - helmRadius - 4f), size = Size(4f, helmRadius + 2f))
            }
            CultureId.VLANDIR -> {
                // Knightly flat-top Greathelm / Kettle
                drawRoundRect(
                    color = Color(0xFFC4CBD1),
                    topLeft = Offset(u.x - helmRadius, headY - helmRadius),
                    size = Size(helmRadius * 2f, helmRadius * 2f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawLine(color = ObsidianNight, start = Offset(u.x - helmRadius + 2f, headY), end = Offset(u.x + helmRadius - 2f, headY), strokeWidth = 2f)
            }
            CultureId.KHUZAAR, CultureId.ASARAI -> {
                // Spiked conical lamellar helm / turban trim
                drawCircle(color = if (u.culture == CultureId.ASARAI) WarmParchment else Color(0xFFA08D5E), radius = helmRadius, center = Offset(u.x, headY))
                drawLine(color = PaleGold, start = Offset(u.x, headY - helmRadius), end = Offset(u.x, headY - helmRadius - 5f), strokeWidth = 2f)
            }
            CultureId.STYRGJA -> {
                // Norse spectacle nasal helm
                drawCircle(color = Color(0xFF9EA6AD), radius = helmRadius, center = Offset(u.x, headY))
                drawLine(color = ObsidianNight, start = Offset(u.x, headY - 2f), end = Offset(u.x, headY + helmRadius), strokeWidth = 2.2f)
            }
            CultureId.BATTANIA -> {
                // Highland hooded cloak / bronze torc
                drawCircle(color = Color(0xFF3E5E3A), radius = helmRadius, center = Offset(u.x, headY))
                drawCircle(color = Color(0xFFAD9B7C), radius = helmRadius * 0.55f, center = Offset(u.x, headY + 1f))
            }
            null -> {
                drawCircle(color = if (u.tier >= 3) Color(0xFF9EA5AC) else Color(0xFF7D6249), radius = helmRadius, center = Offset(u.x, headY))
            }
        }
        if (u.isHero) {
            drawCircle(color = PaleGold, radius = helmRadius + 2f, center = Offset(u.x, headY), style = Stroke(width = 2.2f))
        }

        // 5. Heraldic Shield in facing/offhand arc
        if (u.hasShield || u.isBlocking) {
            val shieldAng = u.facingAngle + if (u.isBlocking) 0.05f else -0.45f
            val sx = u.x + cos(shieldAng) * (radius + 4f)
            val sy = u.y + sin(shieldAng) * (radius + 4f)
            val shieldR = if (u.isBlocking) 8.5f else 6.2f
            drawCircle(color = ObsidianNight, radius = shieldR + 1.5f, center = Offset(sx, sy))
            drawCircle(color = surcoat, radius = shieldR, center = Offset(sx, sy))
            drawCircle(color = PaleGold, radius = shieldR, center = Offset(sx, sy), style = Stroke(width = if (u.isBlocking) 2.5f else 1.5f))
            drawCircle(color = Color(0xFFD5DADF), radius = 2.2f, center = Offset(sx, sy))
        }

        // 6. Weapon (Bow / Sword / Lance / Swing Arc)
        val weapBaseX = u.x + cos(u.facingAngle + 0.4f) * (radius * 0.7f)
        val weapBaseY = u.y + sin(u.facingAngle + 0.4f) * (radius * 0.7f)
        if (u.isRanged) {
            val bowX = u.x + cos(u.facingAngle) * (radius + 3f)
            val bowY = u.y + sin(u.facingAngle) * (radius + 3f)
            val perp = u.facingAngle + PI.toFloat() / 2f
            drawLine(
                color = Color(0xFF9C6D3B),
                start = Offset(bowX + cos(perp) * 10f, bowY + sin(perp) * 10f),
                end = Offset(bowX - cos(perp) * 10f, bowY - sin(perp) * 10f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        } else {
            val swingOffset = if (u.swingAnimTimer > 0f) -0.9f else 0f
            val bladeAng = u.facingAngle + swingOffset
            val bladeLen = if (u.isMounted) 28f else 20f
            drawLine(
                color = Color(0xFFD8DEE3),
                start = Offset(weapBaseX, weapBaseY),
                end = Offset(weapBaseX + cos(bladeAng) * bladeLen, weapBaseY + sin(bladeAng) * bladeLen),
                strokeWidth = if (u.isHero) 3.8f else 2.8f,
                cap = StrokeCap.Round
            )
        }

        if (u.swingAnimTimer > 0f && !u.isRanged) {
            val slashPath = Path().apply {
                val a1 = u.facingAngle - 0.85f
                val a2 = u.facingAngle + 0.85f
                moveTo(u.x + cos(a1) * (radius + 14f), u.y + sin(a1) * (radius + 14f))
                lineTo(u.x + cos(u.facingAngle) * (radius + 29f), u.y + sin(u.facingAngle) * (radius + 29f))
                lineTo(u.x + cos(a2) * (radius + 14f), u.y + sin(a2) * (radius + 14f))
            }
            drawPath(slashPath, color = PaleGold.copy(alpha = 0.88f), style = Stroke(width = 4.2f))
        }

        // 7. Waving Captain / Hero Banner Standard
        if (u.isHero || u.isCompanion) {
            val poleX = u.x - radius * 0.7f
            val poleY = u.y
            val flutter = sin(wavePhase + u.x * 0.05f) * 3f
            drawLine(color = BurnishedGold, start = Offset(poleX, poleY), end = Offset(poleX, poleY - 34f), strokeWidth = 2.4f)
            val bannerPath = Path().apply {
                moveTo(poleX, poleY - 34f)
                lineTo(poleX + 18f, poleY - 29f + flutter)
                lineTo(poleX, poleY - 22f)
                close()
            }
            drawPath(bannerPath, color = Color(u.colorHex))
            drawPath(bannerPath, color = PaleGold, style = Stroke(width = 1.3f))
        }

        // 8. HP Bar if injured
        if (u.hp < u.maxHp) {
            val bw = radius * 2.3f
            val pct = (u.hp / u.maxHp).coerceIn(0f, 1f)
            drawRect(color = ObsidianNight, topLeft = Offset(u.x - bw / 2f, u.y - radius - 12f), size = Size(bw, 4.5f))
            drawRect(
                color = if (u.isPlayerTeam) ForestEmerald else CrimsonBanner,
                topLeft = Offset(u.x - bw / 2f, u.y - radius - 12f),
                size = Size(bw * pct, 4.5f)
            )
        }
    }
}

fun DrawScope.drawBattleProjectilesDetailed(projectiles: List<BattleProjectile>) {
    projectiles.forEach { p ->
        val ang = atan2(p.vy, p.vx)
        val tailX = p.x - cos(ang) * 18f
        val tailY = p.y - sin(ang) * 18f
        drawLine(
            color = if (p.isPlayerTeam) PaleGold else Color(0xFFFF8A75),
            start = Offset(tailX, tailY),
            end = Offset(p.x, p.y),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round
        )
        drawCircle(color = Color.White, radius = 2.2f, center = Offset(p.x, p.y))
    }
}

fun DrawScope.drawBattleParticlesAndPops(
    particles: List<BattleParticle>,
    damagePops: List<DamagePop>,
    textMeasurer: TextMeasurer
) {
    particles.forEach { pt ->
        val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = Color(pt.colorHex).copy(alpha = alpha),
            radius = pt.radius,
            center = Offset(pt.x, pt.y)
        )
    }
    damagePops.forEach { dp ->
        val alpha = (dp.life / 0.85f).coerceIn(0f, 1f)
        val measured = textMeasurer.measure(
            text = dp.text,
            style = TextStyle(
                color = Color(dp.colorHex).copy(alpha = alpha),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
        )
        drawText(measured, topLeft = Offset(dp.x - measured.size.width / 2f, dp.y))
    }
}
