package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.audio.SoundManager
import com.example.data.WorldCatalog
import com.example.engine.CampaignEngine
import com.example.engine.EconomyEngine
import com.example.model.*
import com.example.ui.components.ResourcePill
import com.example.ui.components.WarPanelCard
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettlementScreen(
    campaign: CampaignState,
    settlementId: String,
    onBackToMap: () -> Unit,
    onWaitInSettlement: (String) -> Unit,
    onBesiegeSettlement: (String) -> Unit,
    onBuyGood: (String, TradeGoodId, Int) -> Unit,
    onSellGood: (String, TradeGoodId, Int) -> Unit,
    onBuyGear: (String) -> Unit,
    onRecruitTroop: (String, String, Boolean) -> Unit,
    onHireCompanion: (String, String) -> Unit,
    onRansomPrisoners: () -> Unit,
    onBuyWorkshop: (String, WorkshopType) -> Unit,
    onAcceptQuest: (String) -> Unit,
    onClaimQuest: (String) -> Unit,
    onStartTournament: (String) -> Unit,
    onJoinMercenary: (String) -> Unit,
    onSwearVassal: (String) -> Unit
) {
    BackHandler(onBack = onBackToMap)

    val settlement = campaign.settlements.firstOrNull { it.id == settlementId }
    if (settlement == null) {
        onBackToMap()
        return
    }

    val faction = campaign.factions.firstOrNull { it.id == settlement.factionId }
    val relation = campaign.clan.relationWithFactions[settlement.factionId] ?: 0
    val isHostile = CampaignEngine.isHostileToFaction(campaign, settlement.factionId)

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Market", "Recruit", "Tavern", "Keep & Arena")

    Scaffold(
        containerColor = ObsidianNight,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ForgedIron)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackToMap, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave Settlement", tint = WarmParchment)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(settlement.name, style = MaterialTheme.typography.headlineMedium, color = PaleGold)
                        Text(
                            "${settlement.type.label} • ${faction?.name ?: "Independent"} • Lord: ${settlement.ownerName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgedScroll
                        )
                    }
                    ResourcePill(icon = Icons.Default.MonetizationOn, value = "${campaign.playerGold}", tint = BurnishedGold)
                }

                // Quick Settlement Stats & Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ResourcePill(icon = Icons.Default.TrendingUp, value = "Prosp ${settlement.prosperity}", tint = ForestEmerald)
                    val garrisonCount = settlement.garrison.sumOf { it.healthyCount } + settlement.militia
                    ResourcePill(icon = Icons.Default.Security, value = "Garr $garrisonCount", tint = FrostCyan)
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { onWaitInSettlement(settlement.id) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Rest", color = PaleGold)
                    }
                    if (!settlement.ownedByPlayer && settlement.type != SettlementType.VILLAGE) {
                        Button(
                            onClick = { onBesiegeSettlement(settlement.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isHostile) CrimsonBanner else AmberTorch
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("besiege_button")
                        ) {
                            Text(if (isHostile) "Assault" else "Siege")
                        }
                    }
                }

                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = ForgedIron,
                    contentColor = BurnishedGold
                ) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = {
                                SoundManager.playTabSwitch()
                                selectedTab = idx
                            },
                            text = { Text(title, maxLines = 1, style = MaterialTheme.typography.labelLarge) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            when (selectedTab) {
                0 -> MarketTab(campaign, settlement, relation, onBuyGood, onSellGood, onBuyGear)
                1 -> RecruitTab(campaign, settlement, onRecruitTroop)
                2 -> TavernTab(campaign, settlement, onHireCompanion, onRansomPrisoners)
                3 -> KeepAndArenaTab(
                    campaign, settlement, faction,
                    onBuyWorkshop, onAcceptQuest, onClaimQuest,
                    onStartTournament, onJoinMercenary, onSwearVassal
                )
            }
        }
    }
}

@Composable
private fun MarketTab(
    campaign: CampaignState,
    settlement: Settlement,
    relation: Int,
    onBuyGood: (String, TradeGoodId, Int) -> Unit,
    onSellGood: (String, TradeGoodId, Int) -> Unit,
    onBuyGear: (String) -> Unit
) {
    var showGear by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showGear,
                    onClick = {
                        SoundManager.playTabSwitch()
                        showGear = false
                    },
                    label = { Text("Trade Goods") }
                )
                if (settlement.type != SettlementType.VILLAGE) {
                    FilterChip(
                        selected = showGear,
                        onClick = {
                            SoundManager.playTabSwitch()
                            showGear = true
                        },
                        label = { Text("Armory & Stables") }
                    )
                }
            }
        }

        if (!showGear) {
            items(TradeGoodId.entries) { good ->
                val entry = settlement.market[good.name] ?: return@items
                val buyPrice = EconomyEngine.calculateBuyPrice(entry, campaign.hero.trade, campaign.hero.culture, relation)
                val sellPrice = EconomyEngine.calculateSellPrice(entry, campaign.hero.trade, campaign.hero.culture, relation)
                val owned = campaign.inventoryGoods[good.name] ?: 0
                val tag = EconomyEngine.priceRatioTag(entry)
                val tagColor = when (tag) {
                    EconomyEngine.PriceTag.BARGAIN -> ForestEmerald
                    EconomyEngine.PriceTag.FAIR -> AgedScroll
                    EconomyEngine.PriceTag.EXPENSIVE -> CrimsonBanner
                }

                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(good.displayName, style = MaterialTheme.typography.titleMedium, color = PaleGold)
                                if (good.isFood) {
                                    Text("FOOD", style = MaterialTheme.typography.labelSmall, color = ForestEmerald)
                                }
                            }
                            Text(
                                "Stock: ${entry.stock}  •  You carry: $owned",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AgedScroll
                            )
                            Text(
                                "Buy: ${buyPrice}g  |  Sell: ${sellPrice}g",
                                style = MaterialTheme.typography.labelMedium,
                                color = tagColor
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { onBuyGood(settlement.id, good, 1) },
                                    enabled = entry.stock > 0 && campaign.playerGold >= buyPrice,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { Text("+1") }
                                OutlinedButton(
                                    onClick = { onBuyGood(settlement.id, good, 5) },
                                    enabled = entry.stock > 0 && campaign.playerGold >= buyPrice,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { Text("+5") }
                            }
                            if (owned > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Button(
                                        onClick = { onSellGood(settlement.id, good, 1) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) { Text("Sell 1") }
                                    Button(
                                        onClick = { onSellGood(settlement.id, good, owned) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ForestEmerald, contentColor = WarmParchment),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) { Text("All") }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(WorldCatalog.equipmentCatalog.values.toList(), key = { it.id }) { item ->
                val isOwned = item.id in campaign.ownedEquipmentIds
                val isEquipped = item.id == campaign.hero.weaponId ||
                    item.id == campaign.hero.armorId ||
                    item.id == campaign.hero.shieldId ||
                    item.id == campaign.hero.mountId
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.name} (${item.slot.label})", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                            val stats = buildList {
                                if (item.attackBonus > 0) add("+${item.attackBonus} Atk")
                                if (item.armorBonus > 0) add("+${item.armorBonus} Arm")
                                if (item.speedBonus != 0f) add("${if (item.speedBonus > 0) "+" else ""}${item.speedBonus.toInt()} Spd")
                            }.joinToString("  •  ")
                            Text(stats, style = MaterialTheme.typography.labelMedium, color = BurnishedGold)
                        }
                        Button(
                            onClick = { onBuyGear(item.id) },
                            enabled = !isEquipped && (isOwned || campaign.playerGold >= item.price),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEquipped) IronBorder else if (isOwned) RoyalBlue else BurnishedGold,
                                contentColor = if (isOwned || isEquipped) WarmParchment else ObsidianNight
                            )
                        ) {
                            Text(
                                when {
                                    isEquipped -> "Equipped"
                                    isOwned -> "Equip"
                                    else -> "${item.price}g"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecruitTab(
    campaign: CampaignState,
    settlement: Settlement,
    onRecruitTroop: (String, String, Boolean) -> Unit
) {
    val partySize = CampaignEngine.totalPartySize(campaign.playerTroops)
    val partyLimit = CampaignEngine.calculatePartyLimit(campaign)

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                "Warband Capacity: $partySize / $partyLimit",
                style = MaterialTheme.typography.titleMedium,
                color = PaleGold
            )
        }

        item {
            Text("LOCAL VOLUNTEERS (${settlement.culture.displayName})", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
        }

        val entries = settlement.recruitPool.entries.toList()
        if (entries.isEmpty() || entries.all { it.value <= 0 }) {
            item {
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No fresh recruits available right now. Check back in a few days.", color = AgedScroll)
                }
            }
        } else {
            items(entries) { (troopId, count) ->
                val troop = WorldCatalog.troops[troopId] ?: return@items
                if (count <= 0) return@items
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${troop.name} (Tier ${troop.tier})", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                            Text(
                                "${troop.formation.label}  •  Available: $count  •  Wage ${troop.wage}g/d",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AgedScroll
                            )
                        }
                        Button(
                            onClick = { onRecruitTroop(settlement.id, troopId, false) },
                            enabled = partySize < partyLimit && campaign.playerGold >= troop.recruitCost,
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight),
                            modifier = Modifier.testTag("recruit_${troopId}_button")
                        ) {
                            Text("Hire ${troop.recruitCost}g")
                        }
                    }
                }
            }
        }

        if (settlement.tavernMercenaries.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("TAVERN MERCENARIES", style = MaterialTheme.typography.labelLarge, color = AmberTorch)
            }
            items(settlement.tavernMercenaries) { merc ->
                val troop = WorldCatalog.troops[merc.troopId] ?: return@items
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${troop.name} (Tier ${troop.tier})", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                            Text("Available: ${merc.healthyCount}  •  Veteran Sellsword", style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                        }
                        Button(
                            onClick = { onRecruitTroop(settlement.id, merc.troopId, true) },
                            enabled = partySize < partyLimit && campaign.playerGold >= troop.recruitCost,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberTorch, contentColor = ObsidianNight)
                        ) {
                            Text("Hire ${troop.recruitCost}g")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TavernTab(
    campaign: CampaignState,
    settlement: Settlement,
    onHireCompanion: (String, String) -> Unit,
    onRansomPrisoners: () -> Unit
) {
    val localIds = settlement.tavernCompanionIds.toSet()
    val companionsHere = settlement.tavernCompanionIds.mapNotNull { id ->
        WorldCatalog.findCommander(campaign, id)
    }.filter { it.id !in campaign.clan.companionIds }
    val remoteAvailable = if (settlement.type == SettlementType.TOWN) {
        WorldCatalog.companions
            .filter { it.id !in localIds && it.id !in campaign.clan.companionIds }
            .sortedByDescending { it.culture == settlement.culture }
            .take(4)
    } else emptyList()
    val prisonerCount = CampaignEngine.totalPrisonerSize(campaign.playerPrisoners)

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Image(
                painter = painterResource(id = R.drawable.img_tavern_hall_1796799554727),
                contentDescription = "${settlement.name} Tavern Hall",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, IronBorder, RoundedCornerShape(10.dp))
            )
        }

        if (settlement.type == SettlementType.TOWN) {
            item {
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ransom Broker", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                            Text("Prisoners in chains: $prisonerCount", style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                        }
                        Button(
                            onClick = onRansomPrisoners,
                            enabled = prisonerCount > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight)
                        ) {
                            Text("Ransom All")
                        }
                    }
                }
            }
        }

        item {
            Text(
                "RECRUIT NPC COMMANDERS (${campaign.clan.companionIds.size}/${CampaignEngine.maxCompanionLimit(campaign)})",
                style = MaterialTheme.typography.labelLarge,
                color = BurnishedGold
            )
        }

        val allShown = companionsHere + remoteAvailable
        if (allShown.isEmpty()) {
            item {
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (settlement.type == SettlementType.TOWN) "All available tavern commanders have already sworn to your banner."
                        else "Visit a major Town Tavern to recruit named NPC Commanders and ransom prisoners.",
                        color = AgedScroll
                    )
                }
            }
        } else {
            items(allShown, key = { it.id }) { comp ->
                val isLocal = comp.id in localIds || comp.homeTownId == settlement.id
                val cost = if (isLocal) comp.hireCost else comp.hireCost + 120
                WarPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = if (isLocal) BurnishedGold else IronBorder) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_warlord_portrait_1796799554652),
                                contentDescription = comp.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, BurnishedGold, RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${comp.name} ${comp.epithet}", style = MaterialTheme.typography.titleLarge, color = PaleGold)
                                Text(
                                    "${comp.culture.displayName} • ${comp.specialty.label} Captain${if (!isLocal) " (Courier Summon)" else ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BurnishedGold
                                )
                            }
                            Button(
                                onClick = { onHireCompanion(settlement.id, comp.id) },
                                enabled = campaign.playerGold >= cost,
                                colors = ButtonDefaults.buttonColors(containerColor = ForestEmerald),
                                modifier = Modifier.testTag("hire_commander_${comp.id}")
                            ) {
                                Text("Hire ${cost}g")
                            }
                        }
                        Text(comp.bio, style = MaterialTheme.typography.bodyLarge, color = WarmParchment)
                        Text(
                            "Bonuses: +${comp.leadershipBonus} Lead • +${comp.medicineBonus} Med • +${comp.tradeBonus} Trade • +${comp.tacticsBonus} Tactics",
                            style = MaterialTheme.typography.labelMedium,
                            color = FrostCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeepAndArenaTab(
    campaign: CampaignState,
    settlement: Settlement,
    faction: Faction?,
    onBuyWorkshop: (String, WorkshopType) -> Unit,
    onAcceptQuest: (String) -> Unit,
    onClaimQuest: (String) -> Unit,
    onStartTournament: (String) -> Unit,
    onJoinMercenary: (String) -> Unit,
    onSwearVassal: (String) -> Unit
) {
    val activeHere = campaign.activeQuests.firstOrNull { it.giverSettlementId == settlement.id }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (settlement.type == SettlementType.TOWN) {
            item {
                WarPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = BurnishedGold) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Grand Arena Tournament", style = MaterialTheme.typography.titleLarge, color = PaleGold)
                            Text(
                                "3-round Bannerlord bracket with wagering! Win rare gear, Denars & Fame.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AgedScroll
                            )
                        }
                        Button(
                            onClick = {
                                SoundManager.playUiClick()
                                onStartTournament(settlement.id)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonBanner),
                            modifier = Modifier.testTag("enter_tournament_button")
                        ) {
                            Text("Enter Arena")
                        }
                    }
                }
            }
        }

        // Quests
        item {
            WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                Text("Local Contracts & Quests", style = MaterialTheme.typography.titleLarge, color = PaleGold)
                Spacer(Modifier.height(6.dp))
                if (activeHere != null) {
                    Text(activeHere.title, style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                    Text(activeHere.description, style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                    Text(
                        "Progress: ${activeHere.progress} / ${activeHere.targetCount}  •  Reward: ${activeHere.rewardGold}g, +${activeHere.rewardRenown} Renown",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostCyan
                    )
                    if (activeHere.progress >= activeHere.targetCount) {
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = { onClaimQuest(activeHere.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestEmerald)
                        ) {
                            Text("Claim Reward")
                        }
                    }
                } else {
                    Text("Speak with local notables for paid contracts.", style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = {
                        SoundManager.playUiClick()
                        onAcceptQuest(settlement.id)
                    }) {
                        Text("Request Contract", color = BurnishedGold)
                    }
                }
            }
        }

        // Faction Audience
        if (faction != null && settlement.type != SettlementType.VILLAGE && campaign.clan.allegianceFactionId != faction.id) {
            item {
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Lord's Hall — ${faction.name}", style = MaterialTheme.typography.titleLarge, color = PaleGold)
                    Text("Ruler: ${faction.rulerName}", style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onJoinMercenary(faction.id) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Mercenary Oath", color = BurnishedGold)
                        }
                        Button(
                            onClick = { onSwearVassal(faction.id) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                        ) {
                            Text("Swear Vassalage")
                        }
                    }
                }
            }
        }

        // Workshops in Towns
        if (settlement.type == SettlementType.TOWN) {
            item {
                Text("OPEN A WORKSHOP (PASSIVE INCOME)", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
            }
            items(WorkshopType.entries) { wsType ->
                val alreadyHere = campaign.clan.workshops.any { it.townId == settlement.id && it.type == wsType }
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(wsType.label, style = MaterialTheme.typography.titleMedium, color = PaleGold)
                            Text(
                                "Input: ${wsType.inputGood.displayName}  •  Est. +${wsType.baseDailyProfit + settlement.prosperity / 180}g/day",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AgedScroll
                            )
                        }
                        Button(
                            onClick = { onBuyWorkshop(settlement.id, wsType) },
                            enabled = !alreadyHere && campaign.playerGold >= wsType.cost,
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight)
                        ) {
                            Text(if (alreadyHere) "Owned" else "${wsType.cost}g")
                        }
                    }
                }
            }
        }
    }
}
