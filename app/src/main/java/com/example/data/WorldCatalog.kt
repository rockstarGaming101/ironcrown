package com.example.data

import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object WorldCatalog {

    const val MAP_WIDTH = 3600f
    const val MAP_HEIGHT = 2400f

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
        CompanionHero("cmp_aldric", "Aldric", "the Surgeon", CultureId.EMPIRE, "Former legionary medic. Cuts troop fatalities & bolsters Infantry.", 4, 26, 22, 125, 0, 4, 0, 1, 650, 12, "emp_epicrotea", TroopFormation.INFANTRY),
        CompanionHero("cmp_lucia", "Lucia", "of Lycaron", CultureId.EMPIRE, "Imperial tactician & siege captain who sharpens Palatine crossbows.", 5, 30, 22, 125, 1, 1, 1, 3, 760, 15, "emp_lycaron", TroopFormation.ARCHERS),
        CompanionHero("cmp_kara", "Kara", "Sharp-Eye", CultureId.BATTANIA, "Highland Fiann tracker who spots ambushes & rallies bowmen.", 5, 32, 18, 120, 1, 0, 0, 3, 780, 14, "bat_marunath", TroopFormation.ARCHERS),
        CompanionHero("cmp_finn", "Finn", "Oak-Cleaver", CultureId.BATTANIA, "Fearless falxman war-chief leading Highland shieldbreakers.", 5, 36, 24, 138, 2, 0, 0, 2, 820, 15, "bat_car_banseth", TroopFormation.INFANTRY),
        CompanionHero("cmp_boran", "Boran", "Ironhand", CultureId.STYRGJA, "Shieldwall veteran who inspires raw recruits and holds the line.", 5, 34, 26, 140, 3, 0, 0, 1, 820, 15, "sty_balgard", TroopFormation.INFANTRY),
        CompanionHero("cmp_astrid", "Astrid", "Shieldmaiden", CultureId.STYRGJA, "Northern raider captain skilled in flanking huscarl charges.", 5, 35, 25, 135, 2, 1, 0, 2, 840, 16, "sty_omor", TroopFormation.CAVALRY),
        CompanionHero("cmp_zaid", "Zaid", "the Quartermaster", CultureId.ASARAI, "Merchant prince turned warband steward & caravan commander.", 4, 24, 18, 115, 1, 1, 4, 0, 700, 12, "asa_quyazz", TroopFormation.ARCHERS),
        CompanionHero("cmp_tariq", "Tariq", "Sand-Lancer", CultureId.ASARAI, "Mamluke cavalry master of the Nahasa Oasis.", 6, 36, 28, 142, 2, 0, 1, 2, 920, 17, "asa_sanala", TroopFormation.CAVALRY),
        CompanionHero("cmp_temur", "Temur", "Wind-Rider", CultureId.KHUZAAR, "Horse archer champion of the eastern steppe.", 5, 32, 22, 125, 1, 0, 1, 2, 850, 16, "khu_makeb", TroopFormation.HORSE_ARCHERS),
        CompanionHero("cmp_noyan", "Batu", "the Hawk", CultureId.KHUZAAR, "Ruthless steppe outrider commander for flanking maneuvers.", 6, 35, 24, 132, 2, 0, 0, 3, 900, 17, "khu_baltakhand", TroopFormation.HORSE_ARCHERS),
        CompanionHero("cmp_gavin", "Gavin", "of Pravend", CultureId.VLANDIR, "Disinherited tournament knight leading heavy lance charges.", 6, 38, 28, 148, 2, 0, 0, 2, 950, 18, "vla_pravend", TroopFormation.CAVALRY),
        CompanionHero("cmp_roland", "Roland", "Iron-Bolt", CultureId.VLANDIR, "Veteran Vlandian arbalest sergeant & garrison captain.", 4, 28, 22, 120, 1, 1, 0, 2, 680, 13, "vla_ostican", TroopFormation.ARCHERS)
    )

    fun allCommanders(state: CampaignState): List<CompanionHero> =
        companions + state.customRecruitedCommanders

    fun findCommander(state: CampaignState, id: String): CompanionHero? =
        companions.firstOrNull { it.id == id } ?: state.customRecruitedCommanders.firstOrNull { it.id == id }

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
                CampaignLogEntry(1, "${hero.name} raised a banner outside ${startSettlement.name} in Calradia.", LogCategory.CLAN),
                CampaignLogEntry(1, "War horns sound across Calradia between the Empire and the Khanate.", LogCategory.WAR)
            )
        )
    }

    private fun buildInitialSettlements(): List<Settlement> {
        return CalradiaMapData.buildSettlements(
            companions = companions,
            buildGarrison = ::buildCultureGarrrison,
            buildMarket = ::buildInitialMarket,
            starterRecruitFor = ::starterRecruitFor
        )
    }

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

        // 3 Noble Lords per Faction across Calradia
        initialFactions.forEach { faction ->
            val factionTowns = towns.filter { it.factionId == faction.id }
            val homeA = factionTowns.firstOrNull() ?: settlements.first()
            val homeB = factionTowns.lastOrNull() ?: homeA
            val homeC = factionTowns.getOrNull(factionTowns.size / 2) ?: homeA
            val (ax, ay) = CalradiaNavGraph.clampToNearestLand(homeA.x + 28f, homeA.y - 20f)
            val (bx, by) = CalradiaNavGraph.clampToNearestLand(homeB.x - 28f, homeB.y + 22f)
            val (cx, cy) = CalradiaNavGraph.clampToNearestLand(homeC.x + 22f, homeC.y + 28f)
            list.add(
                WorldParty(
                    id = "lord_${faction.id}_1",
                    name = "${faction.rulerName}'s Host",
                    type = WorldPartyType.LORD,
                    factionId = faction.id,
                    x = ax,
                    y = ay,
                    targetX = homeB.x,
                    targetY = homeB.y,
                    troops = buildCultureGarrrison(faction.culture, 68),
                    gold = 4500,
                    speed = if (faction.culture == CultureId.KHUZAAR) 104f else 88f,
                    routeWaypoints = CalradiaNavGraph.findLandRoute(ax, ay, homeB.x, homeB.y),
                    homeCulture = faction.culture
                )
            )
            list.add(
                WorldParty(
                    id = "lord_${faction.id}_2",
                    name = "Vanguard of ${faction.name.split(" ").first()}",
                    type = WorldPartyType.LORD,
                    factionId = faction.id,
                    x = bx,
                    y = by,
                    targetX = homeA.x,
                    targetY = homeA.y,
                    troops = buildCultureGarrrison(faction.culture, 48),
                    gold = 2800,
                    speed = 92f,
                    routeWaypoints = CalradiaNavGraph.findLandRoute(bx, by, homeA.x, homeA.y),
                    homeCulture = faction.culture
                )
            )
            list.add(
                WorldParty(
                    id = "lord_${faction.id}_3",
                    name = "March Warden of ${homeC.name}",
                    type = WorldPartyType.LORD,
                    factionId = faction.id,
                    x = cx,
                    y = cy,
                    targetX = homeB.x,
                    targetY = homeB.y,
                    troops = buildCultureGarrrison(faction.culture, 40),
                    gold = 2200,
                    speed = 94f,
                    routeWaypoints = CalradiaNavGraph.findLandRoute(cx, cy, homeB.x, homeB.y),
                    homeCulture = faction.culture
                )
            )
        }

        // 12 Trade Caravans across major Calradian hubs (routed over land roads & bridges!)
        val step = (towns.size / 12).coerceAtLeast(1)
        towns.filterIndexed { i, _ -> i % step == 0 }.take(12).forEachIndexed { idx, town ->
            val dest = towns[(idx * 4 + 7) % towns.size]
            val (sx, sy) = CalradiaNavGraph.clampToNearestLand(town.x + 16f, town.y + 16f)
            list.add(
                WorldParty(
                    id = "caravan_$idx",
                    name = "${town.name} Caravan",
                    type = WorldPartyType.CARAVAN,
                    factionId = town.factionId,
                    x = sx,
                    y = sy,
                    targetX = dest.x,
                    targetY = dest.y,
                    targetSettlementId = dest.id,
                    troops = listOf(
                        PartyTroopStack("merc_sellsword", 12),
                        PartyTroopStack("merc_watchman", 6)
                    ),
                    gold = 1800,
                    speed = 84f,
                    aiState = PartyAiState.TRADE,
                    routeWaypoints = CalradiaNavGraph.findLandRoute(sx, sy, dest.x, dest.y),
                    homeCulture = town.culture
                )
            )
        }

        // 14 Bandit / Raider Parties spread across Calradia dry land wilds
        val banditSpots = listOf(
            620f to 550f, 890f to 680f, 1180f to 360f, 1460f to 660f,
            1650f to 1010f, 1980f to 750f, 2240f to 850f, 2490f to 650f,
            2850f to 550f, 2940f to 960f, 1250f to 1880f, 1780f to 1960f,
            2360f to 1840f, 700f to 1250f
        )
        banditSpots.forEachIndexed { idx, (rawBx, rawBy) ->
            val (bx, by) = CalradiaNavGraph.clampToNearestLand(rawBx, rawBy)
            val (tx, ty) = CalradiaNavGraph.clampToNearestLand(bx + 85f, by - 55f)
            val looterCount = 7 + (idx % 5) * 2
            val raiderCount = 2 + (idx % 4)
            val banditName = when {
                by < 440f -> "Sea Raiders"
                by > 1650f -> "Desert Bandits"
                bx > 2550f -> "Steppe Marauders"
                bx in 900f..1350f -> "Forest Bandits"
                else -> "Mountain Looters"
            }
            list.add(
                WorldParty(
                    id = "bandit_$idx",
                    name = banditName,
                    type = WorldPartyType.BANDIT,
                    factionId = null,
                    x = bx,
                    y = by,
                    targetX = tx,
                    targetY = ty,
                    troops = listOf(
                        PartyTroopStack("bandit_looter", looterCount),
                        PartyTroopStack("bandit_raider", raiderCount)
                    ),
                    gold = 160 + idx * 45,
                    speed = 80f,
                    aiState = PartyAiState.RAID
                )
            )
        }

        return list
    }
}
