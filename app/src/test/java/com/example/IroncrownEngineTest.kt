package com.example

import com.example.data.CalradiaNavGraph
import com.example.data.WorldCatalog
import com.example.engine.BattleEngine
import com.example.engine.CampaignEngine
import com.example.engine.CommanderAndPrisonerEngine
import com.example.engine.DiplomacyEngine
import com.example.engine.EconomyEngine
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class IroncrownEngineTest {

    @Test
    fun initialCampaignAndEconomyWorkCorrectly() {
        val state = WorldCatalog.createInitialCampaign(
            saveId = "test_save",
            campaignName = "Test Chronicle",
            heroName = "Ragnar",
            culture = CultureId.STYRGJA,
            background = HeroBackground.NOBLE_SQUIRE,
            sigil = BannerSigil.AXE,
            bannerColorHex = 0xFF538E9B
        )
        assertTrue(state.settlements.size >= 220)
        assertTrue(state.factions.size == 6)
        val ids = state.settlements.map { it.id }.toSet()
        assertEquals(state.settlements.size, ids.size)
        val villages = state.settlements.filter { it.type == SettlementType.VILLAGE }
        assertTrue(villages.all { it.boundTownId != null && it.boundTownId in ids })
        assertTrue(state.worldParties.isNotEmpty())
        assertTrue(CampaignEngine.totalHealthySize(state.playerTroops) == 16)

        val town = state.settlements.first { it.type == SettlementType.TOWN }
        val grainEntry = town.market[TradeGoodId.GRAIN.name]!!
        val buy = EconomyEngine.calculateBuyPrice(grainEntry, state.hero.trade, state.hero.culture, 0)
        val sell = EconomyEngine.calculateSellPrice(grainEntry, state.hero.trade, state.hero.culture, 0)
        assertTrue(buy >= sell)
    }

    @Test
    fun battleEngineStepsAndProducesValidResult() {
        val state = WorldCatalog.createInitialCampaign(
            saveId = "test_battle",
            campaignName = "Battle Chronicle",
            heroName = "Valen",
            culture = CultureId.VLANDIR,
            background = HeroBackground.NOBLE_SQUIRE,
            sigil = BannerSigil.LION,
            bannerColorHex = 0xFFB23A36
        )
        val bandits = state.worldParties.first { it.type == WorldPartyType.BANDIT }
        val briefing = BattleBriefing(
            battleType = BattleType.BANDIT_AMBUSH,
            enemyName = bandits.name,
            enemyPartyId = bandits.id,
            settlementId = null,
            enemyFactionId = null,
            enemyTroops = bandits.troops,
            enemyTotalPower = CampaignEngine.calculatePartyPower(bandits.troops),
            playerTotalPower = CampaignEngine.calculatePartyPower(state.playerTroops)
        )

        var battle = BattleEngine.createBattle(state, briefing)
        assertTrue(battle.isDeploymentPhase)
        assertTrue(battle.playerAliveCount > 0)
        assertTrue(battle.enemyAliveCount > 0)

        // While in deployment phase, simulation stays paused and presets/repositioning work
        val presetBattle = BattleEngine.applyTacticalPreset(battle, TacticalPreset.HORSE_ARCHER_FLANK)
        assertEquals(FormationOrder.FLANK_RIGHT, presetBattle.orders[TroopFormation.HORSE_ARCHERS])
        assertEquals(FormationOrder.FLANK_LEFT, presetBattle.orders[TroopFormation.CAVALRY])
        val positioned = BattleEngine.deployFormationAt(presetBattle, FormationSelection.INFANTRY, 820f, 640f)
        assertEquals(820f, positioned.holdPoints[TroopFormation.INFANTRY]?.first ?: 0f, 0.1f)
        assertEquals(0f, BattleEngine.stepBattle(positioned, 0.033f).elapsedSeconds, 0.001f)

        // Begin live battle after deployment
        battle = positioned.copy(isDeploymentPhase = false)
        battle = BattleEngine.triggerRallyHorn(battle)
        battle = BattleEngine.triggerPlayerAttack(battle)
        repeat(60) {
            battle = BattleEngine.stepBattle(battle, 0.033f)
        }
        assertTrue(battle.elapsedSeconds > 1.5f)

        val result = BattleEngine.buildResultFromBattle(state, battle.copy(isFinished = true, playerWon = true))
        val updated = CampaignEngine.applyBattleResult(state, result)
        assertTrue(updated.playerGold >= state.playerGold)
        assertTrue(updated.clan.renown >= state.clan.renown)
    }

    @Test
    fun diplomacyAndFameCharismaWorkCorrectly() {
        val base = WorldCatalog.createInitialCampaign(
            saveId = "test_diplo",
            campaignName = "Diplomacy Chronicle",
            heroName = "Aurelia",
            culture = CultureId.EMPIRE,
            background = HeroBackground.MERCHANT_CARAVANER,
            sigil = BannerSigil.CROWN,
            bannerColorHex = 0xFF7B2CBF
        )
        val targetFac = base.factions.first { it.id != "empire" }
        val giftOut = DiplomacyEngine.sendGift(base, targetFac.id, 300)
        assertTrue(giftOut.success)
        assertEquals(base.playerGold - 300, giftOut.state.playerGold)
        assertTrue((giftOut.state.clan.relationWithFactions[targetFac.id] ?: 0) > 0)
        assertTrue(giftOut.state.hero.fame > base.hero.fame)

        // Proclaim kingdom & enact policy & declare war
        val sovereign = giftOut.state.copy(
            factions = giftOut.state.factions + Faction(
                id = "player_kingdom",
                name = "Kingdom of Aurelia",
                culture = CultureId.EMPIRE,
                colorHex = 0xFF7B2CBF,
                rulerName = "Aurelia",
                sigil = BannerSigil.CROWN,
                treasury = 5000
            ),
            clan = giftOut.state.clan.copy(
                allegianceType = AllegianceType.RULER,
                allegianceFactionId = "player_kingdom",
                influence = 100
            )
        )
        val policyOut = DiplomacyEngine.toggleKingdomPolicy(sovereign, KingdomPolicy.FEUDAL_LEVIES)
        assertTrue(policyOut.success)
        assertTrue(CampaignEngine.calculatePartyLimit(policyOut.state) > CampaignEngine.calculatePartyLimit(sovereign))

        val warOut = DiplomacyEngine.declareWar(policyOut.state, targetFac.id)
        assertTrue(warOut.success)
        assertEquals(DiplomaticStance.WAR, DiplomacyEngine.getStance(warOut.state, "player_kingdom", targetFac.id))

        assertEquals("Unknown Wanderer", CampaignEngine.fameRankTitle(10))
        assertEquals("Living Sovereign", CampaignEngine.fameRankTitle(1300))
    }

    @Test
    fun tournamentRoundsScaleProperly() {
        val state = WorldCatalog.createInitialCampaign(
            saveId = "test_tourney",
            campaignName = "Arena Chronicle",
            heroName = "Cael",
            culture = CultureId.BATTANIA,
            background = HeroBackground.STEPPE_OUTRIDER,
            sigil = BannerSigil.STAG,
            bannerColorHex = 0xFF2D6A4F
        )
        val r1 = BattleEngine.createTournamentRoundBattle(
            state,
            TournamentSession(townId = "t1", townName = "Ocs Hall", round = 1, loadout = TournamentLoadout.SWORD_AND_SHIELD)
        )
        assertEquals(2, r1.playerAliveCount)
        assertEquals(4, r1.enemyAliveCount)

        val r3 = BattleEngine.createTournamentRoundBattle(
            state,
            TournamentSession(townId = "t1", townName = "Ocs Hall", round = 3, loadout = TournamentLoadout.DANE_GREATAXE)
        )
        assertEquals(1, r3.playerAliveCount)
        assertEquals(1, r3.enemyAliveCount)
    }

    @Test
    fun mapMovementAndCaravanInteractionsWorkCorrectly() {
        val state = WorldCatalog.createInitialCampaign(
            saveId = "test_map",
            campaignName = "Map Chronicle",
            heroName = "Bryn",
            culture = CultureId.VLANDIR,
            background = HeroBackground.NOBLE_SQUIRE,
            sigil = BannerSigil.LION,
            bannerColorHex = 0xFFB23A36
        )
        val marching = state.copy(
            isPaused = false,
            targetX = state.playerX + 180f,
            targetY = state.playerY + 120f
        )
        val stepped = CampaignEngine.stepCampaign(marching, 0.2f).state
        assertTrue(stepped.playerX > state.playerX)
        assertTrue(stepped.playerY > state.playerY)

        val caravan = state.worldParties.first { it.type == WorldPartyType.CARAVAN }
        val hostile = CampaignEngine.applyHostileActOnFaction(state, caravan.factionId, "Raided ${caravan.name}")
        assertTrue((hostile.clan.relationWithFactions[caravan.factionId] ?: 0) < 0)
    }

    @Test
    fun landNavigationAndBridgesAvoidOpenSea() {
        // Perassic Sea center should NOT be walkable
        assertFalse(CalradiaNavGraph.isWalkableLand(1600f, 1575f))

        // Ortysia-Quyaz Causeway midpoint MUST be walkable
        val quyazBridge = CalradiaNavGraph.bridges.first { it.id == "br_quyaz_strait" }
        val midX = (quyazBridge.x1 + quyazBridge.x2) / 2f
        val midY = (quyazBridge.y1 + quyazBridge.y2) / 2f
        assertTrue(CalradiaNavGraph.isWalkableLand(midX, midY))

        // Route between Ortysia and Quyaz must stay on land/bridges (crossing via bridge)
        val route = CalradiaNavGraph.findLandRoute(1075f, 1405f, 1145f, 1815f)
        assertTrue(route.size >= 3)
        assertTrue(route.all { wp -> CalradiaNavGraph.isWalkableLand(wp.x, wp.y) })
    }

    @Test
    fun commandersDispatchRecallCaptainAndPrisonerRansomExecuteWork() {
        val base = WorldCatalog.createInitialCampaign(
            saveId = "test_cmd",
            campaignName = "Warlord Chronicle",
            heroName = "Kaelen",
            culture = CultureId.EMPIRE,
            background = HeroBackground.NOBLE_SQUIRE,
            sigil = BannerSigil.CROWN,
            bannerColorHex = 0xFF7B2CBF
        ).copy(
            playerGold = 6000,
            playerTroops = listOf(
                PartyTroopStack("emp_infantry", healthyCount = 16),
                PartyTroopStack("emp_archer", healthyCount = 8)
            )
        )
        val withCmd = base.copy(clan = base.clan.copy(companionIds = listOf("cmp_aldric")))

        // 1. Formation Captain boosts battle stats
        val capOut = CommanderAndPrisonerEngine.assignFormationCaptain(withCmd, "cmp_aldric", TroopFormation.INFANTRY)
        assertTrue(capOut.success)
        assertEquals(TroopFormation.INFANTRY, capOut.state.commanderRoles["cmp_aldric"])

        val bandits = capOut.state.worldParties.first { it.type == WorldPartyType.BANDIT }
        val briefing = BattleBriefing(
            battleType = BattleType.BANDIT_AMBUSH,
            enemyName = bandits.name,
            enemyPartyId = bandits.id,
            settlementId = null,
            enemyFactionId = null,
            enemyTroops = bandits.troops,
            enemyTotalPower = 100,
            playerTotalPower = 200
        )
        val baseBattle = BattleEngine.createBattle(withCmd, briefing)
        val capBattle = BattleEngine.createBattle(capOut.state, briefing)
        val baseInfAtk = baseBattle.units.first { it.isPlayerTeam && !it.isHero && !it.isCompanion && it.formation == TroopFormation.INFANTRY }.attack
        val capInfAtk = capBattle.units.first { it.isPlayerTeam && !it.isHero && !it.isCompanion && it.formation == TroopFormation.INFANTRY }.attack
        assertTrue(capInfAtk > baseInfAtk)

        // 2. Dispatch & Recall Commander Warband
        val dispOut = CommanderAndPrisonerEngine.dispatchCommanderParty(capOut.state, "cmp_aldric", transferCount = 10)
        assertTrue(dispOut.success)
        val cmdPartyId = dispOut.state.dispatchedCommanders["cmp_aldric"]
        assertNotNull(cmdPartyId)
        val spawned = dispOut.state.worldParties.first { it.id == cmdPartyId }
        assertEquals(WorldPartyType.COMMANDER, spawned.type)
        assertTrue(CalradiaNavGraph.isWalkableLand(spawned.x, spawned.y))
        assertEquals(14, CampaignEngine.totalHealthySize(dispOut.state.playerTroops))

        val recOut = CommanderAndPrisonerEngine.recallCommanderParty(dispOut.state, "cmp_aldric")
        assertTrue(recOut.success)
        assertFalse(recOut.state.dispatchedCommanders.containsKey("cmp_aldric"))
        assertEquals(24, CampaignEngine.totalHealthySize(recOut.state.playerTroops))

        // 3. Captive Lord Ransom, Release, and Execution
        val targetLord = base.worldParties.first { it.type == WorldPartyType.LORD }
        val prisoner1 = CapturedLord(
            id = "cap_1",
            sourcePartyId = targetLord.id,
            name = targetLord.name,
            factionId = targetLord.factionId,
            culture = targetLord.homeCulture ?: CultureId.VLANDIR,
            level = 6,
            ransomValue = 900,
            capturedDay = 2
        )
        val prisoner2 = prisoner1.copy(id = "cap_2", name = "Lord Vaelen")
        val prisoner3 = prisoner1.copy(id = "cap_3", name = "Lady Meris")
        val withPrisoners = recOut.state.copy(capturedLords = listOf(prisoner1, prisoner2, prisoner3))

        val ransomOut = CommanderAndPrisonerEngine.ransomCapturedLord(withPrisoners, "cap_1")
        assertTrue(ransomOut.success)
        assertTrue(ransomOut.state.playerGold > withPrisoners.playerGold)
        assertEquals(2, ransomOut.state.capturedLords.size)

        val releaseOut = CommanderAndPrisonerEngine.releaseCapturedLord(ransomOut.state, "cap_3")
        assertTrue(releaseOut.success)
        assertTrue(releaseOut.state.hero.fame > ransomOut.state.hero.fame)
        assertEquals(1, releaseOut.state.capturedLords.size)

        val execOut = CommanderAndPrisonerEngine.executeCapturedLord(releaseOut.state, "cap_2")
        assertTrue(execOut.success)
        assertTrue(execOut.state.capturedLords.isEmpty())
        assertEquals(withPrisoners.dread + 20, execOut.state.dread)
        assertTrue("Lord Vaelen" in execOut.state.executedLords)
        val affectedFac = execOut.state.factions.first { it.id == targetLord.factionId }
        assertTrue(affectedFac.warExhaustion >= 20)
    }

    @Test
    fun battlePowerStrikeGeneratesParticlesDamagePopsAndCooldown() {
        val state = WorldCatalog.createInitialCampaign(
            saveId = "test_power",
            campaignName = "Power Chronicle",
            heroName = "Torin",
            culture = CultureId.STYRGJA,
            background = HeroBackground.NOBLE_SQUIRE,
            sigil = BannerSigil.AXE,
            bannerColorHex = 0xFF538E9B
        )
        val bandits = state.worldParties.first { it.type == WorldPartyType.BANDIT }
        val briefing = BattleBriefing(
            battleType = BattleType.BANDIT_AMBUSH,
            enemyName = bandits.name,
            enemyPartyId = bandits.id,
            settlementId = null,
            enemyFactionId = null,
            enemyTroops = bandits.troops,
            enemyTotalPower = 80,
            playerTotalPower = 150
        )
        var battle = BattleEngine.createBattle(state, briefing).copy(isDeploymentPhase = false)
        // Move hero right next to an enemy unit to guarantee AoE hit
        val hero = battle.heroUnit!!
        val foe = battle.units.first { !it.isPlayerTeam && it.alive }
        battle = battle.copy(
            units = battle.units.map {
                if (it.id == hero.id) it.copy(x = foe.x, y = foe.y + 24f) else it
            }
        )
        val initialFoeHp = foe.hp
        val struck = BattleEngine.triggerPlayerPowerStrike(battle)
        assertTrue(struck.heroSpecialCooldown > 0f)
        assertTrue(struck.screenShakeTimer > 0f)
        assertTrue(struck.particles.isNotEmpty())
        assertTrue(struck.damagePops.isNotEmpty())
        val updatedFoe = struck.units.first { it.id == foe.id }
        assertTrue(!updatedFoe.alive || updatedFoe.hp < initialFoeHp)
    }
}
