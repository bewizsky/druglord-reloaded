package com.bewiz.druglord.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bewiz.druglord.net.Leaderboard

@Composable
fun LeaderboardDialog(vm: GameViewModel, onDismiss: () -> Unit) {
    var showSetup by remember { mutableStateOf(false) }
    LaunchedEffect(vm.lbEnabled) { if (vm.lbEnabled) vm.loadBoard(vm.lbBoard == 1) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.panel,
        title = { Text("Global Leaderboard", style = glow(Neon.amber, 20.sp)) },
        text = {
            Column {
                if (!vm.lbEnabled) {
                    Text("No Firebase project connected. Point the app at your project to post and view real rankings.", color = Neon.dim, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    NeonButton("Connect Firebase", { showSetup = true }, Modifier.fillMaxWidth(), Neon.amber)
                } else {
                    Row {
                        NeonButton("ALL-TIME", { vm.loadBoard(false) }, Modifier.weight(1f),
                            Neon.amber, filled = vm.lbBoard == 0)
                        Spacer(Modifier.width(8.dp))
                        NeonButton("TODAY'S RUN", { vm.loadBoard(true) }, Modifier.weight(1f),
                            Neon.purple, filled = vm.lbBoard == 1)
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.height(300.dp).verticalScroll(rememberScrollState())) {
                        when {
                            vm.lbLoading -> Text("Loading the wire...", color = Neon.dim, fontSize = 12.sp)
                            vm.lbEntries.isEmpty() -> Text(
                                if (vm.lbBoard == 1) "Nobody has finished today's run yet. Be the first."
                                else "No scores yet. Be the first legend.",
                                color = Neon.dim, fontSize = 12.sp,
                            )
                            else -> vm.lbEntries.forEachIndexed { i, en ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${i + 1}.", color = if (i < 3) Neon.amber else Neon.dim, fontFamily = Mono, modifier = Modifier.width(30.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(en.name, color = Neon.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(if (en.died) "Died day ${en.day}" else "Retired day ${en.day}", color = Neon.dim, fontSize = 11.sp)
                                    }
                                    Text(compact(en.score), style = glow(if (en.score >= 0) Neon.green else Neon.red, 14.sp), fontFamily = Mono)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { showSetup = true }) {
                        Text("Posting as: ${vm.lb.playerName.ifBlank { "Kingpin" }} — change", color = Neon.dim, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("CLOSE", color = Neon.amber) } },
    )
    if (showSetup) LbSetupDialog(vm) { showSetup = false }
}

@Composable
fun LbSetupDialog(vm: GameViewModel, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(vm.lb.playerName) }
    var key by remember { mutableStateOf(vm.lb.apiKey) }
    var project by remember { mutableStateOf(vm.lb.projectId) }
    var showRules by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.panel,
        title = { Text("Firebase Leaderboard", style = glow(Neon.amber, 20.sp)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "1. console.firebase.google.com → create a project (skip Analytics).\n" +
                        "2. Build → Firestore Database → Create database (production mode).\n" +
                        "3. Build → Authentication → Sign-in method → enable Anonymous.\n" +
                        "4. Firestore → Rules → paste the rules below → Publish.\n" +
                        "5. Project settings → copy the Web API key + Project ID here.",
                    color = Neon.dim, fontSize = 12.sp,
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showRules = !showRules }) {
                    Text(if (showRules) "HIDE FIRESTORE RULES" else "SHOW FIRESTORE RULES", color = Neon.cyan, fontSize = 12.sp)
                }
                if (showRules) {
                    Text(Leaderboard.RULES, color = Neon.text, fontFamily = Mono, fontSize = 10.sp)
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedTextField(name, { name = it }, label = { Text("Display name") }, singleLine = true)
                OutlinedTextField(project, { project = it }, label = { Text("Project ID") }, singleLine = true)
                OutlinedTextField(
                    key, { key = it }, label = { Text("Web API key") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(Modifier.height(6.dp))
                Text("Stored only on this device.", color = Neon.dim, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.saveLb(key, project, name); onDismiss() }) { Text("SAVE", color = Neon.green, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = Neon.dim) } },
    )
}
