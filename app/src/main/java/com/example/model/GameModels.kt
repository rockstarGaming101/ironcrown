package com.example.model

import com.squareup.moshi.JsonClass

enum class CultureId(val displayName: String, val bonusSummary: String, val colorHex: Long) {
    EMPIRE("Aurelian Empire", "+15% Infantry Armor & +10% Siege Speed", 0xFF7B4E93),
    VLANDIR("Vlandir Crownlands", "+20% Heavy Cavalry Charge & +10% Battle XP", 0xFFB23A36),
    STYRGJA("Styrgja Northmen", "+15% Infantry Melee & +20% Snow Speed", 0xFF538E9B),
    KHUZAAR("Khuzaar Khanate", "+18% Map Speed & +15% Mounted Archery", 0xFF2B8C82),
    ASARAI("Asarai Sultanate", "+15% Trade Profit & +15% Caravan Income", 0xFFC29B48),
    BATTANIA("Batannian Highlands", "+20% Archer Damage & +20% Forest Speed", 0xFF3E7D54)
}

enum class HeroBackground(val title: String, val description: String, val startingGold: Int) {
    NOBLE_SQUIRE("Dispossessed Squire", "Trained in lance and command. Starts with +2 Leadership, +1 Charisma & Heavy Mail.", 1200),
    MERCHANT_CARAVANER("Caravan Master", "Knows every tariff and trade road. Starts with +2 Trade, +2 Charisma & 2,400 Denars.", 2400),
    STEPPE_OUTRIDER("Steppe Outrider", "Hardened border scout. Starts with +2 Tactics, +1 Prowess & Swift Steppe Mount.", 1400),
    SIEGE_ENGINEER("Master Sapper", "Veteran of wall breaches. Starts with +2 Medicine, +1 Tactics & Balanced Troops.", 1500)
}

enum class BannerSigil(val label: String) {
    CROWN("Iron Crown"),
    LION("Golden Lion"),
    DRAGON("Crimson Wyrm"),
    AXE("Twin Axes"),
    CRESCENT("Desert Crescent"),
    STAG("Highland Stag")
}

enum class TroopFormation(val label: String) {
    INFANTRY("Infantry"),
    ARCHERS("Archers"),
    CAVALRY("Cavalry"),
    HORSE_ARCHERS("Horse Archers")
}

enum class EquipmentSlot(val label: String) {
    WEAPON("Weapon"),
    ARMOR("Armor"),
    SHIELD("Shield"),
    MOUNT("Mount")
}

enum class TradeGoodId(
    val displayName: String,
    val basePrice: Int,
    val isFood: Boolean,
    val weight: Float
) {
    GRAIN("Grain", 18, true, 1.0f),
    MEAT("Salted Meat", 32, true, 1.0f),
    BEER("Ale & Beer", 38, true, 1.2f),
    IRON_ORE("Iron Ore", 46, false, 1.5f),
    HARDWOOD("Hardwood", 28, false, 1.5f),
    WOOL("Raw Wool", 24, false, 1.0f),
    SALT("Rock Salt", 42, false, 1.0f),
    FUR("Winter Furs", 65, false, 1.0f),
    WINE("Vintage Wine", 72, true, 1.2f),
    SILK("Raw Silk", 96, false, 0.8f),
    SPICES("Eastern Spices", 118, false, 0.7f),
    VELVET("Imperial Velvet", 145, false, 0.8f)
}

enum class SettlementType(val label: String) {
    TOWN("Town"),
    CASTLE("Castle"),
    VILLAGE("Village")
}

enum class WorkshopType(val label: String, val inputGood: TradeGoodId, val baseDailyProfit: Int, val cost: Int) {
    BREWERY("Brewery", TradeGoodId.GRAIN, 115, 1800),
    SMITHY("Armorer Smithy", TradeGoodId.IRON_ORE, 145, 2400),
    VELVET_WEAVERY("Velvet Weavery", TradeGoodId.SILK, 175, 3200),
    TANNERY("Tannery", TradeGoodId.FUR, 130, 2100),
    WOOD_WORKSHOP("Bowyer & Woodshop", TradeGoodId.HARDWOOD, 120, 1900)
}

enum class AllegianceType(val label: String) {
    INDEPENDENT("Independent Clan"),
    MERCENARY("Mercenary Company"),
    VASSAL("Sworn Vassal"),
    RULER("Sovereign Monarch")
}

enum class DiplomaticStance(val label: String) {
    NEUTRAL("Neutral"),
    NON_AGGRESSION("Non-Aggression Pact"),
    TRADE_PACT("Trade Agreement"),
    ALLIANCE("Military Alliance"),
    WAR("At War")
}

enum class KingdomPolicy(
    val title: String,
    val effectSummary: String,
    val influenceCost: Int
) {
    FEUDAL_LEVIES("Feudal Levies", "+20% Max Party Capacity for your Clan", 25),
    SACRED_MAJESTY("Sacred Majesty", "+3 Daily Influence & +20% Fame Gain", 35),
    GUILD_CHARTER("Guild & Trade Charter", "+20% Fief Taxes & +10% Trade Margin", 30),
    MERCENARY_CHARTER("Mercenary Retainers", "-20% Daily Troop Wages", 25),
    TRIAL_BY_JURY("Trial by Jury", "+10 Settlement Loyalty & +15 Prosperity/day", 20)
}

enum class WorldPartyType {
    LORD, CARAVAN, BANDIT, COMMANDER
}

enum class PartyAiState {
    PATROL, MARCH_TO_SIEGE, RAID, TRADE, FLEE, ENGAGE, HUNT_ENEMIES
}

@JsonClass(generateAdapter = true)
data class MapWaypoint(
    val x: Float,
    val y: Float
)

enum class QuestType(val label: String) {
    HUNT_BANDITS("Hunt Marauders"),
    DELIVER_GRAIN("Supply Grain"),
    PATROL_AREA("Guard Trade Road"),
    BOUNTY_LORD("Defeat Enemy Party")
}

enum class LogCategory {
    WAR, TRADE, BATTLE, CLAN, POLITICS
}

@JsonClass(generateAdapter = true)
data class TroopType(
    val id: String,
    val name: String,
    val culture: CultureId?,
    val tier: Int,
    val formation: TroopFormation,
    val maxHp: Int,
    val attack: Int,
    val armor: Int,
    val speed: Float,
    val range: Float,
    val wage: Int,
    val recruitCost: Int,
    val upgradeCost: Int,
    val xpToUpgrade: Int,
    val upgradeOptions: List<String>,
    val hasShield: Boolean,
    val isMounted: Boolean,
    val isRanged: Boolean
)

@JsonClass(generateAdapter = true)
data class PartyTroopStack(
    val troopId: String,
    val healthyCount: Int,
    val woundedCount: Int = 0,
    val xpPool: Int = 0
) {
    val totalCount: Int get() = healthyCount + woundedCount
}

@JsonClass(generateAdapter = true)
data class PrisonerStack(
    val troopId: String,
    val count: Int
)

@JsonClass(generateAdapter = true)
data class CompanionHero(
    val id: String,
    val name: String,
    val epithet: String,
    val culture: CultureId,
    val bio: String,
    val level: Int,
    val attack: Int,
    val armor: Int,
    val maxHp: Int,
    val leadershipBonus: Int,
    val medicineBonus: Int,
    val tradeBonus: Int,
    val tacticsBonus: Int,
    val hireCost: Int,
    val dailyWage: Int,
    val homeTownId: String,
    val specialty: TroopFormation = TroopFormation.INFANTRY,
    val isFormerLord: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CapturedLord(
    val id: String,
    val sourcePartyId: String,
    val name: String,
    val factionId: String?,
    val culture: CultureId,
    val level: Int,
    val ransomValue: Int,
    val capturedDay: Int,
    val attack: Int = 34,
    val armor: Int = 26,
    val maxHp: Int = 145
)

@JsonClass(generateAdapter = true)
data class EquipmentItem(
    val id: String,
    val name: String,
    val slot: EquipmentSlot,
    val attackBonus: Int,
    val armorBonus: Int,
    val speedBonus: Float,
    val isRanged: Boolean = false,
    val range: Float = 45f,
    val price: Int,
    val tier: Int,
    val description: String
)

@JsonClass(generateAdapter = true)
data class MarketEntry(
    val goodId: TradeGoodId,
    val stock: Int,
    val price: Int
)

@JsonClass(generateAdapter = true)
data class Workshop(
    val id: String,
    val type: WorkshopType,
    val townId: String,
    val townName: String,
    val dailyProfit: Int
)

@JsonClass(generateAdapter = true)
data class Settlement(
    val id: String,
    val name: String,
    val type: SettlementType,
    val culture: CultureId,
    val factionId: String,
    val ownerName: String,
    val ownedByPlayer: Boolean = false,
    val x: Float,
    val y: Float,
    val prosperity: Int,
    val loyalty: Int,
    val militia: Int,
    val garrison: List<PartyTroopStack>,
    val market: Map<String, MarketEntry>,
    val boundTownId: String? = null,
    val primaryGoodId: TradeGoodId,
    val wallLevel: Int = 1,
    val recruitPool: Map<String, Int> = emptyMap(),
    val tavernCompanionIds: List<String> = emptyList(),
    val tavernMercenaries: List<PartyTroopStack> = emptyList(),
    val isUnderSiege: Boolean = false,
    val besiegerFactionId: String? = null,
    val siegeProgress: Float = 0f,
    val raidedUntilDay: Int = 0
)

@JsonClass(generateAdapter = true)
data class Faction(
    val id: String,
    val name: String,
    val culture: CultureId,
    val colorHex: Long,
    val rulerName: String,
    val sigil: BannerSigil,
    val treasury: Int,
    val warsWith: List<String> = emptyList(),
    val activePolicies: List<KingdomPolicy> = emptyList(),
    val warExhaustion: Int = 0,
    val nobleClansCount: Int = 3
)

@JsonClass(generateAdapter = true)
data class DiplomaticTreaty(
    val factionA: String,
    val factionB: String,
    val stance: DiplomaticStance,
    val warScoreAtoB: Int = 0,
    val tributePerDay: Int = 0,
    val signedDay: Int = 1,
    val truceUntilDay: Int = 0
) {
    fun involves(f1: String, f2: String): Boolean =
        (factionA == f1 && factionB == f2) || (factionA == f2 && factionB == f1)

    fun otherFaction(f: String): String = if (factionA == f) factionB else factionA
}

@JsonClass(generateAdapter = true)
data class WorldParty(
    val id: String,
    val name: String,
    val type: WorldPartyType,
    val factionId: String?,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val targetSettlementId: String? = null,
    val troops: List<PartyTroopStack>,
    val prisoners: List<PrisonerStack> = emptyList(),
    val gold: Int,
    val speed: Float,
    val aiState: PartyAiState = PartyAiState.PATROL,
    val defeatedUntilDay: Int = 0,
    val routeWaypoints: List<MapWaypoint> = emptyList(),
    val commanderId: String? = null,
    val clashingWithName: String? = null,
    val clashAnimTicks: Int = 0,
    val homeCulture: CultureId? = null
) {
    val totalHealthy: Int get() = troops.sumOf { it.healthyCount }
    val totalCount: Int get() = troops.sumOf { it.totalCount }
}

@JsonClass(generateAdapter = true)
data class ActiveQuest(
    val id: String,
    val type: QuestType,
    val title: String,
    val description: String,
    val giverSettlementId: String,
    val giverSettlementName: String,
    val targetFactionOrGoodId: String,
    val targetCount: Int,
    val progress: Int = 0,
    val rewardGold: Int,
    val rewardRenown: Int,
    val expiresDay: Int
)

@JsonClass(generateAdapter = true)
data class HeroStats(
    val name: String,
    val culture: CultureId,
    val background: HeroBackground,
    val sigil: BannerSigil,
    val bannerColorHex: Long,
    val level: Int = 1,
    val xp: Int = 0,
    val skillPoints: Int = 1,
    val leadership: Int = 1,
    val tactics: Int = 1,
    val steward: Int = 1,
    val trade: Int = 1,
    val medicine: Int = 1,
    val prowess: Int = 1,
    val charisma: Int = 2,
    val fame: Int = 15,
    val tournamentWins: Int = 0,
    val currentHp: Int = 120,
    val maxHp: Int = 120,
    val weaponId: String = "wp_iron_spatha",
    val armorId: String = "ar_padded_gambeson",
    val shieldId: String? = "sh_oak_kite",
    val mountId: String? = null
)

@JsonClass(generateAdapter = true)
data class ClanState(
    val clanName: String = "Clan Ironhart",
    val tier: Int = 0,
    val renown: Int = 15,
    val influence: Int = 10,
    val allegianceType: AllegianceType = AllegianceType.INDEPENDENT,
    val allegianceFactionId: String? = null,
    val companionIds: List<String> = emptyList(),
    val workshops: List<Workshop> = emptyList(),
    val relationWithFactions: Map<String, Int> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class CampaignLogEntry(
    val day: Int,
    val text: String,
    val category: LogCategory
)

@JsonClass(generateAdapter = true)
data class CampaignState(
    val saveId: String,
    val campaignName: String,
    val day: Int = 1,
    val hourOfDay: Float = 8f,
    val isPaused: Boolean = true,
    val timeSpeed: Int = 1,
    val playerX: Float,
    val playerY: Float,
    val targetX: Float,
    val targetY: Float,
    val targetWaypoints: List<MapWaypoint> = emptyList(),
    val targetSettlementId: String? = null,
    val targetPartyId: String? = null,
    val waitingInSettlementId: String? = null,
    val playerGold: Int = 1500,
    val playerMorale: Int = 65,
    val playerTroops: List<PartyTroopStack>,
    val playerPrisoners: List<PrisonerStack> = emptyList(),
    val capturedLords: List<CapturedLord> = emptyList(),
    val inventoryGoods: Map<String, Int> = emptyMap(),
    val ownedEquipmentIds: List<String> = listOf("wp_iron_spatha", "ar_padded_gambeson", "sh_oak_kite"),
    val hero: HeroStats,
    val clan: ClanState,
    val commanderRoles: Map<String, TroopFormation> = emptyMap(),
    val dispatchedCommanders: Map<String, String> = emptyMap(),
    val customRecruitedCommanders: List<CompanionHero> = emptyList(),
    val executedLords: List<String> = emptyList(),
    val dread: Int = 0,
    val factions: List<Faction>,
    val treaties: List<DiplomaticTreaty> = emptyList(),
    val settlements: List<Settlement>,
    val worldParties: List<WorldParty>,
    val activeQuests: List<ActiveQuest> = emptyList(),
    val chronicle: List<CampaignLogEntry> = emptyList(),
    val soundMuted: Boolean = false
)
