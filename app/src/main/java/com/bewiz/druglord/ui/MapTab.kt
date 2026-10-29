package com.bewiz.druglord.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.game.Data
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun MapTab(vm: GameViewModel, progress: Float) {
    vm.tick
    val s = vm.state ?: return
    val e = vm.engine
    var selected by remember { mutableStateOf<Int?>(null) }
    val travel = vm.travel
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(14.dp, 12.dp, 14.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CITY MAP", style = glow(Neon.amber, 13.sp, FontWeight.Black, 12f).copy(letterSpacing = 3.sp))
                Text(
                    if (travel != null) "En route to ${Data.cities[travel.to].name} — ${travel.days} day${if (travel.days > 1) "s" else ""} in transit."
                    else "Pick a city. Rings mark market spikes (green) and crashes (red).",
                    color = Neon.dim, fontSize = 11.sp,
                )
            }
            MenuButton(vm)
        }
        FinalDayCard(vm)
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .aspectRatio(1.5f)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, Neon.amber.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
        ) {
            ArtImage(Art.map, Modifier.fillMaxSize())
            MapOverlay(vm, selected, { if (vm.travel == null) selected = it }, progress, Modifier.fillMaxSize())
        }
        Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp)) {
            Column(Modifier.weight(0.40f).fillMaxSize().verticalScroll(rememberScrollState())) {
                Text("DESTINATIONS", color = Neon.dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Spacer(Modifier.height(4.dp))
                Data.cities.forEachIndexed { i, c ->
                    val isSel = i == selected
                    val isHere = i == s.city && travel == null
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSel) Neon.amber else Color.Transparent)
                            .border(1.dp, if (isHere) Neon.green.copy(alpha = 0.7f) else if (isSel) Neon.amber else Color(0xFF1E2C42), RoundedCornerShape(8.dp))
                            .clickable { if (travel == null) selected = i }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .width(7.dp)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(if (isSel) Color.Black else if (isHere) Neon.green else Neon.pink),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            c.name.uppercase(),
                            color = if (isSel) Color.Black else Neon.text,
                            fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
            Column(Modifier.weight(0.60f).fillMaxSize().padding(start = 10.dp).verticalScroll(rememberScrollState())) {
                val sel = selected
                if (travel == null && sel != null && sel != s.city) {
                    CityDetail(vm, sel)
                } else if (travel == null && sel == s.city) {
                    NeonCard(glowColor = Neon.green) {
                        Text(Data.cities[s.city].name.uppercase(), style = glow(Neon.green, 15.sp, FontWeight.Black))
                        Text("You are here. ${Data.cities[s.city].vibe}", color = Neon.dim, fontSize = 11.sp)
                    }
                } else {
                    NeonCard(glowColor = Neon.amber) {
                        Text("PICK A DESTINATION", style = glow(Neon.amber, 13.sp, FontWeight.Black))
                        Text(
                            "Tap a city on the map or in the list to scope it out — prices you've seen, who's running it, and how hot the cops are.",
                            color = Neon.dim, fontSize = 11.sp,
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(14.dp, 8.dp, 14.dp, 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val sel = selected
            Column(Modifier.weight(1f)) {
                if (travel == null && sel != null && sel != s.city) {
                    val days = Data.travelDays(s.city, sel)
                    Text("Travel Time: $days day${if (days > 1) "s" else ""}", color = Neon.amber, fontSize = 12.sp, fontFamily = Mono, fontWeight = FontWeight.Bold)
                    Text("Debt keeps growing on the road.", color = Neon.dim, fontSize = 10.sp)
                } else {
                    Text("Travel Time: —", color = Neon.dim, fontSize = 12.sp, fontFamily = Mono)
                    Text("Lay low to cut heat, heal up.", color = Neon.dim, fontSize = 10.sp)
                }
            }
            NeonButton("Lay low", { vm.layLow() }, color = Neon.amber, enabled = travel == null && s.day < Data.MAX_DAYS)
            Spacer(Modifier.width(8.dp))
            NeonButton(
                "Travel",
                { sel?.let { vm.startTravel(it); selected = null } },
                color = Neon.amber, filled = true,
                enabled = travel == null && sel != null && sel != s.city && e.canTravel(sel),
            )
        }
    }
}

@Composable
private fun CityDetail(vm: GameViewModel, sel: Int) {
    vm.tick
    val s = vm.state ?: return
    val c = Data.cities[sel]
    val intel = s.intel[sel]
    Column {
        Text(c.name.uppercase(), style = glow(Neon.amber, 16.sp, FontWeight.Black))
        Text(c.vibe, color = Neon.dim, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        val services = listOfNotNull(
            "Bank".takeIf { c.bank }, "Loan shark".takeIf { c.loanShark },
            "Guns".takeIf { c.guns }, "Garage".takeIf { c.garage }, "Hospital",
        )
        Text("Services: ${services.joinToString(" • ")}", color = Neon.text, fontSize = 11.sp)
        if (s.safehouses.contains(sel)) Text("SAFEHOUSE OWNED", color = Neon.purple, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Text("Police: ${"★".repeat((c.police * 3).toInt())}", color = Neon.red, fontSize = 11.sp)
        s.events.filter { it.city == sel }.forEach {
            Text(
                "${Data.goods[it.good].name}: ${if (it.mult > 1) "HEATWAVE x%.1f".format(it.mult) else "DROUGHT"} — ${it.daysLeft}d left",
                color = if (it.mult > 1) Neon.green else Neon.red, fontSize = 11.sp, fontWeight = FontWeight.Bold,
            )
        }
        s.rivals.filter { it.city == sel && it.jailDays == 0 }.forEach {
            Text("${it.name} is operating here", color = Color(it.color), fontSize = 11.sp)
        }
        Spacer(Modifier.height(6.dp))
        if (intel != null) {
            Text("Last intel: day ${intel.day}", color = Neon.dim, fontSize = 10.sp)
            Text(
                intel.prices.withIndex().filter { it.value > 0 }.joinToString("  ") { "${Data.goods[it.index].tag} ${compact(it.value.toLong())}" },
                color = Neon.text, fontSize = 10.sp, fontFamily = Mono,
            )
        } else {
            Text("No intel yet. Go and see.", color = Neon.dim, fontSize = 10.sp)
        }
    }
}

@Composable
private fun MapOverlay(vm: GameViewModel, selected: Int?, onSelect: (Int) -> Unit, progress: Float, modifier: Modifier) {
    vm.tick
    val s = vm.state ?: return
    val travel = vm.travel
    val inf = rememberInfiniteTransition(label = "map")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "pulse")
    val dash by inf.animateFloat(0f, 48f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "dash")
    val measurer = rememberTextMeasurer()
    val select by rememberUpdatedState(onSelect)
    Canvas(
        modifier.pointerInput(Unit) {
            detectTapGestures { tap ->
                val best = Data.cities.indices.minBy { i ->
                    val c = Data.cities[i]
                    hypot(c.x * size.width - tap.x, c.y * size.height - tap.y)
                }
                val c = Data.cities[best]
                val d = hypot(c.x * size.width - tap.x, c.y * size.height - tap.y)
                if (d < 42.dp.toPx()) select(best)
            }
        },
    ) {
        fun cityPt(i: Int) = Offset(Data.cities[i].x * size.width, Data.cities[i].y * size.height)
        fun plate(text: String, c: Offset, col: Color, big: Boolean = false) {
            val style = TextStyle(color = Color.White, fontSize = if (big) 12.sp else 9.sp, fontWeight = FontWeight.Black)
            val m = measurer.measure(text.uppercase(), style)
            val pw = m.size.width + (if (big) 22 else 14).dp.toPx()
            val ph = m.size.height + (if (big) 10 else 6).dp.toPx()
            var lx = c.x - pw / 2
            var ly = c.y - ph - 10.dp.toPx()
            lx = lx.coerceIn(2f, size.width - pw - 2f)
            ly = ly.coerceIn(2f, size.height - ph - 2f)
            val r = Rect(lx, ly, lx + pw, ly + ph)
            drawRoundRect(Color(0xE6101826), r.topLeft, androidx.compose.ui.geometry.Size(r.width, r.height), CornerRadius(8.dp.toPx()))
            drawRoundRect(col.copy(alpha = 0.8f), r.topLeft, androidx.compose.ui.geometry.Size(r.width, r.height), CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx()))
            drawText(m, topLeft = Offset(lx + (pw - m.size.width) / 2, ly + (ph - m.size.height) / 2))
        }

        if (selected != null && selected != s.city && travel == null) {
            drawLine(
                Neon.amber, cityPt(s.city), cityPt(selected), 2.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), -dash),
            )
        }

        for (ev in s.events) {
            val c = cityPt(ev.city)
            val col = if (ev.mult > 1) Neon.green else Neon.red
            val p = (pulse + ev.good * 0.13f) % 1f
            drawCircle(col.copy(alpha = 0.55f * (1 - p)), 8.dp.toPx() + 20.dp.toPx() * p, c, style = Stroke(2.dp.toPx()))
        }

        Data.cities.forEachIndexed { i, city ->
            val c = cityPt(i)
            val isHere = i == s.city && travel == null
            val isSel = i == selected
            val col = when {
                isHere -> Neon.green
                isSel -> Neon.amber
                else -> Color(0xFFFFD166)
            }
            if (isHere) {
                drawCircle(Neon.green.copy(alpha = 1 - pulse), 7.dp.toPx() + 22.dp.toPx() * pulse, c, style = Stroke(2.dp.toPx()))
            }
            if (isSel) {
                drawCircle(Neon.amber.copy(alpha = 0.35f), 14.dp.toPx(), c)
            }
            drawCircle(Color(0xE6101826), 5.dp.toPx(), c)
            drawCircle(col, 3.5.dp.toPx(), c)
            if (isHere || isSel) plate(city.name, c, col, isSel)
        }

        s.rivals.forEachIndexed { idx, r ->
            if (r.jailDays > 0) return@forEachIndexed
            val c = cityPt(r.city)
            val ang = pulse * 2 * PI.toFloat() + idx * 2.1f
            val p = c + Offset(cos(ang) * 14.dp.toPx(), sin(ang) * 14.dp.toPx())
            drawCircle(Color(r.color).copy(alpha = 0.35f), 6.dp.toPx(), p)
            drawCircle(Color(r.color), 3.5.dp.toPx(), p)
        }

        if (travel != null) {
            val a = cityPt(travel.from)
            val b = cityPt(travel.to)
            val mid = (a + b) / 2f
            val dist = (b - a).getDistance()
            val ctrl = Offset(mid.x, mid.y - dist * 0.35f)
            fun bez(t: Float) = a * ((1 - t) * (1 - t)) + ctrl * (2 * (1 - t) * t) + b * (t * t)
            val path = Path().apply {
                moveTo(a.x, a.y)
                for (k in 1..40) { val q = bez(k / 40f); lineTo(q.x, q.y) }
            }
            drawPath(path, Neon.cyan.copy(alpha = 0.25f), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))))
            val steps = 24
            for (k in 0 until steps) {
                val t = progress - k * 0.012f
                if (t < 0) break
                drawCircle(Neon.pink.copy(alpha = 0.7f * (1 - k / steps.toFloat())), (5 - k * 0.18f).dp.toPx(), bez(t))
            }
            val pos = bez(progress)
            val ahead = bez((progress + 0.01f).coerceAtMost(1f))
            val behind = bez((progress - 0.01f).coerceAtLeast(0f))
            val angle = Math.toDegrees(atan2((ahead.y - behind.y).toDouble(), (ahead.x - behind.x).toDouble())).toFloat()
            drawCircle(Neon.cyan.copy(alpha = 0.3f), 14.dp.toPx(), pos)
            rotate(angle, pos) {
                val sz = 11.dp.toPx()
                val plane = Path().apply {
                    moveTo(pos.x + sz, pos.y)
                    lineTo(pos.x - sz * 0.7f, pos.y - sz * 0.75f)
                    lineTo(pos.x - sz * 0.35f, pos.y)
                    lineTo(pos.x - sz * 0.7f, pos.y + sz * 0.75f)
                    close()
                }
                drawPath(plane, Color.White)
                drawPath(plane, Neon.cyan, style = Stroke(1.5.dp.toPx()))
            }
        }
    }
}
