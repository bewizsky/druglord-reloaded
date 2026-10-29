package com.bewiz.druglord.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.game.Data
import com.bewiz.druglord.game.Narrative
import kotlin.random.Random

@Composable
fun App(vm: GameViewModel) {
    Box(Modifier.fillMaxSize().background(Neon.bg)) {
        Crossfade(vm.screen, label = "screen") { scr ->
            when (scr) {
                Screen.TITLE -> TitleScreen(vm)
                Screen.GAME -> GameScreen(vm)
                Screen.OVER -> GameOverScreen(vm)
            }
        }
    }
}

private class Drop(val x: Float, val speed: Float, val len: Float, val offset: Float, val color: Color)

@Composable
fun SynthwaveBackground(modifier: Modifier = Modifier) {
    val drops = remember {
        val r = Random(7)
        List(70) {
            Drop(r.nextFloat(), 0.5f + r.nextFloat(), 0.03f + r.nextFloat() * 0.08f, r.nextFloat(),
                listOf(Neon.green, Neon.pink, Neon.cyan, Neon.purple)[r.nextInt(4)])
        }
    }
    val inf = rememberInfiniteTransition(label = "bg")
    val t by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "t")
    val grid by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "g")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val horizon = h * 0.62f
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0A0418), Color(0xFF1A0630), Color(0xFF07070F)), endY = h))
        val sunR = w * 0.28f
        val sunC = Offset(w / 2, horizon - sunR * 0.35f)
        drawCircle(Brush.verticalGradient(listOf(Neon.amber, Neon.pink, Color(0xFF6A0DAD)), startY = sunC.y - sunR, endY = sunC.y + sunR), sunR, sunC)
        for (i in 0 until 7) {
            val y = sunC.y + sunR * (0.05f + i * 0.13f)
            drawRect(Color(0xFF1A0630), Offset(0f, y), androidx.compose.ui.geometry.Size(w, 4f + i * 2.2f))
        }
        drawRect(Color(0xFF07070F), Offset(0f, horizon), androidx.compose.ui.geometry.Size(w, h - horizon))
        for (i in -12..12) {
            drawLine(Neon.pink.copy(alpha = 0.45f), Offset(w / 2 + i * w * 0.03f, horizon), Offset(w / 2 + i * w * 0.35f, h), 2f)
        }
        for (i in 0 until 12) {
            val p = ((i + grid) / 12f)
            val y = horizon + (h - horizon) * p * p
            drawLine(Neon.pink.copy(alpha = 0.15f + 0.5f * p), Offset(0f, y), Offset(w, y), 2f)
        }
        drops.forEach { d ->
            val y = ((d.offset + t * d.speed) % 1f) * horizon
            drawLine(d.color.copy(alpha = 0.55f), Offset(d.x * w, y), Offset(d.x * w, y + d.len * h), 3f, StrokeCap.Round)
        }
    }
}

@Composable
private fun CrownMark(modifier: Modifier = Modifier) {
    Canvas(modifier.size(30.dp)) {
        val w = size.width
        val h = size.height
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, h * 0.88f)
            lineTo(0f, h * 0.38f)
            lineTo(w * 0.28f, h * 0.58f)
            lineTo(w * 0.5f, h * 0.14f)
            lineTo(w * 0.72f, h * 0.58f)
            lineTo(w, h * 0.38f)
            lineTo(w, h * 0.88f)
            close()
        }
        drawPath(p, Neon.amber)
    }
}

@Composable
private fun MenuRailItem(label: String, color: Color, filled: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .background(if (filled) Neon.amber else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
    ) {
        Text(
            label,
            style = if (filled) TextStyle(color = Color.Black, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 2.sp)
            else TextStyle(color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 2.sp),
        )
    }
}

@Composable
fun TitleScreen(vm: GameViewModel) {
    var showSettings by remember { mutableStateOf(false) }
    var showScores by remember { mutableStateOf(false) }
    var showLeaderboard by remember { mutableStateOf(false) }
    val inf = rememberInfiniteTransition(label = "title")
    val pulse by inf.animateFloat(0.85f, 1.05f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "p")
    var typed by remember { mutableStateOf("") }
    val tagline = "BUILD. TRADE. SURVIVE."
    LaunchedEffect(Unit) {
        for (i in tagline.indices) {
            typed = tagline.substring(0, i + 1)
            kotlinx.coroutines.delay(45)
        }
    }
    Box(Modifier.fillMaxSize()) {
        SynthwaveBackground(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.fillMaxWidth().weight(1f)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)),
            ) {
                ArtImage(Art.title, Modifier.fillMaxSize(), androidx.compose.ui.layout.ContentScale.Crop)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0x00000000), Color(0xE805080F)),
                            startY = 300f,
                        ),
                    ),
                )
                Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 20.dp, bottom = 18.dp),
                ) {
                    CrownMark()
                    Text(
                        "DRUGLORD",
                        style = TextStyle(
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            fontSize = 52.sp,
                            letterSpacing = 1.sp,
                            shadow = androidx.compose.ui.graphics.Shadow(Neon.pink, Offset(4f, 4f), 14f),
                        ),
                        modifier = Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse },
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(typed, color = Neon.amber, fontFamily = Mono, fontSize = 13.sp, letterSpacing = 3.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .background(Neon.panel)
                    .padding(8.dp),
            ) {
                MenuRailItem("NEW GAME", Neon.amber, filled = true) { vm.newGame() }
                if (vm.hasSave) MenuRailItem("CONTINUE", Neon.cyan) { vm.continueGame() }
                MenuRailItem("DAILY RUN", Neon.purple) { vm.newGame(daily = true) }
                MenuRailItem("LEADERBOARD", Neon.amber) { showLeaderboard = true }
                MenuRailItem("SCORES", Neon.cyan) { showScores = true }
                MenuRailItem(if (vm.llmEnabled) "AI SETUP — ONLINE" else "AI SETUP", Neon.pink) { showSettings = true }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (showSettings) AiSettingsDialog(vm) { showSettings = false }
    if (showScores) HighScoresDialog(vm) { showScores = false }
    if (showLeaderboard) LeaderboardDialog(vm) { showLeaderboard = false }
}

@Composable
fun AiSettingsDialog(vm: GameViewModel, onDismiss: () -> Unit) {
    var base by remember { mutableStateOf(vm.llm.baseUrl) }
    var model by remember { mutableStateOf(vm.llm.model) }
    var key by remember { mutableStateOf(vm.llm.apiKey) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.panel,
        title = { Text("AI Brain", style = glow(Neon.pink, 20.sp)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Optional. Connect any OpenAI-compatible LLM (OpenAI, OpenRouter, Groq, local Ollama) to power " +
                        "the Consigliere chat, tabloid headlines and rival dialogue. Without a key, the built-in " +
                        "game AI is used.",
                    color = Neon.dim, fontSize = 12.sp,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(base, { base = it }, label = { Text("Base URL") }, singleLine = true)
                OutlinedTextField(model, { model = it }, label = { Text("Model") }, singleLine = true)
                OutlinedTextField(
                    key, { key = it }, label = { Text("API key") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Spacer(Modifier.height(6.dp))
                Text("The key is stored only on this device.", color = Neon.dim, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.saveLlm(base, model, key); onDismiss() }) { Text("SAVE", color = Neon.green, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Neon.dim) } },
    )
}

@Composable
fun HighScoresDialog(vm: GameViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.panel,
        title = { Text("Hall of Infamy", style = glow(Neon.amber, 20.sp)) },
        text = {
            Column {
                if (vm.highScores.isEmpty()) Text("No legends yet. Be the first.", color = Neon.dim)
                vm.highScores.forEachIndexed { i, hs ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}.", color = Neon.dim, fontFamily = Mono, modifier = Modifier.width(28.dp))
                        Column(Modifier.weight(1f)) {
                            Text(hs.rank, color = Neon.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(if (hs.died) "Died on day ${hs.day}" else "Retired day ${hs.day}", color = Neon.dim, fontSize = 11.sp)
                        }
                        Text(compact(hs.score), style = glow(if (hs.score >= 0) Neon.green else Neon.red, 14.sp), fontFamily = Mono)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE", color = Neon.amber) } },
    )
}

@Composable
fun GameOverScreen(vm: GameViewModel) {
    vm.tick
    val s = vm.state ?: return
    val score = remember { vm.engine.netWorth() }
    val died = s.deathCause != null
    Box(Modifier.fillMaxSize()) {
        SynthwaveBackground(Modifier.fillMaxSize().graphicsLayer { alpha = 0.5f })
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(28.dp))
            ArtImage(
                Art.player,
                Modifier.size(120.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .then(Modifier),
            )
            Spacer(Modifier.height(14.dp))
            Text(if (died) "WASTED" else "RETIRED", style = glow(if (died) Neon.red else Neon.green, 48.sp, FontWeight.Black, 40f))
            s.dailyKey?.let {
                Spacer(Modifier.height(6.dp))
                Chip("DAILY RUN — $it", Neon.purple)
            }
            Spacer(Modifier.height(8.dp))
            Text(s.deathCause ?: "You walked away after ${s.day} days.", color = Neon.text, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            NeonCard(Modifier.fillMaxWidth(), glowColor = Neon.amber) {
                Text("FINAL NET WORTH", color = Neon.dim, fontSize = 11.sp, letterSpacing = 2.sp)
                var start by remember { mutableStateOf(0L) }
                LaunchedEffect(Unit) { start = score }
                AnimatedMoney(start, glow(if (score >= 0) Neon.green else Neon.red, 34.sp, FontWeight.Black, 20f).copy(fontFamily = Mono))
                Spacer(Modifier.height(6.dp))
                Text("Rank: ${Narrative.rank(score)}", style = glow(Neon.amber, 18.sp))
                Spacer(Modifier.height(12.dp))
                StatLine("Peak net worth", money(s.peakNetWorth))
                StatLine("Trading profit", money(s.totalProfit))
                StatLine("Fights won", s.fightsWon.toString())
                StatLine("Times busted", s.busts.toString())
                StatLine("Final ride", Data.vehicles[s.vehicle].name)
            }
            Spacer(Modifier.height(14.dp))
            if (vm.lbEnabled) {
                var lbName by remember { mutableStateOf(vm.lb.playerName) }
                when {
                    vm.lbSubmitted -> Text("Score posted to the leaderboard.", style = glow(Neon.amber, 14.sp))
                    vm.lbSubmitting -> Text("Posting to the leaderboard...", color = Neon.dim, fontSize = 13.sp)
                    else -> {
                        OutlinedTextField(
                            lbName, { lbName = it; vm.lb.playerName = it },
                            label = { Text("Leaderboard name") }, singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        NeonButton("Submit Score", { vm.submitScore() }, Modifier.fillMaxWidth(), Neon.amber)
                    }
                }
            } else {
                Text("Connect Firebase on the title screen to rank globally.", color = Neon.dim, fontSize = 11.sp)
            }
            Spacer(Modifier.height(24.dp))
            NeonButton("Play Again", { vm.newGame() }, Modifier.fillMaxWidth(), Neon.green, filled = true)
            Spacer(Modifier.height(12.dp))
            NeonButton("Main Menu", { vm.screen = Screen.TITLE }, Modifier.fillMaxWidth(), Neon.cyan)
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Neon.dim, fontSize = 13.sp)
        Text(value, color = Neon.text, fontFamily = Mono, fontSize = 13.sp)
    }
}
