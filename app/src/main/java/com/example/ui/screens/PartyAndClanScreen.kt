package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.audio.SoundManager
import com.example.data.WorldCatalog
import com.example.engine.CampaignEngine
import com.example.engine.DiplomacyEngine
import com.example.model.*
import com.example.ui.components.HeraldicBannerIcon
import com.example.ui.components.ResourcePill
import com.example.ui.components.WarPanelCard
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyAndClanScreen(
    campaign: CampaignState,
    initialTab: Int,
    onBack: () -> Unit,
    onPromoteTroop: (String, String, Int) -> Unit,
    onRecruitPrisoner: (String) -> Unit,
    onCheatAddDenars: (Int) -> Unit,
    onUpgradeHeroSkill: (String) -> Unit,
    onEquipOwnedGear: (String) -> Unit,
    onClaimQuest: (String) -> Unit,
    onAssignCaptain: (String, TroopFormation?) -> Unit,
    onDispatchCommander: (String) -> Unit,
    onRecallCommander: (String) -> Unit,
    onRansomLord: (String) -> Unit,
    onReleaseLord: (String) -> Unit,
    onPersuadeLord: (String) -> Unit,
    onExecuteLord: (String) -> Unit,
    onJoinMercenary: (String) -> Unit,
    onSwearVassal: (String) -> Unit,
    onDeclareKingdom: () -> Unit,
    onSendGift: (String, Int) -> Unit,
    onDeclareWar: (String) -> Unit,
    onProposePeace: (String) -> Unit,
    onProposeTreaty: (String, DiplomaticStance) -> Unit,
    onRecruitNoble: (String) -> Unit,
    onTogglePolicy: (KingdomPolicy) -> Unit,
    onAssembleArmy: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    val tabs = listOf("Party", "Inventory", "Hero", "Clan", "Diplomacy")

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
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Map", tint = WarmParchment)
                    }
                    HeraldicBannerIcon(
                        sigil = campaign.hero.sigil,
                        bannerColorHex = campaign.hero.bannerColorHex,
                        size = 32.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(campaign.clan.clanName, style = MaterialTheme.typography.headlineMedium, color = PaleGold)
                        Text(
                            "${campaign.clan.allegianceType.label} • Tier ${campaign.clan.tier}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AgedScroll
                        )
                    }
                    ResourcePill(icon = Icons.Default.MonetizationOn, value = "${campaign.playerGold}", tint = BurnishedGold)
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
                0 -> PartyRosterTab(
                    campaign = campaign,
                    onPromoteTroop = onPromoteTroop,
                    onRecruitPrisoner = onRecruitPrisoner,
                    onRansomLord = onRansomLord,
                    onReleaseLord = onReleaseLord,
                    onPersuadeLord = onPersuadeLord,
                    onExecuteLord = onExecuteLord
                )
                1 -> InventoryAndCheatTab(campaign, onCheatAddDenars, onEquipOwnedGear)
                2 -> HeroAndGearTab(campaign, onUpgradeHeroSkill, onEquipOwnedGear)
                3 -> ClanAndFiefsTab(
                    campaign = campaign,
                    onClaimQuest = onClaimQuest,
                    onAssignCaptain = onAssignCaptain,
                    onDispatchCommander = onDispatchCommander,
                    onRecallCommander = onRecallCommander
                )
                4 -> KingdomsAndChronicleTab(
                    campaign = campaign,
                    onJoinMercenary = onJoinMercenary,
                    onSwearVassal = onSwearVassal,
                    onDeclareKingdom = onDeclareKingdom,
                    onSendGift = onSendGift,
                    onDeclareWar = onDeclareWar,
                    onProposePeace = onProposePeace,
                    onProposeTreaty = onProposeTreaty,
                    onRecruitNoble = onRecruitNoble,
                    onTogglePolicy = onTogglePolicy,
                    onAssembleArmy = onAssembleArmy
                )
            }
        }
    }
}

@Composable
private fun PartyRosterTab(
    campaign: CampaignState,
    onPromoteTroop: (String, String, Int) -> Unit,
    onRecruitPrisoner: (String) -> Unit,
    onRansomLord: (String) -> Unit,
    onReleaseLord: (String) -> Unit,
    onPersuadeLord: (String) -> Unit,
    onExecuteLord: (String) -> Unit
) {
    val size = CampaignEngine.totalPartySize(campaign.playerTroops)
    val limit = CampaignEngine.calculatePartyLimit(campaign)
    val wages = CampaignEngine.calculateDailyWages(campaign)
    val food = CampaignEngine.calculateFoodStock(campaign)
    val foodNeed = CampaignEngine.calculateDailyFoodNeed(campaign)
    var confirmExecuteTarget by remember { mutableStateOf<CapturedLord?>(null) }

    ExecuteLordConfirmDialog(
        lord = confirmExecuteTarget,
        onConfirmExecute = onExecuteLord,
        onDismiss = { confirmExecuteTarget = null }
    )

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Warband: $size / $limit", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                        Text("Daily Wages: ${wages}g/day", style = MaterialTheme.typography.bodyMedium, color = BurnishedGold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Morale: ${campaign.playerMorale}%", style = MaterialTheme.typography.titleMedium, color = AmberTorch)
                        Text("Food: $food (${foodNeed}/day)", style = MaterialTheme.typography.bodyMedium, color = ForestEmerald)
                    }
                }
            }
        }

        item {
            Text("TROOP ROSTER & PROMOTIONS", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
        }

        items(campaign.playerTroops, key = { it.troopId }) { stack ->
            val type = WorldCatalog.troops[stack.troopId] ?: return@items
            val upgradableCount = if (type.upgradeOptions.isNotEmpty() && type.xpToUpgrade > 0) {
                minOf(stack.healthyCount, stack.xpPool / type.xpToUpgrade)
            } else 0

            WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${type.name} (T${type.tier})", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                            Text(
                                "${type.formation.label}  •  Ready: ${stack.healthyCount}  •  Wounded: ${stack.woundedCount}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AgedScroll
                            )
                            Text(
                                "Atk ${type.attack} • Arm ${type.armor} • HP ${type.maxHp} • Wage ${type.wage}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = FrostCyan
                            )
                        }
                        if (upgradableCount > 0) {
                            Badge(containerColor = ForestEmerald) {
                                Text("+$upgradableCount Ready", color = WarmParchment, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }

                    if (type.upgradeOptions.isNotEmpty()) {
                        val progress = (stack.xpPool.toFloat() / type.xpToUpgrade.coerceAtLeast(1)).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = BurnishedGold,
                            trackColor = ObsidianNight
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            type.upgradeOptions.forEach { targetId ->
                                val target = WorldCatalog.troops[targetId] ?: return@forEach
                                OutlinedButton(
                                    onClick = { onPromoteTroop(stack.troopId, targetId, 1) },
                                    enabled = upgradableCount > 0 && campaign.playerGold >= type.upgradeCost,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Promote -> ${target.name} (${type.upgradeCost}g)", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        capturedLordsSection(
            campaign = campaign,
            onRansomLord = onRansomLord,
            onReleaseLord = onReleaseLord,
            onPersuadeLord = onPersuadeLord,
            onRequestExecuteLord = { confirmExecuteTarget = it }
        )

        if (campaign.playerPrisoners.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    "PRISONERS (${CampaignEngine.totalPrisonerSize(campaign.playerPrisoners)}/${CampaignEngine.maxPrisonerLimit(campaign)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = CrimsonBanner
                )
            }
            items(campaign.playerPrisoners, key = { it.troopId }) { p ->
                val type = WorldCatalog.troops[p.troopId]
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(type?.name ?: p.troopId, style = MaterialTheme.typography.titleMedium, color = WarmParchment)
                            Text("Count: ${p.count}", style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                        }
                        OutlinedButton(
                            onClick = {
                                SoundManager.playOrderDrum()
                                onRecruitPrisoner(p.troopId)
                            },
                            enabled = size < limit
                        ) {
                            Text("Recruit (-2 Morale)", color = BurnishedGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroAndGearTab(
    campaign: CampaignState,
    onUpgradeHeroSkill: (String) -> Unit,
    onEquipOwnedGear: (String) -> Unit
) {
    val hero = campaign.hero
    val nextXp = CampaignEngine.xpForNextHeroLevel(hero.level)

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_warlord_portrait_1796799554652),
                        contentDescription = hero.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, BurnishedGold, RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${hero.name} — Level ${hero.level}", style = MaterialTheme.typography.headlineSmall, color = PaleGold)
                        Text("${hero.culture.displayName}  •  ${hero.background.title}", style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (hero.xp.toFloat() / nextXp).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = BurnishedGold,
                    trackColor = ObsidianNight
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "XP ${hero.xp}/$nextXp  •  HP ${hero.currentHp}/${hero.maxHp}  •  Skill Points: ${hero.skillPoints}",
                    style = MaterialTheme.typography.labelMedium,
                    color = BurnishedGold
                )
            }
        }

        // Fame, Dread, Rank Title & Charisma Impact
        item {
            val rankTitle = CampaignEngine.fameRankTitle(hero.fame)
            val fameBonus = DiplomacyEngine.fameMultiplier(hero.fame)
            WarPanelCard(modifier = Modifier.fillMaxWidth(), borderColor = BurnishedGold) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fame: ${hero.fame} ($rankTitle)  •  Dread: ${campaign.dread}", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                        Text(
                            "Persuasion Bonus: +${fameBonus}%  •  Tournament Wins: ${hero.tournamentWins}  •  Executed Lords: ${campaign.executedLords.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = FrostCyan
                        )
                    }
                }
            }
        }

        val skills = listOf(
            Triple("charisma", "Charisma", "${hero.charisma} (+7% Persuasion, +Companion Cap, Better Ransom)"),
            Triple("leadership", "Leadership", "${hero.leadership} (+Party Size & Morale)"),
            Triple("tactics", "Tactics", "${hero.tactics} (+Auto-Resolve & Battle Edge)"),
            Triple("steward", "Steward", "${hero.steward} (-Troop Wages & +Party Cap)"),
            Triple("trade", "Trade", "${hero.trade} (Better Buy/Sell Margins)"),
            Triple("medicine", "Medicine", "${hero.medicine} (+Wounded Survival & Healing)"),
            Triple("prowess", "Combat Prowess", "${hero.prowess} (+2D Battle Hero Damage)")
        )

        items(skills) { (key, title, desc) ->
            WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = PaleGold)
                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                    }
                    Button(
                        onClick = {
                            SoundManager.playUiClick()
                            onUpgradeHeroSkill(key)
                        },
                        enabled = hero.skillPoints > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight)
                    ) {
                        Text("+1")
                    }
                }
            }
        }

        item {
            Text("OWNED WARGEAR & MOUNT", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
        }

        items(campaign.ownedEquipmentIds) { eqId ->
            val item = WorldCatalog.equipmentCatalog[eqId] ?: return@items
            val equipped = eqId == hero.weaponId || eqId == hero.armorId || eqId == hero.shieldId || eqId == hero.mountId
            WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${item.name} (${item.slot.label})", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                        Text(item.description, style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                    }
                    OutlinedButton(
                        onClick = { onEquipOwnedGear(eqId) },
                        enabled = !equipped
                    ) {
                        Text(if (equipped) "Equipped" else "Equip", color = if (equipped) AgedScroll else BurnishedGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClanAndFiefsTab(
    campaign: CampaignState,
    onClaimQuest: (String) -> Unit,
    onAssignCaptain: (String, TroopFormation?) -> Unit,
    onDispatchCommander: (String) -> Unit,
    onRecallCommander: (String) -> Unit
) {
    val nextRenown = CampaignEngine.renownForNextClanTier(campaign.clan.tier)
    val ownedFiefs = campaign.settlements.filter { it.ownedByPlayer }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                Text("${campaign.clan.clanName} — Tier ${campaign.clan.tier}", style = MaterialTheme.typography.titleLarge, color = PaleGold)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (campaign.clan.renown.toFloat() / nextRenown).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = BurnishedGold,
                    trackColor = ObsidianNight
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Renown: ${campaign.clan.renown} / $nextRenown  •  Influence: ${campaign.clan.influence}",
                    style = MaterialTheme.typography.labelMedium,
                    color = BurnishedGold
                )
            }
        }

        npcCommandersSection(
            campaign = campaign,
            onAssignCaptain = onAssignCaptain,
            onDispatchCommander = onDispatchCommander,
            onRecallCommander = onRecallCommander
        )

        item {
            Text("WORKSHOPS (${campaign.clan.workshops.size}/${1 + campaign.clan.tier})", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
        }
        if (campaign.clan.workshops.isEmpty()) {
            item {
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No workshops owned yet. Purchase them in Town Keeps for daily income.", color = AgedScroll)
                }
            }
        } else {
            items(campaign.clan.workshops, key = { it.id }) { ws ->
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("${ws.type.label} in ${ws.townName}", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                    Text("Income: +${ws.dailyProfit} Denars/day", style = MaterialTheme.typography.bodyMedium, color = ForestEmerald)
                }
            }
        }

        item {
            Text("OWNED FIEFS (${ownedFiefs.size})", style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
        }
        if (ownedFiefs.isEmpty()) {
            item {
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Capture a Castle or Town by Siege to claim your first fief!", color = AgedScroll)
                }
            }
        } else {
            items(ownedFiefs, key = { it.id }) { fief ->
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text("${fief.name} (${fief.type.label})", style = MaterialTheme.typography.titleMedium, color = PaleGold)
                    Text("Prosperity: ${fief.prosperity}  •  Garrison: ${fief.garrison.sumOf { it.healthyCount }}", color = AgedScroll)
                }
            }
        }

        if (campaign.activeQuests.isNotEmpty()) {
            item {
                Text("ACTIVE CONTRACTS", style = MaterialTheme.typography.labelLarge, color = FrostCyan)
            }
            items(campaign.activeQuests, key = { it.id }) { q ->
                WarPanelCard(modifier = Modifier.fillMaxWidth()) {
                    Text(q.title, style = MaterialTheme.typography.titleMedium, color = PaleGold)
                    Text(q.description, style = MaterialTheme.typography.bodyMedium, color = AgedScroll)
                    Text("Progress: ${q.progress}/${q.targetCount}  •  Due Day ${q.expiresDay}", style = MaterialTheme.typography.labelMedium, color = FrostCyan)
                    if (q.progress >= q.targetCount) {
                        Spacer(Modifier.height(6.dp))
                        Button(onClick = { onClaimQuest(q.id) }, colors = ButtonDefaults.buttonColors(containerColor = ForestEmerald)) {
                            Text("Claim ${q.rewardGold}g")
                        }
                    }
                }
            }
        }
    }
}

