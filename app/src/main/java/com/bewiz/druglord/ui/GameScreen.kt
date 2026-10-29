package com.bewiz.druglord.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.game.Data
import com.bewiz.druglord.game.GameState

@Composable
fun GameScreen(vm: GameViewModel) {
    vm.tick
    val s = vm.state ?: return
    val travelProgress = remember { Animatable(0f) }
    LaunchedEffect(vm.travel?.id) {
        val t = vm.travel ?: return@LaunchedEffect
        vm.tab = 1
        travelProgress.snapTo(0f)
        travelProgress.animateTo(1f, tween(1300 + 450 * t.days, easing = FastOutSlowInEasing))
        vm.arrive()
    }
    Box(Modifier.fillMaxSize().background(Neon.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Hud(vm, s)
            Ticker(vm, s)
            Box(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = vm.tab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally { it * dir / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally { -it * dir / 4 } + fadeOut(tween(160)))
                    },
                    label = "tabs",
                ) { t ->
                    when (t) {
                        0 -> MarketTab(vm)
                        1 -> MapTab(vm, travelProgress.value)
                        2 -> ServicesTab(vm)
                        3 -> RivalsTab(vm)
                        else -> AdvisorTab(vm)
                    }
                }
            }
            BottomBar(vm)
        }
        FloatingTexts(vm)
        DayBanner(vm)
        vm.encounters.firstOrNull()?.let { EncounterDialog(vm, it) }
    }
}

@Composable
private fun Hud(vm: GameViewModel, s: GameState) {
    vm.tick
    val e = vm.engine
    val inf = rememberInfiniteTransition(label = "hud")
    val heatPulse by inf.animateFloat(0.5f, 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "hp")
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFF14102A), Neon.bg)))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { s.day / Data.MAX_DAYS.toFloat() },
                    modifier = Modifier.size(46.dp),
                    color = if (Data.MAX_DAYS - s.day <= 5) Neon.red else Neon.pink,
                    trackColor = Color(0xFF22223A),
                    strokeWidth = 4.dp,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DAY", color = Neon.dim, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    Text("${s.day}", style = glow(Neon.text, 15.sp, FontWeight.Black, 6f))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(e.city.name.uppercase(), style = glow(Neon.cyan, 15.sp, FontWeight.Black, 12f).copy(letterSpacing = 2.sp))
                Text("${Data.vehicles[s.vehicle].name}  •  Net ${compact(e.netWorth())}", color = Neon.dim, fontSize = 11.sp)
            }
            ArtImage(Art.player, Modifier.size(38.dp).clip(CircleShape))
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                AnimatedMoney(s.cash, glow(Neon.green, 20.sp, FontWeight.Black, 14f).copy(fontFamily = Mono))
                Row {
                    Text("BANK ", color = Neon.dim, fontSize = 10.sp)
                    AnimatedMoney(s.bank, glow(Neon.cyan, 10.sp, blur = 4f).copy(fontFamily = Mono), compactMode = true)
                    Text("  DEBT ", color = Neon.dim, fontSize = 10.sp)
                    AnimatedMoney(s.debt, glow(Neon.red, 10.sp, blur = 4f).copy(fontFamily = Mono), compactMode = true)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconStat("$", Neon.green, "MONEY", compact(s.cash))
            IconStat("$", Neon.red, "DEBT", compact(s.debt))
            IconStat(null, Neon.amber, "NET", compact(e.netWorth()), Icons.Filled.Star)
            IconStat(null, if (s.health < 40) Neon.red else Neon.green, "HEALTH", "${s.health}", Icons.Filled.AddCircle)
            IconStat(null, if (s.heat >= 60) Neon.red.copy(alpha = heatPulse) else Neon.amber, "HEAT", "${s.heat}", Icons.Filled.Warning)
            IconStat(null, Neon.purple, "STASH", "${e.used()}/${e.capacity()}", Icons.Filled.ShoppingCart)
        }
    }
}

@Composable
private fun IconStat(glyph: String?, color: Color, label: String, value: String, icon: ImageVector? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            if (icon != null) Icon(icon, label, tint = color, modifier = Modifier.size(16.dp))
            else Text(glyph ?: "", style = glow(color, 14.sp, FontWeight.Black, 6f), fontFamily = Mono)
        }
        Spacer(Modifier.height(2.dp))
        Text(label, color = Neon.dim, fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(value, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = Mono)
    }
}

@Composable
private fun Ticker(vm: GameViewModel, s: GameState) {
    vm.tick
    val e = vm.engine
    val items = buildList {
        add("DAY ${s.day}/${Data.MAX_DAYS} — ${e.city.name.uppercase()}")
        add("CASH ${compact(s.cash)}")
        add("NET ${compact(e.netWorth())}")
        if (s.debt > 0) add("DEBT ${compact(s.debt)}")
        if (s.heat > 0) add("HEAT ${s.heat}")
        s.events.forEach { ev ->
            val kind = if (ev.mult > 1) "HEATWAVE x${"%.1f".format(ev.mult)}" else "DROUGHT"
            add("${Data.goods[ev.good].name.uppercase()} $kind in ${Data.cities[ev.city].name} — ${ev.daysLeft}d left")
        }
        s.news.take(6).forEach { add("DAY ${it.day}: ${it.text}") }
    }
    val text = items.joinToString("     ★     ")
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A0A1F))
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .padding(start = 8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Neon.red)
                .padding(horizontal = 6.dp, vertical = 1.dp),
        ) { Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black) }
        Spacer(Modifier.width(8.dp))
        key(text) {
            Text(
                text, color = Neon.amber, fontSize = 12.sp, fontFamily = Mono, maxLines = 1,
                modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE, velocity = 45.dp),
            )
        }
    }
}

private data class TabDef(val label: String, val icon: ImageVector, val color: Color)

@Composable
private fun BottomBar(vm: GameViewModel) {
    val tabs = listOf(
        TabDef("Market", Icons.Filled.ShoppingCart, Neon.green),
        TabDef("Map", Icons.Filled.Place, Neon.cyan),
        TabDef("Services", Icons.Filled.Build, Neon.amber),
        TabDef("Rivals", Icons.Filled.Face, Neon.red),
        TabDef("Advisor", Icons.Filled.Star, Neon.pink),
    )
    val locked = vm.travel != null
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D0D1A))
            .border(0.5.dp, Color(0xFF22223A))
            .navigationBarsPadding()
            .padding(vertical = 6.dp),
    ) {
        tabs.forEachIndexed { i, t ->
            val sel = vm.tab == i
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !locked) { vm.tab = i }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(t.icon, t.label, tint = if (sel) t.color else Neon.dim,
                    modifier = Modifier.size(24.dp).graphicsLayer { val sc = if (sel) 1.15f else 1f; scaleX = sc; scaleY = sc })
                Text(t.label, fontSize = 10.sp, color = if (sel) t.color else Neon.dim, fontWeight = if (sel) FontWeight.Black else FontWeight.Normal)
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .width(if (sel) 18.dp else 0.dp)
                        .height(2.dp)
                        .background(t.color),
                )
            }
        }
    }
}

@Composable
private fun FloatingTexts(vm: GameViewModel) {
    Box(Modifier.fillMaxSize().padding(top = 90.dp), contentAlignment = Alignment.TopEnd) {
        vm.floats.forEach { f ->
            key(f.id) {
                val a = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    a.animateTo(1f, tween(1300))
                    vm.removeFloat(f.id)
                }
                Text(
                    f.text,
                    style = glow(Color(f.color), 22.sp, FontWeight.Black, 18f).copy(fontFamily = Mono),
                    modifier = Modifier
                        .padding(end = 20.dp)
                        .graphicsLayer {
                            translationY = -140f * a.value
                            alpha = 1f - a.value * a.value
                            val sc = 0.8f + 0.4f * minOf(1f, a.value * 4)
                            scaleX = sc; scaleY = sc
                        },
                )
            }
        }
    }
}

@Composable
private fun DayBanner(vm: GameViewModel) {
    val b = vm.banner ?: return
    key(b.id) {
        val a = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            a.animateTo(1f, tween(1700))
            if (vm.banner?.id == b.id) vm.banner = null
        }
        val v = a.value
        val alpha = when {
            v < 0.15f -> v / 0.15f
            v > 0.7f -> (1f - v) / 0.3f
            else -> 1f
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { this.alpha = alpha }
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xDD000000), Color.Transparent)))
                    .padding(vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(b.title, style = glow(Neon.pink, 46.sp, FontWeight.Black, 40f),
                    modifier = Modifier.graphicsLayer { val sc = 1.4f - 0.4f * minOf(1f, v * 5); scaleX = sc; scaleY = sc })
                Text(b.sub, style = glow(Neon.cyan, 18.sp, FontWeight.Black, 20f).copy(letterSpacing = 6.sp))
            }
        }
    }
}

@Composable
fun FinalDayCard(vm: GameViewModel) {
    val s = vm.state ?: return
    if (s.day < Data.MAX_DAYS) return
    NeonCard(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), glowColor = Neon.red) {
        Text("FINAL DAY", style = glow(Neon.red, 16.sp))
        Text("Sell what you can, then cash out. Remaining stash is valued at local prices.", color = Neon.text, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        NeonButton("Cash out & retire", { vm.retire() }, Modifier.fillMaxWidth(), Neon.red, filled = true)
    }
}

@Composable
fun MenuButton(vm: GameViewModel, modifier: Modifier = Modifier) {
    Icon(Icons.Filled.Home, "Menu", tint = Neon.dim, modifier = modifier.size(22.dp).clickable { vm.toMenu() })
}
