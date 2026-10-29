package com.bewiz.druglord.game

import kotlin.math.roundToInt

data class Tip(val text: String, val priority: Int, val tone: Int = 0)

object Advisor {
    fun tips(e: Engine): List<Tip> {
        val s = e.s
        val tips = mutableListOf<Tip>()
        val fmt = Narrative::fmt

        for (ev in s.events) {
            val g = Data.goods[ev.good].name
            val cn = Data.cities[ev.city].name
            if (ev.city == s.city && ev.mult < 1 && e.available(s.city, ev.good)) {
                tips += Tip("$g is crashing right here at ${fmt(e.price(s.city, ev.good).toLong())}. Load up, then sell anywhere else.", 95, 1)
            } else if (ev.city != s.city && ev.mult > 1) {
                val held = s.inventory[ev.good].qty
                if (held > 0) {
                    tips += Tip("$g just spiked x${"%.1f".format(ev.mult)} in $cn. Haul your $held units there (${Data.travelDays(s.city, ev.city)}d).", 90, 1)
                } else if (e.available(s.city, ev.good)) {
                    tips += Tip("$g is spiking in $cn. Buy it here, then fly out (${Data.travelDays(s.city, ev.city)}d). Spikes don't last.", 70, 1)
                }
            } else if (ev.city == s.city && ev.mult > 1 && s.inventory[ev.good].qty > 0) {
                tips += Tip("$g is spiking HERE. Sell your ${s.inventory[ev.good].qty} units now.", 98, 1)
            }
        }

        for (g in Data.goods.indices) {
            if (!e.available(s.city, g)) continue
            val here = e.price(s.city, g)
            val h = s.inventory[g]
            if (h.qty > 0 && here > h.avgCost * 1.3) {
                val pct = ((here / h.avgCost - 1) * 100).roundToInt()
                tips += Tip("Sell ${Data.goods[g].name}: +$pct% over what you paid.", 80, 1)
            }
            var bestCity = -1
            var bestPrice = 0
            for (c in Data.cities.indices) {
                if (c == s.city) continue
                val intel = s.intel[c] ?: continue
                if (s.day - intel.day > 7) continue
                val p = intel.prices[g]
                if (p > bestPrice) { bestPrice = p; bestCity = c }
            }
            if (bestCity >= 0 && bestPrice > here * 1.4 && e.maxBuy(g) > 0) {
                val pct = ((bestPrice.toDouble() / here - 1) * 100).roundToInt()
                tips += Tip("Buy ${Data.goods[g].name} at ${fmt(here.toLong())}. It went for ${fmt(bestPrice.toLong())} in ${Data.cities[bestCity].name} (+$pct%).", 60 + (pct / 10).coerceAtMost(25), 1)
            }
        }

        if (s.debt > 0) {
            if (e.city.loanShark && s.cash > s.debt) tips += Tip("Pay off the shark now. That 6% a day compounds fast.", 85, -1)
            else if (s.debt > 30000) tips += Tip("Your debt is ${fmt(s.debt)} and growing 6% a day. Get to Miami or New York and pay it down.", 75, -1)
        }
        if (s.heat >= 60) tips += Tip("Heat is at ${s.heat}. Lay low for a day or bribe your way out. The cops are circling.", 88, -1)
        if (s.health < 50) tips += Tip("You're at ${s.health} HP. Hit a hospital before the next shootout.", 87, -1)
        if (e.free() < e.capacity() / 5 && s.vehicle < Data.vehicles.lastIndex && s.cash > Data.vehicles[s.vehicle + 1].cost) {
            tips += Tip("You're out of space. Upgrade to a ${Data.vehicles[s.vehicle + 1].name} at a garage.", 65)
        }
        if (s.weapons.isEmpty() && s.cash > 10000) tips += Tip("You're carrying serious cash with no protection. Grab a pistol at a gun shop.", 55, -1)
        if (s.cash > 50000 && s.bank < s.cash && e.city.bank) tips += Tip("Bank some cash. Muggers can't touch it there, and it earns 1% a day.", 50)
        val daysLeft = Data.MAX_DAYS - s.day
        if (daysLeft <= 3) tips += Tip("Only $daysLeft days left. Liquidate everything; unsold stash only counts at local prices.", 99, -1)
        s.rivals.filter { it.city == s.city && it.jailDays == 0 && (it.style == "Enforcer" || it.grudge >= 5) }.forEach {
            tips += Tip("${it.name} is in town and has it out for you. Watch your back.", 78, -1)
        }
        if (tips.isEmpty()) tips += Tip("Nothing obvious here. Check the map for spikes, or travel to gather fresh price intel.", 10)
        return tips.sortedByDescending { it.priority }.distinctBy { it.text }.take(5)
    }

    fun reply(e: Engine, question: String): String {
        val q = question.lowercase()
        val all = tips(e)
        val filtered = when {
            listOf("buy", "cheap", "invest").any { it in q } -> all.filter { it.text.startsWith("Buy") || "crashing" in it.text || "Buy it" in it.text }
            listOf("sell", "where", "profit").any { it in q } -> all.filter { "Sell" in it.text || "Haul" in it.text || "spiking" in it.text }
            listOf("debt", "loan", "shark", "money").any { it in q } -> all.filter { "debt" in it.text.lowercase() || "shark" in it.text || "Bank" in it.text }
            listOf("cop", "police", "heat").any { it in q } -> all.filter { "Heat" in it.text || "cops" in it.text }
            listOf("rival", "viper", "dex", "lin").any { it in q } -> e.s.rivals.map {
                Tip("${it.name} (${it.style}) is in ${Data.cities[it.city].name}${if (it.jailDays > 0) ", out of action for ${it.jailDays}d" else ""}, worth about ${Narrative.fmt(e.rivalNetWorth(it))}.", 1)
            }
            else -> all
        }.ifEmpty { all }
        return filtered.take(3).joinToString("\n") { "• " + it.text }
    }
}
