package com.bewiz.druglord.ui

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.game.Data
import kotlin.math.roundToInt

private data class Trade(val good: Int, val buy: Boolean)

@Composable
fun MarketTab(vm: GameViewModel) {
    vm.tick
    val s = vm.state ?: return
    val e = vm.engine
    var trade by remember { mutableStateOf<Trade?>(null) }
    var selected by remember(s.city, s.day) { mutableIntStateOf(-1) }
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            Box(Modifier.fillMaxWidth().padding(14.dp, 12.dp, 14.dp, 4.dp).height(150.dp).clip(RoundedCornerShape(14.dp))) {
                ArtImage(Art.deal, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    listOf(Color(0x2205080F), Color(0xE005080F)), startY = 90f)))
                Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                    SectionTitle("${e.city.name} street market", Neon.amber)
                    Text(e.city.vibe, color = Neon.text, fontSize = 12.sp)
                }
                Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { MenuButton(vm) }
            }
        }
        item { FinalDayCard(vm) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(54.dp))
                Text("ITEM", color = Neon.dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
                Text("PRICE", color = Neon.dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, textAlign = TextAlign.End, modifier = Modifier.width(56.dp))
                Text("STOCK", color = Neon.dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
                Text("TREND", color = Neon.dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, textAlign = TextAlign.End, modifier = Modifier.width(56.dp))
                Text("PROFIT", color = Neon.dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
            }
        }
        itemsIndexed(Data.goods) { g, good ->
            val avail = e.available(s.city, g)
            val price = e.price(s.city, g)
            val prev = vm.lastVisitPrices?.getOrNull(g)?.takeIf { it > 0 }
            val delta = if (avail && prev != null) (price - prev) / prev.toFloat() else 0f
            val ev = s.events.firstOrNull { it.city == s.city && it.good == g }
            val h = s.inventory[g]

            val enter = remember(s.city, s.day) { Animatable(0f) }
            val flash = remember(s.city, s.day) { Animatable(Color.Transparent) }
            LaunchedEffect(s.city, s.day) {
                kotlinx.coroutines.delay(g * 45L)
                enter.animateTo(1f, tween(350))
            }
            LaunchedEffect(s.city, s.day) {
                if (kotlin.math.abs(delta) > 0.12f || ev != null) {
                    val c = if (delta > 0 || (ev?.mult ?: 1.0) > 1) Neon.green else Neon.red
                    kotlinx.coroutines.delay(g * 45L + 200)
                    flash.snapTo(c.copy(alpha = 0.35f))
                    flash.animateTo(Color.Transparent, tween(1200))
                }
            }
            Column(
                Modifier.fillMaxWidth()
                    .graphicsLayer { alpha = enter.value; translationX = (1 - enter.value) * 120f },
            ) {
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected == g) Neon.amber.copy(alpha = 0.10f) else flash.value)
                        .border(1.dp, if (selected == g) Neon.amber.copy(alpha = 0.8f) else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable { selected = g }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val gc = Color(good.color)
                    Box(
                        Modifier.width(44.dp).height(36.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .border(1.dp, gc.copy(alpha = 0.6f), RoundedCornerShape(7.dp)),
                    ) { ArtImage(Art.good(g), Modifier.fillMaxSize()) }
                    Spacer(Modifier.width(10.dp))
                    Text(good.name, color = if (selected == g) Neon.amber else Neon.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                    Text(
                        if (avail) money(price.toLong()) else "—",
                        color = if (avail) Neon.text else Neon.dim, fontFamily = Mono, fontSize = 12.sp,
                        textAlign = TextAlign.End, modifier = Modifier.width(56.dp),
                    )
                    Text(
                        if (avail) "${e.maxBuy(g)}" else "—",
                        color = Neon.dim, fontFamily = Mono, fontSize = 12.sp,
                        textAlign = TextAlign.End, modifier = Modifier.width(40.dp),
                    )
                    Text(
                        when {
                            ev != null -> if (ev.mult > 1) "▲x%.1f".format(ev.mult) else "▼crash"
                            prev != null && kotlin.math.abs(delta) >= 0.01f -> (if (delta > 0) "▲ " else "▼ ") + "${(kotlin.math.abs(delta) * 100).roundToInt()}%"
                            else -> "—"
                        },
                        color = when {
                            ev != null -> if (ev.mult > 1) Neon.green else Neon.red
                            delta > 0.01f -> Neon.green
                            delta < -0.01f -> Neon.red
                            else -> Neon.dim
                        },
                        fontFamily = Mono, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End, modifier = Modifier.width(56.dp),
                    )
                    Text(
                        if (h.qty > 0 && avail) money(((price - h.avgCost) * h.qty).toLong()) else "—",
                        color = when {
                            h.qty <= 0 || !avail -> Neon.dim
                            price - h.avgCost >= 0 -> Neon.green
                            else -> Neon.red
                        },
                        fontFamily = Mono, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End, modifier = Modifier.width(64.dp),
                    )
                }
                Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(Neon.panel2))
            }
        }
    }
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(18.dp).background(
            Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF05080F)))))
        Column(Modifier.fillMaxWidth().background(Color(0xFF05080F)).padding(14.dp).padding(top = 0.dp)) {
        if (selected >= 0) {
            val sg = Data.goods[selected]
            Text(
                "${sg.name} — " + when {
                    e.available(s.city, selected) -> "${money(e.price(s.city, selected).toLong())} • hold ${s.inventory[selected].qty}"
                    s.fence -> "not sold here — Rico fences at ~${money(e.sellValue(selected, 1))}"
                    else -> "not sold here"
                },
                color = Neon.dim, fontSize = 12.sp, fontFamily = Mono,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeonButton(
                "Buy", { trade = Trade(selected, true) }, Modifier.weight(1f), Neon.green,
                enabled = selected >= 0 && e.available(s.city, selected) && e.maxBuy(selected) > 0,
            )
            NeonButton(
                "Sell", { trade = Trade(selected, false) }, Modifier.weight(1f), Neon.pink,
                enabled = selected >= 0 && s.inventory[selected].qty > 0,
            )
        }
        }
    }
    }
    trade?.let { t -> TradeSheet(vm, t.good, t.buy) { trade = null; selected = -1 } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TradeSheet(vm: GameViewModel, g: Int, buy: Boolean, onDismiss: () -> Unit) {
    val e = vm.engine
    vm.tick
    val s = vm.state ?: return
    val good = Data.goods[g]
    val max = if (buy) e.maxBuy(g) else s.inventory[g].qty
    var frac by remember { mutableFloatStateOf(1f) }
    val qty = (max * frac).roundToInt().coerceIn(if (max > 0) 1 else 0, max)
    val total = if (buy) e.buyCost(g, qty) else e.sellValue(g, qty)
    val color = if (buy) Neon.green else Neon.pink
    val haptic = LocalHapticFeedback.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Neon.panel) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GoodBadge(good)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("${if (buy) "BUY" else "SELL"} ${good.name.uppercase()}", style = glow(color, 20.sp, FontWeight.Black))
                    Text("${money(e.price(s.city, g).toLong())} per unit • big orders move the market", color = Neon.dim, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$qty", style = glow(Neon.text, 40.sp, FontWeight.Black, 10f).copy(fontFamily = Mono))
                Text(" units", color = Neon.dim, modifier = Modifier.padding(bottom = 8.dp))
                Spacer(Modifier.weight(1f))
                Text(money(total), style = glow(color, 22.sp, FontWeight.Black, 14f).copy(fontFamily = Mono), modifier = Modifier.padding(bottom = 6.dp))
            }
            Slider(frac, { frac = it }, colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { p ->
                    NeonButton(if (p == 1f) "Max" else "${(p * 100).toInt()}%", { frac = p }, Modifier.weight(1f), color)
                }
            }
            if (!buy && qty > 0) {
                val pnl = total - (s.inventory[g].avgCost * qty).toLong()
                Spacer(Modifier.height(10.dp))
                Text("Profit on this sale: ${money(pnl)}", color = if (pnl >= 0) Neon.green else Neon.red, fontFamily = Mono, fontSize = 13.sp)
            }
            Spacer(Modifier.height(16.dp))
            NeonButton(
                if (buy) "Buy $qty for ${money(total)}" else "Sell $qty for ${money(total)}",
                {
                    if (buy) vm.buy(g, qty) else vm.sell(g, qty)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDismiss()
                },
                Modifier.fillMaxWidth(), color, enabled = qty > 0, filled = true,
            )
        }
    }
}
