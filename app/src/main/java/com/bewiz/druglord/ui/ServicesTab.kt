package com.bewiz.druglord.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.game.Data

private enum class AmountKind { DEPOSIT, WITHDRAW, REPAY, BORROW }

private enum class Svc(val label: String, val color: Color, val icon: ImageVector?, val glyph: String = "") {
    HOSPITAL("HOSPITAL", Neon.green, Icons.Filled.AddCircle),
    BANK("BANK", Neon.cyan, Icons.Filled.Lock),
    SHARK("SHARK", Neon.red, Icons.Filled.Warning),
    GARAGE("GARAGE", Neon.purple, Icons.Filled.Build),
    ARMORY("ARMORY", Neon.amber, null, "☠"),
    ESTATE("ESTATE", Neon.pink, Icons.Filled.Home),
    FIXERS("FIXERS", Neon.purple, Icons.Filled.Phone),
}

@Composable
fun ServicesTab(vm: GameViewModel) {
    vm.tick
    val s = vm.state ?: return
    val e = vm.engine
    val c = e.city
    var svc by remember { mutableStateOf(Svc.HOSPITAL) }
    var dialog by remember { mutableStateOf<AmountKind?>(null) }
    fun act(err: String?) {
        if (err != null) vm.float(err, 0xFFFFC145) else vm.float("Done", 0xFF39FF88)
        vm.refresh()
    }
    fun available(t: Svc) = when (t) {
        Svc.HOSPITAL -> true
        Svc.BANK -> c.bank
        Svc.SHARK -> c.loanShark
        Svc.GARAGE -> c.garage
        Svc.ARMORY -> c.guns
        Svc.ESTATE, Svc.FIXERS -> true
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(14.dp, 12.dp, 14.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("SERVICES", style = glow(Neon.amber, 13.sp, FontWeight.Black, 12f).copy(letterSpacing = 3.sp))
                Text("${c.name} — what's open here", color = Neon.dim, fontSize = 11.sp)
            }
            MenuButton(vm)
        }
        Row(Modifier.fillMaxWidth().padding(14.dp, 10.dp, 14.dp, 0.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Svc.entries.forEach { t ->
                val active = svc == t
                val open = available(t)
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Neon.amber else Color(0xFF101826))
                        .border(1.dp, if (active) Neon.amber else t.color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .clickable { svc = t }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val tint = if (active) Color.Black else if (open) t.color else Neon.dim
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (t.icon != null) {
                            Icon(t.icon, t.label, tint = tint, modifier = Modifier.size(13.dp))
                        } else {
                            Text(t.glyph, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                        Text(
                            t.label,
                            color = tint,
                            fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp,
                        )
                    }
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp)) {
            val art = when (svc) {
                Svc.HOSPITAL -> Art.hospital
                Svc.BANK -> Art.bank
                Svc.SHARK -> Art.shark
                Svc.GARAGE -> Art.garage
                Svc.ARMORY -> Art.gunshop
                Svc.ESTATE -> Art.estate
                Svc.FIXERS -> Art.contacts
            }
            Box(Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp))) {
                ArtImage(art, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    listOf(Color(0x2205080F), Color(0xE005080F)), startY = 80f)))
                Box(
                    Modifier.align(Alignment.TopStart).padding(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xE60A0F1A))
                        .border(1.dp, svc.color.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) { Text(if (available(svc)) "OPEN" else "CLOSED HERE", color = svc.color, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp) }
                Text(
                    when (svc) {
                        Svc.HOSPITAL -> "BACK-ALLEY CLINIC"
                        Svc.BANK -> "FIRST NATIONAL"
                        Svc.SHARK -> "THE SHARK'S OFFICE"
                        Svc.GARAGE -> "CHOP SHOP"
                        Svc.ARMORY -> "GUN SHOP"
                        Svc.ESTATE -> "HIGH-RISE HIDEOUT"
                        Svc.FIXERS -> "THE NETWORK"
                    },
                    style = glow(svc.color, 22.sp, FontWeight.Black, 26f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            when (svc) {
                Svc.HOSPITAL -> HospitalPanel(vm, e, s, ::act)
                Svc.BANK -> BankPanel(vm, e, s, c.bank) { dialog = it }
                Svc.SHARK -> SharkPanel(vm, e, s, c.loanShark) { dialog = it }
                Svc.GARAGE -> GaragePanel(vm, e, s, c.garage, ::act)
                Svc.ARMORY -> ArmoryPanel(vm, e, s, c.guns, ::act)
                Svc.ESTATE -> EstatePanel(e, s, ::act)
                Svc.FIXERS -> ContactsPanel(e, s, ::act)
            }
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
private fun HospitalPanel(vm: GameViewModel, e: com.bewiz.druglord.game.Engine, s: com.bewiz.druglord.game.GameState, act: (String?) -> Unit) {
    NeonCard(Modifier.fillMaxWidth(), Neon.green) {
        Text("Health ${s.health}/100. Full patch-up: ${money(e.healCost())} — cash, no questions.", color = Neon.text, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        NeonButton("Heal", { act(if (e.heal()) null else "Can't afford it") }, Modifier.fillMaxWidth(), Neon.green,
            enabled = s.health < 100 && s.cash >= e.healCost(), filled = true)
    }
}

@Composable
private fun BankPanel(vm: GameViewModel, e: com.bewiz.druglord.game.Engine, s: com.bewiz.druglord.game.GameState, open: Boolean, onDialog: (AmountKind) -> Unit) {
    NeonCard(Modifier.fillMaxWidth(), Neon.cyan) {
        if (open) {
            Text("Balance ${money(s.bank)}. Earns 1% a day and can't be stolen.", color = Neon.text, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonButton("Deposit", { onDialog(AmountKind.DEPOSIT) }, Modifier.weight(1f), Neon.cyan, enabled = s.cash > 0, filled = true)
                NeonButton("Withdraw", { onDialog(AmountKind.WITHDRAW) }, Modifier.weight(1f), Neon.cyan, enabled = s.bank > 0)
            }
        } else Text("No bank here. Banks are in Miami and New York.", color = Neon.dim, fontSize = 12.sp)
    }
}

@Composable
private fun SharkPanel(vm: GameViewModel, e: com.bewiz.druglord.game.Engine, s: com.bewiz.druglord.game.GameState, open: Boolean, onDialog: (AmountKind) -> Unit) {
    NeonCard(Modifier.fillMaxWidth(), Neon.red) {
        if (open) {
            Text("You owe ${money(s.debt)}. Interest: 6% per day, compounding. Credit line: ${money(e.maxBorrow())}.", color = Neon.text, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonButton("Repay", { onDialog(AmountKind.REPAY) }, Modifier.weight(1f), Neon.green, enabled = s.debt > 0 && s.cash > 0, filled = true)
                NeonButton("Borrow", { onDialog(AmountKind.BORROW) }, Modifier.weight(1f), Neon.red, enabled = e.maxBorrow() > 0)
            }
        } else Text("The shark only does business in Miami and New York. His goons travel, though. Debt: ${money(s.debt)}.", color = Neon.dim, fontSize = 12.sp)
    }
}

@Composable
private fun GaragePanel(vm: GameViewModel, e: com.bewiz.druglord.game.Engine, s: com.bewiz.druglord.game.GameState, open: Boolean, act: (String?) -> Unit) {
    if (!open) {
        NeonCard(Modifier.fillMaxWidth(), Neon.purple) {
            Text("No garage here. Try LA, Chicago, Detroit, or Houston.", color = Neon.dim, fontSize = 12.sp)
        }
        return
    }
    Text("Trade-in applied: 30% off your current ride.", color = Neon.dim, fontSize = 11.sp)
    Spacer(Modifier.height(8.dp))
    Data.vehicles.forEachIndexed { i, v ->
        if (i == 0) return@forEachIndexed
        VehicleCard(v.name, "${v.capacity} units • escape +${(v.escape * 100).toInt()}%", v.blurb,
            Art.vehicle(i), e.vehiclePrice(i), s.vehicle == i,
            enabled = s.vehicle != i && s.cash >= e.vehiclePrice(i)) { act(e.buyVehicle(i)) }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun VehicleCard(name: String, stats: String, blurb: String, art: Int, price: Long, owned: Boolean, enabled: Boolean, onBuy: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF101826))
            .border(1.dp, if (owned) Neon.purple else Color(0xFF1E2C42), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(74.dp).clip(RoundedCornerShape(10.dp))) {
            ArtImage(art, Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name.uppercase(), style = glow(Neon.purple, 13.sp, FontWeight.Black, 8f))
            Text(stats, color = Neon.text, fontSize = 11.sp, fontFamily = Mono)
            Text(blurb, color = Neon.dim, fontSize = 10.sp)
        }
        Spacer(Modifier.width(8.dp))
        if (owned) Chip("OWNED", Neon.purple)
        else NeonButton(compact(price), onBuy, color = Neon.purple, enabled = enabled)
    }
}

@Composable
private fun ArmoryPanel(vm: GameViewModel, e: com.bewiz.druglord.game.Engine, s: com.bewiz.druglord.game.GameState, open: Boolean, act: (String?) -> Unit) {
    NeonCard(Modifier.fillMaxWidth(), Neon.amber) {
        val owned = s.weapons.joinToString { Data.weapons[it].name }.ifEmpty { "nothing but your fists" }
        Text("Carrying: $owned (${s.weapons.size}/${Data.MAX_WEAPONS}). Firepower ${e.firepower()}.", color = Neon.text, fontSize = 12.sp)
        if (open) {
            Data.weapons.forEachIndexed { i, w ->
                ShopRow(w.name, "Firepower +${w.power}", w.cost, false, Neon.amber,
                    s.weapons.size < Data.MAX_WEAPONS && s.cash >= w.cost) { act(e.buyWeapon(i)) }
            }
            ShopRow("Kevlar Vest", "Takes 40% less damage", Data.ARMOR_COST, s.armor, Neon.amber,
                !s.armor && s.cash >= Data.ARMOR_COST) { act(e.buyArmor()) }
        } else {
            Spacer(Modifier.height(6.dp))
            Text("No gun shop here. Try Miami, Detroit, Houston, or Atlanta.", color = Neon.dim, fontSize = 12.sp)
        }
    }
}

@Composable
private fun EstatePanel(e: com.bewiz.druglord.game.Engine, s: com.bewiz.druglord.game.GameState, act: (String?) -> Unit) {
    NeonCard(Modifier.fillMaxWidth(), Neon.pink) {
        val cost = e.safehouseCost(s.city)
        Text("Safehouses: ${s.safehouses.size} owned. Perks per city: half your stash survives a bust, and laying low sheds extra heat (+8) and heals faster (+3).",
            color = Neon.text, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        if (s.safehouses.contains(s.city)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Chip(if (s.fortified.contains(s.city)) "FORTIFIED" else "OWNED HERE", Neon.pink)
                Spacer(Modifier.width(8.dp))
                Text("Your crew watches this one.", color = Neon.dim, fontSize = 11.sp)
            }
            if (!s.fortified.contains(s.city)) {
                Spacer(Modifier.height(8.dp))
                Text("Fortify it — vault storage keeps 75% of your stash on a bust and doubles the lay-low perks.",
                    color = Neon.dim, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                NeonButton("Fortify — ${compact(e.fortifyCost())}", { act(e.fortifySafehouse()) },
                    Modifier.fillMaxWidth(), Neon.pink, enabled = s.cash >= e.fortifyCost())
            }
        } else {
            Text("Buy the ${e.city.name} safehouse: ${money(cost)}", color = Neon.text, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            NeonButton("Buy safehouse — ${compact(cost)}", { act(e.buySafehouse()) }, Modifier.fillMaxWidth(), Neon.pink,
                enabled = s.cash >= cost, filled = true)
        }
    }
}

@Composable
private fun ContactsPanel(e: com.bewiz.druglord.game.Engine, s: com.bewiz.druglord.game.GameState, act: (String?) -> Unit) {
    NeonCard(Modifier.fillMaxWidth(), Neon.purple) {
        Text("Fixers take a daily cut — ${money(e.upkeepCost())}/day now. Miss payroll and they walk.",
            color = Neon.text, fontSize = 12.sp)
        ShopRow("Sgt. Dray — dirty cop", "-${Data.COP_HEAT_DROP} heat daily • half police attention • ${compact(Data.COP_UPKEEP)}/day",
            Data.COP_HIRE, s.cop, Neon.purple, !s.cop && s.cash >= Data.COP_HIRE) { act(e.hireCop()) }
        ShopRow("Big Mike — street muscle", "+${Data.CREW_CAP_BONUS} stash room • better escapes • ${compact(Data.CREW_UPKEEP)}/day",
            Data.CREW_HIRE, s.crew, Neon.purple, !s.crew && s.cash >= Data.CREW_HIRE) { act(e.hireCrew()) }
        ShopRow("The Chemist — product prep", "+${(Data.CHEMIST_BONUS * 100).toInt()}% on every sale • ${compact(Data.CHEMIST_UPKEEP)}/day",
            Data.CHEMIST_HIRE, s.chemist, Neon.purple, !s.chemist && s.cash >= Data.CHEMIST_HIRE) { act(e.hireChemist()) }
        ShopRow("Saul — crooked lawyer", "Bust fines halved • ${compact(Data.LAWYER_UPKEEP)}/day",
            Data.LAWYER_HIRE, s.lawyer, Neon.purple, !s.lawyer && s.cash >= Data.LAWYER_HIRE) { act(e.hireLawyer()) }
        ShopRow("Jesse — wheelman", "Travel 1 day faster • ${compact(Data.WHEELMAN_UPKEEP)}/day",
            Data.WHEELMAN_HIRE, s.wheelman, Neon.purple, !s.wheelman && s.cash >= Data.WHEELMAN_HIRE) { act(e.hireWheelman()) }
        ShopRow("Rico — the fence", "Sell anywhere at ${(Data.FENCE_RATE * 100).toInt()}% of street • ${compact(Data.FENCE_UPKEEP)}/day",
            Data.FENCE_HIRE, s.fence, Neon.purple, !s.fence && s.cash >= Data.FENCE_HIRE) { act(e.hireFence()) }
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
