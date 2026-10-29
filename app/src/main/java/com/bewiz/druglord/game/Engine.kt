package com.bewiz.druglord.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt
import kotlin.random.Random

enum class FightKind { COPS, RIVAL, SHARK }
enum class FightAction { FIGHT, RUN, PAY, SURRENDER }
enum class Outcome { WON, ESCAPED, PAID, BUSTED, DIED }
enum class OfferKind { DEAL, INTEL, VEHICLE, WEAPON, ARMOR, SNITCH, HOTMERCH, MULE }

sealed class Encounter {
    abstract val title: String

    data class Fight(
        val kind: FightKind,
        override val title: String,
        val intro: String,
        val enemies: Int,
        val startEnemies: Int,
        val demand: Long,
        val rival: Int = -1,
        val log: List<String> = emptyList(),
        val outcome: Outcome? = null,
        val outcomeText: String = "",
    ) : Encounter()

    data class Offer(
        val kind: OfferKind,
        override val title: String,
        val text: String,
        val price: Long,
        val good: Int = -1,
        val qty: Int = 0,
        val item: Int = -1,
        val rival: Int = -1,
        val payout: Long = 0,
    ) : Encounter()

    data class Notice(override val title: String, val text: String, val tone: Int) : Encounter()
}

data class FightResult(val fight: Encounter.Fight, val damage: Int, val dropped: Int)

class Engine(val s: GameState, private val rng: Random = Random.Default) {

    val freshNews = mutableListOf<NewsItem>()

    companion object {
        fun newGame(rng: Random = Random.Default, seed: Long? = null, dailyKey: String? = null): GameState {
            val markets = Data.cities.map { c ->
                Data.goods.mapIndexed { gi, g ->
                    MarketGood(
                        base = g.mid * (c.mods[gi] ?: 1.0) * (0.9 + rng.nextDouble() * 0.2),
                        drift = gauss(rng) * 0.2,
                    )
                }.toMutableList()
            }.toMutableList()
            val s = GameState(
                cash = Data.START_CASH,
                debt = Data.START_DEBT,
                inventory = MutableList(Data.goods.size) { Holding() },
                markets = markets,
                rivals = RivalAI.create(),
                intel = MutableList(Data.cities.size) { null },
                seed = seed,
                dailyKey = dailyKey,
            )
            val e = Engine(s, rng)
            e.rollAvailability()
            e.recordIntel()
            e.news(
                "Welcome to Miami. You owe the loan shark ${Narrative.fmt(Data.START_DEBT)} at 6% a day. " +
                    "You have ${Data.MAX_DAYS} days to become a legend.",
                "info",
            )
            e.freshNews.clear()
            s.peakNetWorth = e.netWorth()
            return s
        }

        fun gauss(rng: Random): Double {
            val u = rng.nextDouble().coerceAtLeast(1e-9)
            val v = rng.nextDouble()
            return sqrt(-2 * ln(u)) * cos(2 * PI * v)
        }
    }

    val city: City get() = Data.cities[s.city]
    val daysLeft: Int get() = Data.MAX_DAYS - s.day

    fun eventMult(c: Int, g: Int): Double =
        s.events.filter { it.city == c && it.good == g }.fold(1.0) { acc, e -> acc * e.mult }

    fun price(c: Int, g: Int): Int {
        val m = s.markets[c][g]
        val p = m.base * exp(m.drift) * (1 + m.pressure) * eventMult(c, g)
        return max(1, p.roundToInt())
    }

    fun estimate(c: Int, g: Int): Int {
        val m = s.markets[c][g]
        return max(1, (m.base * exp(m.drift) * eventMult(c, g)).roundToInt())
    }

    fun available(c: Int, g: Int) = s.markets[c][g].available
    fun used() = s.inventory.sumOf { it.qty }
    fun capacity() = Data.vehicles[s.vehicle].capacity + if (s.crew) Data.CREW_CAP_BONUS else 0
    fun free() = capacity() - used()

    private fun slip(g: Int, qty: Int) = 0.10 * qty / Data.goods[g].liquidity

    fun buyCost(g: Int, qty: Int): Long =
        (price(s.city, g).toDouble() * qty * (1 + slip(g, qty) / 2)).roundToLong()

    fun sellValue(g: Int, qty: Int): Long {
        val unit = if (available(s.city, g)) price(s.city, g).toDouble()
            else estimate(s.city, g) * Data.FENCE_RATE
        var v = unit * qty * (1 - min(0.4, slip(g, qty) / 2))
        if (s.chemist) v *= 1 + Data.CHEMIST_BONUS
        return v.roundToLong()
    }

    fun maxBuy(g: Int): Int {
        if (!available(s.city, g)) return 0
        var lo = 0
        var hi = max(0, free())
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (buyCost(g, mid) <= s.cash) lo = mid else hi = mid - 1
        }
        return lo
    }

    fun buy(g: Int, qty: Int): Long {
        if (qty <= 0 || qty > free() || !available(s.city, g)) return 0
        val cost = buyCost(g, qty)
        if (cost > s.cash) return 0
        s.cash -= cost
        val h = s.inventory[g]
        h.avgCost = (h.avgCost * h.qty + cost) / (h.qty + qty)
        h.qty += qty
        pushPressure(s.city, g, slip(g, qty))
        addHeat(cost)
        return cost
    }

    fun sell(g: Int, qty: Int): Long {
        val h = s.inventory[g]
        if (qty <= 0 || qty > h.qty || (!available(s.city, g) && !s.fence)) return 0
        val value = sellValue(g, qty)
        s.totalProfit += (value - h.avgCost * qty).roundToLong()
        h.qty -= qty
        if (h.qty == 0) h.avgCost = 0.0
        s.cash += value
        pushPressure(s.city, g, -slip(g, qty))
        addHeat(value)
        updatePeak()
        return value
    }

    fun pushPressure(c: Int, g: Int, d: Double) {
        val m = s.markets[c][g]
        m.pressure = (m.pressure + d).coerceIn(-0.6, 2.0)
    }

    private fun addHeat(value: Long) {
        s.heat = (s.heat + (value / 20000).toInt().coerceAtMost(10)).coerceAtMost(100)
    }

    fun inventoryValue(c: Int): Long = s.inventory.withIndex().sumOf { (g, h) ->
        h.qty.toLong() * (if (available(c, g)) price(c, g) else estimate(c, g))
    }

    fun netWorth(): Long = s.cash + s.bank - s.debt + inventoryValue(s.city)

    fun rivalNetWorth(r: Rival): Long = r.cash + r.inv.withIndex().sumOf { (g, q) ->
        q.toLong() * estimate(r.city, g)
    }

    private fun updatePeak() {
        s.peakNetWorth = max(s.peakNetWorth, netWorth())
    }

    fun recordIntel(c: Int = s.city) {
        s.intel[c] = Intel(s.day, Data.goods.indices.map { if (available(c, it)) price(c, it) else -1 })
    }

    fun rollAvailability() {
        for (c in Data.cities.indices) for (g in Data.goods.indices) {
            s.markets[c][g].available = rng.nextDouble() < Data.goods[g].availability ||
                s.events.any { it.city == c && it.good == g }
        }
    }

    fun news(text: String, kind: String) {
        val item = NewsItem(s.day, text, kind)
        s.news.add(0, item)
        freshNews.add(item)
        while (s.news.size > 40) s.news.removeAt(s.news.lastIndex)
    }

    fun advanceDay() {
        s.day++
        if (s.debt > 0) s.debt = (s.debt * (1 + Data.DEBT_RATE)).roundToLong()
        s.bank = (s.bank * (1 + Data.BANK_RATE)).toLong()
        s.heat = max(0, s.heat - 6 - if (s.cop) Data.COP_HEAT_DROP else 0)
        chargeUpkeep()
        for (c in s.markets) for (m in c) {
            m.drift = (m.drift * 0.75 + gauss(rng) * 0.22).coerceIn(-0.7, 0.7)
            m.pressure *= 0.55
        }
        s.events.forEach { it.daysLeft-- }
        s.events.removeAll { it.daysLeft <= 0 }
        if (rng.nextDouble() < 0.45) spawnEvent()
        if (rng.nextDouble() < 0.06) news(Narrative.crackdown(Data.cities.random(rng).name, rng), "police")
        rollAvailability()
        RivalAI.turn(this, rng)
        updatePeak()
    }

    private fun spawnEvent() {
        val c = rng.nextInt(Data.cities.size)
        val g = rng.nextInt(Data.goods.size)
        if (s.events.any { it.city == c && it.good == g }) return
        val spike = rng.nextBoolean()
        val mult = if (spike) 2.5 + rng.nextDouble() * 2.0 else 0.2 + rng.nextDouble() * 0.25
        s.events.add(MarketEvent(c, g, mult, 2 + rng.nextInt(4)))
        val cn = Data.cities[c].name
        val gn = Data.goods[g].name
        news(if (spike) Narrative.spike(cn, gn, rng) else Narrative.crash(cn, gn, rng), "market")
    }

    fun travelDays(dest: Int): Int =
        max(1, Data.travelDays(s.city, dest) - if (s.wheelman) 1 else 0)

    fun canTravel(dest: Int) = dest != s.city && s.day + travelDays(dest) <= Data.MAX_DAYS

    fun travel(dest: Int): Int {
        val d = travelDays(dest)
        repeat(d) { advanceDay() }
        s.city = dest
        s.mule?.let { m ->
            if (m.dest == dest) {
                s.cash += m.payout
                s.heat = min(100, s.heat + 8)
                news("Mule job complete. The package changes hands and you pocket ${Narrative.fmt(m.payout)}.", "info")
                s.mule = null
            }
        }
        recordIntel()
        updatePeak()
        return d
    }

    fun layLow() {
        advanceDay()
        val fortified = s.fortified.contains(s.city)
        val home = fortified || s.safehouses.contains(s.city)
        s.heat = max(0, s.heat - 15 - if (fortified) 12 else if (home) 8 else 0)
        s.health = min(100, s.health + 5 + if (fortified) 6 else if (home) 3 else 0)
        recordIntel()
    }

    fun upkeepCost(): Long =
        (if (s.cop) Data.COP_UPKEEP else 0L) +
        (if (s.crew) Data.CREW_UPKEEP else 0L) +
        (if (s.chemist) Data.CHEMIST_UPKEEP else 0L) +
        (if (s.lawyer) Data.LAWYER_UPKEEP else 0L) +
        (if (s.wheelman) Data.WHEELMAN_UPKEEP else 0L) +
        (if (s.fence) Data.FENCE_UPKEEP else 0L)

    private fun chargeUpkeep() {
        val upkeep = upkeepCost()
        if (upkeep == 0L) return
        if (s.cash >= upkeep) {
            s.cash -= upkeep
        } else {
            val walked = mutableListOf<String>()
            if (s.cop) walked += "Sgt. Dray"
            if (s.crew) walked += "Big Mike"
            if (s.chemist) walked += "the Chemist"
            if (s.lawyer) walked += "Saul"
            if (s.wheelman) walked += "Jesse"
            if (s.fence) walked += "Rico"
            news("Couldn't make payroll — ${walked.joinToString()} walked.", "police")
            s.cop = false; s.crew = false; s.chemist = false
            s.lawyer = false; s.wheelman = false; s.fence = false
        }
    }

    fun rollArrival(quiet: Boolean = false): List<Encounter> {
        val out = mutableListOf<Encounter>()
        val factor = if (quiet) 0.35 else 1.0
        val carrying = used() > 0 || s.cash > 5000
        var copChance = (0.06 + s.heat / 140.0) * city.police * factor
        if (s.cop) copChance *= 0.5
        if (!carrying) copChance /= 3
        if (rng.nextDouble() < copChance) {
            val n = (1 + rng.nextInt(1 + s.heat / 20)).coerceAtMost(6)
            val bribe = 1000L * n + s.heat * 120L + s.cash / 10
            out += Encounter.Fight(FightKind.COPS, "POLICE!", Narrative.cops(n, city.name, rng), n, n, bribe)
        }
        val rivalIdx = s.rivals.indices.filter { s.rivals[it].city == s.city && s.rivals[it].jailDays == 0 }
        if (rivalIdx.isNotEmpty() && rng.nextDouble() < 0.5 * factor) {
            out += rivalEncounter(rivalIdx.random(rng))
        }
        if (s.debt > 0 && s.day >= 8 && rng.nextDouble() < (0.06 + s.debt / 200000.0).coerceAtMost(0.35) * factor) {
            val n = 2 + rng.nextInt(3)
            val demand = (s.debt * 0.3).toLong().coerceAtLeast(1000).coerceAtMost(s.debt)
            out += Encounter.Fight(FightKind.SHARK, "THE SHARK'S GOONS", Narrative.shark(n, s.debt, rng), n, n, demand)
        }
        if (rng.nextDouble() < 0.22) randomHappening()?.let { out += it }
        return out
    }

    private fun rivalEncounter(i: Int): Encounter {
        val r = s.rivals[i]
        val hostile = r.style == "Enforcer" || r.grudge >= 5 || rng.nextDouble() < r.aggression * 0.4
        if (hostile) {
            val n = (1 + rng.nextInt(3) + (r.aggression * 2).toInt()).coerceAtMost(6)
            val demand = 2000 + (s.cash * 0.15 * (0.5 + r.aggression)).toLong()
            return Encounter.Fight(FightKind.RIVAL, "${r.name.uppercase()}'S CREW", Narrative.shakedown(r.name, rng), n, n, demand, rival = i)
        }
        if (rng.nextDouble() < 0.4) {
            val cost = 1500L + s.day * 150L
            return Encounter.Offer(OfferKind.INTEL, "${r.name} has intel", Narrative.intel(r.name, rng), cost, rival = i)
        }
        val g = rng.nextInt(Data.goods.size)
        val qty = (Data.goods[g].liquidity * (0.3 + rng.nextDouble() * 0.7)).roundToInt().coerceAtLeast(5)
        val unit = (estimate(s.city, g) * (0.45 + rng.nextDouble() * 0.25)).roundToLong().coerceAtLeast(1)
        return Encounter.Offer(OfferKind.DEAL, "${r.name}'s fire sale", Narrative.deal(r.name, Data.goods[g].name, qty, rng), unit * qty, good = g, qty = qty, rival = i)
    }

    private fun randomHappening(): Encounter? {
        return when (rng.nextInt(10)) {
            0 -> {
                val g = rng.nextInt(Data.goods.size)
                val qty = min(free(), 3 + rng.nextInt(12))
                if (qty <= 0) return null
                s.inventory[g].qty += qty
                Encounter.Notice("Lucky find", "You find $qty units of ${Data.goods[g].name} stuffed in an abandoned car.", 1)
            }
            1 -> {
                if (s.cash < 500) return null
                val lost = (s.cash * (0.1 + rng.nextDouble() * 0.2)).toLong()
                s.cash -= lost
                Encounter.Notice("Mugged!", "Three kids with a box cutter take ${Narrative.fmt(lost)} off you in the subway.", -1)
            }
            2 -> {
                if (s.vehicle >= Data.vehicles.lastIndex) return null
                val v = s.vehicle + 1
                val price = (Data.vehicles[v].cost * (0.55 + rng.nextDouble() * 0.2)).toLong()
                Encounter.Offer(OfferKind.VEHICLE, "Hot wheels", "A guy is selling a '${Data.vehicles[v].name}' (${Data.vehicles[v].capacity} units) with no questions asked.", price, item = v)
            }
            3 -> {
                if (rng.nextBoolean()) {
                    // Snitch
                    val cost = 700L + s.day * 70L
                    val r = s.rivals.maxByOrNull { it.cash }
                    return Encounter.Offer(OfferKind.SNITCH, "A snitch whispers",
                        "A twitchy informant knows every price in every city" +
                            (if (r != null) " — and where ${r.name} keeps the money." else "."),
                        cost, rival = r?.let { s.rivals.indexOf(it) } ?: -1)
                }
                if (s.weapons.size >= Data.MAX_WEAPONS) {
                    if (s.armor) return null
                    Encounter.Offer(OfferKind.ARMOR, "Body armor", "A pawnshop owner offers you a Kevlar vest, cheap.", Data.ARMOR_COST / 2)
                } else {
                    val w = rng.nextInt(Data.weapons.size)
                    val price = (Data.weapons[w].cost * 0.6).toLong()
                    Encounter.Offer(OfferKind.WEAPON, "Back-alley arms", "A dealer opens a trunk: a ${Data.weapons[w].name}, serial number filed off.", price, item = w)
                }
            }
            5 -> {
                // Hot merchandise
                val g = rng.nextInt(Data.goods.size)
                val qty = min(free(), (Data.goods[g].liquidity * (0.6 + rng.nextDouble() * 0.6)).roundToInt())
                if (qty <= 0) return null
                val unit = (estimate(s.city, g) * 0.4).roundToLong().coerceAtLeast(1)
                Encounter.Offer(OfferKind.HOTMERCH, "Hot merchandise",
                    "A nervous dealer dumps $qty units of ${Data.goods[g].name} at 40% of street. It's definitely stolen — could be cut.",
                    unit * qty, good = g, qty = qty)
            }
            6 -> {
                // Mule job
                if (s.mule != null || free() < 10) return null
                val dest = Data.cities.indices.filter { it != s.city }.random(rng)
                val g = rng.nextInt(Data.goods.size)
                val qty = min(free(), 10 + rng.nextInt(20))
                if (qty <= 0) return null
                val payout = (1500 + s.day * 120 + Data.travelDays(s.city, dest) * 500).toLong()
                Encounter.Offer(OfferKind.MULE, "Mule job",
                    "A fixer needs $qty units of ${Data.goods[g].name} carried to ${Data.cities[dest].name}. Pays ${Narrative.fmt(payout)} on delivery. Get busted and the job's blown.",
                    0, good = g, qty = qty, item = dest, payout = payout)
            }
            7 -> {
                // Counterfeit brick
                val held = s.inventory.indices.filter { s.inventory[it].qty >= 5 }
                if (held.isEmpty()) return null
                val g = held.random(rng)
                val lost = (s.inventory[g].qty * (0.2 + rng.nextDouble() * 0.3)).roundToInt().coerceAtLeast(1)
                s.inventory[g].qty -= lost
                Encounter.Notice("Counterfeit!", "You got played — $lost units of your ${Data.goods[g].name} turned out to be baby powder.", -1)
            }
            8 -> {
                // Checkpoint ditch
                val held = s.inventory.indices.filter { s.inventory[it].qty > 0 }
                if (held.isEmpty() || s.heat < 40) return null
                val g = held.random(rng)
                val lost = (s.inventory[g].qty * (0.15 + rng.nextDouble() * 0.2)).roundToInt().coerceAtLeast(1)
                s.inventory[g].qty -= lost
                s.heat = max(0, s.heat - 10)
                Encounter.Notice("Checkpoint!", "K-9 unit at the state line. You ditch $lost ${Data.goods[g].name} out the window and roll through clean.", -1)
            }
            else -> {
                val c = Data.cities.indices.filter { it != s.city }.random(rng)
                recordIntel(c)
                Encounter.Notice("Street tip", "A cab driver just came from ${Data.cities[c].name} and tells you all the prices there. (Intel updated.)", 0)
            }
        }
    }

    fun firepower() = 1 + s.weapons.sumOf { Data.weapons[it].power }

    fun resolveFight(f: Encounter.Fight, action: FightAction): FightResult {
        val log = f.log.toMutableList()
        var enemies = f.enemies
        var outcome: Outcome? = null
        var text = ""
        var damage = 0
        var dropped = 0
        val who = when (f.kind) {
            FightKind.COPS -> "officer"
            FightKind.SHARK -> "goon"
            FightKind.RIVAL -> "thug"
        }
        when (action) {
            FightAction.FIGHT -> {
                val hitP = (0.18 + firepower() * 0.06).coerceAtMost(0.85)
                repeat(enemies) { if (rng.nextDouble() < hitP) dropped++ }
                enemies -= dropped
                log += if (dropped > 0) "You drop $dropped ${who}${if (dropped > 1) "s" else ""}." else "You fire and miss."
                if (enemies <= 0) outcome = Outcome.WON
                s.heat = min(100, s.heat + 3)
            }
            FightAction.RUN -> {
                val p = (0.40 + Data.vehicles[s.vehicle].escape + if (s.crew) Data.CREW_ESCAPE else 0.0 - enemies * 0.04).coerceIn(0.1, 0.85)
                if (rng.nextDouble() < p) outcome = Outcome.ESCAPED else log += "You can't shake them!"
            }
            FightAction.PAY -> {
                if (s.cash >= f.demand) {
                    s.cash -= f.demand
                    outcome = Outcome.PAID
                } else {
                    log += "You don't have enough cash."
                }
            }
            FightAction.SURRENDER -> outcome = Outcome.BUSTED
        }

        if (outcome == null && enemies > 0 && action != FightAction.PAY) {
            val hitChance = if (f.kind == FightKind.COPS) 0.30 else 0.26
            repeat(enemies) { if (rng.nextDouble() < hitChance) damage += 4 + rng.nextInt(7) }
            if (s.armor) damage = (damage * 0.6).roundToInt()
            if (damage > 0) {
                s.health -= damage
                log += "You take $damage damage!"
            } else {
                log += "Bullets whiz past you."
            }
            if (s.health <= 0) {
                s.health = 0
                outcome = Outcome.DIED
            }
        }

        when (outcome) {
            Outcome.WON -> {
                s.fightsWon++
                text = when (f.kind) {
                    FightKind.COPS -> {
                        val loot = f.startEnemies * (600L + rng.nextInt(1400))
                        s.cash += loot
                        s.heat = min(100, s.heat + 15)
                        "You won the shootout and grab ${Narrative.fmt(loot)} from the cruiser. Your heat skyrockets."
                    }
                    FightKind.RIVAL -> {
                        val r = s.rivals[f.rival]
                        val stolen = r.cash / 4
                        r.cash -= stolen
                        s.cash += stolen
                        r.jailDays = 3
                        r.grudge += 5
                        news("${r.name} hospitalized after a street war in ${city.name}.", "rival")
                        "${r.name}'s crew scatters. You lift ${Narrative.fmt(stolen)} and ${r.name} is laid up for days."
                    }
                    FightKind.SHARK -> {
                        s.heat = min(100, s.heat + 5)
                        "The goons limp off. The shark won't forget this, and the interest keeps ticking."
                    }
                }
            }
            Outcome.ESCAPED -> {
                s.heat = min(100, s.heat + 3)
                val held = s.inventory.indices.filter { s.inventory[it].qty > 0 }
                text = if (held.isNotEmpty() && rng.nextDouble() < 0.35) {
                    val g = held.random(rng)
                    val lost = (s.inventory[g].qty * (0.15 + rng.nextDouble() * 0.25)).roundToInt().coerceAtLeast(1)
                    s.inventory[g].qty -= lost
                    "You got away, but dumped $lost ${Data.goods[g].name} during the chase."
                } else {
                    "You lose them in the back streets. Clean getaway."
                }
            }
            Outcome.PAID -> text = when (f.kind) {
                FightKind.COPS -> {
                    s.heat = max(0, s.heat - 25)
                    "The officers pocket the cash and look the other way."
                }
                FightKind.SHARK -> {
                    s.debt = max(0, s.debt - f.demand)
                    "The goons count the money. \"Pleasure doing business.\" Debt reduced."
                }
                FightKind.RIVAL -> {
                    val r = s.rivals[f.rival]
                    r.cash += f.demand
                    r.grudge = 0
                    "${r.name} takes the cash. \"Smart choice. Stay out of my way.\""
                }
            }
            Outcome.BUSTED -> {
                s.busts++
                val fine = s.cash / (if (s.lawyer) 8 else 4)
                s.cash -= fine
                if (s.mule != null) {
                    s.mule = null
                    news("The mule job is blown — the fixer lost the package to the bust.", "info")
                }
                if (s.safehouses.contains(s.city)) {
                    val fortified = s.fortified.contains(s.city)
                    s.inventory.forEach { h ->
                        val saved = if (fortified) h.qty * 3 / 4 else h.qty / 2
                        h.qty = saved
                        if (saved == 0) h.avgCost = 0.0
                    }
                    text = "Busted, but your safehouse crew moved ${if (fortified) "three quarters" else "half"} the stash before the raid. Fine: ${Narrative.fmt(fine)}."
                } else {
                    s.inventory.forEach { it.qty = 0; it.avgCost = 0.0 }
                    text = "Busted. They seize your entire stash and fine you ${Narrative.fmt(fine)}. You're back on the street by morning."
                }
                s.heat = 0
            }
            Outcome.DIED -> {
                s.gameOver = true
                s.deathCause = when (f.kind) {
                    FightKind.COPS -> "Gunned down by police in ${city.name}"
                    FightKind.SHARK -> "Killed by the loan shark's goons in ${city.name}"
                    FightKind.RIVAL -> "Killed by ${s.rivals[f.rival].name}'s crew in ${city.name}"
                }
                text = s.deathCause + "."
            }
            null -> {}
        }
        return FightResult(f.copy(enemies = enemies, log = log.takeLast(5), outcome = outcome, outcomeText = text), damage, dropped)
    }

    fun acceptOffer(o: Encounter.Offer): String? {
        if (s.cash < o.price) return "Not enough cash."
        when (o.kind) {
            OfferKind.DEAL -> {
                if (free() < o.qty) return "Not enough room in your ${Data.vehicles[s.vehicle].name}."
                s.cash -= o.price
                val h = s.inventory[o.good]
                h.avgCost = (h.avgCost * h.qty + o.price) / (h.qty + o.qty)
                h.qty += o.qty
                if (o.rival >= 0) s.rivals[o.rival].cash += o.price
                return null
            }
            OfferKind.INTEL -> {
                s.cash -= o.price
                Data.cities.indices.forEach { recordIntel(it) }
                return null
            }
            OfferKind.VEHICLE -> {
                if (Data.vehicles[o.item].capacity < used()) return "Too small for your stash."
                s.cash -= o.price
                s.vehicle = o.item
                return null
            }
            OfferKind.WEAPON -> {
                if (s.weapons.size >= Data.MAX_WEAPONS) return "You can't carry more weapons."
                s.cash -= o.price
                s.weapons += o.item
                return null
            }
            OfferKind.ARMOR -> {
                s.cash -= o.price
                s.armor = true
                return null
            }
            OfferKind.SNITCH -> {
                s.cash -= o.price
                Data.cities.indices.forEach { recordIntel(it) }
                if (o.rival >= 0) {
                    val r = s.rivals[o.rival]
                    news("Snitch: ${r.name} is holding ~${Narrative.fmt(r.cash)} in ${Data.cities[r.city].name}.", "rival")
                }
                return null
            }
            OfferKind.HOTMERCH -> {
                if (free() < o.qty) return "Not enough room in your ${Data.vehicles[s.vehicle].name}."
                s.cash -= o.price
                var got = o.qty
                if (rng.nextDouble() < 0.35) {
                    got = (o.qty * 0.6).roundToInt().coerceAtLeast(1)
                    news("The merch was cut — $got of $o.qty units were any good.", "market")
                }
                val h = s.inventory[o.good]
                h.avgCost = (h.avgCost * h.qty + o.price) / (h.qty + got)
                h.qty += got
                s.heat = min(100, s.heat + 12)
                return null
            }
            OfferKind.MULE -> {
                if (s.mule != null) return "You're already carrying a package."
                if (free() < o.qty) return "Not enough room for the package."
                s.inventory[o.good].qty += o.qty
                s.mule = MuleJob(o.item, o.good, o.qty, o.payout)
                s.heat = min(100, s.heat + 5)
                return null
            }
        }
    }

    fun safehouseCost(c: Int): Long = (14000 + Data.cities[c].police * 16000).toLong()

    fun buySafehouse(): String? {
        if (s.safehouses.contains(s.city)) return "You already own a safehouse here."
        val cost = safehouseCost(s.city)
        if (cost > s.cash) return "Not enough cash."
        s.cash -= cost
        s.safehouses += s.city
        return null
    }

    fun hireCop(): String? {
        if (s.cop) return "Sgt. Dray is already on your payroll."
        if (Data.COP_HIRE > s.cash) return "Not enough cash."
        s.cash -= Data.COP_HIRE
        s.cop = true
        return null
    }

    fun hireCrew(): String? {
        if (s.crew) return "Big Mike already rolls with you."
        if (Data.CREW_HIRE > s.cash) return "Not enough cash."
        s.cash -= Data.CREW_HIRE
        s.crew = true
        return null
    }

    fun hireChemist(): String? {
        if (s.chemist) return "The Chemist is already on payroll."
        if (Data.CHEMIST_HIRE > s.cash) return "Not enough cash."
        s.cash -= Data.CHEMIST_HIRE
        s.chemist = true
        return null
    }

    fun hireLawyer(): String? {
        if (s.lawyer) return "Saul is already on retainer."
        if (Data.LAWYER_HIRE > s.cash) return "Not enough cash."
        s.cash -= Data.LAWYER_HIRE
        s.lawyer = true
        return null
    }

    fun hireWheelman(): String? {
        if (s.wheelman) return "Jesse already drives for you."
        if (Data.WHEELMAN_HIRE > s.cash) return "Not enough cash."
        s.cash -= Data.WHEELMAN_HIRE
        s.wheelman = true
        return null
    }

    fun hireFence(): String? {
        if (s.fence) return "Rico already moves your product."
        if (Data.FENCE_HIRE > s.cash) return "Not enough cash."
        s.cash -= Data.FENCE_HIRE
        s.fence = true
        return null
    }

    fun fortifyCost(): Long = safehouseCost(s.city) * 3 / 5

    fun fortifySafehouse(): String? {
        if (!s.safehouses.contains(s.city)) return "Buy the safehouse first."
        if (s.fortified.contains(s.city)) return "Already fortified."
        val cost = fortifyCost()
        if (cost > s.cash) return "Not enough cash."
        s.cash -= cost
        s.fortified += s.city
        return null
    }

    fun deposit(a: Long) { val v = a.coerceIn(0, s.cash); s.cash -= v; s.bank += v }
    fun withdraw(a: Long) { val v = a.coerceIn(0, s.bank); s.bank -= v; s.cash += v }
    fun repay(a: Long) { val v = a.coerceIn(0, min(s.cash, s.debt)); s.cash -= v; s.debt -= v }
    fun maxBorrow(): Long = max(0, 20000 + netWorth() / 2 - s.debt)
    fun borrow(a: Long) { val v = a.coerceIn(0, maxBorrow()); s.cash += v; s.debt += v }

    fun healCost(): Long = (100 - s.health) * Data.HEAL_COST_PER_HP
    fun heal(): Boolean {
        val c = healCost()
        if (c <= 0 || c > s.cash) return false
        s.cash -= c
        s.health = 100
        return true
    }

    fun vehiclePrice(i: Int): Long = max(0, Data.vehicles[i].cost - (Data.vehicles[s.vehicle].cost * 0.3).toLong())

    fun buyVehicle(i: Int): String? {
        if (i == s.vehicle) return "You already drive that."
        if (Data.vehicles[i].capacity < used()) return "Too small for your stash."
        val p = vehiclePrice(i)
        if (p > s.cash) return "Not enough cash."
        s.cash -= p
        s.vehicle = i
        return null
    }

    fun buyWeapon(i: Int): String? {
        if (s.weapons.size >= Data.MAX_WEAPONS) return "You can only carry ${Data.MAX_WEAPONS} weapons."
        if (Data.weapons[i].cost > s.cash) return "Not enough cash."
        s.cash -= Data.weapons[i].cost
        s.weapons += i
        return null
    }

    fun buyArmor(): String? {
        if (s.armor) return "You already wear armor."
        if (Data.ARMOR_COST > s.cash) return "Not enough cash."
        s.cash -= Data.ARMOR_COST
        s.armor = true
        return null
    }

    fun contextSummary(): String = buildString {
        appendLine("Day ${s.day}/${Data.MAX_DAYS} in ${city.name}. Cash ${Narrative.fmt(s.cash)}, bank ${Narrative.fmt(s.bank)}, debt ${Narrative.fmt(s.debt)} (6%/day).")
        appendLine("Health ${s.health}, heat ${s.heat}/100, vehicle ${Data.vehicles[s.vehicle].name} (${used()}/${capacity()} used), firepower ${firepower()}.")
        appendLine("Local prices: " + Data.goods.indices.joinToString { g -> "${Data.goods[g].name} ${if (available(s.city, g)) Narrative.fmt(price(s.city, g).toLong()) else "n/a"}" })
        val held = s.inventory.withIndex().filter { it.value.qty > 0 }
        if (held.isNotEmpty()) appendLine("Holding: " + held.joinToString { "${it.value.qty} ${Data.goods[it.index].name} @ ${Narrative.fmt(it.value.avgCost.toLong())}" })
        for (c in Data.cities.indices) {
            val i = s.intel[c] ?: continue
            if (c == s.city) continue
            appendLine("${Data.cities[c].name} (seen day ${i.day}): " + i.prices.withIndex().filter { it.value > 0 }.joinToString { "${Data.goods[it.index].tag} ${it.value}" })
        }
        if (s.events.isNotEmpty()) appendLine("Active events: " + s.events.joinToString { "${Data.goods[it.good].name} in ${Data.cities[it.city].name} x${"%.1f".format(it.mult)}" })
        appendLine("Rivals: " + s.rivals.joinToString { "${it.name} (${it.style}) in ${Data.cities[it.city].name}${if (it.jailDays > 0) ", out of action" else ""}" })
    }
}
