package com.bewiz.druglord.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.game.Advisor

@Composable
fun AdvisorTab(vm: GameViewModel) {
    vm.tick
    val s = vm.state ?: return
    val tips = remember(s.day, s.city, s.cash, s.inventory.sumOf { it.qty }) { Advisor.tips(vm.engine) }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    LaunchedEffect(vm.chat.size) { if (vm.chat.isNotEmpty()) listState.animateScrollToItem(tips.size + vm.chat.size + 1) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ArtImage(Art.player, Modifier.size(44.dp).clip(CircleShape))
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        SectionTitle("The Consigliere", Neon.amber)
                        Text("AI advisor. Reads your intel, the news, and your rivals.", color = Neon.dim, fontSize = 12.sp)
                    }
                    Chip(if (vm.llmEnabled) "LLM: ${vm.llm.model}" else "BUILT-IN AI", if (vm.llmEnabled) Neon.green else Neon.cyan)
                }
            }
            items(tips, key = { "tip" + it.text }) { tip ->
                val a = remember { Animatable(0f) }
                LaunchedEffect(Unit) { a.animateTo(1f, tween(400)) }
                val col = when (tip.tone) { 1 -> Neon.green; -1 -> Neon.red; else -> Neon.cyan }
                NeonCard(Modifier.fillMaxWidth().graphicsLayer { alpha = a.value; translationY = (1 - a.value) * 40f }, col) {
                    Text(tip.text, color = Neon.text, fontSize = 13.sp)
                }
            }
            item { Spacer(Modifier.height(4.dp)); SectionTitle("Ask me anything", Neon.pink) }
            items(vm.chat) { m -> ChatBubble(m) }
            if (vm.thinking) item { ThinkingDots() }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("What should I buy?", "Where do I sell?", "How do I handle my debt?", "What are my rivals up to?").forEach { q ->
                NeonButton(q, { vm.ask(q) }, color = Neon.pink, enabled = !vm.thinking)
            }
        }
        Row(Modifier.fillMaxWidth().padding(14.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                input, { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask the Consigliere...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { vm.ask(input); input = "" }),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Neon.pink, cursorColor = Neon.pink),
            )
            Spacer(Modifier.padding(4.dp))
            NeonButton("Send", { vm.ask(input); input = "" }, color = Neon.pink, enabled = input.isNotBlank() && !vm.thinking, filled = true)
        }
    }
}

@Composable
private fun ChatBubble(m: ChatMsg) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (m.fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
        val col = if (m.fromUser) Neon.cyan else Neon.pink
        Column(
            Modifier
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(col.copy(alpha = 0.10f))
                .border(1.dp, col.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(10.dp),
        ) {
            Text(if (m.fromUser) "YOU" else "CONSIGLIERE", color = col, fontSize = 9.sp, fontWeight = FontWeight.Black)
            Text(m.text, color = Neon.text, fontSize = 13.sp)
        }
    }
}

@Composable
private fun ThinkingDots() {
    val inf = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(8.dp)) {
        repeat(3) { i ->
            val a by inf.animateFloat(0.2f, 1f, infiniteRepeatable(tween(500, delayMillis = i * 150), RepeatMode.Reverse), label = "d$i")
            Box(Modifier.padding(2.dp).graphicsLayer { alpha = a }.clip(RoundedCornerShape(50)).background(Neon.pink).padding(5.dp))
        }
    }
}
