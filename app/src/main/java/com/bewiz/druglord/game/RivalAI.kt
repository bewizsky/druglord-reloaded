package com.bewiz.druglord.game

import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.random.Random

object RivalAI {
    fun create(): MutableList<Rival> = mutableListOf(
        Rival("Viper", "Enforcer", 0xFFFF4D6D, city = 4, cash = 8000, inv = MutableList(Data.goods.size) { 0 },
            greed = 0.5, risk = 0.8, aggression = 0.85),
        Rival("Mama Lin", "Smuggler", 0xFF2EE6FF, city = 2, cash = 12000, inv = MutableList(Data.goods.size) { 0 },
            greed = 0.8, risk = 0.3, aggression = 0.2),
        Rival("Dex", "Hustler", 0xFFFFC145, city = 1, cash = 6000, inv = MutableList(Data.goods.size) { 0 },
            greed = 0.4, risk = 0.6, aggression = 0.45),
    )

    fun turn(e: Engine, rng: Random) {
        val s = e.s
        val playerWorth = e.netWorth()
        for (r in s.rivals) {
            if (r.jailDays > 0) {
                r.jailDays--
                continue
            }
            sell(e, r, rng)
            buy(e, r, rng)
            move(e, r, rng)
            if (r.inv.any { it > 0 } && rng.nextDouble() < 0.012 + 0.035 * r.risk) {
                r.inv.indices.forEach { r.inv[it] = 0 }
                r.jailDays = 2 + rng.nextInt(4)
                e.news(Narrative.rivalBusted(r.name, Data.cities[r.city].name, rng), "rival")
            }
            if (r.cash < 1000) r.cash += 2500
            if (playerWorth > e.rivalNetWorth(r) && rng.nextDouble() < r.aggression) r.grudge++
        }
    }

    private fun sell(e: Engine, r: Rival, rng: Random) {
        for (g in Data.goods.indices) {
            val q = r.inv[g]
            if (q <= 0 || !e.available(r.city, g)) continue
            val p = e.price(r.city, g)
            if (p > Data.goods[g].mid * (1 + r.greed * 0.3) || rng.nextDouble() < 0.15) {
                r.cash += (p.toDouble() * q * 0.95).roundToLong()
                r.inv[g] = 0
                e.pushPressure(r.city, g, -0.10 * q / Data.goods[g].liquidity)
                if (p.toLong() * q > 40000 && rng.nextDouble() < 0.4) {
                    e.news(Narrative.rivalSell(r.name, Data.goods[g].name, Data.cities[r.city].name, rng), "rival")
                }
            }
        }
    }

    private fun buy(e: Engine, r: Rival, rng: Random) {
        var best = -1
        var bestRatio = 0.0
        for (g in Data.goods.indices) {
            if (!e.available(r.city, g)) continue
            val here = e.price(r.city, g).toDouble()
            val elsewhere = Data.cities.indices.filter { it != r.city }
                .maxOf { e.estimate(it, g) * (0.85 + rng.nextDouble() * 0.3) }
            val ratio = elsewhere / here
            if (ratio > bestRatio) {
                bestRatio = ratio
                best = g
            }
        }
        if (best < 0 || bestRatio < 1.25 + (1 - r.risk) * 0.3) return
        val p = e.price(r.city, best)
        val budget = r.cash * (0.3 + 0.5 * r.risk)
        val qty = (budget / p).toInt().coerceAtMost(400)
        if (qty <= 0) return
        r.cash -= p.toLong() * qty
        r.inv[best] += qty
        e.pushPressure(r.city, best, 0.10 * qty / Data.goods[best].liquidity)
        if (p.toLong() * qty > 20000 && rng.nextDouble() < 0.5) {
            e.news(Narrative.rivalBuy(r.name, Data.goods[best].name, Data.cities[r.city].name, rng), "rival")
        }
    }

    private fun move(e: Engine, r: Rival, rng: Random) {
        if (r.inv.any { it > 0 }) {
            r.city = Data.cities.indices.filter { it != r.city }.maxBy { c ->
                r.inv.withIndex().sumOf { (g, q) -> q * e.estimate(c, g) * (0.85 + rng.nextDouble() * 0.3) }
            }
        } else if (rng.nextDouble() < 0.6) {
            r.city = Data.cities.indices.filter { it != r.city }.random(rng)
        }
        r.cash = max(0, r.cash)
    }
}
