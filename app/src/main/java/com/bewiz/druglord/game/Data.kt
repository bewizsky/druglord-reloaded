package com.bewiz.druglord.game

import kotlin.math.hypot
import kotlin.math.roundToInt

data class Good(
    val name: String,
    val tag: String,
    val min: Int,
    val max: Int,
    val liquidity: Int,
    val availability: Double,
    val color: Long,
) {
    val mid: Double get() = (min + max) / 2.0
}

data class City(
    val name: String,
    val short: String,
    val x: Float,
    val y: Float,
    val police: Double,
    val mods: Map<Int, Double>,
    val vibe: String,
    val bank: Boolean = false,
    val loanShark: Boolean = false,
    val guns: Boolean = false,
    val garage: Boolean = false,
)

data class Vehicle(val name: String, val capacity: Int, val cost: Long, val escape: Double, val blurb: String)

data class Weapon(val name: String, val power: Int, val cost: Long)

object Data {
    const val MAX_DAYS = 60
    const val START_CASH = 2000L
    const val START_DEBT = 5500L
    const val DEBT_RATE = 0.06
    const val BANK_RATE = 0.01
    const val ARMOR_COST = 8000L
    const val HEAL_COST_PER_HP = 300L
    const val MAX_WEAPONS = 3
    const val HOME = 0
    const val COP_HIRE = 3000L
    const val COP_UPKEEP = 300L
    const val COP_HEAT_DROP = 5
    const val CREW_HIRE = 2000L
    const val CREW_UPKEEP = 150L
    const val CREW_CAP_BONUS = 25
    const val CREW_ESCAPE = 0.06
    const val CHEMIST_HIRE = 2500L
    const val CHEMIST_UPKEEP = 200L
    const val CHEMIST_BONUS = 0.10
    const val LAWYER_HIRE = 3500L
    const val LAWYER_UPKEEP = 250L
    const val WHEELMAN_HIRE = 2800L
    const val WHEELMAN_UPKEEP = 180L
    const val FENCE_HIRE = 3000L
    const val FENCE_UPKEEP = 200L
    const val FENCE_RATE = 0.6

    val goods = listOf(
        Good("Cocaine", "COKE", 15000, 29000, 40, 0.75, 0xFFE8F1FF),
        Good("Heroin", "HRN", 5500, 13000, 50, 0.75, 0xFFC9A26B),
        Good("Acid", "LSD", 1000, 4400, 80, 0.80, 0xFFB46CFF),
        Good("Molly", "MDMA", 1500, 4000, 80, 0.85, 0xFFFF6EC7),
        Good("Shrooms", "SHRM", 600, 1400, 120, 0.85, 0xFFFFB347),
        Good("Weed", "WEED", 300, 900, 150, 0.95, 0xFF4CE07A),
        Good("Speed", "SPD", 90, 250, 200, 0.90, 0xFF4FD8FF),
        Good("Ludes", "LUDE", 10, 60, 300, 0.85, 0xFFFFE55C),
    )

    val cities = listOf(
        City("Miami", "MIA", 0.885f, 0.875f, 0.9, mapOf(0 to 0.7, 7 to 1.1),
            "Neon nights, speedboats, and the shark's office on Ocean Drive.",
            bank = true, loanShark = true, guns = true),
        City("New York", "NYC", 0.905f, 0.335f, 1.25, mapOf(1 to 0.8, 0 to 1.15, 3 to 1.15),
            "Big money, bigger heat.", bank = true, loanShark = true),
        City("Los Angeles", "LA", 0.10f, 0.55f, 1.0, mapOf(5 to 0.75, 3 to 0.8, 0 to 1.1),
            "Sunset Strip parties and fast cars.", garage = true),
        City("Chicago", "CHI", 0.63f, 0.34f, 1.1, mapOf(6 to 1.25, 5 to 1.15),
            "Windy City. Old-school outfits run the docks.", garage = true),
        City("Detroit", "DET", 0.72f, 0.29f, 0.8, mapOf(1 to 0.75, 6 to 0.8),
            "Motor City. Cheap steel, cheaper loyalty.", guns = true, garage = true),
        City("Houston", "HOU", 0.53f, 0.77f, 1.0, mapOf(0 to 0.8, 5 to 0.85),
            "Border routes and oil money.", guns = true, garage = true),
        City("Seattle", "SEA", 0.115f, 0.09f, 0.7, mapOf(4 to 0.6, 2 to 0.8, 0 to 1.3),
            "Rain, grunge, and psychedelics."),
        City("Atlanta", "ATL", 0.755f, 0.585f, 0.9, mapOf(3 to 1.2, 7 to 0.8, 2 to 1.15),
            "Club-scene capital of the South.", guns = true),
    )

    val vehicles = listOf(
        Vehicle("Duffel Bag", 100, 0, 0.0, "Where everyone starts."),
        Vehicle("Beater Sedan", 200, 15000, 0.05, "Rusty, but the trunk is huge."),
        Vehicle("Muscle Car", 300, 45000, 0.18, "Outruns most cruisers."),
        Vehicle("Cargo Van", 500, 90000, 0.04, "Hauls a warehouse. Handles like one."),
        Vehicle("Armored SUV", 650, 220000, 0.22, "Bulletproof glass, hidden compartments."),
    )

    val weapons = listOf(
        Weapon("Pistol", 2, 2500),
        Weapon("Shotgun", 3, 6000),
        Weapon("SMG", 5, 15000),
        Weapon("Assault Rifle", 7, 32000),
    )

    fun travelDays(a: Int, b: Int): Int {
        val ca = cities[a]
        val cb = cities[b]
        val dist = hypot((ca.x - cb.x).toDouble(), (ca.y - cb.y).toDouble())
        return (dist * 3.2).roundToInt().coerceIn(1, 3)
    }

    val usOutline: List<Pair<Float, Float>> = listOf(
        0.07f to 0.04f, 0.40f to 0.05f, 0.58f to 0.10f, 0.66f to 0.17f, 0.72f to 0.14f,
        0.80f to 0.19f, 0.90f to 0.14f, 0.96f to 0.04f, 1.00f to 0.12f, 0.93f to 0.28f,
        0.91f to 0.38f, 0.85f to 0.48f, 0.80f to 0.60f, 0.83f to 0.74f, 0.90f to 0.92f,
        0.85f to 0.96f, 0.78f to 0.80f, 0.70f to 0.74f, 0.58f to 0.76f, 0.51f to 0.80f,
        0.46f to 0.96f, 0.40f to 0.86f, 0.33f to 0.74f, 0.21f to 0.72f, 0.12f to 0.67f,
        0.05f to 0.52f, 0.03f to 0.32f, 0.05f to 0.15f,
    )
}
