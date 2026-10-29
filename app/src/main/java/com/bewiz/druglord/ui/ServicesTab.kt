package com.bewiz.druglord.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.game.Data

private enum class AmountKind { DEPOSIT, WITHDRAW, REPAY, BORROW }

@Composable
fun ServicesTab(vm: GameViewModel) {
    vm.tick
    val s = vm.state ?: return
    val e = vm.engine
    val c = e.city
    var dialog by remember { mutableStateOf<AmountKind?>(null) }
    fun act(err: String?) {
        if (err != null) vm.float(err, 0xFFFFC145) else vm.float("Done", 0xFF39FF88)
        vm.refresh()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(14.dp))) {
            ArtImage(Art.shark, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                listOf(Color(0x2205080F), Color(0xE005080F)), startY = 60f)))
            SectionTitle("${c.name} services", Neon.amber, modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
        }

        NeonCard(Modifier.fillMaxWidth(), Neon.cyan) {
            Text("BANK", style = glow(Neon.cyan, 15.sp))
            if (c.bank) {
                Text("Balance ${money(s.bank)}. Earns 1% a day and can't be stolen.", color = Neon.text, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonButton("Deposit", { dialog = AmountKind.DEPOSIT }, Modifier.weight(1f), Neon.cyan, enabled = s.cash > 0)
                    NeonButton("Withdraw", { dialog = AmountKind.WITHDRAW }, Modifier.weight(1f), Neon.cyan, enabled = s.bank > 0)
                }
            } else Text("No bank here. Banks are in Miami and New York.", color = Neon.dim, fontSize = 12.sp)
        }

        NeonCard(Modifier.fillMaxWidth(), Neon.red) {
            Text("LOAN SHARK", style = glow(Neon.red, 15.sp))
            if (c.loanShark) {
                Text("You owe ${money(s.debt)}. Interest: 6% per day, compounding. Credit line: ${money(e.maxBorrow())}.", color = Neon.text, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonButton("Repay", { dialog = AmountKind.REPAY }, Modifier.weight(1f), Neon.green, enabled = s.debt > 0 && s.cash > 0)
                    NeonButton("Borrow", { dialog = AmountKind.BORROW }, Modifier.weight(1f), Neon.red, enabled = e.maxBorrow() > 0)
                }
            } else Text("The shark only does business in Miami and New York. His goons travel, though. Debt: ${money(s.debt)}.", color = Neon.dim, fontSize = 12.sp)
        }

        NeonCard(Modifier.fillMaxWidth(), Neon.green) {
            Text("HOSPITAL", style = glow(Neon.green, 15.sp))
            Text("Health ${s.health}/100. Full patch-up: ${money(e.healCost())} (cash, no questions).", color = Neon.text, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            NeonButton("Heal", { act(if (e.heal()) null else "Can't afford it") }, Modifier.fillMaxWidth(), Neon.green,
                enabled = s.health < 100 && s.cash >= e.healCost())
        }

        NeonCard(Modifier.fillMaxWidth(), Neon.purple) {
            Text("GARAGE", style = glow(Neon.purple, 15.sp))
            if (c.garage) {
                Text("Trade-in value applied (30% of your current ride).", color = Neon.dim, fontSize = 11.sp)
                Data.vehicles.forEachIndexed { i, v ->
                    if (i == 0) return@forEachIndexed
                    ShopRow(
                        title = v.name, sub = "${v.capacity} units • escape +${(v.escape * 100).toInt()}% • ${v.blurb}",
                        price = e.vehiclePrice(i), owned = s.vehicle == i, color = Neon.purple,
                        enabled = s.vehicle != i && s.cash >= e.vehiclePrice(i),
                    ) { act(e.buyVehicle(i)) }
                }
            } else Text("No garage here. Try LA, Chicago, Detroit, or Houston.", color = Neon.dim, fontSize = 12.sp)
        }

        NeonCard(Modifier.fillMaxWidth(), Neon.amber) {
            Text("GUN SHOP", style = glow(Neon.amber, 15.sp))
            val owned = s.weapons.joinToString { Data.weapons[it].name }.ifEmpty { "nothing but your fists" }
            Text("Carrying: $owned (${s.weapons.size}/${Data.MAX_WEAPONS}). Firepower ${e.firepower()}.", color = Neon.text, fontSize = 12.sp)
            if (c.guns) {
                Data.weapons.forEachIndexed { i, w ->
                    ShopRow(w.name, "Firepower +${w.power}", w.cost, false, Neon.amber,
                        s.weapons.size < Data.MAX_WEAPONS && s.cash >= w.cost) { act(e.buyWeapon(i)) }
                }
                ShopRow("Kevlar Vest", "Takes 40% less damage", Data.ARMOR_COST, s.armor, Neon.amber,
                    !s.armor && s.cash >= Data.ARMOR_COST) { act(e.buyArmor()) }
            } else Text("No gun shop here. Try Miami, Detroit, Houston, or Atlanta.", color = Neon.dim, fontSize = 12.sp)
        }
    }
    when (dialog) {
        AmountKind.DEPOSIT -> AmountDialog("Deposit", s.cash, Neon.cyan, { dialog = null }) { e.deposit(it); act(null) }
        AmountKind.WITHDRAW -> AmountDialog("Withdraw", s.bank, Neon.cyan, { dialog = null }) { e.withdraw(it); act(null) }
        AmountKind.REPAY -> AmountDialog("Repay the shark", minOf(s.cash, s.debt), Neon.green, { dialog = null }) { e.repay(it); act(null) }
        AmountKind.BORROW -> AmountDialog("Borrow (6%/day)", e.maxBorrow(), Neon.red, { dialog = null }) { e.borrow(it); act(null) }
        null -> {}
    }
}

@Composable
private fun ShopRow(title: String, sub: String, price: Long, owned: Boolean, color: Color, enabled: Boolean, onBuy: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Neon.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(sub, color = Neon.dim, fontSize = 11.sp)
        }
        Spacer(Modifier.width(8.dp))
        if (owned) Chip("OWNED", color)
        else NeonButton(compact(price), onBuy, color = color, enabled = enabled)
    }
}
