package com.bewiz.druglord.game

import kotlin.random.Random

object Narrative {
    private fun pick(rng: Random, vararg options: String) = options[rng.nextInt(options.size)]

    fun spike(city: String, good: String, rng: Random) = pick(
        rng,
        "COPS BUST $good RING IN ${city.uppercase()}! Street prices go through the roof.",
        "$good drought hits $city. Buyers paying anything.",
        "Feds torch a $good lab outside $city. Supply dries up overnight.",
        "Celebrity party season in $city. $good demand explodes.",
    )

    fun crash(city: String, good: String, rng: Random) = pick(
        rng,
        "Cartel dumps a boatload of $good in $city. Prices collapse!",
        "$good flood in $city: dealers practically giving it away.",
        "Unguarded warehouse of $good found in $city. Market crashes.",
        "New supplier floods $city with cheap $good.",
    )

    fun rivalBuy(rival: String, good: String, city: String, rng: Random) = pick(
        rng,
        "Word on the street: $rival is buying up $good in $city.",
        "$rival's crew spotted hauling $good out of $city.",
        "$rival cornering the $good market in $city?",
    )

    fun rivalSell(rival: String, good: String, city: String, rng: Random) = pick(
        rng,
        "$rival dumped a load of $good in $city.",
        "$rival is unloading $good in $city. Prices sliding.",
    )

    fun rivalBusted(rival: String, city: String, rng: Random) = pick(
        rng,
        "$rival BUSTED in $city! Feds seize the whole stash.",
        "Police raid nets $rival in $city. Bail set high.",
    )

    fun crackdown(city: String, rng: Random) = pick(
        rng,
        "Mayor of $city promises 'zero tolerance'. Extra patrols on the streets.",
        "DEA task force moves into $city.",
    )

    fun cops(n: Int, city: String, rng: Random) = pick(
        rng,
        "Sirens! ${officerWord(n)} of $city's finest box you in at a red light.",
        "Undercover cops! ${officerWord(n)} jump out of an unmarked van.",
        "A patrol car lights you up. ${officerWord(n)}, hands on holsters.",
    )

    fun shark(n: Int, debt: Long, rng: Random) = pick(
        rng,
        "${goonWord(n)} of the loan shark's goons are waiting outside. \"You owe the boss ${fmt(debt)}.\"",
        "A black sedan pulls up. The shark's enforcers want a payment on your ${fmt(debt)} debt.",
    )

    fun shakedown(rival: String, rng: Random) = pick(
        rng,
        "$rival and the crew corner you in an alley. \"This is MY town now. Pay up.\"",
        "$rival steps out of a lowrider, grinning. \"Tax time. You pay, or you bleed.\"",
    )

    fun deal(rival: String, good: String, qty: Int, rng: Random) = pick(
        rng,
        "$rival waves you over. \"Got $qty units of $good I need gone. Cheap. Today only.\"",
        "\"Psst.\" $rival needs to offload $qty $good before the heat shows up.",
    )

    fun intel(rival: String, rng: Random) = pick(
        rng,
        "$rival leans in. \"I've got eyes in every city. Prices, raids, all of it. For a fee.\"",
        "\"Information is the real product,\" $rival says. \"Want the whole map's prices?\"",
    )

    private fun officerWord(n: Int) = if (n == 1) "An officer" else "${countWord(n)} officers"
    private fun goonWord(n: Int) = if (n == 1) "One" else countWord(n)

    fun countWord(n: Int) = when (n) {
        1 -> "One"
        2 -> "Two"
        3 -> "Three"
        4 -> "Four"
        5 -> "Five"
        else -> "Six"
    }

    fun fmt(v: Long): String = (if (v < 0) "-$" else "$") + "%,d".format(kotlin.math.abs(v))

    fun rank(netWorth: Long): String = when {
        netWorth < 0 -> "Deadbeat"
        netWorth < 10_000 -> "Corner Rat"
        netWorth < 100_000 -> "Street Hustler"
        netWorth < 1_000_000 -> "Kingpin in Training"
        netWorth < 10_000_000 -> "Drug Lord"
        else -> "Legend of the Coast"
    }
}
