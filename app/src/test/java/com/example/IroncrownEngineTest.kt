package com.example

import com.example.data.WorldCatalog
import com.example.engine.BattleEngine
import com.example.engine.CampaignEngine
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
        assertTrue(state.settlements.size >= 30)
        assertTrue(state.factions.size == 6)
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
        assertTrue(battle.playerAliveCount > 0)
        assertTrue(battle.enemyAliveCount > 0)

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
}
