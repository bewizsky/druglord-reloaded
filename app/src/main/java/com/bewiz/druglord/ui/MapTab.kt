package com.bewiz.druglord.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(14.dp, 12.dp, 14.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionTitle(if (travel != null) "En route to ${Data.cities[travel.to].name}" else "Choose your next move", Neon.cyan)
                Text(
                    if (travel != null) "${travel.days} day${if (travel.days > 1) "s" else ""} in transit. Debt keeps growing."
                    else "Tap a city. Glowing rings mark market spikes (green) and crashes (red).",
                    color = Neon.dim, fontSize = 12.sp,
                )
            }
            MenuButton(vm)
        }
        FinalDayCard(vm)
        Box(Modifier.fillMaxWidth().aspectRatio(1.05f).padding(8.dp)) {
            MapCanvas(vm, selected, { if (vm.travel == null) selected = it }, progress, Modifier.fillMaxSize())
        }
        val sel = selected
        if (travel == null && sel != null && sel != s.city) {
            val c = Data.cities[sel]
            val days = Data.travelDays(s.city, sel)
            val intel = s.intel[sel]
            NeonCard(Modifier.fillMaxWidth().padding(horizontal = 14.dp), glowColor = Neon.cyan) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.name.uppercase(), style = glow(Neon.cyan, 18.sp, FontWeight.Black))
                        Text(c.vibe, color = Neon.dim, fontSize = 12.sp)
                    }
                    Chip("$days DAY${if (days > 1) "S" else ""}", Neon.amber)
                }
                Spacer(Modifier.height(8.dp))
                val services = listOfNotNull(
                    "Bank".takeIf { c.bank }, "Loan shark".takeIf { c.loanShark },
                    "Guns".takeIf { c.guns }, "Garage".takeIf { c.garage }, "Hospital",
                )
                Text("Services: ${services.joinToString(" • ")}", color = Neon.text, fontSize = 12.sp)
                Text("Police presence: ${"★".repeat((c.police * 3).toInt())}", color = Neon.red, fontSize = 12.sp)
                s.events.filter { it.city == sel }.forEach {
                    Text("${Data.goods[it.good].name}: ${if (it.mult > 1) "SPIKE x%.1f".format(it.mult) else "CRASH"}",
                        color = if (it.mult > 1) Neon.green else Neon.red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                s.rivals.filter { it.city == sel && it.jailDays == 0 }.forEach {
                    Text("${it.name} is operating here", color = Color(it.color), fontSize = 12.sp)
                }
                if (intel != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Last intel: day ${intel.day}", color = Neon.dim, fontSize = 11.sp)
                    Text(
                        intel.prices.withIndex().filter { it.value > 0 }.joinToString("  ") { "${Data.goods[it.index].tag} ${compact(it.value.toLong())}" },
                        color = Neon.text, fontSize = 11.sp, fontFamily = Mono,
                    )
                } else {
                    Text("No intel yet. Go and see.", color = Neon.dim, fontSize = 11.sp)
                }
                Spacer(Modifier.height(10.dp))
                NeonButton(
                    if (e.canTravel(sel)) "Travel ($days day${if (days > 1) "s" else ""})" else "Not enough days left",
                    { vm.startTravel(sel); selected = null },
                    Modifier.fillMaxWidth(), Neon.cyan, enabled = e.canTravel(sel), filled = true,
                )
            }
        } else if (travel == null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonButton("Lay low (1 day)", { vm.layLow() }, Modifier.weight(1f), Neon.amber, enabled = s.day < Data.MAX_DAYS)
            }
            Text(
                "Laying low cuts heat by 15 more, heals a little and lets the markets move, but costs a day of interest.",
                color = Neon.dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MapCanvas(vm: GameViewModel, selected: Int?, onSelect: (Int) -> Unit, progress: Float, modifier: Modifier) {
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
                val pad = 28.dp.toPx()
                val best = Data.cities.indices.minBy { i ->
                    val c = Data.cities[i]
                    hypot(pad + c.x * (size.width - 2 * pad) - tap.x, pad + c.y * (size.height - 2 * pad) - tap.y)
                }
                val c = Data.cities[best]
                val d = hypot(pad + c.x * (size.width - 2 * pad) - tap.x, pad + c.y * (size.height - 2 * pad) - tap.y)
                if (d < 60.dp.toPx()) select(best)
            }
        },
    ) {
        val pad = 28.dp.toPx()
        fun pt(x: Float, y: Float) = Offset(pad + x * (size.width - 2 * pad), pad + y * (size.height - 2 * pad))
        fun cityPt(i: Int) = pt(Data.cities[i].x, Data.cities[i].y)

        val step = size.width / 14
        for (i in 0..14) {
            drawLine(Neon.cyan.copy(alpha = 0.05f), Offset(i * step, 0f), Offset(i * step, size.height), 1f)
            drawLine(Neon.cyan.copy(alpha = 0.05f), Offset(0f, i * step), Offset(size.width, i * step), 1f)
        }

        val outline = Path().apply {
            Data.usOutline.forEachIndexed { i, (x, y) ->
                val p = pt(x, y)
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        drawPath(outline, Brush.verticalGradient(listOf(Color(0xFF151535), Color(0xFF0E0E22))))
        drawPath(outline, Neon.cyan.copy(alpha = 0.12f), style = Stroke(10.dp.toPx()))
        drawPath(outline, Neon.cyan.copy(alpha = 0.8f), style = Stroke(1.5.dp.toPx()))

        if (selected != null && selected != s.city && travel == null) {
            drawLine(
                Neon.amber, cityPt(s.city), cityPt(selected), 3.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), -dash),
            )
        }

        for (ev in s.events) {
            val c = cityPt(ev.city)
            val col = if (ev.mult > 1) Neon.green else Neon.red
            val p = (pulse + ev.good * 0.13f) % 1f
            drawCircle(col.copy(alpha = 0.5f * (1 - p)), 10.dp.toPx() + 22.dp.toPx() * p, c, style = Stroke(2.dp.toPx()))
        }

        Data.cities.forEachIndexed { i, city ->
            val c = cityPt(i)
            val isHere = i == s.city && travel == null
            val isSel = i == selected
            val col = when {
                isHere -> Neon.green
                isSel -> Neon.amber
                else -> Neon.pink
            }
            if (isHere) {
                drawCircle(Neon.green.copy(alpha = 1 - pulse), 8.dp.toPx() + 26.dp.toPx() * pulse, c, style = Stroke(2.dp.toPx()))
            }
            drawCircle(col.copy(alpha = 0.25f), 12.dp.toPx(), c)
            drawCircle(col, 6.dp.toPx(), c)
            drawCircle(Color.White, 2.5.dp.toPx(), c)
            val label = measurer.measure(city.short, TextStyle(color = col, fontSize = 12.sp, fontWeight = FontWeight.Black))
            val lx = (c.x - label.size.width / 2).coerceIn(0f, size.width - label.size.width)
            drawText(label, topLeft = Offset(lx, c.y + 13.dp.toPx()))
        }

        s.rivals.forEachIndexed { idx, r ->
            if (r.jailDays > 0) return@forEachIndexed
            val c = cityPt(r.city)
            val ang = pulse * 2 * PI.toFloat() + idx * 2.1f
            val p = c + Offset(cos(ang) * 18.dp.toPx(), sin(ang) * 18.dp.toPx())
            drawCircle(Color(r.color).copy(alpha = 0.35f), 7.dp.toPx(), p)
            drawCircle(Color(r.color), 4.dp.toPx(), p)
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
            drawCircle(Neon.cyan.copy(alpha = 0.3f), 16.dp.toPx(), pos)
            rotate(angle, pos) {
                val sz = 12.dp.toPx()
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
