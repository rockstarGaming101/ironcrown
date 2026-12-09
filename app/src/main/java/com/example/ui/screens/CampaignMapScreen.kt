package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorldCatalog
import com.example.engine.CampaignEngine
import com.example.model.*
import com.example.ui.components.HeraldicBannerIcon
import com.example.ui.components.ResourcePill
import com.example.ui.components.WarPanelCard
import com.example.ui.theme.*
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun CampaignMapScreen(
    campaign: CampaignState,
    selectedPartyId: String?,
    pendingBriefing: BattleBriefing?,
    lastBattleResult: BattleResult?,
    onMarchToPoint: (Float, Float) -> Unit,
    onSelectSettlement: (String) -> Unit,
    onSelectParty: (String) -> Unit,
    onClearSelectedParty: () -> Unit,
    onChaseParty: (String) -> Unit,
    onEngageParty: (String) -> Unit,
    onTogglePause: () -> Unit,
    onSetTimeSpeed: (Int) -> Unit,
    onOpenPartyAndClan: (Int) -> Unit,
    onToggleSoundMute: () -> Unit,
    onSaveCampaign: () -> Unit,
    onLaunchLiveBattle: (BattleBriefing) -> Unit,
    onAutoResolveBattle: () -> Unit,
    onDismissBriefing: () -> Unit,
    onDismissBattleResult: () -> Unit,
    onExitToTitle: () -> Unit
) {
    var canvasSize by remember { mutableStateOf(IntSize(1080, 1920)) }
    var zoom by remember { mutableFloatStateOf(0.85f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var initializedCenter by remember { mutableStateOf(false) }

    LaunchedEffect(canvasSize, campaign.saveId) {
        if (!initializedCenter && canvasSize.width > 0) {
            panOffset = Offset(
                x = canvasSize.width / 2f - campaign.playerX * zoom,
                y = canvasSize.height / 2f - campaign.playerY * zoom
            )
            initializedCenter = true
        }
    }

    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A221A))
    ) {
        // 2D Interactive Overworld Map Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, gestureZoom, _ ->
                        val oldZoom = zoom
                        val newZoom = (oldZoom * gestureZoom).coerceIn(0.42f, 1.85f)
                        val zoomFactor = newZoom / oldZoom
                        panOffset = centroid - (centroid - panOffset) * zoomFactor + pan
                        zoom = newZoom
                    }
                }
                .pointerInput(campaign.settlements, campaign.worldParties) {
                    detectTapGestures { tapOffset ->
                        val worldX = (tapOffset.x - panOffset.x) / zoom
                        val worldY = (tapOffset.y - panOffset.y) / zoom

                        // Check party tap first
                        val tappedParty = campaign.worldParties.firstOrNull { p ->
                            p.defeatedUntilDay <= campaign.day && p.totalHealthy > 0 &&
                                hypot(p.x - worldX, p.y - worldY) < 34f / zoom.coerceAtLeast(0.7f)
                        }
                        if (tappedParty != null) {
                            onSelectParty(tappedParty.id)
                            return@detectTapGestures
                        }

                        // Check settlement tap
                        val tappedSettlement = campaign.settlements.firstOrNull { s ->
                            val r = if (s.type == SettlementType.TOWN) 38f else 28f
                            hypot(s.x - worldX, s.y - worldY) < r / zoom.coerceAtLeast(0.7f)
                        }
                        if (tappedSettlement != null) {
                            onSelectSettlement(tappedSettlement.id)
                            return@detectTapGestures
                        }

                        onMarchToPoint(worldX, worldY)
                    }
                }
        ) {
            withTransform({
                translate(left = panOffset.x, top = panOffset.y)
                scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
            }) {
                drawValenreachTerrain()
                drawTradeRoads(campaign.settlements)
                drawSettlements(campaign.settlements, campaign.factions, textMeasurer)
                drawWorldParties(campaign.worldParties, campaign.factions, campaign.day, textMeasurer)
                drawPlayerWarband(campaign, textMeasurer)
            }
        }

        // Top HUD Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeraldicBannerIcon(
                        sigil = campaign.hero.sigil,
                        bannerColorHex = campaign.hero.bannerColorHex,
                        size = 34.dp,
                        modifier = Modifier.clickable { onOpenPartyAndClan(2) }
                    )
                    ResourcePill(
                        icon = Icons.Default.CalendarToday,
                        value = "${CampaignEngine.seasonForDay(campaign.day)} D${campaign.day}",
                        tint = PaleGold
                    )
                    ResourcePill(
                        icon = Icons.Default.MonetizationOn,
                        value = "${campaign.playerGold}",
                        tint = BurnishedGold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onToggleSoundMute,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ObsidianNight.copy(alpha = 0.8f))
                            .border(1.dp, IronBorder, CircleShape)
                            .testTag("sound_toggle_button")
                    ) {
                        Icon(
                            if (campaign.soundMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (campaign.soundMuted) "Unmute Sound" else "Mute Sound",
                            tint = if (campaign.soundMuted) AgedScroll else PaleGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onSaveCampaign,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ObsidianNight.copy(alpha = 0.8f))
                            .border(1.dp, IronBorder, CircleShape)
                            .testTag("save_campaign_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save Campaign", tint = BurnishedGold, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onExitToTitle,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ObsidianNight.copy(alpha = 0.8f))
                            .border(1.dp, IronBorder, CircleShape)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = "Title Menu", tint = AgedScroll, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Secondary Status Row (Party, Morale, Food, HP)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val partySize = CampaignEngine.totalPartySize(campaign.playerTroops)
                val partyLimit = CampaignEngine.calculatePartyLimit(campaign)
                ResourcePill(
                    icon = Icons.Default.Groups,
                    value = "$partySize/$partyLimit",
                    tint = FrostCyan,
                    modifier = Modifier.clickable { onOpenPartyAndClan(0) }
                )
                ResourcePill(
                    icon = Icons.Default.Favorite,
                    value = "${campaign.hero.currentHp}/${campaign.hero.maxHp}",
                    tint = CrimsonBanner
                )
                ResourcePill(
                    icon = Icons.Default.Restaurant,
                    value = "${CampaignEngine.calculateFoodStock(campaign)}",
                    tint = ForestEmerald
                )
                ResourcePill(
                    icon = Icons.Default.Flag,
                    value = "M ${campaign.playerMorale}%",
                    tint = AmberTorch
                )
            }

            // Chronicle Latest Headline
            campaign.chronicle.firstOrNull()?.let { latest ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianNight.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, IronBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.clickable { onOpenPartyAndClan(4) }
                ) {
                    Text(
                        text = "Day ${latest.day}: ${latest.text}",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmParchment,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }
        }

        // Center-Map Recenter FAB
        SmallFloatingActionButton(
            onClick = {
                panOffset = Offset(
                    x = canvasSize.width / 2f - campaign.playerX * zoom,
                    y = canvasSize.height / 2f - campaign.playerY * zoom
                )
            },
            containerColor = SmokedBronze,
            contentColor = BurnishedGold,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = "Center on Warband")
        }

        // Selected AI World Party Inspector
        val selectedParty = campaign.worldParties.firstOrNull { it.id == selectedPartyId }
        if (selectedParty != null) {
            val facName = campaign.factions.firstOrNull { it.id == selectedParty.factionId }?.name ?: "Outlaws"
            val hostile = CampaignEngine.isHostileToFaction(campaign, selectedParty.factionId)
            val dist = hypot(selectedParty.x - campaign.playerX, selectedParty.y - campaign.playerY)
            WarPanelCard(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 92.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                borderColor = if (hostile) CrimsonBanner else BurnishedGold
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedParty.name, style = MaterialTheme.typography.titleLarge, color = PaleGold)
                        Text(
                            "$facName  •  ${selectedParty.totalHealthy} Troops  •  Power ${CampaignEngine.calculatePartyPower(selectedParty.troops)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgedScroll
                        )
                    }
                    IconButton(onClick = onClearSelectedParty) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AgedScroll)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onChaseParty(selectedParty.id) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                    ) {
                        Text("Intercept")
                    }
                    if (hostile && dist < 56f) {
                        Button(
                            onClick = { onEngageParty(selectedParty.id) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBanner)
                        ) {
                            Text("Attack Now!")
                        }
                    } else if (hostile) {
                        Button(
                            onClick = { onEngageParty(selectedParty.id) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBanner.copy(alpha = 0.7f))
                        ) {
                            Text("Parley / Charge")
                        }
                    }
                }
            }
        }

        // Bottom War-Room Action Bar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = ForgedIron.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, IronBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time controls
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(
                        onClick = onTogglePause,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (campaign.isPaused) BurnishedGold else SmokedBronze,
                            contentColor = if (campaign.isPaused) ObsidianNight else WarmParchment
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("pause_time_button")
                    ) {
                        Icon(
                            if (campaign.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (campaign.isPaused) "Resume Time" else "Pause Time"
                        )
                    }
                    TextButton(
                        onClick = { onSetTimeSpeed(if (campaign.timeSpeed == 1) 3 else 1) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = if (campaign.isPaused) "PAUSED" else "${campaign.timeSpeed}x",
                            style = MaterialTheme.typography.labelLarge,
                            color = BurnishedGold
                        )
                    }
                }

                // Management tabs
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    MapNavChip("Party", Icons.Default.Groups, "nav_party_button") { onOpenPartyAndClan(0) }
                    MapNavChip("Inv", Icons.Default.Inventory2, "nav_inventory_button") { onOpenPartyAndClan(1) }
                    MapNavChip("Hero", Icons.Default.Person, "nav_hero_button") { onOpenPartyAndClan(2) }
                    MapNavChip("Clan", Icons.Default.AccountBalance, "nav_clan_button") { onOpenPartyAndClan(3) }
                    MapNavChip("Diplo", Icons.Default.Public, "nav_realm_button") { onOpenPartyAndClan(4) }
                }
            }
        }

        // Pre-Battle Briefing Dialog
        if (pendingBriefing != null) {
            AlertDialog(
                onDismissRequest = onDismissBriefing,
                containerColor = SmokedBronze,
                title = {
                    Text(
                        "${pendingBriefing.battleType.label}: ${pendingBriefing.enemyName}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PaleGold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Your Force Power: ${pendingBriefing.playerTotalPower}  vs  Enemy Power: ${pendingBriefing.enemyTotalPower}",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmParchment
                        )
                        val enemyCount = pendingBriefing.enemyTroops.sumOf { it.healthyCount }
                        Text(
                            "Enemy Strength: $enemyCount fighting men across ${pendingBriefing.enemyTroops.size} unit types.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgedScroll
                        )
                        Text(
                            "Lead your warband personally on the 2D tactical field, or send your troops in with auto-resolve.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = WarmParchment
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onLaunchLiveBattle(pendingBriefing) },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBanner, contentColor = WarmParchment),
                        modifier = Modifier.testTag("lead_battle_button")
                    ) {
                        Text("Lead 2D Battle")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pendingBriefing.canRetreat) {
                            TextButton(onClick = onDismissBriefing) {
                                Text("Leave", color = AgedScroll)
                            }
                        }
                        OutlinedButton(
                            onClick = onAutoResolveBattle,
                            modifier = Modifier.testTag("auto_resolve_button")
                        ) {
                            Text("Send Troops", color = BurnishedGold)
                        }
                    }
                }
            )
        }

        // Battle Result Summary Dialog (from Auto-Resolve)
        if (lastBattleResult != null) {
            BattleResultDialog(result = lastBattleResult, onContinue = onDismissBattleResult)
        }
    }
}

@Composable
private fun MapNavChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = WarmParchment, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = AgedScroll)
    }
}

@Composable
fun BattleResultDialog(
    result: BattleResult,
    onContinue: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onContinue,
        containerColor = SmokedBronze,
        title = {
            Text(
                if (result.victory) "VICTORY!" else "DEFEAT",
                style = MaterialTheme.typography.headlineLarge,
                color = if (result.victory) BurnishedGold else CrimsonBanner
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Engagement: ${result.enemyName}", style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                val killed = result.playerLossesKilled.values.sum()
                val wounded = result.playerLossesWounded.values.sum()
                Text("Enemies Defeated: ${result.allyKills}", style = MaterialTheme.typography.bodyMedium, color = ForestEmerald)
                Text("Your Casualties: $killed Slain, $wounded Wounded", style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                if (result.victory) {
                    HorizontalDivider(color = IronBorder, modifier = Modifier.padding(vertical = 4.dp))
                    Text("Spoils: +${result.lootGold} Denars", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
                    Text("Renown: +${result.renownGained}  •  Influence: +${result.influenceGained}", style = MaterialTheme.typography.labelMedium, color = PaleGold)
                    val prisonerCount = result.enemyCapturedPrisoners.sumOf { it.count }
                    if (prisonerCount > 0) {
                        Text("Prisoners Captured: $prisonerCount", style = MaterialTheme.typography.labelMedium, color = FrostCyan)
                    }
                    Text("XP Earned: +${result.heroXpGained} Hero, +${result.troopXpGained} Troop", style = MaterialTheme.typography.labelMedium, color = WarmParchment)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight),
                modifier = Modifier.testTag("battle_result_continue")
            ) {
                Text("Continue")
            }
        }
    )
}

// ---- Map Canvas Drawing Helpers ----

private fun DrawScope.drawValenreachTerrain() {
    // Base grassy continental plains
    drawRect(color = Color(0xFF3E5234), topLeft = Offset.Zero, size = Size(WorldCatalog.MAP_WIDTH, WorldCatalog.MAP_HEIGHT))

    // Northern Snowlands (Styrgja)
    drawRect(color = Color(0xFFB7C2C4).copy(alpha = 0.65f), topLeft = Offset(200f, 40f), size = Size(1250f, 360f))
    // Western Green Crownlands (Vlandir)
    drawOval(color = Color(0xFF4C6B3B).copy(alpha = 0.6f), topLeft = Offset(120f, 420f), size = Size(720f, 820f))
    // Battanian Deep Highlands Forest
    drawOval(color = Color(0xFF284326).copy(alpha = 0.75f), topLeft = Offset(620f, 440f), size = Size(480f, 460f))
    // Eastern Golden Steppes (Khuzaar)
    drawOval(color = Color(0xFF8C7D46).copy(alpha = 0.72f), topLeft = Offset(1520f, 340f), size = Size(820f, 680f))
    // Southern Asarai Desert
    drawRect(color = Color(0xFFC5A368).copy(alpha = 0.80f), topLeft = Offset(650f, 1080f), size = Size(1450f, 480f))
    // Western Sea
    drawRect(color = Color(0xFF1F3C4D), topLeft = Offset(0f, 0f), size = Size(230f, WorldCatalog.MAP_HEIGHT))
    // Southern Sea Bay
    drawOval(color = Color(0xFF1F3C4D), topLeft = Offset(180f, 1260f), size = Size(720f, 340f))

    // Winding River through Empire
    val river = Path().apply {
        moveTo(960f, 180f)
        cubicTo(1080f, 450f, 1260f, 620f, 1340f, 920f)
        cubicTo(1380f, 1100f, 1120f, 1220f, 920f, 1360f)
    }
    drawPath(river, color = Color(0xFF2D5B72), style = Stroke(width = 16f))

    // Mountain Ridges
    val peaks = listOf(
        560f to 420f, 920f to 360f, 1480f to 420f, 1580f to 980f, 780f to 1040f, 1140f to 240f
    )
    peaks.forEach { (mx, my) ->
        val tri = Path().apply {
            moveTo(mx, my - 26f)
            lineTo(mx + 28f, my + 20f)
            lineTo(mx - 28f, my + 20f)
            close()
        }
        drawPath(tri, color = Color(0xFF56514C))
    }

    // Map border frame
    drawRect(
        color = BurnishedGold.copy(alpha = 0.5f),
        topLeft = Offset(12f, 12f),
        size = Size(WorldCatalog.MAP_WIDTH - 24f, WorldCatalog.MAP_HEIGHT - 24f),
        style = Stroke(width = 6f)
    )
}

private fun DrawScope.drawTradeRoads(settlements: List<Settlement>) {
    val towns = settlements.filter { it.type == SettlementType.TOWN }
    towns.forEach { t1 ->
        // Connect villages to bound town
        settlements.filter { it.boundTownId == t1.id }.forEach { v ->
            drawLine(
                color = Color(0xFF8E7A56).copy(alpha = 0.55f),
                start = Offset(t1.x, t1.y),
                end = Offset(v.x, v.y),
                strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )
        }
    }
    // Connect nearby towns
    for (i in towns.indices) {
        for (j in i + 1 until towns.size) {
            val a = towns[i]
            val b = towns[j]
            if (hypot(a.x - b.x, a.y - b.y) < 580f) {
                drawLine(
                    color = Color(0xFFA89065).copy(alpha = 0.65f),
                    start = Offset(a.x, a.y),
                    end = Offset(b.x, b.y),
                    strokeWidth = 5f
                )
            }
        }
    }
}

private fun DrawScope.drawSettlements(
    settlements: List<Settlement>,
    factions: List<Faction>,
    textMeasurer: TextMeasurer
) {
    settlements.forEach { s ->
        val facColor = Color(factions.firstOrNull { it.id == s.factionId }?.colorHex ?: 0xFF888888)
        val radius = when (s.type) {
            SettlementType.TOWN -> 22f
            SettlementType.CASTLE -> 16f
            SettlementType.VILLAGE -> 10f
        }
        if (s.isUnderSiege) {
            drawCircle(color = CrimsonBanner.copy(alpha = 0.45f), radius = radius + 12f, center = Offset(s.x, s.y))
        }
        if (s.ownedByPlayer) {
            drawCircle(color = BurnishedGold, radius = radius + 6f, center = Offset(s.x, s.y), style = Stroke(width = 3f))
        }
        drawCircle(color = ObsidianNight, radius = radius + 3f, center = Offset(s.x, s.y))
        drawCircle(color = facColor, radius = radius, center = Offset(s.x, s.y))

        if (s.type != SettlementType.VILLAGE) {
            // Inner keep square
            drawRect(
                color = WarmParchment,
                topLeft = Offset(s.x - radius * 0.38f, s.y - radius * 0.38f),
                size = Size(radius * 0.76f, radius * 0.76f)
            )
        }

        val labelText = if (s.isUnderSiege) "${s.name} [SIEGE]" else s.name
        val measured = textMeasurer.measure(
            text = labelText,
            style = TextStyle(
                color = if (s.type == SettlementType.TOWN) PaleGold else WarmParchment,
                fontSize = if (s.type == SettlementType.TOWN) 13.sp else 11.sp,
                fontWeight = if (s.type == SettlementType.TOWN) FontWeight.Bold else FontWeight.Medium
            )
        )
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(s.x - measured.size.width / 2f, s.y + radius + 4f)
        )
    }
}

private fun DrawScope.drawWorldParties(
    parties: List<WorldParty>,
    factions: List<Faction>,
    day: Int,
    textMeasurer: TextMeasurer
) {
    parties.forEach { p ->
        if (p.defeatedUntilDay > day || p.totalHealthy <= 0) return@forEach
        val color = when (p.type) {
            WorldPartyType.BANDIT -> CrimsonBanner
            WorldPartyType.CARAVAN -> AmberTorch
            WorldPartyType.LORD -> Color(factions.firstOrNull { it.id == p.factionId }?.colorHex ?: 0xFFAAAAAA)
        }
        val size = when (p.type) {
            WorldPartyType.LORD -> 14f
            WorldPartyType.CARAVAN -> 10f
            WorldPartyType.BANDIT -> 11f
        }
        drawCircle(color = ObsidianNight, radius = size + 2.5f, center = Offset(p.x, p.y))
        drawCircle(color = color, radius = size, center = Offset(p.x, p.y))

        val badge = textMeasurer.measure(
            text = "${p.totalHealthy}",
            style = TextStyle(color = WarmParchment, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        )
        drawText(badge, topLeft = Offset(p.x - badge.size.width / 2f, p.y - size - badge.size.height - 2f))
    }
}

private fun DrawScope.drawPlayerWarband(
    campaign: CampaignState,
    textMeasurer: TextMeasurer
) {
    val px = campaign.playerX
    val py = campaign.playerY
    val tx = campaign.targetX
    val ty = campaign.targetY
    if (hypot(tx - px, ty - py) > 12f) {
        drawLine(
            color = PaleGold.copy(alpha = 0.8f),
            start = Offset(px, py),
            end = Offset(tx, ty),
            strokeWidth = 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
        )
        drawCircle(color = PaleGold, radius = 6f, center = Offset(tx, ty))
    }

    // Player warband aura + banner marker
    drawCircle(color = PaleGold.copy(alpha = 0.25f), radius = 26f, center = Offset(px, py))
    drawCircle(color = ObsidianNight, radius = 17f, center = Offset(px, py))
    drawCircle(color = Color(campaign.hero.bannerColorHex), radius = 14f, center = Offset(px, py))
    drawCircle(color = PaleGold, radius = 14f, center = Offset(px, py), style = Stroke(width = 3f))

    val count = CampaignEngine.totalHealthySize(campaign.playerTroops)
    val badge = textMeasurer.measure(
        text = "${campaign.hero.name} ($count)",
        style = TextStyle(color = PaleGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    )
    drawText(badge, topLeft = Offset(px - badge.size.width / 2f, py - 24f - badge.size.height))
}
