package com.bewiz.druglord.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.game.Data
import com.bewiz.druglord.game.Rival

private fun r_art(r: Rival) = Art.rival(r.name)

private data class Entry(val name: String, val sub: String, val worth: Long, val color: Color, val you: Boolean, val art: Int)

@Composable
fun RivalsTab(vm: GameViewModel) {
    vm.tick
    val s = vm.state ?: return
    val e = vm.engine
    val entries = (s.rivals.map { r ->
        val status = if (r.jailDays > 0) "out of action ${r.jailDays}d" else "in ${Data.cities[r.city].name}"
        Entry(r.name, "${r.style} • $status", e.rivalNetWorth(r), Color(r.color), false, Art.rival(r.name))
    } + Entry("You", "in ${e.city.name}", e.netWorth(), Neon.green, true, Art.player)).sortedByDescending { it.worth }
    val top = entries.maxOf { it.worth }.coerceAtLeast(1)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Kingpin leaderboard", Neon.red)
        Text("AI rivals trade the same markets as you. Their buys push prices up, their dumps crash them, and they remember who crossed them.",
            color = Neon.dim, fontSize = 12.sp)
        entries.forEachIndexed { i, en ->
            val f by animateFloatAsState((en.worth.toFloat() / top).coerceIn(0.02f, 1f), tween(900), label = "w")
            NeonCard(Modifier.fillMaxWidth(), en.color) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("#${i + 1}", style = glow(en.color, 22.sp, FontWeight.Black), modifier = Modifier.width(44.dp))
                    ArtImage(en.art, Modifier.size(46.dp).clip(CircleShape).background(en.color))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(en.name + if (en.you) " (you)" else "", color = Neon.text, fontWeight = FontWeight.Bold)
                        Text(en.sub, color = Neon.dim, fontSize = 11.sp)
                    }
                    Text(compact(en.worth), style = glow(en.color, 15.sp).copy(fontFamily = Mono))
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF22223A))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(f).clip(RoundedCornerShape(4.dp))
                        .background(Brush.horizontalGradient(listOf(en.color.copy(alpha = 0.4f), en.color))))
                }
            }
        }
        SectionTitle("Rival dossiers", Neon.pink)
        s.rivals.forEach { r ->
            NeonCard(Modifier.fillMaxWidth(), Color(r.color)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ArtImage(r_art(r), Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(r.name.uppercase(), style = glow(Color(r.color), 15.sp))
                        Text(
                            when (r.style) {
                                "Enforcer" -> "Shoots first, deals second. Will shake you down on sight."
                                "Smuggler" -> "Patient and careful. Sells cheap when she needs to move product."
                                else -> "Fast-talking opportunist. Sells deals and intel to anyone."
                            },
                            color = Neon.text, fontSize = 12.sp,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                StatBar("AGGRESSION", r.aggression.toFloat(), Neon.red, "${(r.aggression * 100).toInt()}")
                Spacer(Modifier.height(4.dp))
                StatBar("RISK APPETITE", r.risk.toFloat(), Neon.amber, "${(r.risk * 100).toInt()}")
                Spacer(Modifier.height(4.dp))
                StatBar("GRUDGE VS YOU", (r.grudge / 10f), Neon.pink, "${r.grudge}")
            }
        }
    }
}
