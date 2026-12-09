package com.example.engine

import com.example.data.WorldCatalog
import com.example.model.*
import kotlin.math.roundToInt
import kotlin.random.Random

object EconomyEngine {

    fun calculateBuyPrice(
        entry: MarketEntry,
        heroTradeSkill: Int,
        culture: CultureId,
        relation: Int
    ): Int {
        val tradeDiscount = (heroTradeSkill * 0.025f).coerceAtMost(0.28f)
        val cultureBonus = if (culture == CultureId.ASARAI) 0.08f else 0f
        val relationDiscount = (relation * 0.002f).coerceIn(-0.10f, 0.10f)
        val multiplier = (1.06f - tradeDiscount - cultureBonus - relationDiscount).coerceIn(0.68f, 1.25f)
        return (entry.price * multiplier).roundToInt().coerceAtLeast(6)
    }

    fun calculateSellPrice(
        entry: MarketEntry,
        heroTradeSkill: Int,
        culture: CultureId,
        relation: Int
    ): Int {
        val tradeBonus = (heroTradeSkill * 0.025f).coerceAtMost(0.28f)
        val cultureBonus = if (culture == CultureId.ASARAI) 0.08f else 0f
        val relationBonus = (relation * 0.002f).coerceIn(-0.10f, 0.10f)
        val multiplier = (0.86f + tradeBonus + cultureBonus + relationBonus).coerceIn(0.65f, 1.20f)
        return (entry.price * multiplier).roundToInt().coerceAtLeast(5)
    }

    fun priceRatioTag(entry: MarketEntry): PriceTag {
        val ratio = entry.price.toFloat() / entry.goodId.basePrice.toFloat()
        return when {
            ratio <= 0.85f -> PriceTag.BARGAIN
            ratio >= 1.25f -> PriceTag.EXPENSIVE
            else -> PriceTag.FAIR
        }
    }

    enum class PriceTag {
        BARGAIN, FAIR, EXPENSIVE
    }

    fun recalculateMarketPrices(settlement: Settlement): Settlement {
        val prosperityMod = (settlement.prosperity / 4500f).coerceIn(0.85f, 1.25f)
        val updated = settlement.market.mapValues { (_, entry) ->
            val stockTarget = if (entry.goodId == settlement.primaryGoodId) 30f else 16f
            val supplyRatio = (stockTarget / entry.stock.coerceAtLeast(3)).coerceIn(0.55f, 1.90f)
            val siegePenalty = if (settlement.isUnderSiege) 1.35f else 1.0f
            val newPrice = (entry.goodId.basePrice * supplyRatio * prosperityMod * siegePenalty)
                .roundToInt()
                .coerceAtLeast(6)
            entry.copy(price = newPrice)
        }
        return settlement.copy(market = updated)
    }

    fun dailyEconomyTick(settlement: Settlement): Settlement {
        val updatedMarket = settlement.market.toMutableMap()
        // Local production
        val prodKey = settlement.primaryGoodId.name
        val existingProd = updatedMarket[prodKey]
        if (existingProd != null) {
            val delta = if (settlement.type == SettlementType.VILLAGE) 4 else 3
            updatedMarket[prodKey] = existingProd.copy(stock = (existingProd.stock + delta).coerceAtMost(70))
        }
        // Gradual consumption & market drift
        TradeGoodId.entries.forEach { good ->
            val entry = updatedMarket[good.name] ?: return@forEach
            val consumed = if (good.isFood && settlement.type == SettlementType.TOWN) 1 else 0
            val drift = when {
                entry.stock < 8 -> 1
                entry.stock > 42 -> -1
                else -> 0
            }
            val nextStock = (entry.stock - consumed + drift).coerceIn(2, 75)
            updatedMarket[good.name] = entry.copy(stock = nextStock)
        }

        // Replenish recruit pool slowly
        val recruitPool = settlement.recruitPool.toMutableMap()
        val recruitId = WorldCatalog.starterRecruitFor(settlement.culture)
        val currentRecruits = recruitPool[recruitId] ?: 0
        if (currentRecruits < 12 && Random.nextFloat() < 0.65f) {
            recruitPool[recruitId] = currentRecruits + 1
        }

        val prosperityShift = if (settlement.isUnderSiege) -35 else Random.nextInt(-10, 22)
        val nextProsperity = (settlement.prosperity + prosperityShift).coerceIn(500, 9500)

        return recalculateMarketPrices(
            settlement.copy(
                prosperity = nextProsperity,
                market = updatedMarket,
                recruitPool = recruitPool
            )
        )
    }

    fun applyCaravanArrival(settlement: Settlement): Settlement {
        val updatedMarket = settlement.market.toMutableMap()
        // Caravan brings non-local goods and buys surplus local goods
        TradeGoodId.entries.forEach { good ->
            val entry = updatedMarket[good.name] ?: return@forEach
            val nextStock = if (good == settlement.primaryGoodId && entry.stock > 18) {
                (entry.stock - 5).coerceAtLeast(6)
            } else if (entry.stock < 16) {
                entry.stock + 4
            } else {
                entry.stock
            }
            updatedMarket[good.name] = entry.copy(stock = nextStock)
        }
        return recalculateMarketPrices(
            settlement.copy(
                prosperity = (settlement.prosperity + 25).coerceAtMost(9500),
                market = updatedMarket
            )
        )
    }
}
