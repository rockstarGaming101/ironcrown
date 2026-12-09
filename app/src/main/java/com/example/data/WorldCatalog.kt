package com.example.data

import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object WorldCatalog {

    const val MAP_WIDTH = 2400f
    const val MAP_HEIGHT = 1600f

    val troops: Map<String, TroopType> = listOf(
        // AURELIAN EMPIRE
        TroopType("emp_recruit", "Imperial Recruit", CultureId.EMPIRE, 1, TroopFormation.INFANTRY, 68, 12, 8, 92f, 34f, 2, 20, 30, 80, listOf("emp_infantry", "emp_archer"), false, false, false),
        TroopType("emp_infantry", "Imperial Trained Infantry", CultureId.EMPIRE, 2, TroopFormation.INFANTRY, 88, 17, 16, 90f, 36f, 4, 45, 55, 160, listOf("emp_legionary", "emp_equite"), true, false, false),
        TroopType("emp_archer", "Imperial Crossbowman", CultureId.EMPIRE, 2, TroopFormation.ARCHERS, 74, 21, 12, 88f, 310f, 4, 50, 60, 170, listOf("emp_palatine"), false, false, true),
        TroopType("emp_legionary", "Imperial Legionary", CultureId.EMPIRE, 4, TroopFormation.INFANTRY, 128, 28, 30, 88f, 38f, 9, 130, 140, 320, listOf("emp_cataphract"), true, false, false),
        TroopType("emp_palatine", "Palatine Guard", CultureId.EMPIRE, 4, TroopFormation.ARCHERS, 102, 33, 20, 92f, 360f, 9, 135, 0, 9999, emptyList(), false, false, true),
        TroopType("emp_equite", "Imperial Equite", CultureId.EMPIRE, 3, TroopFormation.CAVALRY, 118, 25, 22, 168f, 42f, 8, 115, 130, 260, listOf("emp_cataphract"), true, true, false),
        TroopType("emp_cataphract", "Elite Cataphract", CultureId.EMPIRE, 5, TroopFormation.CAVALRY, 168, 38, 38, 162f, 45f, 15, 250, 0, 9999, emptyList(), true, true, false),

        // VLANDIR CROWNLANDS
        TroopType("vla_levy", "Vlandir Levy", CultureId.VLANDIR, 1, TroopFormation.INFANTRY, 68, 13, 7, 94f, 34f, 2, 20, 30, 80, listOf("vla_footman", "vla_crossbow"), false, false, false),
        TroopType("vla_footman", "Vlandir Billman", CultureId.VLANDIR, 2, TroopFormation.INFANTRY, 90, 19, 15, 92f, 40f, 4, 48, 60, 160, listOf("vla_sergeant", "vla_squire"), true, false, false),
        TroopType("vla_crossbow", "Vlandir Sharpshooter", CultureId.VLANDIR, 3, TroopFormation.ARCHERS, 88, 32, 16, 86f, 355f, 7, 95, 0, 9999, emptyList(), true, false, true),
        TroopType("vla_sergeant", "Vlandir Sergeant", CultureId.VLANDIR, 4, TroopFormation.INFANTRY, 126, 29, 28, 90f, 38f, 9, 130, 0, 9999, emptyList(), true, false, false),
        TroopType("vla_squire", "Gallant Squire", CultureId.VLANDIR, 3, TroopFormation.CAVALRY, 124, 27, 22, 174f, 44f, 9, 125, 145, 270, listOf("vla_banner_knight"), true, true, false),
        TroopType("vla_banner_knight", "Vlandir Banner Knight", CultureId.VLANDIR, 5, TroopFormation.CAVALRY, 174, 44, 36, 178f, 46f, 16, 270, 0, 9999, emptyList(), true, true, false),

        // STYRGJA NORTHMEN
        TroopType("sty_woodsman", "Styrgjan Woodsman", CultureId.STYRGJA, 1, TroopFormation.INFANTRY, 74, 14, 7, 96f, 34f, 2, 22, 32, 80, listOf("sty_warrior", "sty_skirmisher"), false, false, false),
        TroopType("sty_warrior", "Styrgjan Shieldbearer", CultureId.STYRGJA, 2, TroopFormation.INFANTRY, 96, 20, 17, 92f, 36f, 4, 52, 65, 165, listOf("sty_huscarl", "sty_berserker"), true, false, false),
        TroopType("sty_skirmisher", "Northman Hunter", CultureId.STYRGJA, 2, TroopFormation.ARCHERS, 78, 23, 10, 95f, 285f, 4, 46, 65, 165, listOf("sty_raider_cav"), false, false, true),
        TroopType("sty_berserker", "Ulfhednar Berserker", CultureId.STYRGJA, 4, TroopFormation.INFANTRY, 120, 40, 15, 114f, 38f, 10, 140, 0, 9999, emptyList(), false, false, false),
        TroopType("sty_huscarl", "Styrgjan Huscarl", CultureId.STYRGJA, 5, TroopFormation.INFANTRY, 158, 36, 36, 90f, 38f, 14, 225, 0, 9999, emptyList(), true, false, false),
        TroopType("sty_raider_cav", "Druzhinnik Rider", CultureId.STYRGJA, 4, TroopFormation.CAVALRY, 146, 33, 28, 168f, 44f, 12, 185, 0, 9999, emptyList(), true, true, false),

        // KHUZAAR KHANATE
        TroopType("khu_nomad", "Steppe Nomad", CultureId.KHUZAAR, 1, TroopFormation.INFANTRY, 66, 12, 6, 100f, 34f, 2, 20, 35, 80, listOf("khu_horseman", "khu_hunter"), false, false, false),
        TroopType("khu_hunter", "Steppe Horse Archer", CultureId.KHUZAAR, 2, TroopFormation.HORSE_ARCHERS, 92, 22, 10, 176f, 290f, 5, 65, 80, 180, listOf("khu_khan_guard"), false, true, true),
        TroopType("khu_horseman", "Khuzaar Lancer", CultureId.KHUZAAR, 3, TroopFormation.CAVALRY, 118, 28, 19, 182f, 44f, 8, 110, 130, 250, listOf("khu_heavy_lancer"), true, true, false),
        TroopType("khu_heavy_lancer", "Darkhan Lancer", CultureId.KHUZAAR, 4, TroopFormation.CAVALRY, 148, 35, 29, 176f, 44f, 12, 180, 0, 9999, emptyList(), true, true, false),
        TroopType("khu_khan_guard", "Khan's Guard", CultureId.KHUZAAR, 5, TroopFormation.HORSE_ARCHERS, 145, 39, 26, 186f, 345f, 16, 265, 0, 9999, emptyList(), false, true, true),

        // ASARAI SULTANATE
        TroopType("asa_tribesman", "Desert Tribesman", CultureId.ASARAI, 1, TroopFormation.INFANTRY, 68, 13, 6, 98f, 34f, 2, 20, 32, 80, listOf("asa_footman", "asa_archer"), false, false, false),
        TroopType("asa_footman", "Asarai Veteran Guard", CultureId.ASARAI, 3, TroopFormation.INFANTRY, 112, 25, 22, 96f, 38f, 7, 95, 115, 230, listOf("asa_mamluke"), true, false, false),
        TroopType("asa_archer", "Asarai Master Archer", CultureId.ASARAI, 3, TroopFormation.ARCHERS, 90, 30, 13, 98f, 345f, 7, 95, 0, 9999, emptyList(), false, false, true),
        TroopType("asa_mamluke", "Mamluke Heavy Cavalry", CultureId.ASARAI, 5, TroopFormation.CAVALRY, 160, 40, 32, 176f, 44f, 15, 240, 0, 9999, emptyList(), true, true, false),

        // BATTANIAN HIGHLANDS
        TroopType("bat_volunteer", "Highland Volunteer", CultureId.BATTANIA, 1, TroopFormation.INFANTRY, 70, 13, 6, 102f, 34f, 2, 22, 34, 80, listOf("bat_falx", "bat_scout"), false, false, false),
        TroopType("bat_falx", "Veteran Falxman", CultureId.BATTANIA, 3, TroopFormation.INFANTRY, 108, 34, 16, 108f, 42f, 7, 100, 120, 240, listOf("bat_oathsworn"), false, false, false),
        TroopType("bat_oathsworn", "Highland Oathsworn", CultureId.BATTANIA, 4, TroopFormation.INFANTRY, 138, 31, 30, 96f, 38f, 10, 150, 0, 9999, emptyList(), true, false, false),
        TroopType("bat_scout", "Highland Bowman", CultureId.BATTANIA, 2, TroopFormation.ARCHERS, 82, 25, 10, 100f, 330f, 5, 60, 110, 210, listOf("bat_fiann"), false, false, true),
        TroopType("bat_fiann", "Fiann Champion", CultureId.BATTANIA, 5, TroopFormation.ARCHERS, 126, 44, 24, 102f, 400f, 15, 245, 0, 9999, emptyList(), false, false, true),

        // MERCENARIES & BANDITS
        TroopType("merc_sellsword", "Hired Sellsword", null, 3, TroopFormation.INFANTRY, 105, 25, 20, 94f, 36f, 9, 120, 110, 220, listOf("merc_watchman"), true, false, false),
        TroopType("merc_watchman", "Company Guard", null, 4, TroopFormation.CAVALRY, 135, 31, 26, 165f, 42f, 13, 195, 0, 9999, emptyList(), true, true, false),
        TroopType("bandit_looter", "Mountain Looter", null, 1, TroopFormation.INFANTRY, 56, 10, 4, 92f, 32f, 1, 15, 30, 90, listOf("bandit_raider"), false, false, false),
        TroopType("bandit_raider", "Sea & Forest Raider", null, 2, TroopFormation.ARCHERS, 76, 20, 10, 96f, 275f, 3, 40, 0, 9999, emptyList(), false, false, true)
    ).associateBy { it.id }

    fun starterRecruitFor(culture: CultureId): String = when (culture) {
        CultureId.EMPIRE -> "emp_recruit"
        CultureId.VLANDIR -> "vla_levy"
        CultureId.STYRGJA -> "sty_woodsman"
        CultureId.KHUZAAR -> "khu_nomad"
        CultureId.ASARAI -> "asa_tribesman"
        CultureId.BATTANIA -> "bat_volunteer"
    }

    val equipmentCatalog: Map<String, EquipmentItem> = listOf(
        // Weapons
        EquipmentItem("wp_iron_spatha", "Iron Spatha", EquipmentSlot.WEAPON, 18, 0, 0f, false, 44f, 220, 1, "Reliable legionary sidearm."),
        EquipmentItem("wp_vlandir_arming", "Fine Arming Sword", EquipmentSlot.WEAPON, 26, 0, 4f, false, 48f, 680, 2, "Balanced knightly blade."),
        EquipmentItem("wp_dane_greataxe", "Northern Dane Axe", EquipmentSlot.WEAPON, 38, 0, -4f, false, 56f, 1350, 3, "Heavy cleaving axe that shatters shields."),
        EquipmentItem("wp_imperial_lance", "Cataphract Lance & Blade", EquipmentSlot.WEAPON, 44, 0, 6f, false, 58f, 2400, 4, "Masterwork noble weapon of Valenreach."),
        EquipmentItem("wp_highland_bow", "Highland Yew Warbow", EquipmentSlot.WEAPON, 34, 0, 6f, true, 360f, 1600, 3, "Long-range warbow with armor-piercing bodkins."),
        // Armor
        EquipmentItem("ar_padded_gambeson", "Padded Gambeson", EquipmentSlot.ARMOR, 0, 10, 0f, false, 0f, 180, 1, "Quilted cloth tunic."),
        EquipmentItem("ar_riveted_mail", "Riveted Mail Hauberk", EquipmentSlot.ARMOR, 0, 22, -2f, false, 0f, 750, 2, "Interlocking steel rings against slashes."),
        EquipmentItem("ar_lamellar", "Imperial Lamellar Coat", EquipmentSlot.ARMOR, 0, 32, -3f, false, 0f, 1650, 3, "Gilded bronze & iron scales."),
        EquipmentItem("ar_noble_plate", "Lord's Brigandine & Plate", EquipmentSlot.ARMOR, 0, 44, -2f, false, 0f, 3400, 4, "Master-forged tournament & war plate."),
        // Shields
        EquipmentItem("sh_oak_kite", "Oak Kite Shield", EquipmentSlot.SHIELD, 0, 6, 0f, false, 0f, 160, 1, "Sturdy wooden shield."),
        EquipmentItem("sh_steel_pavise", "Steel-Rimmed Heater", EquipmentSlot.SHIELD, 0, 12, 2f, false, 0f, 640, 2, "Blocks heavy arrows and lance thrusts."),
        // Mounts
        EquipmentItem("mt_sumpter", "Sumpter Horse", EquipmentSlot.MOUNT, 0, 2, 42f, false, 0f, 380, 1, "Modest travel mount."),
        EquipmentItem("mt_steppe_courser", "Steppe Courser", EquipmentSlot.MOUNT, 4, 4, 68f, false, 0f, 920, 2, "Swift horse prized by outriders."),
        EquipmentItem("mt_royal_destrier", "Armored War Destrier", EquipmentSlot.MOUNT, 10, 10, 74f, false, 0f, 2200, 3, "Barded charger built for devastating charges.")
    ).associateBy { it.id }

    val companions: List<CompanionHero> = listOf(
        CompanionHero("cmp_aldric", "Aldric", "the Surgeon", CultureId.EMPIRE, "Former legionary medic. Cuts troop fatalities in half.", 4, 24, 20, 115, 0, 4, 0, 1, 650, 12, "emp_epicrotea"),
        CompanionHero("cmp_kara", "Kara", "Sharp-Eye", CultureId.BATTANIA, "Highland Fiann tracker who spots ambushes & rallies archers.", 5, 30, 18, 120, 1, 0, 0, 3, 780, 14, "bat_marunath"),
        CompanionHero("cmp_boran", "Boran", "Ironhand", CultureId.STYRGJA, "Shieldwall veteran who inspires raw recruits.", 5, 34, 26, 140, 3, 0, 0, 1, 820, 15, "sty_balgard"),
        CompanionHero("cmp_zaid", "Zaid", "the Quartermaster", CultureId.ASARAI, "Merchant prince turned warband steward.", 4, 22, 18, 110, 1, 1, 4, 0, 700, 12, "asa_quyazz"),
        CompanionHero("cmp_temur", "Temur", "Wind-Rider", CultureId.KHUZAAR, "Horse archer champion of the eastern steppe.", 5, 32, 22, 125, 1, 0, 1, 2, 850, 16, "khu_makeb"),
        CompanionHero("cmp_gavin", "Gavin", "of Pravend", CultureId.VLANDIR, "Disinherited tournament knight seeking glory.", 6, 36, 28, 145, 2, 0, 0, 2, 950, 18, "vla_pravend")
    )

    val initialFactions: List<Faction> = listOf(
        Faction("fac_empire", "Aurelian Empire", CultureId.EMPIRE, CultureId.EMPIRE.colorHex, "Empress Rhagaea", BannerSigil.CROWN, 28000, listOf("fac_khuzaar", "fac_battania")),
        Faction("fac_vlandir", "Vlandir Crownlands", CultureId.VLANDIR, CultureId.VLANDIR.colorHex, "King Derthert", BannerSigil.LION, 26000, listOf("fac_styrgja")),
        Faction("fac_styrgja", "Styrgja Northmen", CultureId.STYRGJA, CultureId.STYRGJA.colorHex, "Grand Prince Raganvad", BannerSigil.AXE, 21000, listOf("fac_vlandir")),
        Faction("fac_khuzaar", "Khuzaar Khanate", CultureId.KHUZAAR, CultureId.KHUZAAR.colorHex, "Monchug Khan", BannerSigil.DRAGON, 24000, listOf("fac_empire")),
        Faction("fac_asarai", "Asarai Sultanate", CultureId.ASARAI, CultureId.ASARAI.colorHex, "Sultan Unqid", BannerSigil.CRESCENT, 30000, emptyList()),
        Faction("fac_battania", "Batannian Highlands", CultureId.BATTANIA, CultureId.BATTANIA.colorHex, "High King Caladog", BannerSigil.STAG, 19500, listOf("fac_empire"))
    )

    fun createInitialCampaign(
        saveId: String,
        campaignName: String,
        heroName: String,
        culture: CultureId,
        background: HeroBackground,
        sigil: BannerSigil,
        bannerColorHex: Long
    ): CampaignState {
        val settlements = buildInitialSettlements()
        val startSettlement = settlements.first { it.culture == culture && it.type == SettlementType.TOWN }

        var lead = 1
        var tac = 1
        var stew = 1
        var trd = 1
        var med = 1
        var prow = 1
        var cha = 2
        var weaponId = "wp_iron_spatha"
        var armorId = "ar_padded_gambeson"
        var shieldId: String? = "sh_oak_kite"
        var mountId: String? = null
        val ownedGear = mutableListOf("wp_iron_spatha", "ar_padded_gambeson", "sh_oak_kite")

        when (background) {
            HeroBackground.NOBLE_SQUIRE -> {
                lead += 2; prow += 1; cha += 1
                armorId = "ar_riveted_mail"; ownedGear.add("ar_riveted_mail")
                mountId = "mt_sumpter"; ownedGear.add("mt_sumpter")
            }
            HeroBackground.MERCHANT_CARAVANER -> {
                trd += 2; stew += 1; cha += 2
                mountId = "mt_sumpter"; ownedGear.add("mt_sumpter")
            }
            HeroBackground.STEPPE_OUTRIDER -> {
                tac += 2; prow += 1
                mountId = "mt_steppe_courser"; ownedGear.add("mt_steppe_courser")
            }
            HeroBackground.SIEGE_ENGINEER -> {
                med += 2; tac += 1
                weaponId = "wp_vlandir_arming"; ownedGear.add("wp_vlandir_arming")
            }
        }

        val starterTroop = starterRecruitFor(culture)
        val initialTroops = listOf(
            PartyTroopStack(starterTroop, healthyCount = 12),
            PartyTroopStack("merc_sellsword", healthyCount = 4)
        )

        val hero = HeroStats(
            name = heroName.ifBlank { "Alden" },
            culture = culture,
            background = background,
            sigil = sigil,
            bannerColorHex = bannerColorHex,
            leadership = lead,
            tactics = tac,
            steward = stew,
            trade = trd,
            medicine = med,
            prowess = prow,
            charisma = cha,
            fame = 15,
            weaponId = weaponId,
            armorId = armorId,
            shieldId = shieldId,
            mountId = mountId
        )

        val initialGoods = mutableMapOf(
            TradeGoodId.GRAIN.name to 10,
            TradeGoodId.MEAT.name to 4
        )
        if (background == HeroBackground.MERCHANT_CARAVANER) {
            initialGoods[TradeGoodId.SILK.name] = 4
            initialGoods[TradeGoodId.IRON_ORE.name] = 6
        }

        val parties = buildInitialWorldParties(settlements)
        val relationMap = initialFactions.associate { fac ->
            fac.id to if (fac.culture == culture) 14 else 0
        }

        val initialTreaties = listOf(
            DiplomaticTreaty("fac_empire", "fac_khuzaar", DiplomaticStance.WAR, warScoreAtoB = -5, signedDay = 1),
            DiplomaticTreaty("fac_empire", "fac_battania", DiplomaticStance.WAR, warScoreAtoB = 8, signedDay = 1),
            DiplomaticTreaty("fac_vlandir", "fac_styrgja", DiplomaticStance.WAR, warScoreAtoB = 0, signedDay = 1),
            DiplomaticTreaty("fac_empire", "fac_asarai", DiplomaticStance.TRADE_PACT, signedDay = 1),
            DiplomaticTreaty("fac_vlandir", "fac_battania", DiplomaticStance.NON_AGGRESSION, signedDay = 1)
        )

        return CampaignState(
            saveId = saveId,
            campaignName = campaignName,
            day = 1,
            hourOfDay = 8f,
            isPaused = true,
            timeSpeed = 1,
            playerX = startSettlement.x + 28f,
            playerY = startSettlement.y + 28f,
            targetX = startSettlement.x + 28f,
            targetY = startSettlement.y + 28f,
            playerGold = background.startingGold,
            playerMorale = 68,
            playerTroops = initialTroops,
            inventoryGoods = initialGoods,
            ownedEquipmentIds = ownedGear.distinct(),
            hero = hero,
            clan = ClanState(
                clanName = "Clan ${hero.name}",
                tier = 0,
                renown = 15,
                influence = 15,
                relationWithFactions = relationMap
            ),
            factions = initialFactions,
            treaties = initialTreaties,
            settlements = settlements,
            worldParties = parties,
            chronicle = listOf(
                CampaignLogEntry(1, "${hero.name} raised a banner outside ${startSettlement.name}.", LogCategory.CLAN),
                CampaignLogEntry(1, "War horns sound across Valenreach between the Empire and the Khanate.", LogCategory.WAR)
            )
        )
    }

    private fun buildInitialSettlements(): List<Settlement> {
        data class Seed(
            val id: String, val name: String, val type: SettlementType, val culture: CultureId,
            val factionId: String, val owner: String, val x: Float, val y: Float,
            val good: TradeGoodId, val boundTown: String? = null
        )

        val seeds = listOf(
            // VLANDIR (West Coast)
            Seed("vla_pravend", "Pravend", SettlementType.TOWN, CultureId.VLANDIR, "fac_vlandir", "King Derthert", 360f, 680f, TradeGoodId.WINE),
            Seed("vla_ocshall", "Ocs Hall", SettlementType.TOWN, CultureId.VLANDIR, "fac_vlandir", "Baron Aldric", 520f, 920f, TradeGoodId.HARDWOOD),
            Seed("vla_talivel", "Talivel Castle", SettlementType.CASTLE, CultureId.VLANDIR, "fac_vlandir", "Baroness Silvind", 610f, 640f, TradeGoodId.IRON_ORE),
            Seed("vla_sargot", "Sargot", SettlementType.CASTLE, CultureId.VLANDIR, "fac_vlandir", "Baron Ingalther", 410f, 1120f, TradeGoodId.WOOL),
            Seed("vla_vil1", "Rovalt", SettlementType.VILLAGE, CultureId.VLANDIR, "fac_vlandir", "Elder Tyn", 270f, 590f, TradeGoodId.GRAIN, "vla_pravend"),
            Seed("vla_vil2", "Caleus", SettlementType.VILLAGE, CultureId.VLANDIR, "fac_vlandir", "Elder Maren", 480f, 790f, TradeGoodId.WINE, "vla_pravend"),
            Seed("vla_vil3", "Usanc", SettlementType.VILLAGE, CultureId.VLANDIR, "fac_vlandir", "Elder Harl", 640f, 1020f, TradeGoodId.MEAT, "vla_ocshall"),

            // STYRGJA (North Snows)
            Seed("sty_balgard", "Balgard", SettlementType.TOWN, CultureId.STYRGJA, "fac_styrgja", "Grand Prince Raganvad", 820f, 240f, TradeGoodId.FUR),
            Seed("sty_varcheg", "Varcheg", SettlementType.TOWN, CultureId.STYRGJA, "fac_styrgja", "Boyar Olek", 540f, 280f, TradeGoodId.IRON_ORE),
            Seed("sty_mazhadan", "Mazhadan Hold", SettlementType.CASTLE, CultureId.STYRGJA, "fac_styrgja", "Boyar Godun", 1040f, 320f, TradeGoodId.HARDWOOD),
            Seed("sty_vil1", "Skorin", SettlementType.VILLAGE, CultureId.STYRGJA, "fac_styrgja", "Elder Hakon", 690f, 190f, TradeGoodId.FUR, "sty_balgard"),
            Seed("sty_vil2", "Kvol", SettlementType.VILLAGE, CultureId.STYRGJA, "fac_styrgja", "Elder Yrsa", 430f, 350f, TradeGoodId.MEAT, "sty_varcheg"),

            // BATTANIA (Central-West Highlands & Forests)
            Seed("bat_marunath", "Marunath", SettlementType.TOWN, CultureId.BATTANIA, "fac_battania", "High King Caladog", 840f, 640f, TradeGoodId.HARDWOOD),
            Seed("bat_dunglanys", "Dunglanys", SettlementType.TOWN, CultureId.BATTANIA, "fac_battania", "Chieftain Ergeon", 740f, 820f, TradeGoodId.IRON_ORE),
            Seed("bat_flintolg", "Flintolg Keep", SettlementType.CASTLE, CultureId.BATTANIA, "fac_battania", "Chieftain Melidir", 980f, 540f, TradeGoodId.WOOL),
            Seed("bat_vil1", "Ebereth", SettlementType.VILLAGE, CultureId.BATTANIA, "fac_battania", "Elder Bran", 810f, 510f, TradeGoodId.HARDWOOD, "bat_marunath"),
            Seed("bat_vil2", "Cantrec", SettlementType.VILLAGE, CultureId.BATTANIA, "fac_battania", "Elder Gwyn", 690f, 710f, TradeGoodId.GRAIN, "bat_dunglanys"),

            // AURELIAN EMPIRE (Central Plains & Crossroads)
            Seed("emp_epicrotea", "Epicrotea", SettlementType.TOWN, CultureId.EMPIRE, "fac_empire", "Empress Rhagaea", 1220f, 700f, TradeGoodId.VELVET),
            Seed("emp_lycaron", "Lycaron", SettlementType.TOWN, CultureId.EMPIRE, "fac_empire", "Archon Lucon", 1420f, 860f, TradeGoodId.GRAIN),
            Seed("emp_diathma", "Diathma", SettlementType.TOWN, CultureId.EMPIRE, "fac_empire", "Senator Garios", 1160f, 480f, TradeGoodId.BEER),
            Seed("emp_thractorae", "Thractorae Fort", SettlementType.CASTLE, CultureId.EMPIRE, "fac_empire", "Legate Penton", 1360f, 560f, TradeGoodId.IRON_ORE),
            Seed("emp_amitatys", "Amitatys Citadel", SettlementType.CASTLE, CultureId.EMPIRE, "fac_empire", "Legate Phadon", 1040f, 920f, TradeGoodId.GRAIN),
            Seed("emp_vil1", "Syronea", SettlementType.VILLAGE, CultureId.EMPIRE, "fac_empire", "Elder Cassius", 1130f, 760f, TradeGoodId.GRAIN, "emp_epicrotea"),
            Seed("emp_vil2", "Mecalovea", SettlementType.VILLAGE, CultureId.EMPIRE, "fac_empire", "Elder Livia", 1320f, 790f, TradeGoodId.WINE, "emp_lycaron"),
            Seed("emp_vil3", "Onira", SettlementType.VILLAGE, CultureId.EMPIRE, "fac_empire", "Elder Titus", 1500f, 740f, TradeGoodId.WOOL, "emp_lycaron"),

            // KHUZAAR KHANATE (Eastern Steppes)
            Seed("khu_makeb", "Makeb", SettlementType.TOWN, CultureId.KHUZAAR, "fac_khuzaar", "Monchug Khan", 1840f, 560f, TradeGoodId.SILK),
            Seed("khu_chaikand", "Chaikand", SettlementType.TOWN, CultureId.KHUZAAR, "fac_khuzaar", "Noyan Mesui", 2040f, 740f, TradeGoodId.SALT),
            Seed("khu_akkalat", "Akkalat Bastion", SettlementType.CASTLE, CultureId.KHUZAAR, "fac_khuzaar", "Noyan Hurunag", 1680f, 460f, TradeGoodId.WOOL),
            Seed("khu_erzenur", "Erzenur Steppe Fort", SettlementType.CASTLE, CultureId.KHUZAAR, "fac_khuzaar", "Noyan Tulag", 1740f, 840f, TradeGoodId.MEAT),
            Seed("khu_vil1", "Tepes", SettlementType.VILLAGE, CultureId.KHUZAAR, "fac_khuzaar", "Elder Borte", 1920f, 450f, TradeGoodId.MEAT, "khu_makeb"),
            Seed("khu_vil2", "Karakh", SettlementType.VILLAGE, CultureId.KHUZAAR, "fac_khuzaar", "Elder Subotai", 2080f, 610f, TradeGoodId.SILK, "khu_chaikand"),

            // ASARAI SULTANATE (Southern Desert & Coast)
            Seed("asa_quyazz", "Quyaz", SettlementType.TOWN, CultureId.ASARAI, "fac_asarai", "Sultan Unqid", 980f, 1280f, TradeGoodId.SPICES),
            Seed("asa_sanala", "Sanala", SettlementType.TOWN, CultureId.ASARAI, "fac_asarai", "Emir Nuwas", 1480f, 1300f, TradeGoodId.SALT),
            Seed("asa_hubyar", "Hubyar", SettlementType.CASTLE, CultureId.ASARAI, "fac_asarai", "Emir Tais", 1760f, 1180f, TradeGoodId.IRON_ORE),
            Seed("asa_medeni", "Medeni Watch", SettlementType.CASTLE, CultureId.ASARAI, "fac_asarai", "Emir Adram", 1220f, 1180f, TradeGoodId.GRAIN),
            Seed("asa_vil1", "Tamnuh", SettlementType.VILLAGE, CultureId.ASARAI, "fac_asarai", "Elder Tariq", 860f, 1340f, TradeGoodId.SPICES, "asa_quyazz"),
            Seed("asa_vil2", "Iyakis", SettlementType.VILLAGE, CultureId.ASARAI, "fac_asarai", "Elder Nadia", 1600f, 1360f, TradeGoodId.GRAIN, "asa_sanala")
        )

        return seeds.map { seed ->
            val prosperity = when (seed.type) {
                SettlementType.TOWN -> 4200 + Random.nextInt(1600)
                SettlementType.CASTLE -> 1800 + Random.nextInt(600)
                SettlementType.VILLAGE -> 900 + Random.nextInt(400)
            }
            val garrison = when (seed.type) {
                SettlementType.TOWN -> buildCultureGarrrison(seed.culture, 75)
                SettlementType.CASTLE -> buildCultureGarrrison(seed.culture, 55)
                SettlementType.VILLAGE -> listOf(PartyTroopStack(starterRecruitFor(seed.culture), 14))
            }
            val market = buildInitialMarket(seed.culture, seed.primaryGoodIdSafe())
            val tavernCompanions = if (seed.type == SettlementType.TOWN) {
                companions.filter { it.homeTownId == seed.id }.map { it.id }
            } else emptyList()
            val tavernMercs = if (seed.type == SettlementType.TOWN) {
                listOf(PartyTroopStack("merc_sellsword", 5 + Random.nextInt(5)))
            } else emptyList()
            val recruitPool = mapOf(starterRecruitFor(seed.culture) to (5 + Random.nextInt(6)))

            Settlement(
                id = seed.id,
                name = seed.name,
                type = seed.type,
                culture = seed.culture,
                factionId = seed.factionId,
                ownerName = seed.owner,
                x = seed.x,
                y = seed.y,
                prosperity = prosperity,
                loyalty = 65 + Random.nextInt(20),
                militia = when (seed.type) {
                    SettlementType.TOWN -> 45
                    SettlementType.CASTLE -> 30
                    SettlementType.VILLAGE -> 14
                },
                garrison = garrison,
                market = market,
                boundTownId = seed.boundTown,
                primaryGoodId = seed.good,
                wallLevel = if (seed.type == SettlementType.TOWN) 2 else 1,
                recruitPool = recruitPool,
                tavernCompanionIds = tavernCompanions,
                tavernMercenaries = tavernMercs
            )
        }
    }

    private fun Any.primaryGoodIdSafe(): TradeGoodId = TradeGoodId.GRAIN

    fun buildCultureGarrrison(culture: CultureId, targetCount: Int): List<PartyTroopStack> {
        val t1 = starterRecruitFor(culture)
        val t2 = when (culture) {
            CultureId.EMPIRE -> "emp_infantry"
            CultureId.VLANDIR -> "vla_footman"
            CultureId.STYRGJA -> "sty_warrior"
            CultureId.KHUZAAR -> "khu_hunter"
            CultureId.ASARAI -> "asa_footman"
            CultureId.BATTANIA -> "bat_scout"
        }
        val elite = when (culture) {
            CultureId.EMPIRE -> "emp_legionary"
            CultureId.VLANDIR -> "vla_sergeant"
            CultureId.STYRGJA -> "sty_huscarl"
            CultureId.KHUZAAR -> "khu_heavy_lancer"
            CultureId.ASARAI -> "asa_archer"
            CultureId.BATTANIA -> "bat_fiann"
        }
        val c1 = (targetCount * 0.45f).roundToInt()
        val c2 = (targetCount * 0.35f).roundToInt()
        val c3 = (targetCount - c1 - c2).coerceAtLeast(4)
        return listOf(
            PartyTroopStack(t1, c1),
            PartyTroopStack(t2, c2),
            PartyTroopStack(elite, c3)
        )
    }

    private fun buildInitialMarket(culture: CultureId, localGood: TradeGoodId): Map<String, MarketEntry> {
        return TradeGoodId.entries.associate { good ->
            var stock = 12 + Random.nextInt(14)
            if (good == localGood) stock += 22
            if (culture == CultureId.ASARAI && (good == TradeGoodId.SPICES || good == TradeGoodId.SALT)) stock += 12
            if (culture == CultureId.KHUZAAR && good == TradeGoodId.SILK) stock += 12
            if (culture == CultureId.STYRGJA && good == TradeGoodId.FUR) stock += 14
            if (culture == CultureId.BATTANIA && good == TradeGoodId.HARDWOOD) stock += 14
            if (culture == CultureId.VLANDIR && good == TradeGoodId.WINE) stock += 12
            if (culture == CultureId.EMPIRE && good == TradeGoodId.VELVET) stock += 8

            val ratio = 18f / stock.coerceAtLeast(4)
            val price = (good.basePrice * ratio.coerceIn(0.60f, 1.75f)).roundToInt().coerceAtLeast(8)
            good.name to MarketEntry(good, stock, price)
        }
    }

    private fun buildInitialWorldParties(settlements: List<Settlement>): List<WorldParty> {
        val list = mutableListOf<WorldParty>()
        val towns = settlements.filter { it.type == SettlementType.TOWN }

        // 2 Noble Lords per Faction
        initialFactions.forEach { faction ->
            val factionTowns = towns.filter { it.factionId == faction.id }
            val homeA = factionTowns.firstOrNull() ?: settlements.first()
            val homeB = factionTowns.lastOrNull() ?: homeA
            list.add(
                WorldParty(
                    id = "lord_${faction.id}_1",
                    name = "${faction.rulerName}'s Host",
                    type = WorldPartyType.LORD,
                    factionId = faction.id,
                    x = homeA.x + 35f,
                    y = homeA.y - 25f,
                    targetX = homeB.x,
                    targetY = homeB.y,
                    troops = buildCultureGarrrison(faction.culture, 68),
                    gold = 4500,
                    speed = if (faction.culture == CultureId.KHUZAAR) 96f else 82f
                )
            )
            list.add(
                WorldParty(
                    id = "lord_${faction.id}_2",
                    name = "Vanguard of ${faction.name.split(" ").first()}",
                    type = WorldPartyType.LORD,
                    factionId = faction.id,
                    x = homeB.x - 40f,
                    y = homeB.y + 30f,
                    targetX = homeA.x,
                    targetY = homeA.y,
                    troops = buildCultureGarrrison(faction.culture, 46),
                    gold = 2800,
                    speed = 86f
                )
            )
        }

        // 6 Trade Caravans
        towns.take(6).forEachIndexed { idx, town ->
            val dest = towns[(idx + 3) % towns.size]
            list.add(
                WorldParty(
                    id = "caravan_$idx",
                    name = "${town.name} Caravan",
                    type = WorldPartyType.CARAVAN,
                    factionId = town.factionId,
                    x = town.x,
                    y = town.y,
                    targetX = dest.x,
                    targetY = dest.y,
                    targetSettlementId = dest.id,
                    troops = listOf(
                        PartyTroopStack("merc_sellsword", 12),
                        PartyTroopStack("merc_watchman", 6)
                    ),
                    gold = 1800,
                    speed = 76f,
                    aiState = PartyAiState.TRADE
                )
            )
        }

        // 8 Bandit / Raider Parties across wilderness
        val banditSpots = listOf(
            470f to 480f, 940f to 420f, 1180f to 1020f, 1560f to 620f,
            1520f to 1040f, 700f to 1140f, 1940f to 960f, 1300f to 360f
        )
        banditSpots.forEachIndexed { idx, (bx, by) ->
            val looterCount = 7 + (idx % 5) * 2
            val raiderCount = 2 + (idx % 4)
            list.add(
                WorldParty(
                    id = "bandit_$idx",
                    name = if (idx % 2 == 0) "Forest Looters" else "Steppe Marauders",
                    type = WorldPartyType.BANDIT,
                    factionId = null,
                    x = bx,
                    y = by,
                    targetX = bx + 90f,
                    targetY = by - 60f,
                    troops = listOf(
                        PartyTroopStack("bandit_looter", looterCount),
                        PartyTroopStack("bandit_raider", raiderCount)
                    ),
                    gold = 160 + idx * 45,
                    speed = 74f,
                    aiState = PartyAiState.RAID
                )
            )
        }

        return list
    }
}
