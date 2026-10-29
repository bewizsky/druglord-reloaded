package com.bewiz.druglord.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bewiz.druglord.game.Data
import com.bewiz.druglord.game.Encounter
import com.bewiz.druglord.game.FightAction
import com.bewiz.druglord.game.FightKind
import com.bewiz.druglord.game.Outcome

@Composable
fun EncounterDialog(vm: GameViewModel, enc: Encounter) {
    vm.tick
    val s = vm.state ?: return
    val shake = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    val pop = remember(enc.title) { Animatable(0.7f) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(enc.title) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    LaunchedEffect(vm.hitPulse) {
        if (vm.hitPulse == 0) return@LaunchedEffect
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        flash.snapTo(0.6f)
        for (x in listOf(24f, -20f, 16f, -12f, 8f, -4f, 0f)) shake.animateTo(x, tween(40))
        flash.animateTo(0f, tween(400))
    }
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val color = when (enc) {
                is Encounter.Fight -> if (enc.kind == FightKind.COPS) Neon.cyan else Neon.red
                is Encounter.Offer -> Neon.amber
                is Encounter.Notice -> when (enc.tone) { 1 -> Neon.green; -1 -> Neon.red; else -> Neon.cyan }
            }
            NeonCard(
                Modifier.fillMaxWidth(0.92f).graphicsLayer { translationX = shake.value; scaleX = pop.value; scaleY = pop.value },
                color,
            ) {
                Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(10.dp))) {
                    ArtImage(Art.encounter(enc, s.rivals), Modifier.fillMaxSize())
                    Box(
                        Modifier.fillMaxSize().background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC07070F)), startY = 140f,
                            ),
                        ),
                    )
                    Text(
                        enc.title, style = glow(color, 24.sp, FontWeight.Black, 26f),
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    )
                    Box(
                        Modifier.align(Alignment.TopStart).padding(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xE60A0F1A))
                            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            when (enc) {
                                is Encounter.Fight -> "ENCOUNTER"
                                is Encounter.Offer -> "EVENT"
                                is Encounter.Notice -> "NOTICE"
                            },
                            color = color, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                when (enc) {
                    is Encounter.Fight -> FightContent(vm, enc, color)
                    is Encounter.Offer -> {
                        val kind = enc.kind
                        Text(enc.text, color = Neon.text, fontSize = 14.sp)
                        Spacer(Modifier.height(10.dp))
                        if (kind == com.bewiz.druglord.game.OfferKind.DEAL || kind == com.bewiz.druglord.game.OfferKind.HOTMERCH) {
                            val unit = enc.price / enc.qty
                            val street = vm.engine.estimate(s.city, enc.good)
                            Text("${enc.qty} ${Data.goods[enc.good].name} at ${money(unit)}/unit (street ~${money(street.toLong())})",
                                color = Neon.dim, fontSize = 12.sp, fontFamily = Mono)
                        }
                        if (kind == com.bewiz.druglord.game.OfferKind.MULE) {
                            Text("Deliver ${enc.qty} ${Data.goods[enc.good].name} to ${Data.cities[enc.item].name}",
                                color = Neon.dim, fontSize = 12.sp, fontFamily = Mono)
                            Text("Payout: ${money(enc.payout)}", style = glow(Neon.green, 18.sp).copy(fontFamily = Mono))
                        } else {
                            Text("Price: ${money(enc.price)}", style = glow(Neon.amber, 18.sp).copy(fontFamily = Mono))
                        }
                        Spacer(Modifier.height(12.dp))
                        val (label, tag, enabled) = when (kind) {
                            com.bewiz.druglord.game.OfferKind.SNITCH ->
                                Triple("Pay the snitch", "(Cost ${compact(enc.price)})", s.cash >= enc.price)
                            com.bewiz.druglord.game.OfferKind.HOTMERCH ->
                                Triple("Buy the merch", "(Cost ${compact(enc.price)} • risky)", s.cash >= enc.price)
                            com.bewiz.druglord.game.OfferKind.MULE ->
                                Triple("Take the job", "(Pays ${compact(enc.payout)} in ${Data.cities[enc.item].name})", vm.engine.free() >= enc.qty)
                            else ->
                                Triple("Take the deal", "(Cost ${compact(enc.price)})", s.cash >= enc.price)
                        }
                        OptionRow(1, label, tag, Neon.amber, filled = true, enabled = enabled) { vm.acceptOffer() }
                        Spacer(Modifier.height(6.dp))
                        OptionRow(2, "Walk away", "(Keep control)", Neon.dim) { vm.dismissEncounter() }
                    }
                    is Encounter.Notice -> {
                        Text(enc.text, color = Neon.text, fontSize = 14.sp)
                        Spacer(Modifier.height(12.dp))
                        OptionRow(1, "Continue", "", color, filled = true) { vm.dismissEncounter() }
                    }
                }
            }
            Box(Modifier.matchParentSize().graphicsLayer { alpha = flash.value }.clip(RoundedCornerShape(16.dp)).background(Neon.red))
        }
    }
}

@Composable
private fun FightContent(vm: GameViewModel, f: Encounter.Fight, color: Color) {
    vm.tick
    val s = vm.state ?: return
    Text(f.intro, color = Neon.text, fontSize = 14.sp)
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("ENEMIES ", color = Neon.dim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        repeat(f.startEnemies) { i ->
            val alive = i < f.enemies
            val a = remember(i) { Animatable(1f) }
            LaunchedEffect(alive) { if (!alive) a.animateTo(0.15f, tween(400)) }
            Box(
                Modifier
                    .padding(3.dp)
                    .size(16.dp)
                    .graphicsLayer { alpha = a.value; rotationZ = (1 - a.value) * 90f }
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (f.kind == FightKind.COPS) Neon.cyan else Neon.red),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    StatBar("YOUR HEALTH", s.health / 100f, if (s.health < 40) Neon.red else Neon.green, "${s.health}")
    Spacer(Modifier.height(8.dp))
    f.log.forEach { Text("> $it", color = Neon.amber, fontSize = 12.sp, fontFamily = Mono) }
    Spacer(Modifier.height(12.dp))
    if (f.outcome != null) {
        val good = f.outcome in listOf(Outcome.WON, Outcome.ESCAPED, Outcome.PAID)
        Text(f.outcomeText, style = glow(if (good) Neon.green else Neon.red, 15.sp, blur = 8f))
        Spacer(Modifier.height(12.dp))
        NeonButton(if (f.outcome == Outcome.DIED) "Game over" else "Continue", { vm.dismissEncounter() }, Modifier.fillMaxWidth(), color, filled = true)
    } else {
        val payLabel = when (f.kind) {
            FightKind.COPS -> "Bribe the officers"
            FightKind.SHARK -> "Pay the shark"
            FightKind.RIVAL -> "Pay them off"
        }
        val runRisk = ((1 - (0.40 + Data.vehicles[s.vehicle].escape - f.enemies * 0.04).coerceIn(0.1, 0.85)) * 100).toInt()
        val hitP = ((0.18 + vm.engine.firepower() * 0.06).coerceAtMost(0.85) * 100).toInt()
        OptionRow(1, "Try to escape", "(Risk $runRisk%)", Neon.amber, filled = true) { vm.fight(FightAction.RUN) }
        Spacer(Modifier.height(6.dp))
        OptionRow(2, payLabel, "(Cost ${compact(f.demand)})", Neon.green, enabled = s.cash >= f.demand) { vm.fight(FightAction.PAY) }
        Spacer(Modifier.height(6.dp))
        OptionRow(3, "Fight back", "(Hit $hitP%/enemy)", Neon.red) { vm.fight(FightAction.FIGHT) }
        if (f.kind == FightKind.COPS) {
            Spacer(Modifier.height(6.dp))
            OptionRow(4, "Surrender", "(Busted)", Neon.dim) { vm.fight(FightAction.SURRENDER) }
        }
        Spacer(Modifier.height(6.dp))
        Text("Firepower ${vm.engine.firepower()} • ${Data.vehicles[s.vehicle].name} escape +${(Data.vehicles[s.vehicle].escape * 100).toInt()}%${if (s.armor) " • Kevlar" else ""}",
            color = Neon.dim, fontSize = 11.sp)
    }
}

@Composable
private fun OptionRow(
    num: Int,
    label: String,
    tag: String,
    color: Color,
    filled: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (filled) Neon.amber else color.copy(alpha = 0.08f))
            .border(1.dp, if (filled) Neon.amber else color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$num.", color = if (filled) Color.Black else color, fontSize = 13.sp, fontWeight = FontWeight.Black, fontFamily = Mono)
        Spacer(Modifier.width(10.dp))
        Text(
            label, Modifier.weight(1f),
            color = if (enabled) (if (filled) Color.Black else Neon.text) else Neon.dim,
            fontSize = 13.sp, fontWeight = FontWeight.Bold,
        )
        if (tag.isNotEmpty()) {
            Text(tag, color = if (filled) Color.Black.copy(alpha = 0.65f) else Neon.dim, fontSize = 10.sp)
        }
    }
}
