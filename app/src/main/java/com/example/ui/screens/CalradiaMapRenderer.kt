package com.example.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.data.CalradiaNavGraph
import com.example.data.WorldCatalog
import com.example.engine.CampaignEngine
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.*

private fun buildMainContinentPath(): Path = Path().apply {
    moveTo(310f, 250f)
    cubicTo(250f, 340f, 270f, 470f, 410f, 520f)
    cubicTo(450f, 620f, 390f, 770f, 410f, 920f)
    cubicTo(340f, 1020f, 330f, 1140f, 430f, 1270f)
    cubicTo(380f, 1410f, 430f, 1520f, 630f, 1510f)
    cubicTo(780f, 1490f, 890f, 1450f, 1040f, 1480f)
    cubicTo(1180f, 1510f, 1320f, 1380f, 1490f, 1395f)
    cubicTo(1640f, 1415f, 1730f, 1345f, 1890f, 1380f)
    cubicTo(2030f, 1425f, 2170f, 1450f, 2320f, 1375f)
    cubicTo(2520f, 1310f, 2660f, 1290f, 2860f, 1350f)
    cubicTo(3040f, 1375f, 3180f, 1320f, 3240f, 1180f)
    cubicTo(3340f, 980f, 3380f, 750f, 3310f, 540f)
    cubicTo(3270f, 380f, 3080f, 290f, 2840f, 265f)
    cubicTo(2560f, 220f, 2340f, 180f, 2110f, 170f)
    cubicTo(1880f, 155f, 1660f, 195f, 1460f, 215f)
    cubicTo(1280f, 185f, 1100f, 165f, 920f, 175f)
    cubicTo(810f, 120f, 680f, 145f, 650f, 230f)
    cubicTo(560f, 200f, 410f, 190f, 310f, 250f)
    close()
}

private fun buildAseraiContinentPath(): Path = Path().apply {
    moveTo(760f, 1890f)
    cubicTo(810f, 1710f, 960f, 1620f, 1140f, 1690f)
    cubicTo(1320f, 1765f, 1460f, 1720f, 1660f, 1735f)
    cubicTo(1890f, 1755f, 2090f, 1705f, 2290f, 1685f)
    cubicTo(2540f, 1625f, 2720f, 1545f, 2890f, 1370f)
    cubicTo(3060f, 1340f, 3220f, 1520f, 3260f, 1780f)
    cubicTo(3240f, 2080f, 2940f, 2260f, 2420f, 2265f)
    cubicTo(1860f, 2275f, 1260f, 2255f, 840f, 2120f)
    cubicTo(740f, 2060f, 730f, 1970f, 760f, 1890f)
    close()
}

fun DrawScope.drawCalradiaTerrain(
    settlements: List<Settlement>,
    factions: List<Faction>,
    showTerritoryOverlay: Boolean,
    textMeasurer: TextMeasurer,
    zoom: Float
) {
    // 1. Deep Ocean Backdrop with Perassic Sea waves
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF132736), Color(0xFF1A3A4F), Color(0xFF122534))
        ),
        topLeft = Offset.Zero,
        size = Size(WorldCatalog.MAP_WIDTH, WorldCatalog.MAP_HEIGHT)
    )

    val mainContinent = buildMainContinentPath()
    val aseraiContinent = buildAseraiContinentPath()

    // Coastal shallow shelf + continent base
    drawPath(mainContinent, color = Color(0xFF28586E).copy(alpha = 0.72f), style = Stroke(width = 36f))
    drawPath(mainContinent, color = Color(0xFF4F693E))

    drawPath(aseraiContinent, color = Color(0xFF28586E).copy(alpha = 0.72f), style = Stroke(width = 36f))
    drawPath(aseraiContinent, color = Color(0xFFC29C5F))

    // 2. Regional Biomes (clipped inside continents)
    clipPath(mainContinent) {
        val snowZone = Path().apply {
            moveTo(640f, 175f)
            lineTo(2560f, 210f)
            cubicTo(2600f, 360f, 2320f, 435f, 1950f, 420f)
            cubicTo(1550f, 445f, 1180f, 395f, 780f, 375f)
            close()
        }
        drawPath(snowZone, color = Color(0xFFD0DCE0).copy(alpha = 0.70f))

        drawOval(color = Color(0xFF456436).copy(alpha = 0.78f), topLeft = Offset(340f, 290f), size = Size(580f, 1180f))
        drawOval(color = Color(0xFF254124).copy(alpha = 0.85f), topLeft = Offset(870f, 405f), size = Size(555f, 650f))
        drawOval(color = Color(0xFF5D7242).copy(alpha = 0.72f), topLeft = Offset(1120f, 520f), size = Size(1380f, 890f))
        drawOval(color = Color(0xFF918149).copy(alpha = 0.84f), topLeft = Offset(2490f, 300f), size = Size(820f, 960f))
    }

    clipPath(aseraiContinent) {
        drawOval(color = Color(0xFFD4B072).copy(alpha = 0.78f), topLeft = Offset(1040f, 1840f), size = Size(1920f, 380f))
    }

    // 3. Dynamic Political Faction Territory Colors (clipped neatly to land!)
    if (showTerritoryOverlay) {
        val factionColors = factions.associate { it.id to Color(it.colorHex) }
        val hubs = settlements.filter { it.type != SettlementType.VILLAGE }
        val territoryAlpha = 0.30f

        clipPath(mainContinent) {
            hubs.filter { it.y < 1560f }.forEach { s ->
                val c = factionColors[s.factionId] ?: Color(0xFF888888)
                val r = if (s.type == SettlementType.TOWN) 225f else 150f
                drawCircle(color = c.copy(alpha = territoryAlpha), radius = r, center = Offset(s.x, s.y))
                drawCircle(
                    color = c.copy(alpha = 0.65f),
                    radius = r,
                    center = Offset(s.x, s.y),
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                )
            }
        }
        clipPath(aseraiContinent) {
            hubs.filter { it.y >= 1340f }.forEach { s ->
                val c = factionColors[s.factionId] ?: Color(0xFF888888)
                val r = if (s.type == SettlementType.TOWN) 235f else 160f
                drawCircle(color = c.copy(alpha = territoryAlpha), radius = r, center = Offset(s.x, s.y))
                drawCircle(
                    color = c.copy(alpha = 0.65f),
                    radius = r,
                    center = Offset(s.x, s.y),
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                )
            }
        }
    }

    // Crisp Coastline Rim
    drawPath(mainContinent, color = Color(0xFF8E7B56).copy(alpha = 0.78f), style = Stroke(width = 5f))
    drawPath(aseraiContinent, color = Color(0xFF9C7B48).copy(alpha = 0.80f), style = Stroke(width = 5f))

    // 4. Inland Lakes
    val loch = Path().apply {
        moveTo(1075f, 650f)
        cubicTo(1140f, 615f, 1215f, 640f, 1205f, 705f)
        cubicTo(1185f, 755f, 1085f, 745f, 1075f, 650f)
        close()
    }
    drawPath(loch, color = Color(0xFF224F64))
    drawPath(loch, color = Color(0xFF6B8A72).copy(alpha = 0.5f), style = Stroke(width = 4f))

    drawOval(color = Color(0xFF235266), topLeft = Offset(2920f, 790f), size = Size(155f, 110f))

    // 5. Major Calradian Rivers
    val rivers = listOf(
        Path().apply { moveTo(1020f, 735f); cubicTo(900f, 765f, 760f, 805f, 405f, 835f) },
        Path().apply { moveTo(1610f, 610f); cubicTo(1520f, 490f, 1450f, 380f, 1385f, 220f) },
        Path().apply { moveTo(1920f, 720f); cubicTo(1960f, 940f, 1980f, 1150f, 1825f, 1385f) },
        Path().apply {
            moveTo(2760f, 340f)
            cubicTo(2860f, 540f, 2970f, 720f, 2995f, 845f)
            cubicTo(2950f, 1010f, 2820f, 1180f, 2720f, 1340f)
        },
        Path().apply { moveTo(1885f, 2060f); cubicTo(1820f, 1940f, 1740f, 1860f, 1695f, 1740f) }
    )
    rivers.forEach { r ->
        drawPath(r, color = Color(0xFF25576E), style = Stroke(width = 13f, cap = StrokeCap.Round))
        drawPath(r, color = Color(0xFF4785A0).copy(alpha = 0.65f), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
    }

    // 6. Forest Clusters
    val treeClusters = listOf(
        595f to 530f, 650f to 620f, 745f to 560f, 930f to 545f,
        995f to 630f, 1095f to 575f, 1280f to 670f, 1140f to 895f,
        1005f to 810f, 1330f to 495f, 1620f to 360f, 1900f to 325f,
        2280f to 370f, 770f to 1120f, 610f to 1010f
    )
    treeClusters.forEach { (tx, ty) ->
        drawCircle(color = Color(0xFF1A3119).copy(alpha = 0.68f), radius = 32f, center = Offset(tx, ty))
        drawCircle(color = Color(0xFF2B4D27).copy(alpha = 0.74f), radius = 22f, center = Offset(tx - 16f, ty + 10f))
        drawCircle(color = Color(0xFF2F552A).copy(alpha = 0.74f), radius = 20f, center = Offset(tx + 18f, ty + 8f))
    }

    // 7. Mountain Peaks
    val mountainPeaks = listOf(
        860f to 415f, 1050f to 370f, 1240f to 375f, 1530f to 395f, 1980f to 380f, 2290f to 440f, 2570f to 360f,
        875f to 695f, 895f to 875f, 945f to 1045f,
        1390f to 690f, 1380f to 855f, 1295f to 1020f,
        2475f to 665f, 2495f to 825f, 2505f to 1035f, 2610f to 1225f,
        1330f to 1980f, 1670f to 2110f, 2060f to 1965f, 2490f to 1995f, 2820f to 1795f
    )
    mountainPeaks.forEach { (mx, my) ->
        val peak = Path().apply {
            moveTo(mx, my - 30f); lineTo(mx + 34f, my + 20f); lineTo(mx - 34f, my + 20f); close()
        }
        val shade = Path().apply {
            moveTo(mx, my - 30f); lineTo(mx + 34f, my + 20f); lineTo(mx + 2f, my + 20f); close()
        }
        val cap = Path().apply {
            moveTo(mx, my - 30f); lineTo(mx + 13f, my - 11f); lineTo(mx - 12f, my - 11f); close()
        }
        drawPath(peak, color = Color(0xFF6B6359))
        drawPath(shade, color = Color(0xFF47413A))
        drawPath(cap, color = Color(0xFFE5EAEB).copy(alpha = 0.85f))
    }

    // 8. Cartography Labels
    if (zoom <= 0.95f) {
        val realmTitles = listOf(
            Triple("VLANDIA", 585f, 955f),
            Triple("STURGIA", 1540f, 210f),
            Triple("BATTANIA", 1135f, 675f),
            Triple("CALRADIAN EMPIRE", 1815f, 990f),
            Triple("KHUZAIT", 2890f, 620f),
            Triple("ASERAI", 1910f, 1945f),
            Triple("PERASSIC SEA", 1630f, 1575f)
        )
        realmTitles.forEach { (title, rx, ry) ->
            val measured = textMeasurer.measure(
                text = title,
                style = TextStyle(
                    color = if (title == "PERASSIC SEA") Color(0xFF7BB3CC).copy(alpha = 0.62f) else PaleGold.copy(alpha = 0.36f),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 5.sp
                )
            )
            drawText(measured, topLeft = Offset(rx - measured.size.width / 2f, ry))
        }
    }

    // 9. Ornate Border
    drawRect(
        color = BurnishedGold.copy(alpha = 0.45f),
        topLeft = Offset(14f, 14f),
        size = Size(WorldCatalog.MAP_WIDTH - 28f, WorldCatalog.MAP_HEIGHT - 28f),
        style = Stroke(width = 8f)
    )
}

fun DrawScope.drawCalradiaTradeRoads(settlements: List<Settlement>) {
    val byId = settlements.associateBy { it.id }

    // Bound village feeder dirt tracks
    settlements.forEach { s ->
        val parent = s.boundTownId?.let { byId[it] } ?: return@forEach
        drawLine(
            color = Color(0xFF6B583B).copy(alpha = 0.55f),
            start = Offset(parent.x, parent.y),
            end = Offset(s.x, s.y),
            strokeWidth = 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        )
    }

    // Major cobbled imperial roads from CalradiaNavGraph
    val nodeById = CalradiaNavGraph.roadNodes.associateBy { it.id }
    CalradiaNavGraph.roadEdges.forEach { edge ->
        if (edge.isBridge) return@forEach
        val a = nodeById[edge.a] ?: return@forEach
        val b = nodeById[edge.b] ?: return@forEach
        // Outer earth shoulder
        drawLine(
            color = Color(0xFF473723).copy(alpha = 0.72f),
            start = Offset(a.x, a.y),
            end = Offset(b.x, b.y),
            strokeWidth = 9f,
            cap = StrokeCap.Round
        )
        // Cobbled stone inner roadbed
        drawLine(
            color = Color(0xFFC2A87A).copy(alpha = 0.78f),
            start = Offset(a.x, a.y),
            end = Offset(b.x, b.y),
            strokeWidth = 4.6f,
            cap = StrokeCap.Round
        )
    }
}

fun DrawScope.drawCalradiaBridges() {
    CalradiaNavGraph.bridges.forEach { br ->
        val dx = br.x2 - br.x1
        val dy = br.y2 - br.y1
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len
        val halfSpan = 14f

        // Water wake shadow beneath causeway/bridge
        drawLine(
            color = ObsidianNight.copy(alpha = 0.55f),
            start = Offset(br.x1, br.y1),
            end = Offset(br.x2, br.y2),
            strokeWidth = 28f,
            cap = StrokeCap.Butt
        )
        // Timber / Cobble bridge deck
        drawLine(
            color = Color(0xFF9C7B52),
            start = Offset(br.x1, br.y1),
            end = Offset(br.x2, br.y2),
            strokeWidth = 18f,
            cap = StrokeCap.Butt
        )
        // Stone parapet rails on both edges
        drawLine(
            color = Color(0xFFD2C7B4),
            start = Offset(br.x1 + nx * halfSpan, br.y1 + ny * halfSpan),
            end = Offset(br.x2 + nx * halfSpan, br.y2 + ny * halfSpan),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFD2C7B4),
            start = Offset(br.x1 - nx * halfSpan, br.y1 - ny * halfSpan),
            end = Offset(br.x2 - nx * halfSpan, br.y2 - ny * halfSpan),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round
        )
        // Masonry stone piers every ~45px
        val pierCount = (len / 45f).toInt().coerceAtLeast(2)
        for (k in 0..pierCount) {
            val t = k.toFloat() / pierCount
            val px = br.x1 + dx * t
            val py = br.y1 + dy * t
            drawCircle(color = Color(0xFF8C8479), radius = 7.5f, center = Offset(px + nx * halfSpan, py + ny * halfSpan))
            drawCircle(color = Color(0xFF8C8479), radius = 7.5f, center = Offset(px - nx * halfSpan, py - ny * halfSpan))
        }
    }
}

fun DrawScope.drawCalradiaSettlements(
    settlements: List<Settlement>,
    factions: List<Faction>,
    textMeasurer: TextMeasurer,
    zoom: Float
) {
    val factionColors = factions.associate { it.id to Color(it.colorHex) }

    val ordered = settlements.sortedBy {
        when (it.type) {
            SettlementType.VILLAGE -> 0
            SettlementType.CASTLE -> 1
            SettlementType.TOWN -> 2
        }
    }

    ordered.forEach { s ->
        val facColor = factionColors[s.factionId] ?: Color(0xFF888888)
        val radius = when (s.type) {
            SettlementType.TOWN -> 23f
            SettlementType.CASTLE -> 15f
            SettlementType.VILLAGE -> 8.5f
        }

        if (s.isUnderSiege) {
            drawCircle(color = CrimsonBanner.copy(alpha = 0.55f), radius = radius + 14f, center = Offset(s.x, s.y))
        }
        if (s.ownedByPlayer) {
            drawCircle(color = BurnishedGold, radius = radius + 7f, center = Offset(s.x, s.y), style = Stroke(width = 3.2f))
        }

        when (s.type) {
            SettlementType.TOWN -> {
                // Detailed medieval walled city sprite
                drawCircle(color = ObsidianNight.copy(alpha = 0.65f), radius = radius + 4f, center = Offset(s.x + 3f, s.y + 4f))
                // Stone curtain wall octagon/square
                drawRoundRect(
                    color = Color(0xFF857D70),
                    topLeft = Offset(s.x - 18f, s.y - 16f),
                    size = Size(36f, 32f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = ObsidianNight,
                    topLeft = Offset(s.x - 18f, s.y - 16f),
                    size = Size(36f, 32f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2.5f)
                )
                // Four corner bastion towers with colored slate roofs
                listOf(-17f to -15f, 17f to -15f, -17f to 15f, 17f to 15f).forEach { (ox, oy) ->
                    drawCircle(color = ObsidianNight, radius = 6.5f, center = Offset(s.x + ox, s.y + oy))
                    drawCircle(color = facColor, radius = 4.8f, center = Offset(s.x + ox, s.y + oy))
                }
                // Central citadel keep + pitched roof
                drawRect(color = Color(0xFF474139), topLeft = Offset(s.x - 8f, s.y - 9f), size = Size(16f, 18f))
                val keepRoof = Path().apply {
                    moveTo(s.x, s.y - 16f); lineTo(s.x + 10f, s.y - 6f); lineTo(s.x - 10f, s.y - 6f); close()
                }
                drawPath(keepRoof, color = facColor)
                drawPath(keepRoof, color = PaleGold.copy(alpha = 0.8f), style = Stroke(width = 1.4f))
                // Waving Faction Heraldic Banner above keep
                drawLine(color = WarmParchment, start = Offset(s.x, s.y - 15f), end = Offset(s.x, s.y - 31f), strokeWidth = 2.2f)
                val flag = Path().apply {
                    moveTo(s.x, s.y - 31f); lineTo(s.x + 14f, s.y - 26f); lineTo(s.x, s.y - 21f); close()
                }
                drawPath(flag, color = facColor)
                drawPath(flag, color = PaleGold, style = Stroke(width = 1.2f))
            }
            SettlementType.CASTLE -> {
                // Stone castle keep sprite
                drawRect(color = ObsidianNight.copy(alpha = 0.55f), topLeft = Offset(s.x - 11f, s.y - 9f), size = Size(26f, 22f))
                drawRect(color = Color(0xFF7D766B), topLeft = Offset(s.x - 12f, s.y - 11f), size = Size(24f, 22f))
                drawRect(color = ObsidianNight, topLeft = Offset(s.x - 12f, s.y - 11f), size = Size(24f, 22f), style = Stroke(width = 2.2f))
                // Crenellation battlements
                drawRect(color = facColor, topLeft = Offset(s.x - 7f, s.y - 6f), size = Size(14f, 12f))
                drawLine(color = WarmParchment, start = Offset(s.x, s.y - 10f), end = Offset(s.x, s.y - 23f), strokeWidth = 1.8f)
                val flag = Path().apply {
                    moveTo(s.x, s.y - 23f); lineTo(s.x + 10f, s.y - 19f); lineTo(s.x, s.y - 15f); close()
                }
                drawPath(flag, color = facColor)
            }
            SettlementType.VILLAGE -> {
                // Cluster of 2 timber cottages with pitched thatch roofs
                drawCircle(color = facColor.copy(alpha = 0.55f), radius = 10f, center = Offset(s.x, s.y))
                listOf(-4f to 1f, 4f to -2f).forEach { (ox, oy) ->
                    drawRect(color = Color(0xFF6A4E33), topLeft = Offset(s.x + ox - 4f, s.y + oy - 2f), size = Size(8f, 6f))
                    val roof = Path().apply {
                        moveTo(s.x + ox, s.y + oy - 7f)
                        lineTo(s.x + ox + 5f, s.y + oy - 1f)
                        lineTo(s.x + ox - 5f, s.y + oy - 1f)
                        close()
                    }
                    drawPath(roof, color = Color(0xFFC29B52))
                }
            }
        }

        val showLabel = when (s.type) {
            SettlementType.TOWN -> true
            SettlementType.CASTLE -> zoom >= 0.42f
            SettlementType.VILLAGE -> zoom >= 0.80f
        }
        if (showLabel) {
            val labelText = if (s.isUnderSiege) "${s.name} [SIEGE]" else s.name
            val measured = textMeasurer.measure(
                text = labelText,
                style = TextStyle(
                    color = when (s.type) {
                        SettlementType.TOWN -> PaleGold
                        SettlementType.CASTLE -> WarmParchment
                        SettlementType.VILLAGE -> AgedScroll
                    },
                    fontSize = when (s.type) {
                        SettlementType.TOWN -> 13.sp
                        SettlementType.CASTLE -> 11.sp
                        SettlementType.VILLAGE -> 10.sp
                    },
                    fontWeight = if (s.type == SettlementType.TOWN) FontWeight.Bold else FontWeight.Medium
                )
            )
            val tx = s.x - measured.size.width / 2f
            val ty = s.y + radius + 5f
            if (s.type == SettlementType.TOWN || s.isUnderSiege) {
                drawRoundRect(
                    color = ObsidianNight.copy(alpha = 0.76f),
                    topLeft = Offset(tx - 5f, ty - 1f),
                    size = Size(measured.size.width + 10f, measured.size.height + 2f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
            }
            drawText(textLayoutResult = measured, topLeft = Offset(tx, ty))
        }
    }
}

fun DrawScope.drawCalradiaWorldParties(
    parties: List<WorldParty>,
    factions: List<Faction>,
    day: Int,
    textMeasurer: TextMeasurer,
    zoom: Float
) {
    val factionColors = factions.associate { it.id to Color(it.colorHex) }
    parties.forEach { p ->
        if (p.defeatedUntilDay > day || p.totalHealthy <= 0) return@forEach
        val color = when (p.type) {
            WorldPartyType.BANDIT -> CrimsonBanner
            WorldPartyType.CARAVAN -> AmberTorch
            WorldPartyType.LORD, WorldPartyType.COMMANDER -> factionColors[p.factionId] ?: BurnishedGold
        }

        // Shadow base
        drawOval(color = ObsidianNight.copy(alpha = 0.5f), topLeft = Offset(p.x - 13f, p.y + 4f), size = Size(26f, 10f))

        when (p.type) {
            WorldPartyType.CARAVAN -> {
                // Covered wooden merchant wagon with wheels
                drawRect(color = Color(0xFF5A3921), topLeft = Offset(p.x - 12f, p.y - 3f), size = Size(24f, 8f))
                drawRoundRect(
                    color = WarmParchment,
                    topLeft = Offset(p.x - 10f, p.y - 12f),
                    size = Size(20f, 10f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(p.x - 10f, p.y - 12f),
                    size = Size(20f, 10f),
                    cornerRadius = CornerRadius(5f, 5f),
                    style = Stroke(width = 2f)
                )
                drawCircle(color = Color(0xFF3E2614), radius = 4f, center = Offset(p.x - 7f, p.y + 6f))
                drawCircle(color = Color(0xFF3E2614), radius = 4f, center = Offset(p.x + 7f, p.y + 6f))
            }
            WorldPartyType.BANDIT -> {
                // Hooded marauder sprites with spear/axe
                drawCircle(color = ObsidianNight, radius = 12f, center = Offset(p.x, p.y))
                drawCircle(color = Color(0xFF542020), radius = 9.5f, center = Offset(p.x, p.y))
                // Hood + spear
                drawLine(color = Color(0xFF9C8E7A), start = Offset(p.x + 6f, p.y + 7f), end = Offset(p.x + 11f, p.y - 15f), strokeWidth = 2.2f)
                drawCircle(color = CrimsonBanner, radius = 5f, center = Offset(p.x, p.y - 6f))
            }
            WorldPartyType.LORD, WorldPartyType.COMMANDER -> {
                // Mounted knight miniature with horse + shield + waving banner
                if (p.type == WorldPartyType.COMMANDER) {
                    drawCircle(color = ForestEmerald.copy(alpha = 0.45f), radius = 20f, center = Offset(p.x, p.y))
                }
                // Warhorse silhouette + barding
                drawOval(color = Color(0xFF472E1B), topLeft = Offset(p.x - 14f, p.y - 4f), size = Size(28f, 13f))
                drawOval(color = color, topLeft = Offset(p.x - 10f, p.y - 4f), size = Size(20f, 11f))
                // Armored knight torso & helm
                drawCircle(color = ObsidianNight, radius = 8.5f, center = Offset(p.x, p.y - 5f))
                drawCircle(color = color, radius = 6.5f, center = Offset(p.x, p.y - 5f))
                drawCircle(color = Color(0xFFC8CDD0), radius = 4.2f, center = Offset(p.x, p.y - 11f))
                // Raised lance + heraldic pennant
                drawLine(color = PaleGold, start = Offset(p.x + 9f, p.y + 5f), end = Offset(p.x + 9f, p.y - 25f), strokeWidth = 2.2f)
                val pennant = Path().apply {
                    moveTo(p.x + 9f, p.y - 25f)
                    lineTo(p.x + 22f, p.y - 20f)
                    lineTo(p.x + 9f, p.y - 15f)
                    close()
                }
                drawPath(pennant, color = color)
                drawPath(pennant, color = if (p.type == WorldPartyType.COMMANDER) ForestEmerald else PaleGold, style = Stroke(width = 1.4f))
            }
        }

        // Animated Real-Time Clash Sparks when AI parties fight on the map!
        if (p.clashAnimTicks > 0) {
            drawCircle(color = CrimsonBanner.copy(alpha = 0.45f), radius = 24f, center = Offset(p.x, p.y), style = Stroke(width = 3f))
            drawLine(color = PaleGold, start = Offset(p.x - 13f, p.y - 13f), end = Offset(p.x + 13f, p.y + 13f), strokeWidth = 3f)
            drawLine(color = PaleGold, start = Offset(p.x + 13f, p.y - 13f), end = Offset(p.x - 13f, p.y + 13f), strokeWidth = 3f)
        }

        if (zoom >= 0.36f) {
            val badgeText = when {
                p.clashAnimTicks > 0 -> "CLASH! ${p.totalHealthy}"
                p.type == WorldPartyType.COMMANDER -> "Cmd (${p.totalHealthy})"
                p.type == WorldPartyType.CARAVAN && zoom >= 0.70f -> "Caravan (${p.totalHealthy})"
                else -> "${p.totalHealthy}"
            }
            val badge = textMeasurer.measure(
                text = badgeText,
                style = TextStyle(
                    color = if (p.clashAnimTicks > 0) AmberTorch else WarmParchment,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            drawText(badge, topLeft = Offset(p.x - badge.size.width / 2f, p.y - 24f - badge.size.height))
        }
    }
}

fun DrawScope.drawPlayerWarbandMarker(
    campaign: CampaignState,
    textMeasurer: TextMeasurer
) {
    val px = campaign.playerX
    val py = campaign.playerY

    // Draw multi-segment road & bridge route waypoints
    val route = campaign.targetWaypoints.ifEmpty {
        if (hypot(campaign.targetX - px, campaign.targetY - py) > 12f) listOf(MapWaypoint(campaign.targetX, campaign.targetY))
        else emptyList()
    }
    if (route.isNotEmpty()) {
        var prevX = px
        var prevY = py
        route.forEach { wp ->
            drawLine(
                color = PaleGold.copy(alpha = 0.88f),
                start = Offset(prevX, prevY),
                end = Offset(wp.x, wp.y),
                strokeWidth = 3.8f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
            )
            prevX = wp.x
            prevY = wp.y
        }
        drawCircle(color = BurnishedGold, radius = 7.5f, center = Offset(prevX, prevY))
    }

    val bannerColor = Color(campaign.hero.bannerColorHex)
    drawCircle(color = PaleGold.copy(alpha = 0.28f), radius = 30f, center = Offset(px, py))
    drawOval(color = ObsidianNight.copy(alpha = 0.65f), topLeft = Offset(px - 16f, py + 5f), size = Size(32f, 12f))

    // Warlord barded destrier + armored hero + raised heraldic standard
    drawOval(color = Color(0xFF422A18), topLeft = Offset(px - 16f, py - 5f), size = Size(32f, 15f))
    drawOval(color = bannerColor, topLeft = Offset(px - 12f, py - 5f), size = Size(24f, 12f))
    drawCircle(color = ObsidianNight, radius = 10f, center = Offset(px, py - 6f))
    drawCircle(color = bannerColor, radius = 8f, center = Offset(px, py - 6f))
    drawCircle(color = Color(0xFFDDE2E6), radius = 5f, center = Offset(px, py - 13f))
    drawCircle(color = PaleGold, radius = 5f, center = Offset(px, py - 13f), style = Stroke(width = 1.4f))
    // Tall Standard Pole
    drawLine(color = BurnishedGold, start = Offset(px + 10f, py + 5f), end = Offset(px + 10f, py - 32f), strokeWidth = 2.8f)
    val flag = Path().apply {
        moveTo(px + 10f, py - 32f); lineTo(px + 28f, py - 26f); lineTo(px + 10f, py - 19f); close()
    }
    drawPath(flag, color = bannerColor)
    drawPath(flag, color = PaleGold, style = Stroke(width = 1.6f))

    val count = CampaignEngine.totalHealthySize(campaign.playerTroops)
    val badge = textMeasurer.measure(
        text = "${campaign.hero.name} ($count)",
        style = TextStyle(color = PaleGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    )
    drawText(badge, topLeft = Offset(px - badge.size.width / 2f, py - 35f - badge.size.height))
}
