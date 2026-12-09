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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.rememberTextMeasurer
import com.example.audio.SoundManager
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.*
import kotlin.random.Random

@Composable
fun BattleScreen(
    battle: BattleState,
    lastResult: BattleResult?,
    onJoystickMove: (Float, Float) -> Unit,
    onAttack: () -> Unit,
    onPowerStrike: () -> Unit,
    onSetBlocking: (Boolean) -> Unit,
    onRally: () -> Unit,
    onSelectFormation: (FormationSelection) -> Unit,
    onIssueOrder: (FormationOrder) -> Unit,
    onTapBattlefield: (Float, Float) -> Unit,
    onApplyPreset: (TacticalPreset) -> Unit,
    onBeginBattle: () -> Unit,
    onSkipDeployment: () -> Unit,
    onToggleSpeed: () -> Unit,
    onRetreat: () -> Unit,
    onDismissResult: () -> Unit
) {
    BackHandler {
        if (!battle.isFinished) onRetreat()
    }

    var canvasSize by remember { mutableStateOf(IntSize(1080, 900)) }
    val hero = battle.heroUnit
    val textMeasurer = rememberTextMeasurer()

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
                            if (battle.isDeploymentPhase) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = BurnishedGold.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, BurnishedGold)
                                ) {
                                    Text(
                                        "TACTICS SETUP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BurnishedGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        SoundManager.playUiClick()
                                        onToggleSpeed()
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("${battle.battleSpeed}x", color = BurnishedGold, style = MaterialTheme.typography.labelMedium)
                                }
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
                            onClick = {
                                SoundManager.playUiClick()
                                onSelectFormation(sel)
                            },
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
                    val shakeAmp = if (battle.screenShakeTimer > 0f) (battle.screenShakeTimer * 28f).coerceAtMost(9f) else 0f
                    val shakeX = if (shakeAmp > 0f) (Random.nextFloat() * 2f - 1f) * shakeAmp else 0f
                    val shakeY = if (shakeAmp > 0f) (Random.nextFloat() * 2f - 1f) * shakeAmp else 0f

                    withTransform({
                        translate(left = offsetX + shakeX, top = offsetY + shakeY)
                        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
                    }) {
                        drawBattleGroundDetailed(battle)
                        drawHoldFlagsDetailed(battle)
                        drawObstaclesAndSiegeDetailed(battle)
                        drawBattleUnitsDetailed(battle)
                        drawBattleProjectilesDetailed(battle.projectiles)
                        drawBattleParticlesAndPops(battle.particles, battle.damagePops, textMeasurer)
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

                if (battle.isDeploymentPhase) {
                    // Pre-Battle Tactical Deployment Panel
                    Surface(
                        color = ForgedIron.copy(alpha = 0.94f),
                        border = BorderStroke(1.5.dp, BurnishedGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("deployment_panel")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Tactical Setup: Pick a formation (e.g. Horse Archers) -> choose F6/F7 Flank or tap battlefield to position",
                                style = MaterialTheme.typography.labelMedium,
                                color = PaleGold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(TacticalPreset.entries) { preset ->
                                    OutlinedButton(
                                        onClick = { onApplyPreset(preset) },
                                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(preset.label, style = MaterialTheme.typography.labelMedium, color = WarmParchment)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onSkipDeployment,
                                    modifier = Modifier.weight(0.9f).height(48.dp).testTag("skip_deployment_button"),
                                    border = BorderStroke(1.dp, AgedScroll)
                                ) {
                                    Text("Skip Setup", color = AgedScroll, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = onBeginBattle,
                                    modifier = Modifier.weight(1.3f).height(48.dp).testTag("begin_battle_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonBanner,
                                        contentColor = PaleGold
                                    )
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Begin Battle!", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            // Rally Horn Button
                            val rallyReady = battle.rallyCooldown <= 0f
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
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

                            // Shield Bash / Power Cleave Ability Button
                            val specialReady = battle.heroSpecialCooldown <= 0f
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(if (specialReady) BurnishedGold.copy(alpha = 0.94f) else SmokedBronze.copy(alpha = 0.8f))
                                    .border(2.dp, if (specialReady) PaleGold else IronBorder, CircleShape)
                                    .clickable(enabled = specialReady) { onPowerStrike() }
                                    .testTag("battle_special_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (specialReady) {
                                    Text("BASH", style = MaterialTheme.typography.labelMedium, color = ObsidianNight, fontWeight = FontWeight.ExtraBold)
                                } else {
                                    Text("${battle.heroSpecialCooldown.toInt()}s", style = MaterialTheme.typography.labelMedium, color = AgedScroll)
                                }
                            }

                            // Shield Block Button (Hold or Tap)
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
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

