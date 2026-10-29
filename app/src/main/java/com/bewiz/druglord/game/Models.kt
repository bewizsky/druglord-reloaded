package com.bewiz.druglord.game

import kotlinx.serialization.Serializable

@Serializable
data class Holding(var qty: Int = 0, var avgCost: Double = 0.0)

@Serializable
data class MarketGood(
    var base: Double,
    var drift: Double = 0.0,
    var pressure: Double = 0.0,
    var available: Boolean = true,
)

@Serializable
data class MarketEvent(val city: Int, val good: Int, val mult: Double, var daysLeft: Int)

@Serializable
data class MuleJob(val dest: Int, val good: Int, val qty: Int, val payout: Long)

@Serializable
data class Intel(val day: Int, val prices: List<Int>)

@Serializable
data class NewsItem(val day: Int, var text: String, val kind: String)

@Serializable
data class Rival(
    val name: String,
    val style: String,
    val color: Long,
    var city: Int,
    var cash: Long,
    val inv: MutableList<Int>,
    val greed: Double,
    val risk: Double,
    val aggression: Double,
    var jailDays: Int = 0,
    var grudge: Int = 0,
)

@Serializable
data class GameState(
    var day: Int = 1,
    var city: Int = Data.HOME,
    var cash: Long,
    var bank: Long = 0,
    var debt: Long,
    var health: Int = 100,
    var heat: Int = 0,
    var vehicle: Int = 0,
    val weapons: MutableList<Int> = mutableListOf(),
    var armor: Boolean = false,
    val inventory: MutableList<Holding>,
    val markets: MutableList<MutableList<MarketGood>>,
    val events: MutableList<MarketEvent> = mutableListOf(),
    val rivals: MutableList<Rival>,
    val intel: MutableList<Intel?>,
    val news: MutableList<NewsItem> = mutableListOf(),
    var gameOver: Boolean = false,
    var deathCause: String? = null,
    var peakNetWorth: Long = 0,
    var totalProfit: Long = 0,
    var fightsWon: Int = 0,
    var busts: Int = 0,
    var seed: Long? = null,
    var dailyKey: String? = null,
    val safehouses: MutableList<Int> = mutableListOf(),
    val fortified: MutableList<Int> = mutableListOf(),
    var cop: Boolean = false,
    var crew: Boolean = false,
    var chemist: Boolean = false,
    var lawyer: Boolean = false,
    var wheelman: Boolean = false,
    var fence: Boolean = false,
    var mule: MuleJob? = null,
)
