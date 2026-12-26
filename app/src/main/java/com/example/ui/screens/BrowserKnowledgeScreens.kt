package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.AdblockBloom
import com.example.core.CloudApiClient
import com.example.core.MemoryEngine
import com.example.core.TelemetrySnapshot
import com.example.data.LilithSettings
import com.example.data.SkillEntity
import com.example.ui.theme.GlassCard
import com.example.ui.theme.ModuleHeader
import com.example.ui.theme.NeonButton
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
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    settings: LilithSettings,
    telemetry: TelemetrySnapshot,
    cloudClient: CloudApiClient,
    onToggleAdblock: (Boolean) -> Unit,
    onSaveToKnowledge: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var urlInput by remember { mutableStateOf("https://example.org") }
    var activeUrl by remember { mutableStateOf("https://example.org") }
    var markdownPreview by remember { mutableStateOf("") }
    var showScraper by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "BROWSER",
            badge = "ADBLOCK",
            accentColor = NeonCyan,
            onBack = onBack,
            trailing = {
                StatusBadge(
                    text = "BLK ${telemetry.adblockBlockedCount}",
                    accentColor = NeonGreen,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeonTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = "URL",
                    accentColor = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                NeonButton(
                    text = "GO",
                    accentColor = NeonCyan,
                    onClick = {
                        val u = urlInput.trim()
                        activeUrl = if (u.startsWith("http://") || u.startsWith("https://")) u else "https://$u"
                        showScraper = false
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Switch(
                        checked = settings.adblockEnabled,
                        onCheckedChange = onToggleAdblock,
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonGreen, checkedTrackColor = NeonGreen.copy(alpha = 0.25f))
                    )
                    Text(
                        text = "Bloom Filter (${AdblockBloom.rulesCount()} rules · ${telemetry.adblockLastMicros}µs)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                NeonButton(
                    text = if (showScraper) "WEB" else "SCRAPE",
                    accentColor = NeonPurple,
                    onClick = {
                        if (!showScraper) {
                            scope.launch {
                                val res = cloudClient.fetchHtmlAsMarkdown(activeUrl)
                                markdownPreview = res.getOrElse { "Scrape error: ${it.message}" }
                                showScraper = true
                            }
                        } else {
                            showScraper = false
                        }
                    }
                )
            }
        }

        if (showScraper) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    NeonButton(
                        text = "INDEX TO RAG MEMORY",
                        accentColor = NeonGreen,
                        onClick = { onSaveToKnowledge(activeUrl, markdownPreview) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    GlassCard(accentColor = NeonPurple, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = markdownPreview,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        } else {
            val adblockActive = androidx.compose.runtime.rememberUpdatedState(settings.adblockEnabled)
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        this.settings.javaScriptEnabled = true
                        this.settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                if (adblockActive.value) {
                                    val host = request?.url?.host
                                    if (AdblockBloom.shouldBlock(host)) {
                                        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                                    }
                                }
                                return super.shouldInterceptRequest(view, request)
                            }
                        }
                        loadUrl(activeUrl)
                    }
                },
                update = { webView ->
                    if (webView.url != activeUrl) {
                        webView.loadUrl(activeUrl)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
    }
}

@Composable
fun KnowledgeScreen(
    cloudClient: CloudApiClient,
    onIndexMemory: (String, String) -> Unit,
    onSaveSkill: (SkillEntity) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var urlInput by remember { mutableStateOf("https://example.org") }
    var topicInput by remember { mutableStateOf("") }
    var extractedMd by remember { mutableStateOf("") }
    var generatedSkill by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "KNOWLEDGE",
            badge = "SCALE",
            accentColor = NeonPurple,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentColor = NeonPurple, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionLabel("WEB SCRAPE → SIMHASH → SKILL.MD", NeonPurple)
                        NeonTextField(value = topicInput, onValueChange = { topicInput = it }, label = "TOPIC NAME", accentColor = NeonPurple)
                        NeonTextField(value = urlInput, onValueChange = { urlInput = it }, label = "SOURCE URL", accentColor = NeonCyan)
                        NeonButton(
                            text = if (busy) "SCRAPING..." else "FETCH & SYNTHESIZE SKILL",
                            accentColor = NeonPurple,
                            enabled = !busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    val md = cloudClient.fetchHtmlAsMarkdown(urlInput.trim())
                                        .getOrElse { "Fetch error: ${it.message}" }
                                    extractedMd = md
                                    val topic = topicInput.ifBlank { urlInput.substringAfter("://").substringBefore("/") }
                                    val skillMd = MemoryEngine.synthesizeSkillMarkdown(
                                        topic = topic,
                                        snippets = md.lines().filter { it.length > 18 }.take(6)
                                    )
                                    generatedSkill = skillMd
                                    onIndexMemory(topic, md.take(600))
                                    busy = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (generatedSkill.isNotBlank()) {
                item {
                    GlassCard(accentColor = NeonGreen, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionLabel("GENERATED SKILL.MD", NeonGreen)
                            Text(generatedSkill, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            NeonButton(
                                text = "SAVE TO SKILLS",
                                accentColor = NeonGreen,
                                onClick = {
                                    val topic = topicInput.ifBlank { "learned_${System.currentTimeMillis() % 10000}" }
                                    onSaveSkill(
                                        SkillEntity(
                                            id = topic.lowercase().replace(Regex("[^a-z0-9_]+"), "_"),
                                            name = topic,
                                            repo = "local/synthesized",
                                            description = "Synthesized from $urlInput",
                                            markdownBody = generatedSkill,
                                            enabled = true
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (extractedMd.isNotBlank()) {
                item {
                    GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            SectionLabel("EXTRACTED MARKDOWN", NeonCyan)
                            Text(
                                text = extractedMd.take(2500),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SkillsScreen(
    skills: List<SkillEntity>,
    onToggleSkill: (SkillEntity) -> Unit,
    onDeleteSkill: (String) -> Unit,
    onSaveSkill: (SkillEntity) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var newBody by remember { mutableStateOf("") }

    val filtered = remember(skills, query) {
        if (query.isBlank()) skills
        else skills.filter {
            it.name.contains(query, true) || it.description.contains(query, true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "SKILLS",
            badge = "READY",
            accentColor = NeonGreen,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                NeonTextField(value = query, onValueChange = { query = it }, label = "SEARCH SKILLS", accentColor = NeonGreen)
            }

            items(filtered, key = { it.id }) { skill ->
                GlassCard(
                    accentColor = if (skill.enabled) NeonGreen else NeonPurple,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(skill.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(skill.repo, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Switch(
                                checked = skill.enabled,
                                onCheckedChange = { onToggleSkill(skill.copy(enabled = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = NeonGreen, checkedTrackColor = NeonGreen.copy(alpha = 0.25f))
                            )
                        }
                        Text(skill.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text(
                            text = skill.markdownBody,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(OledBlack)
                                .padding(8.dp)
                        )
                        if (skill.repo == "local/synthesized" || skill.repo == "local/custom") {
                            NeonButton(
                                text = "REMOVE",
                                accentColor = NeonRed,
                                onClick = { onDeleteSkill(skill.id) }
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionLabel("ADD CUSTOM SKILL.MD", NeonCyan)
                        NeonTextField(value = newName, onValueChange = { newName = it }, label = "SKILL NAME", accentColor = NeonCyan)
                        NeonTextField(value = newBody, onValueChange = { newBody = it }, label = "MARKDOWN RULES", accentColor = NeonCyan, singleLine = false, minLines = 3)
                        NeonButton(
                            text = "SAVE SKILL",
                            accentColor = NeonCyan,
                            onClick = {
                                if (newName.isNotBlank() && newBody.isNotBlank()) {
                                    onSaveSkill(
                                        SkillEntity(
                                            id = "custom_${System.currentTimeMillis()}",
                                            name = newName.trim(),
                                            repo = "local/custom",
                                            description = "Custom hot-swappable SKILL.md module",
                                            markdownBody = newBody.trim(),
                                            enabled = true
                                        )
                                    )
                                    newName = ""
                                    newBody = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
