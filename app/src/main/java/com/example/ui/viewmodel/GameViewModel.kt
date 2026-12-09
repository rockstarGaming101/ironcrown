package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MusicMode
import com.example.audio.SoundManager
import com.example.data.CalradiaNavGraph
import com.example.data.WorldCatalog
import com.example.data.local.CampaignDatabase
import com.example.data.local.CampaignRepository
import com.example.data.local.CampaignSaveEntity
import com.example.engine.BattleEngine
import com.example.engine.CampaignEngine
import com.example.engine.CommanderAndPrisonerEngine
import com.example.engine.DiplomacyEngine
import com.example.engine.EconomyEngine
import com.example.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

enum class AppScreen {
    TITLE,
    CHARACTER_CREATION,
    CAMPAIGN_MAP,
    SETTLEMENT,
    PARTY_AND_CLAN,
    TOURNAMENT,
    BATTLE
}

data class GameUiState(
    val screen: AppScreen = AppScreen.TITLE,
    val savedCampaigns: List<CampaignSaveEntity> = emptyList(),
    val campaign: CampaignState? = null,
    val activeSettlementId: String? = null,
    val selectedPartyId: String? = null,
    val pendingBriefing: BattleBriefing? = null,
    val activeBattle: BattleState? = null,
    val activeTournament: TournamentSession? = null,
    val lastBattleResult: BattleResult? = null,
    val statusMessage: String? = null,
    val initialRosterTab: Int = 0
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CampaignRepository(
        CampaignDatabase.getInstance(application).campaignSaveDao()
    )

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var campaignLoopJob: Job? = null
    private var battleLoopJob: Job? = null
    private var lastAutoSaveDay: Int = 0

    @Volatile
    private var mapJoystickDx: Float = 0f

    @Volatile
    private var mapJoystickDy: Float = 0f

    private var pendingPartyIntent: String? = null
    private var pendingIntentPartyId: String? = null

    init {
        SoundManager.setMusicMode(MusicMode.TITLE)
        viewModelScope.launch {
            repository.savedCampaigns.collect { saves ->
                _uiState.update { it.copy(savedCampaigns = saves) }
            }
        }
    }

    fun playUiClick() {
        SoundManager.playUiClick()
    }

    fun playTabSwitch() {
        SoundManager.playTabSwitch()
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun toggleSoundMute() {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val nextMute = !camp.soundMuted
            SoundManager.isMuted = nextMute
            state.copy(
                campaign = camp.copy(soundMuted = nextMute),
                statusMessage = if (nextMute) "Battle & UI sounds muted." else "Battle & UI sounds enabled."
            )
        }
    }

    fun goToTitle() {
        SoundManager.playUiClick()
        SoundManager.setMusicMode(MusicMode.TITLE)
        stopCampaignLoop()
        stopBattleLoop()
        mapJoystickDx = 0f
        mapJoystickDy = 0f
        _uiState.update {
            it.copy(
                screen = AppScreen.TITLE,
                activeSettlementId = null,
                pendingBriefing = null,
                activeBattle = null,
                activeTournament = null,
                lastBattleResult = null
            )
        }
    }

    fun openCharacterCreation() {
        SoundManager.playUiClick()
        _uiState.update { it.copy(screen = AppScreen.CHARACTER_CREATION) }
    }

    fun startNewCampaign(
        heroName: String,
        culture: CultureId,
        background: HeroBackground,
        sigil: BannerSigil,
        bannerColorHex: Long
    ) {
        val saveId = "camp_${UUID.randomUUID().toString().take(8)}"
        val campaignName = "${heroName.ifBlank { "Alden" }}'s Chronicle"
        val initial = WorldCatalog.createInitialCampaign(
            saveId = saveId,
            campaignName = campaignName,
            heroName = heroName,
            culture = culture,
            background = background,
            sigil = sigil,
            bannerColorHex = bannerColorHex
        )
        SoundManager.isMuted = initial.soundMuted
        SoundManager.playWarHorn()
        SoundManager.setMusicMode(MusicMode.CAMPAIGN)
        lastAutoSaveDay = initial.day
        _uiState.update {
            it.copy(
                screen = AppScreen.CAMPAIGN_MAP,
                campaign = initial,
                activeSettlementId = null,
                selectedPartyId = null,
                pendingBriefing = null,
                activeTournament = null,
                lastBattleResult = null,
                statusMessage = "Your banner is raised in ${culture.displayName}."
            )
        }
        viewModelScope.launch { repository.saveCampaign(initial) }
        startCampaignLoop()
    }

    fun loadSavedCampaign(saveId: String) {
        viewModelScope.launch {
            val loaded = repository.loadCampaign(saveId)
            if (loaded != null) {
                SoundManager.isMuted = loaded.soundMuted
                SoundManager.playUiClick()
                SoundManager.setMusicMode(MusicMode.CAMPAIGN)
                lastAutoSaveDay = loaded.day
                _uiState.update {
                    it.copy(
                        screen = AppScreen.CAMPAIGN_MAP,
                        campaign = loaded.copy(isPaused = true),
                        activeSettlementId = null,
                        pendingBriefing = null,
                        activeTournament = null,
                        lastBattleResult = null,
                        statusMessage = "Loaded ${loaded.campaignName} (Day ${loaded.day})."
                    )
                }
                startCampaignLoop()
            } else {
                _uiState.update { it.copy(statusMessage = "Failed to load saved chronicle.") }
            }
        }
    }

    fun deleteSavedCampaign(saveId: String) {
        viewModelScope.launch {
            repository.deleteCampaign(saveId)
        }
    }

    fun saveCurrentCampaign() {
        val current = _uiState.value.campaign ?: return
        viewModelScope.launch {
            repository.saveCampaign(current)
            SoundManager.playCoins()
            _uiState.update { it.copy(statusMessage = "Chronicle saved locally (Day ${current.day}).") }
        }
    }

    // ---- Cheat Button in Inventory ----

    fun cheatAddDenars(amount: Int) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            SoundManager.playCoins()
            val nextCamp = camp.copy(playerGold = camp.playerGold + amount)
            state.copy(
                campaign = nextCamp,
                statusMessage = "Cheat applied: +$amount Denars added to your treasury!"
            )
        }
    }

    // ---- Campaign Map Controls ----

    fun togglePause() {
        SoundManager.playUiClick()
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            state.copy(campaign = camp.copy(isPaused = !camp.isPaused, waitingInSettlementId = null))
        }
    }

    fun setTimeSpeed(speed: Int) {
        SoundManager.playUiClick()
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            state.copy(campaign = camp.copy(timeSpeed = speed, isPaused = false, waitingInSettlementId = null))
        }
    }

    fun updateMapJoystick(dx: Float, dy: Float) {
        mapJoystickDx = dx
        mapJoystickDy = dy
        val mag = hypot(dx, dy)
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            if (mag > 0.12f) {
                pendingPartyIntent = null
                pendingIntentPartyId = null
                val (tx, ty) = CalradiaNavGraph.stepLandSafe(camp.playerX, camp.playerY, dx * 65f, dy * 65f)
                state.copy(
                    selectedPartyId = null,
                    campaign = camp.copy(
                        targetX = tx,
                        targetY = ty,
                        targetWaypoints = emptyList(),
                        targetSettlementId = null,
                        targetPartyId = null,
                        waitingInSettlementId = null,
                        isPaused = false
                    )
                )
            } else {
                state.copy(
                    campaign = camp.copy(
                        targetX = camp.playerX,
                        targetY = camp.playerY,
                        targetWaypoints = emptyList()
                    )
                )
            }
        }
    }

    fun marchToPoint(x: Float, y: Float) {
        SoundManager.playMapMarch()
        pendingPartyIntent = null
        pendingIntentPartyId = null
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val route = CalradiaNavGraph.findLandRoute(camp.playerX, camp.playerY, x, y)
            val endPt = route.lastOrNull() ?: MapWaypoint(x, y)
            state.copy(
                selectedPartyId = null,
                campaign = camp.copy(
                    targetX = endPt.x,
                    targetY = endPt.y,
                    targetWaypoints = route,
                    targetSettlementId = null,
                    targetPartyId = null,
                    waitingInSettlementId = null,
                    isPaused = false
                )
            )
        }
    }

    fun marchToSettlement(settlementId: String) {
        SoundManager.playMapMarch()
        pendingPartyIntent = null
        pendingIntentPartyId = null
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val s = camp.settlements.firstOrNull { it.id == settlementId } ?: return@update state
            if (hypot(camp.playerX - s.x, camp.playerY - s.y) < 46f) {
                SoundManager.playTabSwitch()
                return@update state.copy(
                    screen = AppScreen.SETTLEMENT,
                    activeSettlementId = s.id,
                    campaign = camp.copy(isPaused = true)
                )
            }
            val route = CalradiaNavGraph.findLandRoute(camp.playerX, camp.playerY, s.x, s.y)
            val endPt = route.lastOrNull() ?: MapWaypoint(s.x, s.y)
            state.copy(
                selectedPartyId = null,
                campaign = camp.copy(
                    targetX = endPt.x,
                    targetY = endPt.y,
                    targetWaypoints = route,
                    targetSettlementId = s.id,
                    targetPartyId = null,
                    waitingInSettlementId = null,
                    isPaused = false
                )
            )
        }
    }

    fun enterSettlementDirectly(settlementId: String) {
        SoundManager.playTabSwitch()
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            state.copy(
                screen = AppScreen.SETTLEMENT,
                activeSettlementId = settlementId,
                selectedPartyId = null,
                campaign = camp.copy(isPaused = true)
            )
        }
    }

    fun selectOrChaseParty(partyId: String) {
        SoundManager.playUiClick()
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val p = camp.worldParties.firstOrNull { it.id == partyId } ?: return@update state
            state.copy(selectedPartyId = p.id)
        }
    }

    fun clearSelectedParty() {
        SoundManager.playUiClick()
        _uiState.update { it.copy(selectedPartyId = null) }
    }

    fun chaseParty(partyId: String) {
        SoundManager.playMapMarch()
        pendingPartyIntent = null
        pendingIntentPartyId = null
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val p = camp.worldParties.firstOrNull { it.id == partyId } ?: return@update state
            val route = CalradiaNavGraph.findLandRoute(camp.playerX, camp.playerY, p.x, p.y)
            state.copy(
                selectedPartyId = null,
                campaign = camp.copy(
                    targetX = p.x,
                    targetY = p.y,
                    targetWaypoints = route,
                    targetPartyId = p.id,
                    targetSettlementId = null,
                    waitingInSettlementId = null,
                    isPaused = false
                )
            )
        }
    }

    fun waitInSettlement(settlementId: String) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            state.copy(
                screen = AppScreen.CAMPAIGN_MAP,
                activeSettlementId = null,
                campaign = camp.copy(
                    waitingInSettlementId = settlementId,
                    isPaused = false,
                    timeSpeed = 3
                ),
                statusMessage = "Waiting in settlement to heal wounded & pass time..."
            )
        }
    }

    fun closeSubScreenToMap() {
        SoundManager.playUiClick()
        SoundManager.setMusicMode(MusicMode.CAMPAIGN)
        _uiState.update { state ->
            val camp = state.campaign
            state.copy(
                screen = AppScreen.CAMPAIGN_MAP,
                activeSettlementId = null,
                pendingBriefing = null,
                activeTournament = null,
                lastBattleResult = null,
                campaign = camp?.copy(isPaused = true)
            )
        }
    }

    fun openPartyAndClan(tabIndex: Int = 0) {
        SoundManager.playTabSwitch()
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            state.copy(
                screen = AppScreen.PARTY_AND_CLAN,
                initialRosterTab = tabIndex,
                campaign = camp.copy(isPaused = true)
            )
        }
    }

    // ---- Settlement Actions ----

    fun buyTradeGood(settlementId: String, good: TradeGoodId, qty: Int = 1) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val sIdx = camp.settlements.indexOfFirst { it.id == settlementId }
            if (sIdx < 0) return@update state
            val s = camp.settlements[sIdx]
            val entry = s.market[good.name] ?: return@update state
            val rel = camp.clan.relationWithFactions[s.factionId] ?: 0
            val unitPrice = EconomyEngine.calculateBuyPrice(entry, camp.hero.trade, camp.hero.culture, rel)
            val actualQty = minOf(qty, entry.stock, camp.playerGold / unitPrice.coerceAtLeast(1))
            if (actualQty <= 0) {
                return@update state.copy(statusMessage = "Not enough Denars or stock!")
            }

            SoundManager.playCoins()
            val updatedMarket = s.market.toMutableMap()
            updatedMarket[good.name] = entry.copy(stock = entry.stock - actualQty)
            val updatedSettlement = EconomyEngine.recalculateMarketPrices(s.copy(market = updatedMarket))
            val nextSettlements = camp.settlements.toMutableList().also { it[sIdx] = updatedSettlement }

            val nextGoods = camp.inventoryGoods.toMutableMap()
            nextGoods[good.name] = (nextGoods[good.name] ?: 0) + actualQty

            state.copy(
                campaign = camp.copy(
                    playerGold = camp.playerGold - actualQty * unitPrice,
                    inventoryGoods = nextGoods,
                    settlements = nextSettlements
                )
            )
        }
    }

    fun sellTradeGood(settlementId: String, good: TradeGoodId, qty: Int = 1) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val sIdx = camp.settlements.indexOfFirst { it.id == settlementId }
            if (sIdx < 0) return@update state
            val s = camp.settlements[sIdx]
            val entry = s.market[good.name] ?: return@update state
            val owned = campaignOwned(camp, good)
            val actualQty = minOf(qty, owned)
            if (actualQty <= 0) return@update state

            SoundManager.playCoins()
            val rel = camp.clan.relationWithFactions[s.factionId] ?: 0
            val unitPrice = EconomyEngine.calculateSellPrice(entry, camp.hero.trade, camp.hero.culture, rel)

            val updatedMarket = s.market.toMutableMap()
            updatedMarket[good.name] = entry.copy(stock = entry.stock + actualQty)
            val updatedSettlement = EconomyEngine.recalculateMarketPrices(s.copy(market = updatedMarket))
            val nextSettlements = camp.settlements.toMutableList().also { it[sIdx] = updatedSettlement }

            val nextGoods = camp.inventoryGoods.toMutableMap()
            val left = owned - actualQty
            if (left <= 0) nextGoods.remove(good.name) else nextGoods[good.name] = left

            var bonusGold = 0
            var bonusRenown = 0
            val nextQuests = camp.activeQuests.mapNotNull { q ->
                if (q.type == QuestType.DELIVER_GRAIN && q.giverSettlementId == settlementId && good.name == q.targetFactionOrGoodId) {
                    val newProg = q.progress + actualQty
                    if (newProg >= q.targetCount) {
                        bonusGold += q.rewardGold
                        bonusRenown += q.rewardRenown
                        null
                    } else q.copy(progress = newProg)
                } else q
            }

            state.copy(
                campaign = camp.copy(
                    playerGold = camp.playerGold + actualQty * unitPrice + bonusGold,
                    inventoryGoods = nextGoods,
                    settlements = nextSettlements,
                    activeQuests = nextQuests,
                    hero = camp.hero.copy(fame = camp.hero.fame + bonusRenown),
                    clan = camp.clan.copy(renown = camp.clan.renown + bonusRenown)
                ),
                statusMessage = if (bonusGold > 0) "Quest completed! +$bonusGold Denars, +$bonusRenown Fame!" else null
            )
        }
    }

    private fun campaignOwned(camp: CampaignState, good: TradeGoodId): Int =
        camp.inventoryGoods[good.name] ?: 0

    fun buyAndEquipItem(itemId: String) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val item = WorldCatalog.equipmentCatalog[itemId] ?: return@update state
            if (itemId in camp.ownedEquipmentIds) {
                return@update state.copy(campaign = equipOwnedItem(camp, item))
            }
            if (camp.playerGold < item.price) {
                return@update state.copy(statusMessage = "Need ${item.price} Denars for ${item.name}.")
            }
            SoundManager.playCoins()
            val updated = equipOwnedItem(
                camp.copy(
                    playerGold = camp.playerGold - item.price,
                    ownedEquipmentIds = camp.ownedEquipmentIds + itemId
                ),
                item
            )
            state.copy(campaign = updated, statusMessage = "Equipped ${item.name}!")
        }
    }

    private fun equipOwnedItem(camp: CampaignState, item: EquipmentItem): CampaignState {
        val h = camp.hero
        val nextHero = when (item.slot) {
            EquipmentSlot.WEAPON -> h.copy(weaponId = item.id)
            EquipmentSlot.ARMOR -> h.copy(armorId = item.id)
            EquipmentSlot.SHIELD -> h.copy(shieldId = item.id)
            EquipmentSlot.MOUNT -> h.copy(mountId = item.id)
        }
        return camp.copy(hero = nextHero)
    }

    fun recruitTroop(settlementId: String, troopId: String, fromMercenaries: Boolean = false) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val troop = WorldCatalog.troops[troopId] ?: return@update state
            val currentSize = CampaignEngine.totalPartySize(camp.playerTroops)
            val limit = CampaignEngine.calculatePartyLimit(camp)
            if (currentSize >= limit) {
                return@update state.copy(statusMessage = "Party is at max capacity ($limit)!")
            }
            if (camp.playerGold < troop.recruitCost) {
                return@update state.copy(statusMessage = "Need ${troop.recruitCost} Denars to recruit ${troop.name}.")
            }
            val sIdx = camp.settlements.indexOfFirst { it.id == settlementId }
            if (sIdx < 0) return@update state
            val s = camp.settlements[sIdx]

            val updatedSettlement = if (fromMercenaries) {
                val mercs = s.tavernMercenaries.mapNotNull { st ->
                    if (st.troopId == troopId && st.healthyCount > 0) {
                        if (st.healthyCount - 1 <= 0) null else st.copy(healthyCount = st.healthyCount - 1)
                    } else st
                }
                s.copy(tavernMercenaries = mercs)
            } else {
                val pool = s.recruitPool.toMutableMap()
                val avail = pool[troopId] ?: 0
                if (avail <= 0) return@update state
                pool[troopId] = avail - 1
                s.copy(recruitPool = pool)
            }

            SoundManager.playOrderDrum()
            val nextSettlements = camp.settlements.toMutableList().also { it[sIdx] = updatedSettlement }
            val troopMap = camp.playerTroops.associateBy { it.troopId }.toMutableMap()
            val ex = troopMap[troopId]
            troopMap[troopId] = if (ex != null) ex.copy(healthyCount = ex.healthyCount + 1) else PartyTroopStack(troopId, 1)

            state.copy(
                campaign = camp.copy(
                    playerGold = camp.playerGold - troop.recruitCost,
                    playerTroops = troopMap.values.toList(),
                    settlements = nextSettlements
                )
            )
        }
    }

    fun hireCompanion(settlementId: String, companionId: String) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val comp = WorldCatalog.findCommander(camp, companionId) ?: return@update state
            if (companionId in camp.clan.companionIds) {
                return@update state.copy(statusMessage = "${comp.name} is already under your banner.")
            }
            val maxCompanions = CampaignEngine.maxCompanionLimit(camp)
            if (camp.clan.companionIds.size >= maxCompanions) {
                return@update state.copy(statusMessage = "Current limit is $maxCompanions commander(s). Raise Clan Tier or Charisma!")
            }
            val isLocal = comp.homeTownId == settlementId ||
                camp.settlements.firstOrNull { it.id == settlementId }?.tavernCompanionIds?.contains(companionId) == true
            val cost = if (isLocal) comp.hireCost else comp.hireCost + 120
            if (camp.playerGold < cost) {
                return@update state.copy(statusMessage = "Need $cost Denars to hire ${comp.name}.")
            }
            SoundManager.playCoins()
            val nextSettlements = camp.settlements.map { s ->
                s.copy(tavernCompanionIds = s.tavernCompanionIds - companionId)
            }
            state.copy(
                campaign = camp.copy(
                    playerGold = camp.playerGold - cost,
                    settlements = nextSettlements,
                    clan = camp.clan.copy(companionIds = camp.clan.companionIds + companionId)
                ),
                statusMessage = "${comp.name} ${comp.epithet} joined as an NPC Commander!"
            )
        }
    }

    fun ransomAllPrisoners() {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            if (camp.playerPrisoners.isEmpty()) return@update state
            SoundManager.playCoins()
            val chaMult = 1f + camp.hero.charisma * 0.04f
            val ransom = (camp.playerPrisoners.sumOf { p ->
                val tier = WorldCatalog.troops[p.troopId]?.tier ?: 1
                p.count * (18 + tier * 16)
            } * chaMult).roundToInt()
            state.copy(
                campaign = camp.copy(
                    playerGold = camp.playerGold + ransom,
                    playerPrisoners = emptyList()
                ),
                statusMessage = "Ransomed prisoners for +$ransom Denars."
            )
        }
    }

    fun recruitPrisoner(troopId: String) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            if (CampaignEngine.totalPartySize(camp.playerTroops) >= CampaignEngine.calculatePartyLimit(camp)) {
                return@update state.copy(statusMessage = "Party capacity full!")
            }
            camp.playerPrisoners.firstOrNull { it.troopId == troopId } ?: return@update state
            val nextPrisoners = camp.playerPrisoners.mapNotNull {
                if (it.troopId == troopId) {
                    if (it.count - 1 <= 0) null else it.copy(count = it.count - 1)
                } else it
            }
            val troopMap = camp.playerTroops.associateBy { it.troopId }.toMutableMap()
            val ex = troopMap[troopId]
            troopMap[troopId] = if (ex != null) ex.copy(healthyCount = ex.healthyCount + 1) else PartyTroopStack(troopId, 1)

            state.copy(
                campaign = camp.copy(
                    playerTroops = troopMap.values.toList(),
                    playerPrisoners = nextPrisoners,
                    playerMorale = (camp.playerMorale - 2).coerceAtLeast(10)
                ),
                statusMessage = "Recruited prisoner into your ranks."
            )
        }
    }

    fun buyWorkshop(settlementId: String, type: WorkshopType) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val s = camp.settlements.firstOrNull { it.id == settlementId } ?: return@update state
            val maxWorkshops = 1 + camp.clan.tier
            if (camp.clan.workshops.size >= maxWorkshops) {
                return@update state.copy(statusMessage = "Max $maxWorkshops workshop(s) at Clan Tier ${camp.clan.tier}.")
            }
            if (camp.playerGold < type.cost) {
                return@update state.copy(statusMessage = "Need ${type.cost} Denars to open a ${type.label}.")
            }
            SoundManager.playCoins()
            val ws = Workshop(
                id = "ws_${UUID.randomUUID().toString().take(6)}",
                type = type,
                townId = s.id,
                townName = s.name,
                dailyProfit = type.baseDailyProfit + (s.prosperity / 180)
            )
            state.copy(
                campaign = camp.copy(
                    playerGold = camp.playerGold - type.cost,
                    clan = camp.clan.copy(workshops = camp.clan.workshops + ws)
                ),
                statusMessage = "Opened ${type.label} in ${s.name} (+${ws.dailyProfit} Denars/day)!"
            )
        }
    }

    fun acceptTownQuest(settlementId: String) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val s = camp.settlements.firstOrNull { it.id == settlementId } ?: return@update state
            if (camp.activeQuests.any { it.giverSettlementId == settlementId }) {
                return@update state.copy(statusMessage = "You already have an active contract from ${s.name}.")
            }
            val quest = if (Random.nextBoolean()) {
                ActiveQuest(
                    id = "q_${UUID.randomUUID().toString().take(6)}",
                    type = QuestType.HUNT_BANDITS,
                    title = "Clear Raiders near ${s.name}",
                    description = "Defeat 2 bandit or looter bands threatening local trade.",
                    giverSettlementId = s.id,
                    giverSettlementName = s.name,
                    targetFactionOrGoodId = "bandit",
                    targetCount = 2,
                    rewardGold = 650,
                    rewardRenown = 14,
                    expiresDay = camp.day + 20
                )
            } else {
                ActiveQuest(
                    id = "q_${UUID.randomUUID().toString().take(6)}",
                    type = QuestType.DELIVER_GRAIN,
                    title = "Grain Shipment for ${s.name}",
                    description = "Sell 8 units of Grain at ${s.name}'s market.",
                    giverSettlementId = s.id,
                    giverSettlementName = s.name,
                    targetFactionOrGoodId = TradeGoodId.GRAIN.name,
                    targetCount = 8,
                    rewardGold = 480,
                    rewardRenown = 10,
                    expiresDay = camp.day + 16
                )
            }
            state.copy(
                campaign = camp.copy(activeQuests = camp.activeQuests + quest),
                statusMessage = "Accepted contract: ${quest.title}"
            )
        }
    }

    fun claimQuestReward(questId: String) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val q = camp.activeQuests.firstOrNull { it.id == questId && it.progress >= it.targetCount } ?: return@update state
            SoundManager.playCoins()
            state.copy(
                campaign = camp.copy(
                    playerGold = camp.playerGold + q.rewardGold,
                    hero = camp.hero.copy(fame = camp.hero.fame + q.rewardRenown),
                    clan = camp.clan.copy(renown = camp.clan.renown + q.rewardRenown),
                    activeQuests = camp.activeQuests - q
                ),
                statusMessage = "Contract fulfilled! +${q.rewardGold} Denars & +${q.rewardRenown} Fame."
            )
        }
    }

    // ---- Troop Promotion & Hero Skill Allocation ----

    fun promoteTroop(fromId: String, toId: String, count: Int = 1) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            SoundManager.playOrderDrum()
            state.copy(campaign = CampaignEngine.promoteTroop(camp, fromId, toId, count))
        }
    }

    fun upgradeHeroSkill(skillKey: String) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val h = camp.hero
            if (h.skillPoints <= 0) return@update state
            val nextHero = when (skillKey) {
                "leadership" -> h.copy(leadership = h.leadership + 1, skillPoints = h.skillPoints - 1)
                "tactics" -> h.copy(tactics = h.tactics + 1, skillPoints = h.skillPoints - 1)
                "steward" -> h.copy(steward = h.steward + 1, skillPoints = h.skillPoints - 1)
                "trade" -> h.copy(trade = h.trade + 1, skillPoints = h.skillPoints - 1)
                "medicine" -> h.copy(medicine = h.medicine + 1, skillPoints = h.skillPoints - 1)
                "prowess" -> h.copy(prowess = h.prowess + 1, skillPoints = h.skillPoints - 1)
                "charisma" -> h.copy(charisma = h.charisma + 1, skillPoints = h.skillPoints - 1)
                else -> h
            }
            state.copy(campaign = camp.copy(hero = nextHero))
        }
    }

    // ---- Serious Diplomacy & Kingdom Management ----

    fun joinFactionAsMercenary(factionId: String) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val fac = camp.factions.firstOrNull { it.id == factionId } ?: return@update state
            SoundManager.playWarHorn()
            state.copy(
                campaign = camp.copy(
                    clan = camp.clan.copy(
                        allegianceType = AllegianceType.MERCENARY,
                        allegianceFactionId = fac.id
                    ),
                    chronicle = listOf(
                        CampaignLogEntry(camp.day, "${camp.clan.clanName} signed a mercenary banner with ${fac.name}.", LogCategory.POLITICS)
                    ) + camp.chronicle
                ),
                statusMessage = "Sworn as Mercenary Captain for ${fac.name}!"
            )
        }
    }

    fun swearVassalage(factionId: String) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            if (camp.clan.tier < 1 && camp.hero.fame < 60) {
                return@update state.copy(statusMessage = "Reach Clan Tier 1 or 60 Fame to swear Vassalage!")
            }
            val fac = camp.factions.firstOrNull { it.id == factionId } ?: return@update state
            SoundManager.playWarHorn()
            state.copy(
                campaign = camp.copy(
                    clan = camp.clan.copy(
                        allegianceType = AllegianceType.VASSAL,
                        allegianceFactionId = fac.id,
                        influence = camp.clan.influence + 25
                    ),
                    chronicle = listOf(
                        CampaignLogEntry(camp.day, "${camp.hero.name} swore fealty to ${fac.rulerName} of ${fac.name}.", LogCategory.POLITICS)
                    ) + camp.chronicle
                ),
                statusMessage = "You are now a Vassal of ${fac.name}!"
            )
        }
    }

    fun declareIndependenceOrFoundKingdom() {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            if (camp.clan.tier < 2 && camp.settlements.none { it.ownedByPlayer } && camp.hero.fame < 120) {
                return@update state.copy(statusMessage = "Reach Clan Tier 2, 120 Fame, or hold a Fief to proclaim your Kingdom!")
            }
            val playerKingdomId = "player_kingdom"
            val existing = camp.factions.any { it.id == playerKingdomId }
            val nextFactions = if (!existing) {
                camp.factions + Faction(
                    id = playerKingdomId,
                    name = "Kingdom of ${camp.hero.name}",
                    culture = camp.hero.culture,
                    colorHex = camp.hero.bannerColorHex,
                    rulerName = camp.hero.name,
                    sigil = camp.hero.sigil,
                    treasury = camp.playerGold
                )
            } else camp.factions

            SoundManager.playVictoryFanfare()
            state.copy(
                campaign = camp.copy(
                    factions = nextFactions,
                    hero = camp.hero.copy(fame = camp.hero.fame + 25),
                    clan = camp.clan.copy(
                        allegianceType = AllegianceType.RULER,
                        allegianceFactionId = playerKingdomId,
                        influence = camp.clan.influence + 35
                    ),
                    chronicle = listOf(
                        CampaignLogEntry(camp.day, "A new Sovereign Kingdom rises: Kingdom of ${camp.hero.name}!", LogCategory.POLITICS)
                    ) + camp.chronicle
                ),
                statusMessage = "Proclaimed the Kingdom of ${camp.hero.name}!"
            )
        }
    }

    fun sendDiplomaticGift(targetFactionId: String, goldAmount: Int) {
        applyDiplomacyOutcome { DiplomacyEngine.sendGift(it, targetFactionId, goldAmount) }
    }

    fun declareWarOnFaction(targetFactionId: String) {
        applyDiplomacyOutcome {
            val out = DiplomacyEngine.declareWar(it, targetFactionId)
            if (out.success) SoundManager.playWarHorn()
            out
        }
    }

    fun proposePeaceWithFaction(targetFactionId: String) {
        applyDiplomacyOutcome {
            val out = DiplomacyEngine.proposePeace(it, targetFactionId)
            if (out.success) SoundManager.playCoins()
            out
        }
    }

    fun proposeTreatyWithFaction(targetFactionId: String, stance: DiplomaticStance) {
        applyDiplomacyOutcome {
            val out = DiplomacyEngine.proposeTreaty(it, targetFactionId, stance)
            if (out.success) SoundManager.playOrderDrum()
            out
        }
    }

    fun recruitRivalNoble(sourceFactionId: String) {
        applyDiplomacyOutcome {
            val out = DiplomacyEngine.recruitRivalNoble(it, sourceFactionId)
            if (out.success) SoundManager.playVictoryFanfare()
            out
        }
    }

    fun toggleKingdomPolicy(policy: KingdomPolicy) {
        applyDiplomacyOutcome {
            val out = DiplomacyEngine.toggleKingdomPolicy(it, policy)
            if (out.success) SoundManager.playOrderDrum()
            out
        }
    }

    fun assembleRoyalArmy() {
        applyDiplomacyOutcome {
            val out = DiplomacyEngine.assembleRoyalArmy(it)
            if (out.success) SoundManager.playWarHorn()
            out
        }
    }

    private fun applyDiplomacyOutcome(block: (CampaignState) -> DiplomacyEngine.DiplomacyOutcome) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val outcome = block(camp)
            state.copy(
                campaign = outcome.state,
                statusMessage = outcome.message
            )
        }
    }

    // ---- NPC Commanders & Captured Lords (Bannerlord Strategic Depth) ----

    fun assignFormationCaptain(companionId: String, formation: TroopFormation?) {
        SoundManager.playOrderDrum()
        applyCommanderOutcome { CommanderAndPrisonerEngine.assignFormationCaptain(it, companionId, formation) }
    }

    fun dispatchCommanderParty(companionId: String) {
        SoundManager.playWarHorn()
        applyCommanderOutcome { CommanderAndPrisonerEngine.dispatchCommanderParty(it, companionId) }
    }

    fun recallCommanderParty(companionId: String) {
        SoundManager.playMapMarch()
        applyCommanderOutcome { CommanderAndPrisonerEngine.recallCommanderParty(it, companionId) }
    }

    fun ransomCapturedLord(lordId: String) {
        SoundManager.playCoins()
        applyCommanderOutcome { CommanderAndPrisonerEngine.ransomCapturedLord(it, lordId) }
    }

    fun releaseCapturedLord(lordId: String) {
        SoundManager.playVictoryFanfare()
        applyCommanderOutcome { CommanderAndPrisonerEngine.releaseCapturedLord(it, lordId) }
    }

    fun persuadeCapturedLord(lordId: String) {
        applyCommanderOutcome {
            val out = CommanderAndPrisonerEngine.persuadeCapturedLord(it, lordId)
            if (out.success) SoundManager.playVictoryFanfare() else SoundManager.playUiClick()
            out
        }
    }

    fun executeCapturedLord(lordId: String) {
        SoundManager.playDefeatToll()
        applyCommanderOutcome { CommanderAndPrisonerEngine.executeCapturedLord(it, lordId) }
    }

    private fun applyCommanderOutcome(block: (CampaignState) -> CommanderAndPrisonerEngine.ActionOutcome) {
        _uiState.update { state ->
            val camp = state.campaign ?: return@update state
            val outcome = block(camp)
            state.copy(
                campaign = outcome.state,
                statusMessage = outcome.message
            )
        }
    }

    // ---- Bannerlord Multi-Round Arena Tournaments ----

    fun openTournamentLobby(settlementId: String) {
        val camp = _uiState.value.campaign ?: return
        val town = camp.settlements.firstOrNull { it.id == settlementId } ?: return
        val prizes = listOf("ar_noble_plate", "wp_imperial_lance", "mt_royal_destrier", "wp_highland_bow", "ar_lamellar")
        val prizeId = prizes.random()
        val session = TournamentSession(
            townId = town.id,
            townName = town.name,
            round = 1,
            loadout = TournamentLoadout.entries.random(),
            prizeItemId = prizeId,
            prizeGold = 1200 + camp.hero.fame / 3,
            prizeFame = 24
        )
        _uiState.update {
            it.copy(
                screen = AppScreen.TOURNAMENT,
                activeTournament = session,
                campaign = camp.copy(isPaused = true)
            )
        }
    }

    fun setTournamentBet(amount: Int) {
        _uiState.update { state ->
            val session = state.activeTournament ?: return@update state
            val camp = state.campaign ?: return@update state
            val clamped = amount.coerceIn(0, camp.playerGold)
            state.copy(activeTournament = session.copy(currentBet = clamped))
        }
    }

    fun startTournamentRound() {
        val st = _uiState.value
        val camp = st.campaign ?: return
        val session = st.activeTournament ?: return
        if (camp.playerGold < session.currentBet) {
            _uiState.update { it.copy(statusMessage = "Not enough Denars for that wager!") }
            return
        }
        SoundManager.playWarHorn()
        SoundManager.setMusicMode(MusicMode.BATTLE)
        val updatedCamp = camp.copy(playerGold = camp.playerGold - session.currentBet)
        val battle = BattleEngine.createTournamentRoundBattle(updatedCamp, session)
        _uiState.update {
            it.copy(
                screen = AppScreen.BATTLE,
                campaign = updatedCamp,
                activeTournament = session.copy(awaitingRoundStart = false),
                activeBattle = battle,
                lastBattleResult = null
            )
        }
        startBattleLoop()
    }

    fun exitTournamentLobby() {
        SoundManager.playUiClick()
        val session = _uiState.value.activeTournament
        _uiState.update {
            it.copy(
                screen = if (session != null) AppScreen.SETTLEMENT else AppScreen.CAMPAIGN_MAP,
                activeSettlementId = session?.townId,
                activeTournament = null
            )
        }
    }

    // ---- Battles & Sieges ----

    fun startSiegeAssault(settlementId: String) {
        val camp = _uiState.value.campaign ?: return
        val s = camp.settlements.firstOrNull { it.id == settlementId } ?: return
        val briefing = BattleBriefing(
            battleType = BattleType.SIEGE_ASSAULT,
            enemyName = "Garrison of ${s.name}",
            enemyPartyId = null,
            settlementId = s.id,
            enemyFactionId = s.factionId,
            enemyTroops = s.garrison,
            enemyTotalPower = (CampaignEngine.calculatePartyPower(s.garrison) * 1.15f).toInt(),
            playerTotalPower = CampaignEngine.calculatePartyPower(camp.playerTroops) + CampaignEngine.calculateHeroPower(camp.hero),
            canRetreat = true
        )
        _uiState.update {
            it.copy(
                screen = AppScreen.CAMPAIGN_MAP,
                activeSettlementId = null,
                pendingBriefing = briefing
            )
        }
    }

    fun engageSelectedWorldParty(partyId: String) {
        raidOrAttackParty(partyId)
    }

    fun raidOrAttackParty(partyId: String) {
        val camp = _uiState.value.campaign ?: return
        val p = camp.worldParties.firstOrNull { it.id == partyId } ?: return
        val dist = hypot(p.x - camp.playerX, p.y - camp.playerY)
        if (dist > 95f) {
            SoundManager.playMapMarch()
            pendingPartyIntent = "RAID"
            pendingIntentPartyId = p.id
            val route = CalradiaNavGraph.findLandRoute(camp.playerX, camp.playerY, p.x, p.y)
            _uiState.update {
                it.copy(
                    selectedPartyId = null,
                    campaign = camp.copy(
                        targetX = p.x,
                        targetY = p.y,
                        targetWaypoints = route,
                        targetPartyId = p.id,
                        targetSettlementId = null,
                        waitingInSettlementId = null,
                        isPaused = false
                    ),
                    statusMessage = "Marching to intercept & engage ${p.name}..."
                )
            }
            return
        }
        SoundManager.playWarHorn()
        val hostile = CampaignEngine.isHostileToFaction(camp, p.factionId)
        val updatedCamp = if (!hostile && p.factionId != null) {
            val actDesc = if (p.type == WorldPartyType.CARAVAN) "Raided ${p.name}" else "Attacked ${p.name}"
            CampaignEngine.applyHostileActOnFaction(camp, p.factionId, actDesc)
        } else camp

        val briefing = BattleBriefing(
            battleType = if (p.type == WorldPartyType.BANDIT) BattleType.BANDIT_AMBUSH else BattleType.FIELD_BATTLE,
            enemyName = p.name,
            enemyPartyId = p.id,
            settlementId = null,
            enemyFactionId = p.factionId,
            enemyTroops = p.troops,
            enemyTotalPower = CampaignEngine.calculatePartyPower(p.troops),
            playerTotalPower = CampaignEngine.calculatePartyPower(updatedCamp.playerTroops) + CampaignEngine.calculateHeroPower(updatedCamp.hero)
        )
        _uiState.update {
            it.copy(
                campaign = updatedCamp.copy(isPaused = true),
                pendingBriefing = briefing,
                selectedPartyId = null
            )
        }
    }

    fun extortCaravan(partyId: String) {
        val camp = _uiState.value.campaign ?: return
        val p = camp.worldParties.firstOrNull { it.id == partyId } ?: return
        val dist = hypot(p.x - camp.playerX, p.y - camp.playerY)
        if (dist > 95f) {
            SoundManager.playMapMarch()
            pendingPartyIntent = "EXTORT"
            pendingIntentPartyId = p.id
            val route = CalradiaNavGraph.findLandRoute(camp.playerX, camp.playerY, p.x, p.y)
            _uiState.update {
                it.copy(
                    selectedPartyId = null,
                    campaign = camp.copy(
                        targetX = p.x,
                        targetY = p.y,
                        targetWaypoints = route,
                        targetPartyId = p.id,
                        targetSettlementId = null,
                        waitingInSettlementId = null,
                        isPaused = false
                    ),
                    statusMessage = "Pursuing ${p.name} to demand a road toll..."
                )
            }
            return
        }
        val outcome = CampaignEngine.extortCaravan(camp, partyId)
        if (outcome.succeeded) {
            SoundManager.playCoins()
        } else {
            SoundManager.playWarHorn()
        }
        _uiState.update {
            it.copy(
                campaign = outcome.state,
                selectedPartyId = null,
                pendingBriefing = outcome.fallbackBriefing,
                statusMessage = outcome.message
            )
        }
    }

    fun launchLiveBattle(briefing: BattleBriefing) {
        val camp = _uiState.value.campaign ?: return
        SoundManager.playWarHorn()
        SoundManager.setMusicMode(MusicMode.BATTLE)
        val battle = BattleEngine.createBattle(camp.copy(isPaused = true), briefing)
        _uiState.update {
            it.copy(
                screen = AppScreen.BATTLE,
                activeSettlementId = null,
                pendingBriefing = null,
                lastBattleResult = null,
                activeBattle = battle,
                campaign = camp.copy(isPaused = true)
            )
        }
        startBattleLoop()
    }

    fun autoResolvePendingBattle() {
        val state = _uiState.value
        val camp = state.campaign ?: return
        val briefing = state.pendingBriefing ?: return
        val result = CampaignEngine.autoResolveBattle(camp, briefing)
        if (result.victory) SoundManager.playVictoryFanfare() else SoundManager.playDefeatToll()
        val updatedCamp = CampaignEngine.applyBattleResult(camp, result)
        _uiState.update {
            it.copy(
                campaign = updatedCamp,
                pendingBriefing = null,
                lastBattleResult = result
            )
        }
        viewModelScope.launch { repository.saveCampaign(updatedCamp) }
    }

    fun dismissBattleResult() {
        SoundManager.playUiClick()
        SoundManager.setMusicMode(MusicMode.CAMPAIGN)
        _uiState.update {
            it.copy(
                screen = AppScreen.CAMPAIGN_MAP,
                activeBattle = null,
                lastBattleResult = null
            )
        }
    }

    // ---- Real-Time 2D Battle Controls ----

    fun updateBattleJoystick(dx: Float, dy: Float) {
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = b.copy(joystickDx = dx, joystickDy = dy))
        }
    }

    fun setBattleBlocking(blocking: Boolean) {
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = b.copy(heroBlocking = blocking))
        }
    }

    fun playerBattleAttack() {
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = BattleEngine.triggerPlayerAttack(b))
        }
    }

    fun playerBattlePowerStrike() {
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = BattleEngine.triggerPlayerPowerStrike(b))
        }
    }

    fun playerBattleRally() {
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = BattleEngine.triggerRallyHorn(b))
        }
    }

    fun selectFormation(selection: FormationSelection) {
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = b.copy(selectedFormation = selection))
        }
    }

    fun issueFormationOrder(order: FormationOrder) {
        SoundManager.playOrderDrum()
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            val updatedOrders = b.orders.toMutableMap()
            when (b.selectedFormation) {
                FormationSelection.ALL -> TroopFormation.entries.forEach { updatedOrders[it] = order }
                FormationSelection.INFANTRY -> updatedOrders[TroopFormation.INFANTRY] = order
                FormationSelection.ARCHERS -> updatedOrders[TroopFormation.ARCHERS] = order
                FormationSelection.CAVALRY -> updatedOrders[TroopFormation.CAVALRY] = order
                FormationSelection.HORSE_ARCHERS -> updatedOrders[TroopFormation.HORSE_ARCHERS] = order
            }
            state.copy(activeBattle = b.copy(orders = updatedOrders))
        }
    }

    fun placeFormationHoldPoint(arenaX: Float, arenaY: Float) {
        SoundManager.playOrderDrum()
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = BattleEngine.deployFormationAt(b, b.selectedFormation, arenaX, arenaY))
        }
    }

    fun applyBattleTacticalPreset(preset: TacticalPreset) {
        SoundManager.playOrderDrum()
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = BattleEngine.applyTacticalPreset(b, preset))
        }
    }

    fun beginBattleDeployment() {
        SoundManager.playWarHorn()
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(
                activeBattle = b.copy(
                    isDeploymentPhase = false,
                    killFeed = (listOf("Armies clash across the field!") + b.killFeed).take(6)
                )
            )
        }
    }

    fun skipBattleDeployment() {
        SoundManager.playUiClick()
        SoundManager.playWarHorn()
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = b.copy(isDeploymentPhase = false))
        }
    }

    fun toggleBattleSpeed() {
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            state.copy(activeBattle = b.copy(battleSpeed = if (b.battleSpeed == 1) 2 else 1))
        }
    }

    fun retreatFromBattle() {
        stopBattleLoop()
        _uiState.update { state ->
            val b = state.activeBattle ?: return@update state
            val camp = state.campaign ?: return@update state
            val tourney = state.activeTournament
            if (b.battleType == BattleType.TOURNAMENT && tourney != null) {
                SoundManager.playDefeatToll()
                return@update state.copy(
                    screen = AppScreen.TOURNAMENT,
                    activeBattle = null,
                    activeTournament = tourney.copy(
                        eliminated = true,
                        roundSummary = "Forfeited in ${tourney.roundTitle}."
                    )
                )
            }
            val finished = b.copy(isFinished = true, playerWon = false)
            val result = BattleEngine.buildResultFromBattle(camp, finished)
            val nextCamp = CampaignEngine.applyBattleResult(camp, result)
            SoundManager.playDefeatToll()
            state.copy(
                campaign = nextCamp,
                activeBattle = finished,
                lastBattleResult = result
            )
        }
    }

    // ---- Simulation Loops ----

    private fun startCampaignLoop() {
        if (campaignLoopJob?.isActive == true) return
        campaignLoopJob = viewModelScope.launch {
            while (true) {
                delay(50L)
                val currentState = _uiState.value
                var camp = currentState.campaign
                if (currentState.screen == AppScreen.CAMPAIGN_MAP && camp != null && !camp.isPaused && currentState.pendingBriefing == null && currentState.lastBattleResult == null) {
                    val joyMag = hypot(mapJoystickDx, mapJoystickDy)
                    if (joyMag > 0.12f) {
                        val (tx, ty) = CalradiaNavGraph.stepLandSafe(camp.playerX, camp.playerY, mapJoystickDx * 65f, mapJoystickDy * 65f)
                        camp = camp.copy(
                            targetX = tx,
                            targetY = ty,
                            targetWaypoints = emptyList()
                        )
                    }
                    val sim = CampaignEngine.stepCampaign(camp, 0.05f)
                    if (sim.state.day > lastAutoSaveDay && sim.state.day % 3 == 0) {
                        lastAutoSaveDay = sim.state.day
                        viewModelScope.launch { repository.saveCampaign(sim.state) }
                    }
                    val arrivedParty = sim.arrivedAtPartyId
                    if (arrivedParty != null && arrivedParty == pendingIntentPartyId) {
                        val intent = pendingPartyIntent
                        pendingPartyIntent = null
                        pendingIntentPartyId = null
                        _uiState.update { it.copy(campaign = sim.state) }
                        if (intent == "RAID") {
                            raidOrAttackParty(arrivedParty)
                        } else if (intent == "EXTORT") {
                            extortCaravan(arrivedParty)
                        }
                    } else {
                        _uiState.update { st ->
                            if (sim.triggeredEncounter != null) {
                                SoundManager.playWarHorn()
                                st.copy(
                                    campaign = sim.state,
                                    pendingBriefing = sim.triggeredEncounter
                                )
                            } else if (sim.arrivedAtSettlementId != null) {
                                SoundManager.playTabSwitch()
                                st.copy(
                                    campaign = sim.state,
                                    screen = AppScreen.SETTLEMENT,
                                    activeSettlementId = sim.arrivedAtSettlementId
                                )
                            } else if (arrivedParty != null) {
                                SoundManager.playUiClick()
                                st.copy(
                                    campaign = sim.state,
                                    selectedPartyId = arrivedParty
                                )
                            } else {
                                st.copy(campaign = sim.state)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun stopCampaignLoop() {
        campaignLoopJob?.cancel()
        campaignLoopJob = null
    }

    private fun startBattleLoop() {
        battleLoopJob?.cancel()
        battleLoopJob = viewModelScope.launch {
            while (true) {
                delay(33L)
                val st = _uiState.value
                val b = st.activeBattle ?: break
                if (b.isFinished) {
                    val camp = st.campaign
                    val tourney = st.activeTournament
                    if (b.battleType == BattleType.TOURNAMENT && tourney != null && camp != null) {
                        handleTournamentRoundEnd(camp, tourney, b.playerWon)
                    } else if (camp != null && st.lastBattleResult == null) {
                        val result = BattleEngine.buildResultFromBattle(camp, b)
                        if (result.victory) SoundManager.playVictoryFanfare() else SoundManager.playDefeatToll()
                        val nextCamp = CampaignEngine.applyBattleResult(camp, result)
                        viewModelScope.launch { repository.saveCampaign(nextCamp) }
                        _uiState.update {
                            it.copy(
                                campaign = nextCamp,
                                lastBattleResult = result
                            )
                        }
                    }
                    break
                }
                if (b.isDeploymentPhase) continue
                val stepped = BattleEngine.stepBattle(b, 0.033f)
                _uiState.update { it.copy(activeBattle = stepped) }
            }
        }
    }

    private fun handleTournamentRoundEnd(camp: CampaignState, session: TournamentSession, won: Boolean) {
        if (won) {
            SoundManager.playVictoryFanfare()
            val payout = (session.currentBet * session.betOddsMultiplier).roundToInt()
            val newBetProfit = session.totalBetProfit + payout - session.currentBet
            SoundManager.setMusicMode(MusicMode.CAMPAIGN)
            if (session.round >= session.maxRounds) {
                // Crowned Tournament Champion!
                val alreadyOwned = session.prizeItemId in camp.ownedEquipmentIds
                val totalGoldReward = session.prizeGold + payout + (if (alreadyOwned) 650 else 0)
                val nextOwned = if (alreadyOwned) camp.ownedEquipmentIds else camp.ownedEquipmentIds + session.prizeItemId
                val nextHero = camp.hero.copy(
                    fame = camp.hero.fame + session.prizeFame,
                    tournamentWins = camp.hero.tournamentWins + 1,
                    xp = camp.hero.xp + 90
                )
                val nextRenown = camp.clan.renown + session.prizeFame
                var nextTier = camp.clan.tier
                while (nextTier < 6 && nextRenown >= CampaignEngine.renownForNextClanTier(nextTier)) {
                    nextTier++
                }
                val log = CampaignLogEntry(camp.day, "${camp.hero.name} won the ${session.townName} Grand Tournament!", LogCategory.CLAN)
                val nextCamp = camp.copy(
                    playerGold = camp.playerGold + totalGoldReward,
                    hero = nextHero,
                    ownedEquipmentIds = nextOwned,
                    clan = camp.clan.copy(renown = nextRenown, tier = nextTier, influence = camp.clan.influence + 10),
                    chronicle = (listOf(log) + camp.chronicle).take(40)
                )
                viewModelScope.launch { repository.saveCampaign(nextCamp) }
                _uiState.update {
                    it.copy(
                        screen = AppScreen.TOURNAMENT,
                        campaign = nextCamp,
                        activeBattle = null,
                        activeTournament = session.copy(
                            champion = true,
                            awaitingRoundStart = false,
                            totalBetProfit = newBetProfit,
                            roundSummary = "Victory! Earned ${payout}g wager payout + ${session.prizeGold}g purse!"
                        )
                    )
                }
            } else {
                val nextCamp = camp.copy(
                    playerGold = camp.playerGold + payout,
                    hero = camp.hero.copy(fame = camp.hero.fame + 4, xp = camp.hero.xp + 35)
                )
                _uiState.update {
                    it.copy(
                        screen = AppScreen.TOURNAMENT,
                        campaign = nextCamp,
                        activeBattle = null,
                        activeTournament = session.copy(
                            round = session.round + 1,
                            currentBet = 0,
                            totalBetProfit = newBetProfit,
                            loadout = TournamentLoadout.entries.random(),
                            awaitingRoundStart = true,
                            roundSummary = "Won ${session.roundTitle}! Payout: +${payout}g, +4 Fame."
                        )
                    )
                }
            }
        } else {
            SoundManager.playDefeatToll()
            SoundManager.setMusicMode(MusicMode.CAMPAIGN)
            val nextCamp = camp.copy(hero = camp.hero.copy(fame = camp.hero.fame + 2, xp = camp.hero.xp + 15))
            _uiState.update {
                it.copy(
                    screen = AppScreen.TOURNAMENT,
                    campaign = nextCamp,
                    activeBattle = null,
                    activeTournament = session.copy(
                        eliminated = true,
                        awaitingRoundStart = false,
                        roundSummary = "Knocked out in ${session.roundTitle}. +2 Fame earned."
                    )
                )
            }
        }
    }

    private fun stopBattleLoop() {
        battleLoopJob?.cancel()
        battleLoopJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopCampaignLoop()
        stopBattleLoop()
    }
}
