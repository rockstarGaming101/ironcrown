package com.example.engine

import com.example.audio.SoundManager
import com.example.data.WorldCatalog
import com.example.model.*
import kotlin.math.*
import kotlin.random.Random

object BattleEngine {

    private const val ARENA_W = 1600f
    private const val ARENA_H = 1000f
    private const val MAX_UNITS_PER_SIDE = 42

    fun createTournamentRoundBattle(state: CampaignState, session: TournamentSession): BattleState {
        val playerUnits = mutableListOf<BattleUnit>()
        val enemyUnits = mutableListOf<BattleUnit>()
        val loadout = session.loadout
        val playerColor = state.hero.bannerColorHex
        val rivalColors = listOf(0xFF9C3636L, 0xFF3E6F9EL, 0xFF7B4E93L)

        val heroAtk = when (loadout) {
            TournamentLoadout.SWORD_AND_SHIELD -> 28f + state.hero.prowess * 4f
            TournamentLoadout.DANE_GREATAXE -> 40f + state.hero.prowess * 4.5f
            TournamentLoadout.WARBOW_SKIRMISH -> 32f + state.hero.prowess * 4f
        }
        val heroRange = when (loadout) {
            TournamentLoadout.SWORD_AND_SHIELD -> 46f
            TournamentLoadout.DANE_GREATAXE -> 56f
            TournamentLoadout.WARBOW_SKIRMISH -> 360f
        }

        playerUnits.add(
            BattleUnit(
                id = "hero_player",
                troopId = "hero",
                name = state.hero.name,
                isPlayerTeam = true,
                isHero = true,
                formation = if (loadout.isRanged) TroopFormation.ARCHERS else TroopFormation.INFANTRY,
                tier = 6,
                x = ARENA_W / 2f,
                y = 770f,
                facingAngle = -PI.toFloat() / 2f,
                hp = state.hero.maxHp.toFloat(),
                maxHp = state.hero.maxHp.toFloat(),
                attack = heroAtk,
                armor = 20f,
                baseSpeed = 122f,
                attackRange = heroRange,
                isRanged = loadout.isRanged,
                isMounted = false,
                hasShield = loadout.hasShield,
                colorHex = playerColor,
                culture = state.hero.culture
            )
        )

        when (session.round) {
            1 -> {
                // Round 1: Player + 1 Arena Partner vs 4 Rivals
                playerUnits.add(
                    BattleUnit(
                        id = "tourney_ally_0", troopId = "merc_sellsword", name = "Arena Partner",
                        isPlayerTeam = true, formation = if (loadout.isRanged) TroopFormation.ARCHERS else TroopFormation.INFANTRY,
                        tier = 3, x = ARENA_W / 2f + 130f, y = 780f, facingAngle = -PI.toFloat() / 2f,
                        hp = 115f, maxHp = 115f, attack = 24f, armor = 16f, baseSpeed = 104f,
                        attackRange = heroRange, isRanged = loadout.isRanged, isMounted = false,
                        hasShield = loadout.hasShield, colorHex = playerColor
                    )
                )
                val rNames = listOf("Squire Brann", "Gorgor", "Veyra", "Tolan")
                repeat(4) { i ->
                    enemyUnits.add(
                        BattleUnit(
                            id = "tourney_r1_$i", troopId = "vla_footman", name = rNames[i],
                            isPlayerTeam = false, formation = if (loadout.isRanged) TroopFormation.ARCHERS else TroopFormation.INFANTRY,
                            tier = 3, x = 440f + i * 240f, y = 230f, facingAngle = PI.toFloat() / 2f,
                            hp = 105f, maxHp = 105f, attack = 21f, armor = 15f, baseSpeed = 100f,
                            attackRange = heroRange, isRanged = loadout.isRanged, isMounted = false,
                            hasShield = loadout.hasShield, colorHex = rivalColors[i % rivalColors.size]
                        )
                    )
                }
            }
            2 -> {
                // Round 2: Semifinal 2v2
                playerUnits.add(
                    BattleUnit(
                        id = "tourney_ally_semi", troopId = "vla_sergeant", name = "Tournament Ally",
                        isPlayerTeam = true, formation = if (loadout.isRanged) TroopFormation.ARCHERS else TroopFormation.INFANTRY,
                        tier = 4, x = ARENA_W / 2f + 120f, y = 770f, facingAngle = -PI.toFloat() / 2f,
                        hp = 128f, maxHp = 128f, attack = 27f, armor = 20f, baseSpeed = 106f,
                        attackRange = heroRange, isRanged = loadout.isRanged, isMounted = false,
                        hasShield = loadout.hasShield, colorHex = playerColor
                    )
                )
                val semiNames = listOf("Sir Calen", "Baroness Astrid")
                repeat(2) { i ->
                    enemyUnits.add(
                        BattleUnit(
                            id = "tourney_r2_$i", troopId = "vla_sergeant", name = semiNames[i],
                            isPlayerTeam = false, formation = if (loadout.isRanged) TroopFormation.ARCHERS else TroopFormation.INFANTRY,
                            tier = 4, x = 660f + i * 280f, y = 230f, facingAngle = PI.toFloat() / 2f,
                            hp = 142f, maxHp = 142f, attack = 28f, armor = 22f, baseSpeed = 106f,
                            attackRange = heroRange, isRanged = loadout.isRanged, isMounted = false,
                            hasShield = loadout.hasShield, colorHex = rivalColors[i]
                        )
                    )
                }
            }
            else -> {
                // Round 3: 1v1 Championship Final
                enemyUnits.add(
                    BattleUnit(
                        id = "tourney_champ", troopId = "emp_cataphract", name = "Reigning Champion Vaelor",
                        isPlayerTeam = false, formation = if (loadout.isRanged) TroopFormation.ARCHERS else TroopFormation.INFANTRY,
                        tier = 5, x = ARENA_W / 2f, y = 220f, facingAngle = PI.toFloat() / 2f,
                        hp = 205f, maxHp = 205f, attack = 34f, armor = 26f, baseSpeed = 112f,
                        attackRange = heroRange, isRanged = loadout.isRanged, isMounted = false,
                        hasShield = loadout.hasShield, colorHex = 0xFFB23A36L
                    )
                )
            }
        }

        val pillars = listOf(
            BattleObstacle(480f, 500f, 26f, ObstacleKind.ROCK),
            BattleObstacle(1120f, 500f, 26f, ObstacleKind.ROCK)
        )
        return BattleState(
            battleType = BattleType.TOURNAMENT,
            enemyName = "${session.townName} — ${session.roundTitle}",
            enemyPartyId = null,
            settlementId = session.townId,
            enemyFactionId = null,
            arenaWidth = ARENA_W,
            arenaHeight = ARENA_H,
            units = playerUnits + enemyUnits,
            obstacles = pillars,
            orders = TroopFormation.entries.associateWith { FormationOrder.CHARGE },
            holdPoints = emptyMap()
        )
    }

    fun createBattle(state: CampaignState, briefing: BattleBriefing): BattleState {
        val playerUnits = mutableListOf<BattleUnit>()
        val enemyUnits = mutableListOf<BattleUnit>()

        val playerColor = state.hero.bannerColorHex
        val enemyColor = state.factions.firstOrNull { it.id == briefing.enemyFactionId }?.colorHex ?: 0xFF8C3B2B

        // 1. Spawn Player Hero
        val weapon = WorldCatalog.equipmentCatalog[state.hero.weaponId]
        val armor = WorldCatalog.equipmentCatalog[state.hero.armorId]
        val shield = state.hero.shieldId?.let { WorldCatalog.equipmentCatalog[it] }
        val mount = state.hero.mountId?.let { WorldCatalog.equipmentCatalog[it] }

        val heroMounted = mount != null && briefing.battleType != BattleType.TOURNAMENT
        val heroSpeed = 125f + (mount?.speedBonus ?: 0f) + (weapon?.speedBonus ?: 0f) + (armor?.speedBonus ?: 0f)
        val heroAttack = (24f + state.hero.prowess * 4.5f + (weapon?.attackBonus ?: 16)) *
            (if (state.hero.culture == CultureId.VLANDIR && heroMounted) 1.15f else 1f)
        val heroArmor = (10f + (armor?.armorBonus ?: 10) + (shield?.armorBonus ?: 0) + (mount?.armorBonus ?: 0))

        playerUnits.add(
            BattleUnit(
                id = "hero_player",
                troopId = "hero",
                name = state.hero.name,
                isPlayerTeam = true,
                isHero = true,
                formation = if (heroMounted) TroopFormation.CAVALRY else TroopFormation.INFANTRY,
                tier = 6,
                x = ARENA_W / 2f,
                y = if (briefing.battleType == BattleType.SIEGE_ASSAULT) 840f else 780f,
                facingAngle = -PI.toFloat() / 2f,
                hp = state.hero.currentHp.toFloat().coerceAtLeast(50f),
                maxHp = state.hero.maxHp.toFloat(),
                attack = heroAttack,
                armor = heroArmor,
                baseSpeed = heroSpeed.coerceAtLeast(85f),
                attackRange = weapon?.range ?: 46f,
                isRanged = weapon?.isRanged == true && briefing.battleType != BattleType.TOURNAMENT,
                isMounted = heroMounted,
                hasShield = shield != null && weapon?.isRanged != true,
                colorHex = playerColor,
                culture = state.hero.culture
            )
        )

        if (briefing.battleType == BattleType.TOURNAMENT) {
            // 3 Allied arena fighters vs 4 Elite Champions
            repeat(3) { i ->
                playerUnits.add(
                    BattleUnit(
                        id = "tourney_ally_$i",
                        troopId = "merc_sellsword",
                        name = "Arena Teammate",
                        isPlayerTeam = true,
                        formation = TroopFormation.INFANTRY,
                        tier = 3,
                        x = 580f + i * 210f,
                        y = 780f,
                        facingAngle = -PI.toFloat() / 2f,
                        hp = 115f, maxHp = 115f, attack = 24f, armor = 18f, baseSpeed = 104f,
                        attackRange = 40f, isRanged = false, isMounted = false, hasShield = true,
                        colorHex = playerColor
                    )
                )
            }
            val champNames = listOf("Sir Calen", "Gorgor the Bold", "Veyra Blade", "Tournament Champion")
            repeat(4) { i ->
                enemyUnits.add(
                    BattleUnit(
                        id = "tourney_enemy_$i",
                        troopId = "vla_sergeant",
                        name = champNames[i],
                        isPlayerTeam = false,
                        formation = TroopFormation.INFANTRY,
                        tier = 4,
                        x = 500f + i * 200f,
                        y = 220f,
                        facingAngle = PI.toFloat() / 2f,
                        hp = 120f + i * 15f, maxHp = 120f + i * 15f, attack = 25f + i * 2f, armor = 20f,
                        baseSpeed = 104f, attackRange = 42f, isRanged = false, isMounted = false, hasShield = true,
                        colorHex = enemyColor
                    )
                )
            }
        } else {
            // Spawn Companions & Formation Captains (skip those dispatched on the overworld map)
            val activeCaptains = state.commanderRoles.filterKeys { !state.dispatchedCommanders.containsKey(it) }
            val boostedFormations = activeCaptains.values.toSet()

            state.clan.companionIds.forEachIndexed { idx, cid ->
                if (state.dispatchedCommanders.containsKey(cid)) return@forEachIndexed
                val cmp = WorldCatalog.findCommander(state, cid) ?: return@forEachIndexed
                val assignedForm = state.commanderRoles[cid] ?: cmp.specialty
                val isMountedCap = assignedForm == TroopFormation.CAVALRY || assignedForm == TroopFormation.HORSE_ARCHERS
                val isRangedCap = assignedForm == TroopFormation.ARCHERS || assignedForm == TroopFormation.HORSE_ARCHERS
                playerUnits.add(
                    BattleUnit(
                        id = "cmp_$cid",
                        troopId = "companion",
                        name = cmp.name,
                        isPlayerTeam = true,
                        isCompanion = true,
                        formation = assignedForm,
                        tier = 5,
                        x = ARENA_W / 2f - 90f + idx * 45f,
                        y = 790f,
                        facingAngle = -PI.toFloat() / 2f,
                        hp = cmp.maxHp.toFloat(),
                        maxHp = cmp.maxHp.toFloat(),
                        attack = cmp.attack.toFloat(),
                        armor = cmp.armor.toFloat(),
                        baseSpeed = if (isMountedCap) 168f else 110f,
                        attackRange = if (isRangedCap) 320f else 44f,
                        isRanged = isRangedCap,
                        isMounted = isMountedCap,
                        hasShield = !isRangedCap,
                        colorHex = playerColor,
                        culture = cmp.culture
                    )
                )
            }

            // Spawn Player Troops (with clean scale cap & +18% Formation Captain buffs)
            playerUnits.addAll(
                spawnUnitsFromStacks(
                    stacks = state.playerTroops,
                    isPlayer = true,
                    colorHex = playerColor,
                    culture = state.hero.culture,
                    isSiege = briefing.battleType == BattleType.SIEGE_ASSAULT,
                    boostedFormations = boostedFormations
                )
            )
            // Spawn Enemy Troops
            val enemyFactionCulture = state.factions.firstOrNull { it.id == briefing.enemyFactionId }?.culture
            enemyUnits.addAll(
                spawnUnitsFromStacks(
                    stacks = briefing.enemyTroops,
                    isPlayer = false,
                    colorHex = enemyColor,
                    culture = enemyFactionCulture,
                    isSiege = briefing.battleType == BattleType.SIEGE_ASSAULT,
                    boostedFormations = emptySet()
                )
            )
        }

        // Obstacles & Siege Walls
        val obstacles = mutableListOf<BattleObstacle>()
        var siegeGate: SiegeGateState? = null

        if (briefing.battleType == BattleType.SIEGE_ASSAULT) {
            siegeGate = SiegeGateState(x = ARENA_W / 2f, y = 330f, width = 150f, hp = 650f, maxHp = 650f)
            // Wall segments leaving gaps at x=340 (left ladder), x=800 (gate), x=1260 (right ladder)
            val wallXs = listOf(100f, 190f, 260f, 430f, 520f, 610f, 700f, 900f, 990f, 1080f, 1170f, 1350f, 1440f, 1520f)
            wallXs.forEach { wx ->
                obstacles.add(BattleObstacle(wx, 330f, 44f, ObstacleKind.CASTLE_WALL))
            }
        } else if (briefing.battleType != BattleType.TOURNAMENT) {
            repeat(10) { i ->
                val ox = 180f + (i * 135f) + Random.nextInt(-35, 35)
                val oy = 380f + (i % 3) * 110f + Random.nextInt(-30, 30)
                obstacles.add(
                    BattleObstacle(
                        ox, oy,
                        radius = if (i % 3 == 0) 28f else 22f,
                        kind = if (i % 3 == 0) ObstacleKind.ROCK else ObstacleKind.TREE
                    )
                )
            }
        }

        val defaultHoldPoints = mapOf(
            TroopFormation.INFANTRY to (ARENA_W / 2f to 670f),
            TroopFormation.ARCHERS to (ARENA_W / 2f to 770f),
            TroopFormation.CAVALRY to (ARENA_W * 0.22f to 730f),
            TroopFormation.HORSE_ARCHERS to (ARENA_W * 0.78f to 730f)
        )

        val defaultOrders = if (briefing.battleType == BattleType.SIEGE_ASSAULT) {
            mapOf(
                TroopFormation.INFANTRY to FormationOrder.CHARGE,
                TroopFormation.ARCHERS to FormationOrder.HOLD_POSITION,
                TroopFormation.CAVALRY to FormationOrder.CHARGE,
                TroopFormation.HORSE_ARCHERS to FormationOrder.SKIRMISH
            )
        } else {
            mapOf(
                TroopFormation.INFANTRY to FormationOrder.SHIELD_WALL,
                TroopFormation.ARCHERS to FormationOrder.HOLD_POSITION,
                TroopFormation.CAVALRY to FormationOrder.FOLLOW_ME,
                TroopFormation.HORSE_ARCHERS to FormationOrder.SKIRMISH
            )
        }

        val initialBattle = BattleState(
            battleType = briefing.battleType,
            enemyName = briefing.enemyName,
            enemyPartyId = briefing.enemyPartyId,
            settlementId = briefing.settlementId,
            enemyFactionId = briefing.enemyFactionId,
            arenaWidth = ARENA_W,
            arenaHeight = ARENA_H,
            units = playerUnits + enemyUnits,
            obstacles = obstacles,
            siegeGate = siegeGate,
            orders = defaultOrders,
            holdPoints = defaultHoldPoints,
            isDeploymentPhase = briefing.battleType != BattleType.TOURNAMENT,
            initialEnemyStacks = briefing.enemyTroops,
            initialPlayerStacks = state.playerTroops
        )
        return repositionPlayerFormationsToHoldPoints(initialBattle)
    }

    fun deployFormationAt(
        state: BattleState,
        selection: FormationSelection,
        arenaX: Float,
        arenaY: Float
    ): BattleState {
        val clampedY = if (state.isDeploymentPhase) {
            arenaY.coerceIn(510f, state.arenaHeight - 70f)
        } else {
            arenaY.coerceIn(80f, state.arenaHeight - 80f)
        }
        val clampedX = arenaX.coerceIn(90f, state.arenaWidth - 90f)
        val nextPoints = state.holdPoints.toMutableMap()
        val nextOrders = state.orders.toMutableMap()
        val targetFormations = formationsForSelection(selection)

        targetFormations.forEachIndexed { idx, f ->
            val offsetX = if (targetFormations.size > 1) (idx - 1.5f) * 140f else 0f
            nextPoints[f] = (clampedX + offsetX).coerceIn(90f, state.arenaWidth - 90f) to clampedY
            val existing = nextOrders[f]
            if (existing != FormationOrder.SHIELD_WALL &&
                existing != FormationOrder.FLANK_LEFT &&
                existing != FormationOrder.FLANK_RIGHT
            ) {
                nextOrders[f] = FormationOrder.HOLD_POSITION
            }
        }
        val updated = state.copy(holdPoints = nextPoints, orders = nextOrders)
        return if (state.isDeploymentPhase) {
            repositionPlayerFormationsToHoldPoints(updated, targetFormations.toSet())
        } else updated
    }

    fun applyTacticalPreset(state: BattleState, preset: TacticalPreset): BattleState {
        val cx = state.arenaWidth / 2f
        val (orders, points) = when (preset) {
            TacticalPreset.BALANCED -> Pair(
                mapOf(
                    TroopFormation.INFANTRY to FormationOrder.SHIELD_WALL,
                    TroopFormation.ARCHERS to FormationOrder.HOLD_POSITION,
                    TroopFormation.CAVALRY to FormationOrder.FOLLOW_ME,
                    TroopFormation.HORSE_ARCHERS to FormationOrder.SKIRMISH
                ),
                mapOf(
                    TroopFormation.INFANTRY to (cx to 660f),
                    TroopFormation.ARCHERS to (cx to 780f),
                    TroopFormation.CAVALRY to (cx - 420f to 720f),
                    TroopFormation.HORSE_ARCHERS to (cx + 420f to 720f)
                )
            )
            TacticalPreset.HORSE_ARCHER_FLANK -> Pair(
                mapOf(
                    TroopFormation.INFANTRY to FormationOrder.SHIELD_WALL,
                    TroopFormation.ARCHERS to FormationOrder.HOLD_POSITION,
                    TroopFormation.CAVALRY to FormationOrder.FLANK_LEFT,
                    TroopFormation.HORSE_ARCHERS to FormationOrder.FLANK_RIGHT
                ),
                mapOf(
                    TroopFormation.INFANTRY to (cx to 660f),
                    TroopFormation.ARCHERS to (cx to 790f),
                    TroopFormation.CAVALRY to (210f to 620f),
                    TroopFormation.HORSE_ARCHERS to (state.arenaWidth - 210f to 620f)
                )
            )
            TacticalPreset.HAMMER_AND_ANVIL -> Pair(
                mapOf(
                    TroopFormation.INFANTRY to FormationOrder.SHIELD_WALL,
                    TroopFormation.ARCHERS to FormationOrder.HOLD_POSITION,
                    TroopFormation.CAVALRY to FormationOrder.FLANK_RIGHT,
                    TroopFormation.HORSE_ARCHERS to FormationOrder.FLANK_LEFT
                ),
                mapOf(
                    TroopFormation.INFANTRY to (cx to 610f),
                    TroopFormation.ARCHERS to (cx to 750f),
                    TroopFormation.CAVALRY to (state.arenaWidth - 220f to 650f),
                    TroopFormation.HORSE_ARCHERS to (220f to 650f)
                )
            )
            TacticalPreset.SHIELD_FORTRESS -> Pair(
                mapOf(
                    TroopFormation.INFANTRY to FormationOrder.SHIELD_WALL,
                    TroopFormation.ARCHERS to FormationOrder.HOLD_POSITION,
                    TroopFormation.CAVALRY to FormationOrder.HOLD_POSITION,
                    TroopFormation.HORSE_ARCHERS to FormationOrder.HOLD_POSITION
                ),
                mapOf(
                    TroopFormation.INFANTRY to (cx to 680f),
                    TroopFormation.ARCHERS to (cx to 765f),
                    TroopFormation.CAVALRY to (cx - 210f to 740f),
                    TroopFormation.HORSE_ARCHERS to (cx + 210f to 740f)
                )
            )
        }
        val next = state.copy(orders = orders, holdPoints = points)
        return if (state.isDeploymentPhase) repositionPlayerFormationsToHoldPoints(next) else next
    }

    private fun formationsForSelection(sel: FormationSelection): List<TroopFormation> = when (sel) {
        FormationSelection.ALL -> TroopFormation.entries
        FormationSelection.INFANTRY -> listOf(TroopFormation.INFANTRY)
        FormationSelection.ARCHERS -> listOf(TroopFormation.ARCHERS)
        FormationSelection.CAVALRY -> listOf(TroopFormation.CAVALRY)
        FormationSelection.HORSE_ARCHERS -> listOf(TroopFormation.HORSE_ARCHERS)
    }

    private fun repositionPlayerFormationsToHoldPoints(
        state: BattleState,
        onlyFormations: Set<TroopFormation> = TroopFormation.entries.toSet()
    ): BattleState {
        if (state.battleType == BattleType.TOURNAMENT) return state
        val groupedIndices = mutableMapOf<TroopFormation, MutableList<Int>>()
        state.units.forEachIndexed { idx, unit ->
            if (unit.isPlayerTeam && unit.alive && !unit.isHero && unit.formation in onlyFormations) {
                groupedIndices.getOrPut(unit.formation) { mutableListOf() }.add(idx)
            }
        }
        val updated = state.units.toMutableList()
        groupedIndices.forEach { (formation, indices) ->
            val anchor = state.holdPoints[formation] ?: return@forEach
            val cols = min(8, max(3, indices.size))
            indices.forEachIndexed { k, unitIdx ->
                val col = k % cols
                val row = k / cols
                val ux = (anchor.first + (col - (cols - 1) / 2f) * 38f).coerceIn(70f, state.arenaWidth - 70f)
                val uy = (anchor.second + row * 38f).coerceIn(500f, state.arenaHeight - 60f)
                updated[unitIdx] = updated[unitIdx].copy(x = ux, y = uy, facingAngle = -PI.toFloat() / 2f)
            }
        }
        return state.copy(units = updated)
    }

    private fun spawnUnitsFromStacks(
        stacks: List<PartyTroopStack>,
        isPlayer: Boolean,
        colorHex: Long,
        culture: CultureId?,
        isSiege: Boolean,
        boostedFormations: Set<TroopFormation> = emptySet()
    ): List<BattleUnit> {
        val total = stacks.sumOf { it.healthyCount }.coerceAtLeast(1)
        val scaleRatio = if (total > MAX_UNITS_PER_SIDE) total.toFloat() / MAX_UNITS_PER_SIDE else 1f
        val hpMultiplier = scaleRatio.coerceAtLeast(1f)

        val expanded = mutableListOf<TroopType>()
        stacks.forEach { stack ->
            val type = WorldCatalog.troops[stack.troopId] ?: return@forEach
            val spawnCount = if (scaleRatio > 1f) {
                max(1, (stack.healthyCount / scaleRatio).roundToInt())
            } else stack.healthyCount
            repeat(spawnCount) { expanded.add(type) }
        }

        val capped = expanded.take(MAX_UNITS_PER_SIDE)
        return capped.mapIndexed { idx, type ->
            val col = idx % 14
            val row = idx / 14
            val baseX = 320f + col * 70f + Random.nextInt(-10, 11)
            val baseY = if (isPlayer) {
                when (type.formation) {
                    TroopFormation.INFANTRY -> 670f + row * 38f
                    TroopFormation.ARCHERS -> 760f + row * 38f
                    TroopFormation.CAVALRY -> 710f + row * 42f
                    TroopFormation.HORSE_ARCHERS -> 730f + row * 42f
                }
            } else {
                if (isSiege) {
                    when (type.formation) {
                        TroopFormation.ARCHERS, TroopFormation.HORSE_ARCHERS -> 255f + row * 24f
                        else -> 185f + row * 34f
                    }
                } else {
                    when (type.formation) {
                        TroopFormation.INFANTRY -> 290f - row * 38f
                        TroopFormation.ARCHERS -> 190f - row * 38f
                        TroopFormation.CAVALRY -> 240f - row * 40f
                        TroopFormation.HORSE_ARCHERS -> 220f - row * 40f
                    }
                }
            }

            val archerMult = if (isPlayer && culture == CultureId.BATTANIA && type.isRanged) 1.2f else 1f
            val armorMult = if (isPlayer && culture == CultureId.EMPIRE && type.formation == TroopFormation.INFANTRY) 1.15f else 1f
            val infantryAtkMult = if (isPlayer && culture == CultureId.STYRGJA && type.formation == TroopFormation.INFANTRY) 1.15f else 1f
            val captainMult = if (isPlayer && type.formation in boostedFormations) 1.18f else 1f

            BattleUnit(
                id = "${if (isPlayer) "p" else "e"}_${type.id}_$idx",
                troopId = type.id,
                name = type.name,
                isPlayerTeam = isPlayer,
                formation = type.formation,
                tier = type.tier,
                x = baseX.coerceIn(90f, ARENA_W - 90f),
                y = baseY.coerceIn(70f, ARENA_H - 70f),
                facingAngle = if (isPlayer) -PI.toFloat() / 2f else PI.toFloat() / 2f,
                hp = type.maxHp * hpMultiplier,
                maxHp = type.maxHp * hpMultiplier,
                attack = type.attack * archerMult * infantryAtkMult * captainMult,
                armor = type.armor * armorMult * captainMult,
                baseSpeed = type.speed,
                attackRange = type.range,
                isRanged = type.isRanged,
                isMounted = type.isMounted,
                hasShield = type.hasShield,
                colorHex = colorHex,
                culture = type.culture ?: culture
            )
        }
    }

    fun triggerPlayerAttack(state: BattleState): BattleState {
        if (state.isFinished) return state
        val hero = state.heroUnit ?: return state
        if (!hero.alive || hero.attackCooldown > 0f) return state

        val newUnits = state.units.toMutableList()
        val newProjectiles = state.projectiles.toMutableList()
        val newParticles = state.particles.toMutableList()
        val newPops = state.damagePops.toMutableList()
        val killFeed = state.killFeed.toMutableList()
        var gate = state.siegeGate

        val heroIdx = newUnits.indexOfFirst { it.id == hero.id }
        if (heroIdx < 0) return state

        var hitAny = false
        var blockedAny = false
        var shake = state.screenShakeTimer

        if (hero.isRanged) {
            SoundManager.playArrowShoot()
            val vx = cos(hero.facingAngle) * 520f
            val vy = sin(hero.facingAngle) * 520f
            newProjectiles.add(
                BattleProjectile(
                    id = "proj_hero_${System.nanoTime()}",
                    isPlayerTeam = true,
                    x = hero.x + cos(hero.facingAngle) * 20f,
                    y = hero.y + sin(hero.facingAngle) * 20f,
                    vx = vx,
                    vy = vy,
                    damage = hero.attack,
                    lifeRemaining = 1.2f
                )
            )
        } else {
            val speedMag = hypot(hero.vx, hero.vy)
            val momentumMult = 1f + (speedMag / 180f).coerceAtMost(0.65f)
            val strikeReach = hero.attackRange + 28f

            if (gate != null && !gate.isBreached && abs(hero.x - gate.x) < gate.width / 2f + 30f && abs(hero.y - gate.y) < 55f) {
                val dmg = hero.attack * 1.4f
                gate = gate.copy(hp = (gate.hp - dmg).coerceAtLeast(0f))
                hitAny = true
                spawnSparks(newParticles, hero.x, gate.y, 0xFFD9A64AL, 6)
                newPops.add(DamagePop("-${dmg.toInt()}", gate.x, gate.y - 20f, 0xFFF3D58DL))
                if (gate.isBreached) killFeed.add(0, "${hero.name} shattered the fortress gate!")
            }

            newUnits.forEachIndexed { idx, target ->
                if (target.alive && !target.isPlayerTeam) {
                    val d = hypot(target.x - hero.x, target.y - hero.y)
                    if (d <= strikeReach) {
                        hitAny = true
                        if (target.isBlocking) blockedAny = true
                        val isFlank = isFlankingStrike(hero.x, hero.y, target)
                        val flankMult = if (isFlank) 1.35f else 1f
                        val rawDmg = hero.attack * momentumMult * flankMult
                        val mitigated = (rawDmg - target.armor * 0.35f).coerceAtLeast(8f) * if (target.isBlocking && !isFlank) 0.4f else 1f
                        val nextHp = target.hp - mitigated
                        spawnSparks(newParticles, target.x, target.y, if (target.isBlocking) 0xFFF3D58DL else 0xFFB82B2BL, 5)
                        newPops.add(
                            DamagePop(
                                text = if (isFlank) "FLANK -${mitigated.toInt()}!" else "-${mitigated.toInt()}",
                                x = target.x,
                                y = target.y - 22f,
                                colorHex = if (isFlank) 0xFFFFD166L else 0xFFF5ECE0L
                            )
                        )
                        if (isFlank) shake = max(shake, 0.14f)
                        if (nextHp <= 0f) {
                            newUnits[idx] = target.copy(hp = 0f, alive = false, hitFlashTimer = 0.2f)
                            killFeed.add(0, "${hero.name} slew ${target.name}")
                        } else {
                            newUnits[idx] = target.copy(hp = nextHp, hitFlashTimer = 0.16f)
                        }
                    }
                }
            }
            when {
                blockedAny -> SoundManager.playShieldBlock()
                hitAny -> SoundManager.playSwordClash()
                else -> SoundManager.playSwordSwing()
            }
        }

        newUnits[heroIdx] = hero.copy(attackCooldown = 0.42f, swingAnimTimer = 0.25f)
        return state.copy(
            units = newUnits,
            projectiles = newProjectiles,
            particles = newParticles.takeLast(90),
            damagePops = newPops.takeLast(24),
            siegeGate = gate,
            screenShakeTimer = shake,
            killFeed = killFeed.take(6)
        )
    }

    /**
     * Heavy Tactical Ability (Power Cleave / Shield Bash / Fan Volley):
     * Deals 1.85x damage in wide arc, breaks enemy blocks, knocks foes back, and triggers screen shake.
     */
    fun triggerPlayerPowerStrike(state: BattleState): BattleState {
        if (state.isFinished || state.isDeploymentPhase || state.heroSpecialCooldown > 0f) return state
        val hero = state.heroUnit ?: return state
        if (!hero.alive) return state

        val newUnits = state.units.toMutableList()
        val newProjectiles = state.projectiles.toMutableList()
        val newParticles = state.particles.toMutableList()
        val newPops = state.damagePops.toMutableList()
        val killFeed = state.killFeed.toMutableList()
        var gate = state.siegeGate
        val heroIdx = newUnits.indexOfFirst { it.id == hero.id }
        if (heroIdx < 0) return state

        if (hero.isRanged) {
            SoundManager.playArrowShoot()
            listOf(-0.18f, 0f, 0.18f).forEach { offset ->
                val ang = hero.facingAngle + offset
                newProjectiles.add(
                    BattleProjectile(
                        id = "proj_pow_${System.nanoTime()}_$offset",
                        isPlayerTeam = true,
                        x = hero.x + cos(ang) * 20f,
                        y = hero.y + sin(ang) * 20f,
                        vx = cos(ang) * 560f,
                        vy = sin(ang) * 560f,
                        damage = hero.attack * 1.45f,
                        lifeRemaining = 1.25f
                    )
                )
            }
            newPops.add(DamagePop("VOLLEY!", hero.x, hero.y - 26f, 0xFFF3D58DL))
        } else {
            SoundManager.playSwordClash()
            val reach = hero.attackRange + 58f
            if (gate != null && !gate.isBreached && abs(hero.x - gate.x) < gate.width / 2f + 45f && abs(hero.y - gate.y) < 70f) {
                val gDmg = hero.attack * 2.4f
                gate = gate.copy(hp = (gate.hp - gDmg).coerceAtLeast(0f))
                spawnSparks(newParticles, gate.x, gate.y, 0xFFD9A64AL, 12)
                newPops.add(DamagePop("CRUSH -${gDmg.toInt()}!", gate.x, gate.y - 24f, 0xFFFFD166L))
            }

            var hitCount = 0
            newUnits.forEachIndexed { idx, target ->
                if (target.alive && !target.isPlayerTeam) {
                    val d = hypot(target.x - hero.x, target.y - hero.y)
                    if (d <= reach) {
                        hitCount++
                        val rawDmg = hero.attack * 1.85f
                        val mitigated = (rawDmg - target.armor * 0.22f).coerceAtLeast(14f)
                        val nextHp = target.hp - mitigated
                        val pushDist = 28f
                        val dirX = if (d > 1f) (target.x - hero.x) / d else cos(hero.facingAngle)
                        val dirY = if (d > 1f) (target.y - hero.y) / d else sin(hero.facingAngle)
                        val px = (target.x + dirX * pushDist).coerceIn(30f, state.arenaWidth - 30f)
                        val py = (target.y + dirY * pushDist).coerceIn(30f, state.arenaHeight - 30f)

                        spawnSparks(newParticles, target.x, target.y, 0xFFD9A64AL, 8)
                        spawnSparks(newParticles, target.x, target.y, 0xFFA62626L, 5)
                        newPops.add(DamagePop("BASH -${mitigated.toInt()}!", target.x, target.y - 24f, 0xFFFFD166L))
                        if (nextHp <= 0f) {
                            newUnits[idx] = target.copy(hp = 0f, alive = false, hitFlashTimer = 0.25f)
                            killFeed.add(0, "${hero.name} crushed ${target.name}!")
                        } else {
                            newUnits[idx] = target.copy(
                                x = px, y = py,
                                hp = nextHp,
                                isBlocking = false,
                                attackCooldown = 0.9f,
                                hitFlashTimer = 0.22f
                            )
                        }
                    }
                }
            }
            if (hitCount == 0) {
                spawnSparks(newParticles, hero.x + cos(hero.facingAngle) * 32f, hero.y + sin(hero.facingAngle) * 32f, 0xFFF3D58DL, 7)
            }
        }

        newUnits[heroIdx] = hero.copy(attackCooldown = 0.50f, swingAnimTimer = 0.34f)
        return state.copy(
            units = newUnits,
            projectiles = newProjectiles,
            particles = newParticles.takeLast(90),
            damagePops = newPops.takeLast(24),
            siegeGate = gate,
            heroSpecialCooldown = 6.0f,
            screenShakeTimer = 0.26f,
            killFeed = killFeed.take(6)
        )
    }

    fun triggerRallyHorn(state: BattleState): BattleState {
        if (state.isFinished || state.rallyCooldown > 0f) return state
        val hero = state.heroUnit ?: return state
        if (!hero.alive) return state
        SoundManager.playWarHorn()
        val feed = (listOf("${hero.name} sounded the War Horn! (+25% Attack & Speed)") + state.killFeed).take(6)
        val pops = (state.damagePops + DamagePop("WAR HORN!", hero.x, hero.y - 28f, 0xFFF3D58DL)).takeLast(24)
        return state.copy(
            rallyCooldown = 14f,
            rallyActiveTimer = 5f,
            damagePops = pops,
            killFeed = feed
        )
    }

    private fun isFlankingStrike(attackerX: Float, attackerY: Float, target: BattleUnit): Boolean {
        val toAttackerAng = atan2(attackerY - target.y, attackerX - target.x)
        var diff = abs(toAttackerAng - target.facingAngle)
        while (diff > PI) diff = abs(diff - 2f * PI.toFloat())
        return diff > 1.35f // Outside ~77 deg front cone
    }

    private fun spawnSparks(list: MutableList<BattleParticle>, x: Float, y: Float, colorHex: Long, count: Int) {
        repeat(count) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 45f + Random.nextFloat() * 110f
            val life = 0.25f + Random.nextFloat() * 0.25f
            list.add(
                BattleParticle(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    colorHex = colorHex,
                    radius = 2.5f + Random.nextFloat() * 2.5f,
                    life = life,
                    maxLife = life
                )
            )
        }
    }

    fun stepBattle(state: BattleState, rawDt: Float): BattleState {
        if (state.isFinished || state.isDeploymentPhase) return state
        val dt = (rawDt * state.battleSpeed).coerceAtMost(0.05f)

        val units = state.units.toMutableList()
        val projectiles = state.projectiles.toMutableList()
        val nextParticles = state.particles.mapNotNull { pt ->
            val rem = pt.life - dt
            if (rem <= 0f) null
            else pt.copy(x = pt.x + pt.vx * dt, y = pt.y + pt.vy * dt, life = rem)
        }.toMutableList()
        val nextPops = state.damagePops.mapNotNull { dp ->
            val rem = dp.life - dt
            if (rem <= 0f) null
            else dp.copy(y = dp.y - 26f * dt, life = rem)
        }.toMutableList()
        val killFeed = state.killFeed.toMutableList()
        var gate = state.siegeGate
        val rallyActive = state.rallyActiveTimer > 0f

        val heroIdx = units.indexOfFirst { it.isHero }
        val hero = if (heroIdx >= 0) units[heroIdx] else null

        // 1. Update Hero movement from virtual joystick
        if (hero != null && hero.alive) {
            val joyMag = hypot(state.joystickDx, state.joystickDy)
            val speedFactor = (if (state.heroBlocking) 0.55f else 1f) * (if (rallyActive) 1.2f else 1f)
            val vx = if (joyMag > 0.08f) state.joystickDx * hero.baseSpeed * speedFactor else 0f
            val vy = if (joyMag > 0.08f) state.joystickDy * hero.baseSpeed * speedFactor else 0f
            var nx = (hero.x + vx * dt).coerceIn(30f, state.arenaWidth - 30f)
            var ny = (hero.y + vy * dt).coerceIn(30f, state.arenaHeight - 30f)
            val angle = if (joyMag > 0.1f) atan2(vy, vx) else hero.facingAngle

            val resolved = resolveCollisions(nx, ny, 16f, state.obstacles, gate)
            nx = resolved.first
            ny = resolved.second

            units[heroIdx] = hero.copy(
                x = nx, y = ny, vx = vx, vy = vy,
                facingAngle = angle,
                isBlocking = state.heroBlocking && hero.hasShield,
                attackCooldown = (hero.attackCooldown - dt).coerceAtLeast(0f),
                swingAnimTimer = (hero.swingAnimTimer - dt).coerceAtLeast(0f),
                hitFlashTimer = (hero.hitFlashTimer - dt).coerceAtLeast(0f)
            )
        }

        // Compute average enemy center for dynamic flanking sweeps
        val aliveEnemies = units.filter { it.alive && !it.isPlayerTeam }
        val enemyCenterX = if (aliveEnemies.isNotEmpty()) aliveEnemies.map { it.x }.average().toFloat() else state.arenaWidth / 2f
        val enemyCenterY = if (aliveEnemies.isNotEmpty()) aliveEnemies.map { it.y }.average().toFloat() else 260f

        // 2. Update AI Units
        for (i in units.indices) {
            val u = units[i]
            if (!u.alive || u.isHero) continue

            val nextCd = (u.attackCooldown - dt).coerceAtLeast(0f)
            val nextSwing = (u.swingAnimTimer - dt).coerceAtLeast(0f)
            val nextFlash = (u.hitFlashTimer - dt).coerceAtLeast(0f)

            val nearestEnemyIdx = findNearestEnemy(u, units)
            val enemy = if (nearestEnemyIdx >= 0) units[nearestEnemyIdx] else null

            val order = if (u.isPlayerTeam) {
                state.orders[u.formation] ?: FormationOrder.CHARGE
            } else {
                // Enemy AI logic
                if (state.battleType == BattleType.SIEGE_ASSAULT && u.isRanged) FormationOrder.HOLD_POSITION
                else if (u.formation == TroopFormation.HORSE_ARCHERS) FormationOrder.SKIRMISH
                else FormationOrder.CHARGE
            }

            var moveX = 0f
            var moveY = 0f
            var blocking = false
            var facing = u.facingAngle
            var usedAttack = false

            if (enemy != null) {
                val dx = enemy.x - u.x
                val dy = enemy.y - u.y
                val dist = hypot(dx, dy)
                facing = atan2(dy, dx)

                // Check Siege Gate assault for attacking melee
                val curGate = gate
                val gateBlocked = curGate != null && !curGate.isBreached && u.isPlayerTeam && !u.isRanged && u.y > curGate.y + 18f
                if (gateBlocked && curGate != null && abs(u.x - curGate.x) < 120f) {
                    val gDist = hypot(curGate.x - u.x, curGate.y - u.y)
                    if (gDist < 60f) {
                        if (nextCd <= 0f) {
                            gate = curGate.copy(hp = (curGate.hp - u.attack * 0.8f).coerceAtLeast(0f))
                            usedAttack = true
                            if (gate?.isBreached == true) killFeed.add(0, "The fortress gate is breached!")
                        }
                    } else {
                        moveX = (curGate.x - u.x) / gDist
                        moveY = (curGate.y - u.y) / gDist
                    }
                } else {
                    when (order) {
                        FormationOrder.FOLLOW_ME -> {
                            val anchor = hero?.takeIf { it.alive }
                            if (anchor != null) {
                                val adx = anchor.x - u.x
                                val ady = anchor.y + 52f - u.y
                                val adist = hypot(adx, ady)
                                if (adist > 75f) {
                                    moveX = adx / adist; moveY = ady / adist
                                } else if (dist <= u.attackRange) {
                                    // Fight nearby threat
                                }
                            }
                        }
                        FormationOrder.HOLD_POSITION, FormationOrder.SHIELD_WALL -> {
                            blocking = (order == FormationOrder.SHIELD_WALL && u.hasShield)
                            val hold = if (u.isPlayerTeam) state.holdPoints[u.formation] else null
                            if (hold != null) {
                                val hdx = hold.first - u.x
                                val hdy = hold.second - u.y
                                val hdist = hypot(hdx, hdy)
                                if (hdist > 65f) {
                                    moveX = hdx / hdist; moveY = hdy / hdist
                                }
                            }
                            if (dist <= u.attackRange + 22f && !u.isRanged) {
                                moveX = dx / dist.coerceAtLeast(1f)
                                moveY = dy / dist.coerceAtLeast(1f)
                            }
                        }
                        FormationOrder.SKIRMISH -> {
                            if (u.isRanged) {
                                if (dist < 165f) {
                                    moveX = -dx / dist.coerceAtLeast(1f)
                                    moveY = -dy / dist.coerceAtLeast(1f)
                                } else if (dist > u.attackRange * 0.9f) {
                                    moveX = dx / dist.coerceAtLeast(1f)
                                    moveY = dy / dist.coerceAtLeast(1f)
                                }
                            } else {
                                moveX = dx / dist.coerceAtLeast(1f)
                                moveY = dy / dist.coerceAtLeast(1f)
                            }
                        }
                        FormationOrder.CHARGE -> {
                            if (dist > u.attackRange * 0.85f) {
                                moveX = dx / dist.coerceAtLeast(1f)
                                moveY = dy / dist.coerceAtLeast(1f)
                            }
                        }
                        FormationOrder.FLANK_LEFT, FormationOrder.FLANK_RIGHT -> {
                            val dir = if (order == FormationOrder.FLANK_LEFT) -1f else 1f
                            val flankX = (enemyCenterX + dir * 390f).coerceIn(110f, state.arenaWidth - 110f)
                            val flankY = (enemyCenterY - 15f).coerceIn(95f, state.arenaHeight - 140f)
                            val stillSweeping = abs(u.x - flankX) > 135f && u.y > enemyCenterY + 45f
                            if (stillSweeping) {
                                val fdx = flankX - u.x
                                val fdy = flankY - u.y
                                val fdist = hypot(fdx, fdy).coerceAtLeast(1f)
                                moveX = fdx / fdist
                                moveY = fdy / fdist
                            } else if (u.isRanged) {
                                // Horse archers / skirmishers orbit enemy flank at effective bow range
                                if (dist < 175f) {
                                    moveX = -dx / dist.coerceAtLeast(1f)
                                    moveY = -dy / dist.coerceAtLeast(1f)
                                } else if (dist > u.attackRange * 0.85f) {
                                    moveX = dx / dist.coerceAtLeast(1f)
                                    moveY = dy / dist.coerceAtLeast(1f)
                                }
                            } else {
                                // Cavalry / flankers crash inward from the flank
                                if (dist > u.attackRange * 0.85f) {
                                    moveX = dx / dist.coerceAtLeast(1f)
                                    moveY = dy / dist.coerceAtLeast(1f)
                                }
                            }
                        }
                    }

                    // Combat Attack Check
                    if (!usedAttack && dist <= u.attackRange && nextCd <= 0f) {
                        usedAttack = true
                        val atkBuff = if (u.isPlayerTeam && rallyActive) 1.25f else 1f
                        if (u.isRanged) {
                            val projSpeed = 480f
                            val spread = (Random.nextFloat() - 0.5f) * 0.08f
                            val ang = facing + spread
                            projectiles.add(
                                BattleProjectile(
                                    id = "proj_${u.id}_${System.nanoTime()}",
                                    isPlayerTeam = u.isPlayerTeam,
                                    x = u.x + cos(ang) * 14f,
                                    y = u.y + sin(ang) * 14f,
                                    vx = cos(ang) * projSpeed,
                                    vy = sin(ang) * projSpeed,
                                    damage = u.attack * atkBuff,
                                    lifeRemaining = 1.15f
                                )
                            )
                        } else if (nearestEnemyIdx >= 0) {
                            val currentSpeed = hypot(u.vx, u.vy)
                            val chargeBonus = if (u.isMounted && currentSpeed > 110f) 1.45f else 1f
                            val isFlank = isFlankingStrike(u.x, u.y, enemy)
                            val flankBonus = if (isFlank) 1.35f else 1f
                            val dmg = u.attack * atkBuff * chargeBonus * flankBonus
                            val mitigated = (dmg - enemy.armor * 0.35f).coerceAtLeast(5f) *
                                (if (enemy.isBlocking && !isFlank) 0.35f else 1f)
                            val newHp = enemy.hp - mitigated
                            if (nextParticles.size < 85 && Random.nextFloat() < 0.45f) {
                                spawnSparks(nextParticles, enemy.x, enemy.y, if (enemy.isBlocking) 0xFFF3D58DL else 0xFFA62626L, 2)
                            }
                            if (isFlank && nextPops.size < 20 && Random.nextFloat() < 0.35f) {
                                nextPops.add(DamagePop("FLANK -${mitigated.toInt()}", enemy.x, enemy.y - 18f, 0xFFFFD166L))
                            }
                            if (newHp <= 0f) {
                                units[nearestEnemyIdx] = enemy.copy(hp = 0f, alive = false, hitFlashTimer = 0.2f)
                                if (units[nearestEnemyIdx].isHero) {
                                    killFeed.add(0, "${enemy.name} fell in battle!")
                                }
                            } else {
                                units[nearestEnemyIdx] = enemy.copy(hp = newHp, hitFlashTimer = 0.14f)
                            }
                        }
                    }
                }
            }

            // Soft separation from teammates so troops form a legible 2D battle line instead of stacking on 1 pixel
            var sepX = 0f
            var sepY = 0f
            for (j in units.indices) {
                if (i == j) continue
                val other = units[j]
                if (!other.alive) continue
                val sdx = u.x - other.x
                val sdy = u.y - other.y
                val sd2 = sdx * sdx + sdy * sdy
                if (sd2 in 0.1f..576f) { // within 24px
                    val sd = sqrt(sd2)
                    sepX += (sdx / sd) * (24f - sd) * 0.06f
                    sepY += (sdy / sd) * (24f - sd) * 0.06f
                }
            }

            val spdMult = (if (blocking) 0.55f else 1f) * (if (u.isPlayerTeam && rallyActive) 1.2f else 1f)
            val vx = (moveX * u.baseSpeed * spdMult) + sepX * 30f
            val vy = (moveY * u.baseSpeed * spdMult) + sepY * 30f
            val rawNx = (u.x + vx * dt).coerceIn(28f, state.arenaWidth - 28f)
            val rawNy = (u.y + vy * dt).coerceIn(28f, state.arenaHeight - 28f)
            val (nx, ny) = resolveCollisions(rawNx, rawNy, 12f, state.obstacles, gate)

            units[i] = u.copy(
                x = nx,
                y = ny,
                vx = vx,
                vy = vy,
                facingAngle = facing,
                isBlocking = blocking,
                attackCooldown = if (usedAttack) (if (u.isRanged) 1.35f else 0.72f) else nextCd,
                swingAnimTimer = if (usedAttack) 0.22f else nextSwing,
                hitFlashTimer = nextFlash
            )
        }

        // 3. Step Projectiles
        val survivingProjectiles = mutableListOf<BattleProjectile>()
        for (p in projectiles) {
            val rem = p.lifeRemaining - dt
            if (rem <= 0f) continue
            val px = p.x + p.vx * dt
            val py = p.y + p.vy * dt
            if (px < 0f || px > state.arenaWidth || py < 0f || py > state.arenaHeight) continue

            // Hit wall/rock?
            val hitWall = state.obstacles.any { obs ->
                obs.kind != ObstacleKind.TREE && hypot(px - obs.x, py - obs.y) < obs.radius
            }
            if (hitWall) continue

            var hitTarget = false
            for (uIdx in units.indices) {
                val u = units[uIdx]
                if (!u.alive || u.isPlayerTeam == p.isPlayerTeam) continue
                if (hypot(px - u.x, py - u.y) < 16f) {
                    val shieldCut = if (u.isBlocking || (u.hasShield && Random.nextFloat() < 0.28f)) 0.30f else 1f
                    val dmg = ((p.damage - u.armor * 0.28f).coerceAtLeast(6f)) * shieldCut
                    val nextHp = u.hp - dmg
                    if (nextParticles.size < 85) {
                        spawnSparks(nextParticles, u.x, u.y, 0xFFA62626L, 3)
                    }
                    if (nextHp <= 0f) {
                        units[uIdx] = u.copy(hp = 0f, alive = false, hitFlashTimer = 0.2f)
                        if (u.isHero) killFeed.add(0, "${u.name} was struck down by an arrow!")
                    } else {
                        units[uIdx] = u.copy(hp = nextHp, hitFlashTimer = 0.12f)
                    }
                    hitTarget = true
                    break
                }
            }
            if (!hitTarget) {
                survivingProjectiles.add(p.copy(x = px, y = py, lifeRemaining = rem))
            }
        }

        // 4. Victory / Defeat Check
        val playerAlive = units.count { it.isPlayerTeam && it.alive }
        val enemyAlive = units.count { !it.isPlayerTeam && it.alive }
        val heroDead = units.firstOrNull { it.isHero }?.alive == false
        val finished = enemyAlive == 0 || playerAlive == 0 || (state.battleType == BattleType.TOURNAMENT && heroDead)
        val playerWon = enemyAlive == 0 && !(state.battleType == BattleType.TOURNAMENT && heroDead)

        return state.copy(
            units = units,
            projectiles = survivingProjectiles,
            particles = nextParticles,
            damagePops = nextPops,
            siegeGate = gate,
            rallyCooldown = (state.rallyCooldown - dt).coerceAtLeast(0f),
            rallyActiveTimer = (state.rallyActiveTimer - dt).coerceAtLeast(0f),
            heroSpecialCooldown = (state.heroSpecialCooldown - dt).coerceAtLeast(0f),
            screenShakeTimer = (state.screenShakeTimer - dt).coerceAtLeast(0f),
            elapsedSeconds = state.elapsedSeconds + dt,
            isFinished = finished,
            playerWon = playerWon,
            killFeed = killFeed.take(6)
        )
    }

    private fun resolveCollisions(
        x: Float,
        y: Float,
        unitRadius: Float,
        obstacles: List<BattleObstacle>,
        gate: SiegeGateState?
    ): Pair<Float, Float> {
        var rx = x
        var ry = y
        for (obs in obstacles) {
            val dx = rx - obs.x
            val dy = ry - obs.y
            val dist = hypot(dx, dy)
            val minD = obs.radius + unitRadius
            if (dist < minD && dist > 0.01f) {
                rx = obs.x + (dx / dist) * minD
                ry = obs.y + (dy / dist) * minD
            }
        }
        if (gate != null && !gate.isBreached) {
            if (abs(rx - gate.x) < gate.width / 2f + unitRadius && abs(ry - gate.y) < 18f + unitRadius) {
                ry = if (ry >= gate.y) gate.y + 18f + unitRadius else gate.y - 18f - unitRadius
            }
        }
        return rx to ry
    }

    private fun findNearestEnemy(unit: BattleUnit, units: List<BattleUnit>): Int {
        var bestIdx = -1
        var bestDist = Float.MAX_VALUE
        for (i in units.indices) {
            val other = units[i]
            if (!other.alive || other.isPlayerTeam == unit.isPlayerTeam) continue
            val d = (other.x - unit.x) * (other.x - unit.x) + (other.y - unit.y) * (other.y - unit.y)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        return bestIdx
    }

    fun buildResultFromBattle(campaign: CampaignState, battle: BattleState): BattleResult {
        val effMed = CampaignEngine.effectiveSkill(campaign, { it.medicineBonus }, campaign.hero.medicine)
        val survivalChance = (0.38f + effMed * 0.06f).coerceAtMost(0.80f)

        val killedMap = mutableMapOf<String, Int>()
        val woundedMap = mutableMapOf<String, Int>()

        if (battle.battleType != BattleType.TOURNAMENT) {
            val deadRatioByTroop = battle.units
                .filter { it.isPlayerTeam && !it.isHero && !it.isCompanion }
                .groupBy { it.troopId }
                .mapValues { (_, list) -> list.count { !it.alive }.toFloat() / list.size.coerceAtLeast(1) }

            battle.initialPlayerStacks.forEach { stack ->
                val ratio = deadRatioByTroop[stack.troopId] ?: 0f
                val casualties = (stack.healthyCount * ratio).roundToInt().coerceAtMost(stack.healthyCount)
                var w = 0
                var k = 0
                repeat(casualties) {
                    if (Random.nextFloat() < survivalChance) w++ else k++
                }
                if (w > 0) woundedMap[stack.troopId] = w
                if (k > 0) killedMap[stack.troopId] = k
            }
        }

        val enemyTotal = battle.initialEnemyStacks.sumOf { it.healthyCount }.coerceAtLeast(4)
        val allyKills = if (battle.playerWon) enemyTotal else (enemyTotal * 0.35f).roundToInt()

        val prisoners = if (battle.playerWon && battle.battleType != BattleType.TOURNAMENT) {
            battle.initialEnemyStacks.mapNotNull { st ->
                val cap = (st.healthyCount * 0.30f).roundToInt()
                if (cap > 0) PrisonerStack(st.troopId, cap) else null
            }
        } else emptyList()

        val lootGold = if (battle.playerWon) {
            if (battle.battleType == BattleType.TOURNAMENT) 750 else 140 + enemyTotal * 20
        } else 0

        val lootGoods = if (battle.playerWon && battle.battleType != BattleType.TOURNAMENT) {
            mapOf(
                TradeGoodId.GRAIN.name to 2 + Random.nextInt(4),
                TradeGoodId.MEAT.name to 1 + Random.nextInt(3)
            )
        } else emptyMap()

        val renown = if (battle.playerWon) {
            when (battle.battleType) {
                BattleType.TOURNAMENT -> 12
                BattleType.SIEGE_ASSAULT -> 32
                else -> (8 + enemyTotal / 2).coerceIn(8, 36)
            }
        } else 0

        return BattleResult(
            victory = battle.playerWon,
            battleType = battle.battleType,
            enemyName = battle.enemyName,
            enemyPartyId = battle.enemyPartyId,
            settlementId = battle.settlementId,
            enemyFactionId = battle.enemyFactionId,
            allyKills = allyKills,
            playerLossesKilled = killedMap,
            playerLossesWounded = woundedMap,
            enemyCapturedPrisoners = prisoners,
            lootGold = lootGold,
            lootGoods = lootGoods,
            renownGained = renown,
            influenceGained = if (battle.playerWon && campaign.clan.allegianceFactionId != null) renown / 2 + 3 else 0,
            heroXpGained = if (battle.playerWon) 60 + enemyTotal * 3 else 20,
            troopXpGained = if (battle.playerWon) 70 + enemyTotal * 7 else 25
        )
    }
}
