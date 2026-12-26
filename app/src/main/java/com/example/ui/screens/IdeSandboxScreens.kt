package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.CloudApiClient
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val SyntaxKeywords = Regex(
    "\\b(fun|val|var|class|object|return|if|else|when|for|while|include|extern|struct|int32_t|void|const|def|import|from|async|await)\\b"
)

private val CodeHighlightTransformation = VisualTransformation { text ->
    val annotated = buildAnnotatedString {
        append(text.text)
        for (m in SyntaxKeywords.findAll(text.text)) {
            addStyle(SpanStyle(color = NeonPurple), m.range.first, m.range.last + 1)
        }
        for (m in Regex("//.*|#.*").findAll(text.text)) {
            addStyle(SpanStyle(color = TextMuted), m.range.first, m.range.last + 1)
        }
        for (m in Regex("\"[^\"]*\"").findAll(text.text)) {
            addStyle(SpanStyle(color = NeonGreen), m.range.first, m.range.last + 1)
        }
        for (m in Regex("\\b\\d+\\b").findAll(text.text)) {
            addStyle(SpanStyle(color = NeonAmber), m.range.first, m.range.last + 1)
        }
    }
    TransformedText(annotated, OffsetMapping.Identity)
}

@Composable
fun IdeScreen(
    workspaceDir: File,
    onSnapshotAndToast: (String) -> Unit,
    onBack: () -> Unit
) {
    var files by remember { mutableStateOf(workspaceDir.listFiles()?.sortedBy { it.name }.orEmpty()) }
    var activeFile by remember { mutableStateOf(files.firstOrNull()) }
    var buffer by remember(activeFile) {
        mutableStateOf(activeFile?.takeIf { it.exists() }?.readText().orEmpty())
    }
    var newFileName by remember { mutableStateOf("") }

    val lineNumbers = remember(buffer) {
        (1..buffer.lines().size.coerceAtLeast(1)).joinToString("\n") { "%2d".format(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "IDE",
            badge = "IDE",
            accentColor = NeonGreen,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(files, key = { it.name }) { file ->
                    NeonChip(
                        label = file.name,
                        selected = activeFile?.name == file.name,
                        accentColor = NeonGreen,
                        onClick = { activeFile = file }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonTextField(
                    value = newFileName,
                    onValueChange = { newFileName = it },
                    label = "NEW FILE (e.g. engine.kt)",
                    accentColor = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                NeonButton(
                    text = "NEW",
                    accentColor = NeonCyan,
                    onClick = {
                        val safeName = newFileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "")
                        if (safeName.isNotEmpty()) {
                            val f = File(workspaceDir, safeName)
                            if (!f.exists()) f.writeText("// $safeName\n")
                            files = workspaceDir.listFiles()?.sortedBy { it.name }.orEmpty()
                            activeFile = f
                            newFileName = ""
                        }
                    }
                )
            }

            GlassCard(
                accentColor = NeonGreen,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = lineNumbers,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    BasicTextField(
                        value = buffer,
                        onValueChange = { buffer = it },
                        textStyle = MaterialTheme.typography.labelMedium.copy(color = TextPrimary),
                        cursorBrush = SolidColor(NeonGreen),
                        visualTransformation = CodeHighlightTransformation,
                        modifier = Modifier.width(640.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeonButton(
                    text = "SAVE ${activeFile?.name ?: "FILE"}",
                    accentColor = NeonGreen,
                    onClick = {
                        activeFile?.let { f ->
                            f.writeText(buffer)
                            onSnapshotAndToast("Saved ${f.name} (${buffer.length} bytes).")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                NeonButton(
                    text = "DELETE",
                    accentColor = NeonRed,
                    onClick = {
                        activeFile?.let { f ->
                            f.delete()
                            files = workspaceDir.listFiles()?.sortedBy { it.name }.orEmpty()
                            activeFile = files.firstOrNull()
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SandboxScreen(
    workspaceDir: File,
    cloudClient: CloudApiClient,
    onCompleteWizard: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var cmdInput by remember { mutableStateOf("ls -la && uname -m") }
    var terminalOut by remember { mutableStateOf("LILITH sandbox PTY ready.\nCWD: ${workspaceDir.absolutePath}\n") }
    var running by remember { mutableStateOf(false) }
    var mirrorStatus by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    val mirrors = remember {
        listOf(
            "Alpine ARM64" to "https://dl-cdn.alpinelinux.org/alpine/",
            "Debian Ports" to "https://deb.debian.org/debian/",
            "Termux Main" to "https://packages.termux.dev/"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "SANDBOX",
            badge = "PR00T",
            accentColor = NeonAmber,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentColor = NeonAmber, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionLabel("MULTI-MIRROR PROBE WIZARD", NeonAmber)
                        Text(
                            text = "Verifies real HTTP reachability across ARM64 container package mirrors before PRoot bootstrap.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        NeonButton(
                            text = "PROBE MIRRORS",
                            accentColor = NeonAmber,
                            onClick = {
                                scope.launch {
                                    val results = mutableListOf<Pair<String, String>>()
                                    for ((name, url) in mirrors) {
                                        val (ok, detail) = cloudClient.probeUrlHead(url)
                                        results.add(name to (if (ok) "OK · $detail" else "ERR · $detail"))
                                    }
                                    mirrorStatus = results
                                    onCompleteWizard()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        mirrorStatus.forEach { (name, status) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(name, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                StatusBadge(
                                    text = status,
                                    accentColor = if (status.startsWith("OK")) NeonGreen else NeonRed
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(accentColor = NeonGreen, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionLabel("LOCAL SHELL PTY", NeonGreen)
                        NeonTextField(
                            value = cmdInput,
                            onValueChange = { cmdInput = it },
                            label = "COMMAND (runs inside app sandbox)",
                            accentColor = NeonGreen,
                            mono = true
                        )
                        NeonButton(
                            text = if (running) "RUNNING..." else "EXECUTE",
                            accentColor = NeonGreen,
                            enabled = !running,
                            onClick = {
                                val cmd = cmdInput.trim()
                                if (cmd.isEmpty()) return@NeonButton
                                running = true
                                scope.launch(Dispatchers.IO) {
                                    val output = runCatching {
                                        val proc = ProcessBuilder("/system/bin/sh", "-c", cmd)
                                            .directory(workspaceDir)
                                            .redirectErrorStream(true)
                                            .start()
                                        val text = proc.inputStream.bufferedReader().readText().take(4000)
                                        val exit = proc.waitFor()
                                        "$ $cmd\n$text\n[exit=$exit]\n"
                                    }.getOrElse { "$ $cmd\nerror: ${it.message}\n" }
                                    withContext(Dispatchers.Main) {
                                        terminalOut = (terminalOut + "\n" + output).takeLast(6000)
                                        running = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = terminalOut,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGreen,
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
}
