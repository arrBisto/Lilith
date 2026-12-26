package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CloudProviders
import com.example.data.LilithSettings
import com.example.data.ModelBundleEntity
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
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SectionLabel
import com.example.ui.theme.StatusBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ModelsScreen(
    bundles: List<ModelBundleEntity>,
    settings: LilithSettings,
    isScanning: Boolean,
    onScanFolder: (Uri) -> Unit,
    onActivateBundle: (String) -> Unit,
    onToggleOpt: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onBack: () -> Unit
) {
    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onScanFolder(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "MODELS",
            badge = "READY",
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
                        SectionLabel("SAF GGUF FOLDER LINKER", NeonPurple)
                        Text(
                            text = if (settings.linkedModelsUri.isBlank()) {
                                "No folder linked yet. Select /Download/Ai offline models/ to scan real GGUF magic headers and group multi-shard bundles."
                            } else {
                                "Linked: ${settings.linkedModelsUri}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        NeonButton(
                            text = if (isScanning) "SCANNING..." else "LINK & SCAN FOLDER",
                            accentColor = NeonPurple,
                            enabled = !isScanning,
                            onClick = { folderPicker.launch(null) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "scan_models_button"
                        )
                        if (isScanning) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = NeonPurple,
                                trackColor = OledBlack
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SectionLabel("ENGINE SPEED PROFILE", NeonCyan)
                        OptSwitchRow("O_DIRECT + io_uring PLE Bypass", settings.optDirectIo) {
                            onToggleOpt(it, null, null, null)
                        }
                        OptSwitchRow("Non-PLE mlock + MADV_HUGEPAGE", settings.optMlockNonPle) {
                            onToggleOpt(null, it, null, null)
                        }
                        OptSwitchRow("Dual-Stage MTP Speculative Draft", settings.optMtpSpeculative) {
                            onToggleOpt(null, null, it, null)
                        }
                        OptSwitchRow("CPU 4-7 Affinity & Peak Bus", settings.optCoreAffinity) {
                            onToggleOpt(null, null, null, it)
                        }
                    }
                }
            }

            if (bundles.isEmpty()) {
                item {
                    GlassCard(accentColor = NeonAmber, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No GGUF bundles discovered yet. Tap LINK & SCAN FOLDER above to inspect local model shards (v1/v2/v3 headers, PLE shards, mmproj, Repair-LoRA).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(bundles, key = { it.id }) { bundle ->
                    val mb = bundle.totalBytes / (1024.0 * 1024.0)
                    GlassCard(
                        accentColor = if (bundle.isActive) NeonGreen else NeonPurple,
                        onClick = { onActivateBundle(bundle.id) },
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
                                Text(
                                    text = bundle.bundleName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusBadge(
                                    text = if (bundle.isActive) "ACTIVE" else "STANDBY",
                                    accentColor = if (bundle.isActive) NeonGreen else NeonPurple
                                )
                            }
                            Text(
                                text = "GGUF v${bundle.ggufVersion} · ${bundle.tensorCount} tensors · %.1f MB".format(mb),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (bundle.hasPleShard) StatusBadge("PLE SHARD", NeonCyan)
                                if (bundle.hasMmproj) StatusBadge("MMPROJ", NeonAmber)
                                if (bundle.hasLora) StatusBadge("LORA", NeonGreen)
                            }
                            Text(
                                text = bundle.fileNamesCsv.replace(",", "\n"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptSwitchRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NeonCyan,
                checkedTrackColor = NeonCyan.copy(alpha = 0.25f)
            )
        )
    }
}

@Composable
fun CloudApiScreen(
    settings: LilithSettings,
    vaultEntries: List<VaultEntryEntity>,
    onSelectRoute: (String, String, String) -> Unit,
    onOpenVault: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "CLOUD API",
            badge = "FREE-TIER",
            accentColor = NeonSky,
            onBack = onBack,
            trailing = {
                NeonChip(
                    label = "VAULT",
                    selected = false,
                    accentColor = NeonRed,
                    onClick = onOpenVault,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(CloudProviders.all, key = { it.id }) { provider ->
                val isSelectedProvider = settings.activeProviderId == provider.id
                val matchingKey = vaultEntries.firstOrNull {
                    it.providerId == provider.id || it.alias == provider.defaultAlias
                }
                GlassCard(
                    accentColor = if (isSelectedProvider) NeonGreen else NeonSky,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = provider.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            StatusBadge(
                                text = if (matchingKey != null) "KEY ••••${matchingKey.lastFourHint}" else "NO KEY",
                                accentColor = if (matchingKey != null) NeonGreen else NeonRed
                            )
                        }
                        Text(
                            text = provider.freeTierNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "Alias: ${provider.defaultAlias}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonSky
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            provider.defaultModels.forEach { modelId ->
                                val active = isSelectedProvider && settings.activeModelId == modelId
                                NeonChip(
                                    label = modelId,
                                    selected = active,
                                    accentColor = if (active) NeonGreen else NeonSky,
                                    onClick = {
                                        onSelectRoute(
                                            provider.id,
                                            matchingKey?.alias ?: provider.defaultAlias,
                                            modelId
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
