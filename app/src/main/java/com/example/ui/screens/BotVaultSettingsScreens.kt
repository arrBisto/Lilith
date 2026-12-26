package com.example.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.automation.LilithA11yService
import com.example.core.CloudProviders
import com.example.data.BotAgentEntity
import com.example.data.LilithRepository
import com.example.data.LilithSettings
import com.example.data.SkillEntity
import com.example.data.VaultEntryEntity
import com.example.ui.theme.GlassCard
import com.example.ui.theme.ModuleHeader
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonButton
import com.example.ui.theme.NeonChip
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonSky
import com.example.ui.theme.NeonTextField
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SectionLabel
import com.example.ui.theme.StatusBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

@Composable
fun BotStudioScreen(
    bots: List<BotAgentEntity>,
    skills: List<SkillEntity>,
    settings: LilithSettings,
    repo: LilithRepository,
    onSaveBot: (BotAgentEntity) -> Unit,
    onDeleteBot: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val a11y by LilithA11yService.telemetry.collectAsState()

    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Systems Analyst") }
    var systemPrompt by remember { mutableStateOf("Be concise, technical, and precise.") }
    var swarmMode by remember { mutableStateOf("SEQUENTIAL") }
    var swarmInput by remember { mutableStateOf("") }
    var swarmLog by remember { mutableStateOf("") }
    var runningSwarm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "BOT STUDIO", badge = "SWARM", accentColor = NeonSky, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentColor = NeonSky, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("CREATE SWARM AGENT", NeonSky)
                        NeonTextField(value = name, onValueChange = { name = it }, label = "AGENT NAME", accentColor = NeonSky)
                        NeonTextField(value = role, onValueChange = { role = it }, label = "ROLE", accentColor = NeonSky)
                        NeonTextField(value = systemPrompt, onValueChange = { systemPrompt = it }, label = "SYSTEM PROMPT", accentColor = NeonCyan, singleLine = false, minLines = 2)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeonChip(label = "SEQUENTIAL", selected = swarmMode == "SEQUENTIAL", accentColor = NeonSky, onClick = { swarmMode = "SEQUENTIAL" }, modifier = Modifier.weight(1f))
                            NeonChip(label = "PARALLEL", selected = swarmMode == "PARALLEL", accentColor = NeonPurple, onClick = { swarmMode = "PARALLEL" }, modifier = Modifier.weight(1f))
                        }
                        NeonButton(
                            text = "ADD AGENT (${settings.activeProviderId.uppercase()})",
                            accentColor = NeonGreen,
                            onClick = {
                                if (name.isNotBlank()) {
                                    onSaveBot(
                                        BotAgentEntity(
                                            name = name.trim(),
                                            role = role.trim(),
                                            systemPrompt = systemPrompt.trim(),
                                            skillIdsCsv = skills.filter { it.enabled }.joinToString(",") { it.id },
                                            bindingLabel = "${settings.activeProviderId}/${settings.activeModelId}",
                                            vaultAlias = settings.activeVaultAlias,
                                            providerId = settings.activeProviderId,
                                            modelId = settings.activeModelId,
                                            a11yFlow = "",
                                            swarmMode = swarmMode
                                        )
                                    )
                                    name = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                GlassCard(accentColor = NeonAmber, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("LILITH A11Y AUTOMATION", NeonAmber, modifier = Modifier.weight(1f))
                            StatusBadge(if (a11y.connected) "CONNECTED" else "OFF", if (a11y.connected) NeonGreen else NeonRed)
                        }
                        Text(
                            text = "Active window: ${a11y.lastPackage.ifBlank { "none" }} · Nodes: ${a11y.lastNodesCount} · Gesture: ${a11y.lastGestureMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        NeonButton(
                            text = "OPEN ACCESSIBILITY SETTINGS",
                            accentColor = NeonAmber,
                            onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (bots.isNotEmpty()) {
                item {
                    GlassCard(accentColor = NeonPurple, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel("RUN SWARM ORCHESTRATOR (${bots.size} BOTS)", NeonPurple)
                            NeonTextField(value = swarmInput, onValueChange = { swarmInput = it }, label = "TASK PROMPT", accentColor = NeonPurple)
                            NeonButton(
                                text = if (runningSwarm) "EXECUTING..." else "DISPATCH $swarmMode SWARM",
                                accentColor = NeonPurple,
                                enabled = !runningSwarm,
                                onClick = {
                                    val task = swarmInput.trim()
                                    if (task.isEmpty()) return@NeonButton
                                    runningSwarm = true
                                    scope.launch {
                                        val trace = StringBuilder()
                                        if (swarmMode == "PARALLEL") {
                                            val results = bots.map { bot ->
                                                async { bot.name to repo.runBotTurn(bot, task) }
                                            }.awaitAll()
                                            results.forEach { (bName, res) ->
                                                trace.append("[$bName · ${res.latencyMs}ms]\n${res.content}\n\n")
                                            }
                                        } else {
                                            var handoff = task
                                            for (bot in bots) {
                                                val res = repo.runBotTurn(bot, handoff)
                                                trace.append("[${bot.name} · ${res.latencyMs}ms]\n${res.content}\n\n")
                                                if (res.ok) handoff = res.content
                                            }
                                        }
                                        swarmLog = trace.toString().trim()
                                        runningSwarm = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (swarmLog.isNotBlank()) {
                                Text(
                                    text = swarmLog,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(OledBlack)
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(bots, key = { it.id }) { bot ->
                GlassCard(accentColor = NeonSky, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(bot.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            StatusBadge(bot.role, NeonSky)
                        }
                        Text("${bot.bindingLabel} · alias=${bot.vaultAlias}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(bot.systemPrompt, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        NeonChip(label = "DELETE", selected = false, accentColor = NeonRed, onClick = { onDeleteBot(bot.id) })
                    }
                }
            }
        }
    }
}

private fun bNameOr(s: String): String = s

@Composable
fun VaultScreen(
    entries: List<VaultEntryEntity>,
    onSaveKey: (String, String, String, String) -> Unit,
    onDeleteKey: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedProviderId by remember { mutableStateOf(CloudProviders.all.first().id) }
    var alias by remember { mutableStateOf(CloudProviders.all.first().defaultAlias) }
    var secret by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "VAULT", badge = "TEE", accentColor = NeonRed, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentColor = NeonRed, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("HARDWARE KEYSTORE BLIND VAULT", NeonRed)
                        Text(
                            text = "Keys are encrypted via AndroidKeyStore AES-256-GCM. AI context sees only aliases; decrypted buffers are zeroed immediately after each HTTPS call.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CloudProviders.all.take(3).forEach { p ->
                                NeonChip(
                                    label = p.name.substringBefore(" "),
                                    selected = selectedProviderId == p.id,
                                    accentColor = NeonCyan,
                                    onClick = {
                                        selectedProviderId = p.id
                                        alias = p.defaultAlias
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CloudProviders.all.drop(3).forEach { p ->
                                NeonChip(
                                    label = p.name.substringBefore(" "),
                                    selected = selectedProviderId == p.id,
                                    accentColor = NeonCyan,
                                    onClick = {
                                        selectedProviderId = p.id
                                        alias = p.defaultAlias
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        NeonTextField(value = alias, onValueChange = { alias = it }, label = "ALIAS", accentColor = NeonCyan, testTag = "vault_alias_input")
                        NeonTextField(value = secret, onValueChange = { secret = it }, label = "API KEY (ENCRYPTED AT REST)", accentColor = NeonRed, testTag = "vault_secret_input")
                        NeonButton(
                            text = "ENCRYPT & STORE ALIAS",
                            accentColor = NeonGreen,
                            onClick = {
                                if (alias.isNotBlank() && secret.isNotBlank()) {
                                    val label = CloudProviders.byId(selectedProviderId).name
                                    onSaveKey(alias, selectedProviderId, label, secret)
                                    secret = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "vault_save_button"
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                item {
                    GlassCard(accentColor = NeonAmber, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Vault is empty. Add a free-tier API key (OpenRouter, Groq, Google AI Studio, Hugging Face, Mistral, or Cerebras) to enable live chat and swarm dispatch.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(entries, key = { it.alias }) { entry ->
                    GlassCard(accentColor = NeonGreen, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.alias, style = MaterialTheme.typography.titleMedium, color = NeonGreen)
                                Text("${entry.displayLabel} · AES-256-GCM · ••••${entry.lastFourHint}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            NeonChip(label = "SCRUB", selected = false, accentColor = NeonRed, onClick = { onDeleteKey(entry.alias) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: LilithSettings,
    onCreateTile: (String, String, String, String, String) -> Unit,
    onResetTiles: () -> Unit,
    onCaptureSnapshot: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var tileTitle by remember { mutableStateOf("") }
    var tileBadge by remember { mutableStateOf("LINK") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "SETTINGS", badge = "SYS", accentColor = NeonCyan, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("RUNTIME TELEMETRY", NeonCyan)
                        Text("Package: ${context.packageName}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        Text("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("Active Route: ${settings.activeProviderId} / ${settings.activeModelId}", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                        Text("ABI: ${Build.SUPPORTED_ABIS.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }

            item {
                GlassCard(accentColor = NeonGreen, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("DYNAMIC TILE MANAGER", NeonGreen)
                        NeonTextField(value = tileTitle, onValueChange = { tileTitle = it }, label = "NEW TILE TITLE", accentColor = NeonGreen)
                        NeonTextField(value = tileBadge, onValueChange = { tileBadge = it }, label = "BADGE", accentColor = NeonCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeonButton(
                                text = "ADD TILE",
                                accentColor = NeonGreen,
                                onClick = {
                                    if (tileTitle.isNotBlank()) {
                                        onCreateTile(tileTitle, tileBadge, "chat", "#00FF66", "auto_awesome")
                                        tileTitle = ""
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            NeonButton(
                                text = "RESET 21",
                                accentColor = NeonAmber,
                                onClick = onResetTiles,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(accentColor = NeonRed, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("SYSTEM GUARD", NeonRed)
                        NeonButton(
                            text = "CREATE SYSTEM SNAPSHOT",
                            accentColor = NeonCyan,
                            onClick = { onCaptureSnapshot("Settings Checkpoint", "SETTINGS") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        NeonButton(
                            text = "OVERLAY PERMISSION",
                            accentColor = NeonAmber,
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}"))
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
