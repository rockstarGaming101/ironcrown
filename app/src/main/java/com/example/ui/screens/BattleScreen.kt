package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.*

@Composable
fun BattleScreen(
    battle: BattleState,
    lastResult: BattleResult?,
    onJoystickMove: (Float, Float) -> Unit,
    onAttack: () -> Unit,
    onSetBlocking: (Boolean) -> Unit,
    onRally: () -> Unit,
    onSelectFormation: (FormationSelection) -> Unit,
    onIssueOrder: (FormationOrder) -> Unit,
    onTapBattlefield: (Float, Float) -> Unit,
    onToggleSpeed: () -> Unit,
    onRetreat: () -> Unit,
    onDismissResult: () -> Unit
) {
    BackHandler {
        if (!battle.isFinished) onRetreat()
    }

    var canvasSize by remember { mutableStateOf(IntSize(1080, 900)) }
    val hero = battle.heroUnit

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Tactical HUD
            Surface(
                color = ForgedIron,
                border = BorderStroke(1.dp, IronBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${battle.battleType.label}: ${battle.enemyName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = PaleGold,
                            maxLines = 1
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = onToggleSpeed,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("${battle.battleSpeed}x", color = BurnishedGold, style = MaterialTheme.typography.labelMedium)
                            }
                            TextButton(
                                onClick = onRetreat,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp).testTag("retreat_battle_button")
                            ) {
                                Text("Retreat", color = CrimsonBanner, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // Ally vs Enemy Strength Bar
                    val pCount = battle.playerAliveCount
                    val eCount = battle.enemyAliveCount
                    val total = (pCount + eCount).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Allies $pCount", style = MaterialTheme.typography.labelMedium, color = ForestEmerald)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(CrimsonBanner)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(pCount.toFloat() / total)
                                    .background(ForestEmerald)
                            )
                        }
                        Text("$eCount Foes", style = MaterialTheme.typography.labelMedium, color = CrimsonBanner)
                    }

                    // Hero HP Bar
                    if (hero != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Hero HP ${hero.hp.toInt()}/${hero.maxHp.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmParchment
                            )
                            LinearProgressIndicator(
                                progress = { (hero.hp / hero.maxHp).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (hero.alive) CrimsonBanner else AshGrey,
                                trackColor = ObsidianNight
                            )
                            if (battle.rallyActiveTimer > 0f) {
                                Text("RALLY!", style = MaterialTheme.typography.labelSmall, color = BurnishedGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Formation Command Deck (F1-F5)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SmokedBronze.copy(alpha = 0.95f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FormationSelection.entries) { sel ->
                        val active = sel == battle.selectedFormation
                        FilterChip(
                            selected = active,
                            onClick = { onSelectFormation(sel) },
                            label = { Text(sel.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(30.dp)
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FormationOrder.entries) { ord ->
                        val activeOrder = when (battle.selectedFormation) {
                            FormationSelection.ALL -> battle.orders[TroopFormation.INFANTRY] == ord
                            FormationSelection.INFANTRY -> battle.orders[TroopFormation.INFANTRY] == ord
                            FormationSelection.ARCHERS -> battle.orders[TroopFormation.ARCHERS] == ord
                            FormationSelection.CAVALRY -> battle.orders[TroopFormation.CAVALRY] == ord
                            FormationSelection.HORSE_ARCHERS -> battle.orders[TroopFormation.HORSE_ARCHERS] == ord
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (activeOrder) BurnishedGold else WornLeather,
                            border = BorderStroke(1.dp, if (activeOrder) PaleGold else IronBorder),
                            modifier = Modifier
                                .clickable { onIssueOrder(ord) }
                                .padding(vertical = 1.dp)
                        ) {
                            Text(
                                text = "${ord.code} ${ord.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeOrder) ObsidianNight else WarmParchment,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Main 2D Tactical Arena Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF2B3A24))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(battle.arenaWidth, battle.arenaHeight) {
                            detectTapGestures { tap ->
                                val scale = min(
                                    canvasSize.width / battle.arenaWidth,
                                    canvasSize.height / battle.arenaHeight
                                ).coerceAtLeast(0.1f)
                                val offsetX = (canvasSize.width - battle.arenaWidth * scale) / 2f
                                val offsetY = (canvasSize.height - battle.arenaHeight * scale) / 2f
                                val ax = (tap.x - offsetX) / scale
                                val ay = (tap.y - offsetY) / scale
                                onTapBattlefield(ax, ay)
                            }
                        }
                ) {
                    val scale = min(size.width / battle.arenaWidth, size.height / battle.arenaHeight)
                    val offsetX = (size.width - battle.arenaWidth * scale) / 2f
                    val offsetY = (size.height - battle.arenaHeight * scale) / 2f

                    withTransform({
                        translate(left = offsetX, top = offsetY)
                        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
                    }) {
                        drawBattlefieldGround(battle)
                        drawHoldFlags(battle)
                        drawObstaclesAndSiege(battle)
                        drawBattleUnits(battle)
                        drawProjectiles(battle.projectiles)
                    }
                }

                // Kill Feed Overlay (Top-Right)
                if (battle.killFeed.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(ObsidianNight.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        battle.killFeed.take(3).forEach { msg ->
                            Text(msg, style = MaterialTheme.typography.labelSmall, color = PaleGold)
                        }
                    }
                }

                // Virtual Thumbstick (Bottom-Left) + Combat Controls (Bottom-Right)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    VirtualJoystick(
                        onMove = onJoystickMove,
                        modifier = Modifier.testTag("battle_joystick")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Rally Horn Button
                        val rallyReady = battle.rallyCooldown <= 0f
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(if (rallyReady) AmberTorch.copy(alpha = 0.9f) else SmokedBronze.copy(alpha = 0.8f))
                                .border(2.dp, if (rallyReady) PaleGold else IronBorder, CircleShape)
                                .clickable(enabled = rallyReady) { onRally() }
                                .testTag("battle_rally_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (rallyReady) {
                                Icon(Icons.Default.Campaign, contentDescription = "Rally Horn", tint = ObsidianNight)
                            } else {
                                Text("${battle.rallyCooldown.toInt()}s", style = MaterialTheme.typography.labelMedium, color = AgedScroll)
                            }
                        }

                        // Shield Block Button (Hold or Tap)
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(if (battle.heroBlocking) RoyalBlue else SmokedBronze.copy(alpha = 0.88f))
                                .border(2.dp, if (battle.heroBlocking) PaleGold else IronBorder, CircleShape)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown()
                                        onSetBlocking(true)
                                        do {
                                            val event = awaitPointerEvent()
                                        } while (event.changes.any { it.pressed })
                                        onSetBlocking(false)
                                    }
                                }
                                .testTag("battle_block_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = "Block with Shield", tint = WarmParchment)
                        }

                        // Strike / Shoot Button
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(CrimsonBanner.copy(alpha = 0.94f))
                                .border(2.5.dp, BurnishedGold, CircleShape)
                                .clickable { onAttack() }
                                .testTag("battle_attack_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("STRIKE", style = MaterialTheme.typography.labelLarge, color = PaleGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (lastResult != null) {
            BattleResultDialog(result = lastResult, onContinue = onDismissResult)
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 46f

    Box(
        modifier = modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(ObsidianNight.copy(alpha = 0.45f))
            .border(2.dp, BurnishedGold.copy(alpha = 0.65f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val next = knobOffset + dragAmount
                    val mag = hypot(next.x, next.y)
                    val clamped = if (mag > maxRadius) {
                        Offset(next.x / mag * maxRadius, next.y / mag * maxRadius)
                    } else next
                    knobOffset = clamped
                    onMove(clamped.x / maxRadius, clamped.y / maxRadius)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(46.dp)
                .clip(CircleShape)
                .background(BurnishedGold.copy(alpha = 0.85f))
                .border(1.5.dp, PaleGold, CircleShape)
        )
    }
}

private fun DrawScope.drawBattlefieldGround(battle: BattleState) {
    val bg = when (battle.battleType) {
        BattleType.TOURNAMENT -> Color(0xFF6B5B45)
        BattleType.SIEGE_ASSAULT -> Color(0xFF3E4A36)
        else -> Color(0xFF33472B)
    }
    drawRect(color = bg, topLeft = Offset.Zero, size = Size(battle.arenaWidth, battle.arenaHeight))

    // Subtle tactical grid lines
    val gridColor = Color.White.copy(alpha = 0.05f)
    for (x in 0..battle.arenaWidth.toInt() step 200) {
        drawLine(gridColor, Offset(x.toFloat(), 0f), Offset(x.toFloat(), battle.arenaHeight), strokeWidth = 2f)
    }
    for (y in 0..battle.arenaHeight.toInt() step 200) {
        drawLine(gridColor, Offset(0f, y.toFloat()), Offset(battle.arenaWidth, y.toFloat()), strokeWidth = 2f)
    }

    drawRect(
        color = BurnishedGold.copy(alpha = 0.55f),
        topLeft = Offset.Zero,
        size = Size(battle.arenaWidth, battle.arenaHeight),
        style = Stroke(width = 6f)
    )
}

private fun DrawScope.drawHoldFlags(battle: BattleState) {
    battle.holdPoints.forEach { (formation, pos) ->
        val ord = battle.orders[formation]
        if (ord == FormationOrder.HOLD_POSITION || ord == FormationOrder.SHIELD_WALL) {
            drawCircle(
                color = PaleGold.copy(alpha = 0.35f),
                radius = 18f,
                center = Offset(pos.first, pos.second),
                style = Stroke(width = 3f)
            )
            drawLine(
                color = PaleGold,
                start = Offset(pos.first, pos.second),
                end = Offset(pos.first, pos.second - 28f),
                strokeWidth = 3f
            )
        }
    }
}

private fun DrawScope.drawObstaclesAndSiege(battle: BattleState) {
    battle.obstacles.forEach { obs ->
        when (obs.kind) {
            ObstacleKind.TREE -> {
                drawCircle(color = Color(0xFF1B3318), radius = obs.radius + 4f, center = Offset(obs.x, obs.y))
                drawCircle(color = Color(0xFF2E5426), radius = obs.radius, center = Offset(obs.x, obs.y))
            }
            ObstacleKind.ROCK -> {
                drawCircle(color = Color(0xFF59544E), radius = obs.radius, center = Offset(obs.x, obs.y))
            }
            ObstacleKind.CASTLE_WALL -> {
                drawRect(
                    color = Color(0xFF6B655D),
                    topLeft = Offset(obs.x - obs.radius, obs.y - 22f),
                    size = Size(obs.radius * 2f, 44f)
                )
                drawRect(
                    color = Color(0xFF3A3530),
                    topLeft = Offset(obs.x - obs.radius, obs.y - 22f),
                    size = Size(obs.radius * 2f, 44f),
                    style = Stroke(width = 3f)
                )
            }
            else -> {}
        }
    }

    battle.siegeGate?.let { gate ->
        val left = gate.x - gate.width / 2f
        if (!gate.isBreached) {
            drawRect(
                color = Color(0xFF5A3921),
                topLeft = Offset(left, gate.y - 16f),
                size = Size(gate.width, 32f)
            )
            // Gate HP bar
            val pct = (gate.hp / gate.maxHp).coerceIn(0f, 1f)
            drawRect(color = ObsidianNight, topLeft = Offset(left, gate.y - 28f), size = Size(gate.width, 7f))
            drawRect(color = AmberTorch, topLeft = Offset(left, gate.y - 28f), size = Size(gate.width * pct, 7f))
        } else {
            drawRect(
                color = Color(0xFF2B1E14).copy(alpha = 0.5f),
                topLeft = Offset(left, gate.y - 12f),
                size = Size(gate.width, 24f)
            )
        }
    }
}

private fun DrawScope.drawBattleUnits(battle: BattleState) {
    battle.units.forEach { u ->
        if (!u.alive) return@forEach

        val baseColor = if (u.hitFlashTimer > 0f) Color.White else Color(u.colorHex)
        val radius = when {
            u.isHero -> 17f
            u.isCompanion -> 14f
            u.isMounted -> 14f
            else -> 11f
        }

        // Hero aura
        if (u.isHero) {
            drawCircle(color = PaleGold.copy(alpha = 0.35f), radius = radius + 9f, center = Offset(u.x, u.y))
        }

        // Mounted horse oval
        if (u.isMounted) {
            withTransform({
                rotate(degrees = Math.toDegrees(u.facingAngle.toDouble()).toFloat(), pivot = Offset(u.x, u.y))
            }) {
                drawOval(
                    color = Color(0xFF4F3421),
                    topLeft = Offset(u.x - 18f, u.y - 9f),
                    size = Size(36f, 18f)
                )
            }
        }

        // Soldier body
        drawCircle(color = ObsidianNight, radius = radius + 2.5f, center = Offset(u.x, u.y))
        drawCircle(color = baseColor, radius = radius, center = Offset(u.x, u.y))

        // Role marker
        if (u.isHero) {
            drawCircle(color = PaleGold, radius = radius, center = Offset(u.x, u.y), style = Stroke(width = 3f))
        } else if (u.isRanged) {
            drawCircle(color = PaleGold, radius = 4f, center = Offset(u.x, u.y))
        }

        // Shield arc in facing direction
        if (u.isBlocking || u.hasShield) {
            val sx = u.x + cos(u.facingAngle) * (radius + 3f)
            val sy = u.y + sin(u.facingAngle) * (radius + 3f)
            drawCircle(
                color = if (u.isBlocking) PaleGold else Color(0xFFB5A894),
                radius = if (u.isBlocking) 7f else 4f,
                center = Offset(sx, sy)
            )
        }

        // Weapon swing slash arc
        if (u.swingAnimTimer > 0f && !u.isRanged) {
            val slashPath = Path().apply {
                val a1 = u.facingAngle - 0.8f
                val a2 = u.facingAngle + 0.8f
                moveTo(u.x + cos(a1) * (radius + 14f), u.y + sin(a1) * (radius + 14f))
                lineTo(u.x + cos(u.facingAngle) * (radius + 26f), u.y + sin(u.facingAngle) * (radius + 26f))
                lineTo(u.x + cos(a2) * (radius + 14f), u.y + sin(a2) * (radius + 14f))
            }
            drawPath(slashPath, color = PaleGold, style = Stroke(width = 4f))
        }

        // HP bar if damaged
        if (u.hp < u.maxHp) {
            val bw = radius * 2.2f
            val pct = (u.hp / u.maxHp).coerceIn(0f, 1f)
            drawRect(color = ObsidianNight, topLeft = Offset(u.x - bw / 2f, u.y - radius - 9f), size = Size(bw, 4f))
            drawRect(
                color = if (u.isPlayerTeam) ForestEmerald else CrimsonBanner,
                topLeft = Offset(u.x - bw / 2f, u.y - radius - 9f),
                size = Size(bw * pct, 4f)
            )
        }
    }
}

private fun DrawScope.drawProjectiles(projectiles: List<BattleProjectile>) {
    projectiles.forEach { p ->
        val ang = atan2(p.vy, p.vx)
        val tailX = p.x - cos(ang) * 16f
        val tailY = p.y - sin(ang) * 16f
        drawLine(
            color = if (p.isPlayerTeam) PaleGold else Color(0xFFFF8A75),
            start = Offset(tailX, tailY),
            end = Offset(p.x, p.y),
            strokeWidth = 3f
        )
    }
}
