package com.example.ui.screens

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.MemoryEngine
import com.example.core.TelemetrySnapshot
import com.example.data.BlueprintTaskEntity
import com.example.data.GotchaEntity
import com.example.data.LilithSettings
import com.example.data.MemoryEntryEntity
import com.example.data.SnapshotEntity
import com.example.ui.theme.GlassCard
import com.example.ui.theme.ModuleHeader
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonButton
import com.example.ui.theme.NeonChip
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonTextField
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SectionLabel
import com.example.ui.theme.StatusBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BlackBoxScreen(
    snapshots: List<SnapshotEntity>,
    gotchas: List<GotchaEntity>,
    onCapture: (String, String) -> Unit,
    onRollback: (Long) -> Unit,
    onClearGotchas: () -> Unit,
    onBack: () -> Unit
) {
    var snapLabel by remember { mutableStateOf("Manual Checkpoint") }
    val fmt = remember { SimpleDateFormat("MMM dd HH:mm:ss", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "BLACK BOX", badge = "GUARD", accentColor = NeonRed, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentColor = NeonRed, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("ROLLING 16-SLOT SNAPSHOT RING", NeonRed)
                        NeonTextField(value = snapLabel, onValueChange = { snapLabel = it }, label = "CHECKPOINT LABEL", accentColor = NeonRed)
                        NeonButton(
                            text = "CAPTURE SNAPSHOT NOW",
                            accentColor = NeonGreen,
                            onClick = { onCapture(snapLabel.ifBlank { "Checkpoint" }, "MANUAL") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (snapshots.isEmpty()) {
                item {
                    GlassCard(accentColor = NeonAmber, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No snapshots captured yet. Capture a checkpoint before edits or vault updates for instant rollback.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(snapshots, key = { it.id }) { s ->
                    GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(s.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                StatusBadge("#${s.id} · ${s.sha256.take(8)}", NeonCyan)
                            }
                            Text(
                                text = "${fmt.format(Date(s.createdAt))} · ${s.reason} · ${s.activeProvider}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            NeonButton(
                                text = "ROLLBACK TO #${s.id}",
                                accentColor = NeonAmber,
                                onClick = { onRollback(s.id) }
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("UNIVERSAL GOTCHAS (${gotchas.size})", NeonRed, modifier = Modifier.weight(1f))
                    if (gotchas.isNotEmpty()) {
                        NeonChip(label = "CLEAR", selected = false, accentColor = NeonRed, onClick = onClearGotchas)
                    }
                }
            }

            items(gotchas, key = { it.id }) { g ->
                GlassCard(accentColor = NeonRed, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatusBadge(g.source, NeonRed)
                            Text("SimHash ${g.signatureHex.take(8)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Text(g.summary, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        if (g.backtrace.isNotBlank()) {
                            Text(g.backtrace.take(320), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlueprintScreen(
    tasks: List<BlueprintTaskEntity>,
    onSaveTask: (BlueprintTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onBack: () -> Unit
) {
    var code by remember { mutableStateOf("T-03") }
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "BLUEPRINT", badge = "RUN", accentColor = NeonCyan, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("ADD SPEC / TASK", NeonCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeonTextField(value = code, onValueChange = { code = it }, label = "CODE", accentColor = NeonCyan, modifier = Modifier.weight(0.35f))
                            NeonTextField(value = title, onValueChange = { title = it }, label = "TITLE", accentColor = NeonCyan, modifier = Modifier.weight(0.65f))
                        }
                        NeonTextField(value = detail, onValueChange = { detail = it }, label = "DETAIL", accentColor = NeonCyan)
                        NeonButton(
                            text = "ADD TO STATE MACHINE",
                            accentColor = NeonGreen,
                            onClick = {
                                if (title.isNotBlank()) {
                                    onSaveTask(
                                        BlueprintTaskEntity(
                                            code = code.trim().uppercase(),
                                            title = title.trim(),
                                            phase = "USER",
                                            status = "READY",
                                            detail = detail.trim()
                                        )
                                    )
                                    title = ""
                                    detail = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            items(tasks, key = { it.id }) { task ->
                val accent = when (task.status) {
                    "DONE" -> NeonGreen
                    "ACTIVE" -> NeonCyan
                    else -> NeonAmber
                }
                GlassCard(accentColor = accent, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("[${task.code}] ${task.title}", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            StatusBadge(task.status, accent)
                        }
                        if (task.detail.isNotBlank()) {
                            Text(task.detail, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("READY", "ACTIVE", "DONE").forEach { st ->
                                NeonChip(
                                    label = st,
                                    selected = task.status == st,
                                    accentColor = accent,
                                    onClick = { onSaveTask(task.copy(status = st)) }
                                )
                            }
                            NeonChip(label = "DEL", selected = false, accentColor = NeonRed, onClick = { onDeleteTask(task.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScratchScreen(
    settings: LilithSettings,
    onSaveScratch: (String) -> Unit,
    onPromoteToMemory: (String) -> Unit,
    onBack: () -> Unit
) {
    var buffer by remember(settings.scratchBufferText) { mutableStateOf(settings.scratchBufferText) }
    val arenaCap = 65536
    val used = buffer.toByteArray(Charsets.UTF_8).size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "SCRATCH", badge = "S-CH", accentColor = NeonAmber, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(accentColor = NeonAmber, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LINEAR BUMP ARENA", style = MaterialTheme.typography.titleSmall, color = NeonAmber)
                    StatusBadge("$used / $arenaCap B", NeonAmber)
                }
            }

            NeonTextField(
                value = buffer,
                onValueChange = { buffer = it },
                label = "WORKING SCRATCHPAD BUFFER",
                accentColor = NeonAmber,
                singleLine = false,
                minLines = 10,
                maxLines = 22,
                mono = true,
                modifier = Modifier.weight(1f)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonButton(text = "SAVE", accentColor = NeonGreen, onClick = { onSaveScratch(buffer) }, modifier = Modifier.weight(1f))
                NeonButton(text = "→ RAG", accentColor = NeonPurple, onClick = { if (buffer.isNotBlank()) onPromoteToMemory(buffer) }, modifier = Modifier.weight(1f))
                NeonButton(
                    text = "ZERO RESET",
                    accentColor = NeonRed,
                    onClick = {
                        buffer = ""
                        onSaveScratch("")
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun RagMemScreen(
    entries: List<MemoryEntryEntity>,
    onAddMemory: (String, String, String, String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onConsolidate: () -> Unit,
    onBack: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var tierFilter by remember { mutableStateOf("ALL") }
    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }

    val visible = remember(entries, search, tierFilter) {
        val base = if (tierFilter == "ALL") entries else entries.filter { it.tier == tierFilter }
        if (search.isBlank()) base
        else base.sortedByDescending { MemoryEngine.similarityScore(search, "${it.title} ${it.content}") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "RAG MEM", badge = "INDEXED", accentColor = NeonPurple, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                NeonTextField(value = search, onValueChange = { search = it }, label = "SIMHASH / SEMANTIC QUERY", accentColor = NeonPurple)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "SHORT", "LONG").forEach { t ->
                        NeonChip(label = t, selected = tierFilter == t, accentColor = NeonPurple, onClick = { tierFilter = t }, modifier = Modifier.weight(1f))
                    }
                    NeonButton(text = "CONSOLIDATE", accentColor = NeonGreen, onClick = onConsolidate)
                }
            }
            item {
                GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("INDEX NEW MEMORY", NeonCyan)
                        NeonTextField(value = newTitle, onValueChange = { newTitle = it }, label = "TITLE", accentColor = NeonCyan)
                        NeonTextField(value = newContent, onValueChange = { newContent = it }, label = "CONTENT", accentColor = NeonCyan, singleLine = false, minLines = 2)
                        NeonButton(
                            text = "ADD SHORT-TERM",
                            accentColor = NeonCyan,
                            onClick = {
                                if (newContent.isNotBlank()) {
                                    onAddMemory("SHORT", newTitle, newContent, "MANUAL")
                                    newTitle = ""
                                    newContent = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            items(visible, key = { it.id }) { m ->
                val score = if (search.isNotBlank()) MemoryEngine.similarityScore(search, "${m.title} ${m.content}") else null
                GlassCard(accentColor = if (m.tier == "LONG") NeonGreen else NeonPurple, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(m.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            StatusBadge(
                                text = if (score != null) "${m.tier} · ${(score * 100).toInt()}%" else m.tier,
                                accentColor = if (m.tier == "LONG") NeonGreen else NeonPurple
                            )
                        }
                        Text(m.content, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${m.source} · #${m.simHashHex.take(10)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            NeonChip(label = "DEL", selected = false, accentColor = NeonRed, onClick = { onDeleteMemory(m.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PluginsScreen(
    telemetry: TelemetrySnapshot,
    gotchas: List<GotchaEntity>,
    settings: LilithSettings,
    onBack: () -> Unit
) {
    val fibers = remember(telemetry.activeFiber, settings.activeProviderId, settings.duplexEnabled, settings.adblockEnabled) {
        listOf(
            Triple("root.governor", "ACTIVE", "max_heavy_fibers = 1 · LIFO teardown"),
            Triple("fiber.vault.tee", "ACTIVE", "AndroidKeyStore AES-256-GCM blind proxy"),
            Triple("fiber.cloud.${settings.activeProviderId}", "MOUNTED", settings.activeModelId),
            Triple("fiber.voice.duplex", if (settings.duplexEnabled) "ACTIVE" else "STANDBY", "Whisper mode: ${settings.whisperMode}"),
            Triple("fiber.browser.bloom", if (settings.adblockEnabled) "ACTIVE" else "BYPASS", "Host rules loaded"),
            Triple("fiber.blackbox.ring", "ACTIVE", "16-slot snapshot + uncaught handler")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "PLUGINS", badge = "LOADED", accentColor = NeonGreen, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { SectionLabel("CORDIS FIBER TREE", NeonGreen) }
            items(fibers, key = { it.first }) { (name, state, note) ->
                GlassCard(
                    accentColor = if (state == "ACTIVE" || state == "MOUNTED") NeonGreen else NeonAmber,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            StatusBadge(state, if (state == "ACTIVE" || state == "MOUNTED") NeonGreen else NeonAmber)
                        }
                        Text(note, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
            item { SectionLabel("UNIVERSAL GOTCHAS FEED (${gotchas.size})", NeonRed) }
            if (gotchas.isEmpty()) {
                item {
                    GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No failure signatures logged. Crashes captured by the Black Box handler automatically appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                items(gotchas, key = { it.id }) { g ->
                    GlassCard(accentColor = NeonRed, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${g.source} · ${g.signatureHex.take(10)}", style = MaterialTheme.typography.labelSmall, color = NeonRed)
                            Text(g.summary, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}
