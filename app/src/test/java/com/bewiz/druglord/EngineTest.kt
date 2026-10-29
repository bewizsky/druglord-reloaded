package com.bewiz.druglord

import com.bewiz.druglord.game.Advisor
import com.bewiz.druglord.game.Data
import com.bewiz.druglord.game.Encounter
import com.bewiz.druglord.game.Engine
import com.bewiz.druglord.game.FightAction
import com.bewiz.druglord.game.FightKind
import com.bewiz.druglord.game.OfferKind
import com.bewiz.druglord.game.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EngineTest {
    @Test
    fun newGameStartsWithClassicSetup() {
        val s = Engine.newGame(Random(1))
        assertEquals(Data.START_CASH, s.cash)
        assertEquals(Data.START_DEBT, s.debt)
        assertEquals(1, s.day)
        assertEquals(Data.cities.size, s.markets.size)
    }

    @Test
    fun buyAndSellRoundTrip() {
        val s = Engine.newGame(Random(2))
        val e = Engine(s, Random(2))
        val g = Data.goods.indices.first { e.available(s.city, it) && e.maxBuy(it) > 0 }
        val q = e.maxBuy(g)
        val cost = e.buy(g, q)
        assertTrue(cost in 1..Data.START_CASH)
        assertEquals(q, s.inventory[g].qty)
        assertTrue(e.sell(g, q) > 0)
        assertEquals(0, s.inventory[g].qty)
    }

    @Test
    fun simulatedGamesNeverCrash() {
        repeat(200) { seed ->
            val rng = Random(seed)
            val s = Engine.newGame(rng)
            val e = Engine(s, rng)
            while (!s.gameOver && s.day < Data.MAX_DAYS) {
                for (g in Data.goods.indices) if (s.inventory[g].qty > 0) e.sell(g, s.inventory[g].qty)
                val g = Data.goods.indices.filter { e.available(s.city, it) }.maxByOrNull { e.maxBuy(it).toLong() * e.price(s.city, it) }
                if (g != null) e.buy(g, e.maxBuy(g))
                if (e.city.loanShark) e.repay(s.cash / 2)
                val dests = Data.cities.indices.filter { e.canTravel(it) }
                if (dests.isEmpty()) break
                e.travel(dests.random(rng))
                Advisor.tips(e)
                for (enc in e.rollArrival()) {
                    var f = enc as? Encounter.Fight ?: continue
                    var rounds = 0
                    while (f.outcome == null && rounds++ < 20) f = e.resolveFight(f, if (rounds % 2 == 0) FightAction.RUN else FightAction.FIGHT).fight
                    if (s.gameOver) break
                }
                assertTrue(e.used() <= e.capacity())
                assertTrue(s.health in 0..100)
            }
        }
    }

    @Test
    fun safehouseProtectsHalfTheStashOnBust() {
        val s = Engine.newGame(Random(7))
        val e = Engine(s, Random(7))
        s.cash = 100000
        assertEquals(null, e.buySafehouse())
        s.inventory[0].qty = 100
        val f = Encounter.Fight(FightKind.COPS, "POLICE!", "test", 1, 1, 0)
        val r = e.resolveFight(f, FightAction.SURRENDER)
        assertEquals(Outcome.BUSTED, r.fight.outcome)
        assertEquals(50, s.inventory[0].qty)
    }

    @Test
    fun muleJobPaysOnDeliveryAndFailsOnBust() {
        val s = Engine.newGame(Random(8))
        val e = Engine(s, Random(8))
        val dest = Data.cities.indices.first { e.canTravel(it) }
        s.cash = 100000
        val offer = Encounter.Offer(OfferKind.MULE, "Mule job", "test", 0, good = 0, qty = 10, item = dest, payout = 5000)
        assertEquals(null, e.acceptOffer(offer))
        assertEquals(10, s.inventory[0].qty)
        val cashBefore = s.cash
        e.travel(dest)
        assertTrue(s.cash >= cashBefore + 5000)
        assertEquals(null, s.mule)
        // second job busted en route
        s.day = 1
        s.city = Data.HOME
        e.acceptOffer(offer)
        val f = Encounter.Fight(FightKind.COPS, "POLICE!", "test", 1, 1, 0)
        e.resolveFight(f, FightAction.SURRENDER)
        assertEquals(null, s.mule)
    }

    @Test
    fun fixersChargeUpkeepAndWalkWhenBroke() {
        val s = Engine.newGame(Random(9))
        val e = Engine(s, Random(9))
        s.cash = 10000
        e.hireCop()
        e.hireCrew()
        assertTrue(s.cop && s.crew)
        val cap = e.capacity()
        assertEquals(Data.vehicles[s.vehicle].capacity + Data.CREW_CAP_BONUS, cap)
        s.cash = 0
        e.advanceDay()
        assertTrue(!s.cop && !s.crew)
    }

    @Test
    fun fenceSellsAnywhereAndLawyerHalvesFines() {
        val s = Engine.newGame(Random(11))
        val e = Engine(s, Random(11))
        s.cash = 100000
        e.hireFence()
        e.hireLawyer()
        val g = Data.goods.indices.firstOrNull { !e.available(s.city, it) } ?: return
        s.inventory[g].qty = 10
        s.inventory[g].avgCost = 1.0
        assertTrue(e.sell(g, 5) > 0)
        assertEquals(5, s.inventory[g].qty)
        s.cash = 40000
        val f = Encounter.Fight(FightKind.COPS, "POLICE!", "test", 1, 1, 0)
        e.resolveFight(f, FightAction.SURRENDER)
        assertEquals(35000, s.cash)
    }

    @Test
    fun chemistBoostsSaleValue() {
        val s = Engine.newGame(Random(14))
        val e = Engine(s, Random(14))
        val g = Data.goods.indices.first { e.available(s.city, it) }
        val normal = e.sellValue(g, 10)
        s.chemist = true
        val boosted = e.sellValue(g, 10)
        assertTrue(boosted > normal)
        assertEquals(normal * 1.1, boosted.toDouble(), normal * 0.02)
    }

    @Test
    fun wheelmanShortensTravel() {
        val s = Engine.newGame(Random(12))
        val e = Engine(s, Random(12))
        val dest = Data.cities.indices.first { Data.travelDays(s.city, it) >= 2 }
        val before = e.travelDays(dest)
        s.cash = 10000
        e.hireWheelman()
        assertEquals(before - 1, e.travelDays(dest))
    }

    @Test
    fun fortifiedSafehouseKeepsThreeQuarters() {
        val s = Engine.newGame(Random(13))
        val e = Engine(s, Random(13))
        s.cash = 200000
        e.buySafehouse()
        e.fortifySafehouse()
        s.inventory[0].qty = 100
        e.resolveFight(Encounter.Fight(FightKind.COPS, "P", "t", 1, 1, 0), FightAction.SURRENDER)
        assertEquals(75, s.inventory[0].qty)
    }

    @Test
    fun dailySeedProducesIdenticalWorlds() {
        val key = "20261029".fold(0L) { a, c -> a * 31 + c.code }
        val a = Engine.newGame(Random(key), key, "20261029")
        val b = Engine.newGame(Random(key), key, "20261029")
        for (c in a.markets.indices) for (g in a.markets[c].indices) {
            assertEquals(a.markets[c][g].base, b.markets[c][g].base, 1e-9)
            assertEquals(a.markets[c][g].drift, b.markets[c][g].drift, 1e-9)
        }
        assertEquals("20261029", a.dailyKey)
        val other = Engine.newGame(Random(key + 1), key + 1, "20261030")
        assertTrue(
            a.markets.flatten().zip(other.markets.flatten())
                .any { (x, y) -> x.base != y.base || x.drift != y.drift },
        )
    }
}
