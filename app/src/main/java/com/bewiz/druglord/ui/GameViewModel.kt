package com.bewiz.druglord.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bewiz.druglord.ai.LlmClient
import com.bewiz.druglord.game.Advisor
import com.bewiz.druglord.game.Data
import com.bewiz.druglord.game.Encounter
import com.bewiz.druglord.game.Engine
import com.bewiz.druglord.game.FightAction
import com.bewiz.druglord.game.GameState
import com.bewiz.druglord.game.Narrative
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class Screen { TITLE, GAME, OVER }

data class TravelAnim(val from: Int, val to: Int, val days: Int, val id: Long = System.nanoTime())
data class FloatText(val id: Long, val text: String, val color: Long)
data class Banner(val id: Long, val title: String, val sub: String)
data class ChatMsg(val fromUser: Boolean, val text: String)

@Serializable
data class HighScore(val score: Long, val rank: String, val day: Int, val died: Boolean)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("druglord", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    val llm = LlmClient(prefs)

    var state by mutableStateOf<GameState?>(null, neverEqualPolicy())
        private set
    private var engineRef: Engine? = null
    val engine: Engine get() = engineRef!!

    var screen by mutableStateOf(Screen.TITLE)
    var tab by mutableIntStateOf(0)
    var travel by mutableStateOf<TravelAnim?>(null)
    val encounters = mutableStateListOf<Encounter>()
    var hitPulse by mutableIntStateOf(0)
    val floats = mutableStateListOf<FloatText>()
    var banner by mutableStateOf<Banner?>(null)
    var lastVisitPrices by mutableStateOf<List<Int>?>(null)
    val chat = mutableStateListOf<ChatMsg>()
    var thinking by mutableStateOf(false)
    var hasSave by mutableStateOf(prefs.contains("save"))
    var highScores by mutableStateOf(loadScores())
    var llmEnabled by mutableStateOf(llm.enabled)

    private fun installState(s: GameState) {
        engineRef = Engine(s)
        state = s
    }

    var tick by mutableIntStateOf(0)
        private set

    /** Bump the UI version. Composables that render game data must read `tick`. */
    fun refresh() {
        tick++
    }

    fun newGame() {
        installState(Engine.newGame())
        encounters.clear()
        chat.clear()
        chat += ChatMsg(false, "Welcome to the game, kid. You owe the shark ${Narrative.fmt(Data.START_DEBT)}. Buy low, sell high, and don't get dead. Ask me anything.")
        lastVisitPrices = null
        tab = 0
        screen = Screen.GAME
        banner = Banner(System.nanoTime(), "DAY 1", "MIAMI")
        save()
    }

    fun continueGame() {
        val raw = prefs.getString("save", null) ?: return
        val s = runCatching { json.decodeFromString<GameState>(raw) }.getOrNull() ?: return newGame()
        installState(s)
        encounters.clear()
        if (chat.isEmpty()) chat += ChatMsg(false, "Back in business. What do you need?")
        tab = 0
        screen = Screen.GAME
        banner = Banner(System.nanoTime(), "DAY ${s.day}", Data.cities[s.city].name.uppercase())
    }

    fun toMenu() {
        save()
        screen = Screen.TITLE
    }

    private fun save() {
        val s = state ?: return
        if (s.gameOver) return
        prefs.edit().putString("save", json.encodeToString(s)).apply()
        hasSave = true
    }

    fun float(text: String, color: Long) {
        floats += FloatText(System.nanoTime(), text, color)
    }

    fun removeFloat(id: Long) {
        floats.removeAll { it.id == id }
    }

    fun buy(g: Int, qty: Int) {
        val cost = engine.buy(g, qty)
        if (cost > 0) {
            float("-${Narrative.fmt(cost)}", 0xFFFF4D6D)
            refresh()
            save()
        }
    }

    fun sell(g: Int, qty: Int) {
        val v = engine.sell(g, qty)
        if (v > 0) {
            float("+${Narrative.fmt(v)}", 0xFF39FF88)
            refresh()
            save()
        }
    }

    fun startTravel(dest: Int) {
        val s = state ?: return
        if (travel != null || encounters.isNotEmpty()) return
        if (!engine.canTravel(dest)) {
            float("Not enough days left", 0xFFFFC145)
            return
        }
        travel = TravelAnim(s.city, dest, Data.travelDays(s.city, dest))
    }

    fun arrive() {
        val t = travel ?: return
        val s = state ?: return
        val prev = s.intel[t.to]?.prices
        engine.freshNews.clear()
        engine.travel(t.to)
        lastVisitPrices = prev
        travel = null
        afterDay(quiet = false)
    }

    fun layLow() {
        if (travel != null || encounters.isNotEmpty()) return
        val s = state ?: return
        if (s.day >= Data.MAX_DAYS) return
        lastVisitPrices = s.intel[s.city]?.prices
        engine.freshNews.clear()
        engine.layLow()
        afterDay(quiet = true)
    }

    private fun afterDay(quiet: Boolean) {
        val s = state ?: return
        encounters.addAll(engine.rollArrival(quiet))
        banner = Banner(System.nanoTime(), "DAY ${s.day}", Data.cities[s.city].name.uppercase())
        rewriteNews()
        flavorEncounters()
        refresh()
        save()
    }

    private fun rewriteNews() {
        if (!llm.enabled) return
        val items = engine.freshNews.filter { it.kind == "market" || it.kind == "rival" }.take(2)
        for (item in items) {
            viewModelScope.launch {
                val text = llm.chat(LlmClient.NARRATOR, "Rewrite this as one sensational 90s tabloid headline, under 20 words, keep the city and product names: ${item.text}", 60)
                if (text != null) {
                    item.text = text.trim('"')
                    refresh()
                }
            }
        }
    }

    private fun flavorEncounters() {
        if (!llm.enabled) return
        encounters.toList().forEach { enc ->
            val prompt = when (enc) {
                is Encounter.Fight -> "Write 2 vivid sentences of dialogue/scene for this encounter: ${enc.intro} Demand: ${Narrative.fmt(enc.demand)}."
                is Encounter.Offer -> if (enc.rival >= 0) "Write 2 sentences of in-character dialogue for this offer: ${enc.text} Price: ${Narrative.fmt(enc.price)}." else null
                else -> null
            } ?: return@forEach
            viewModelScope.launch {
                val text = llm.chat(LlmClient.NARRATOR, prompt, 90) ?: return@launch
                val i = encounters.indexOf(enc)
                if (i >= 0) {
                    encounters[i] = when (enc) {
                        is Encounter.Fight -> enc.copy(intro = text)
                        is Encounter.Offer -> enc.copy(text = text)
                        else -> enc
                    }
                }
            }
        }
    }

    fun fight(action: FightAction) {
        val f = encounters.firstOrNull() as? Encounter.Fight ?: return
        val r = engine.resolveFight(f, action)
        encounters[0] = r.fight
        if (r.damage > 0) hitPulse++
        refresh()
    }

    fun acceptOffer() {
        val o = encounters.firstOrNull() as? Encounter.Offer ?: return
        val err = engine.acceptOffer(o)
        if (err != null) {
            float(err, 0xFFFFC145)
            return
        }
        float("-${Narrative.fmt(o.price)}", 0xFFFF4D6D)
        dismissEncounter()
    }

    fun dismissEncounter() {
        if (encounters.isNotEmpty()) encounters.removeAt(0)
        refresh()
        if (state?.gameOver == true) endGame() else save()
    }

    fun retire() {
        state?.gameOver = true
        endGame()
    }

    private fun endGame() {
        val s = state ?: return
        s.gameOver = true
        val score = engine.netWorth()
        highScores = (highScores + HighScore(score, Narrative.rank(score), s.day, s.deathCause != null))
            .sortedByDescending { it.score }.take(10)
        prefs.edit().putString("scores", json.encodeToString(highScores)).remove("save").apply()
        hasSave = false
        encounters.clear()
        screen = Screen.OVER
    }

    private fun loadScores(): List<HighScore> =
        prefs.getString("scores", null)?.let { runCatching { json.decodeFromString<List<HighScore>>(it) }.getOrNull() } ?: emptyList()

    fun saveLlm(base: String, model: String, key: String) {
        llm.baseUrl = base
        llm.model = model
        llm.apiKey = key
        llmEnabled = llm.enabled
    }

    fun ask(question: String) {
        if (question.isBlank() || thinking) return
        chat += ChatMsg(true, question)
        thinking = true
        viewModelScope.launch {
            val reply = if (llm.enabled) {
                llm.chat(LlmClient.ADVISOR, "GAME STATE:\n${engine.contextSummary()}\nPLAYER ASKS: $question")
            } else null
            chat += ChatMsg(false, reply ?: Advisor.reply(engine, question))
            thinking = false
        }
    }
}
