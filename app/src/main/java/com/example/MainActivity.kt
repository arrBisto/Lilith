package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.core.OrbStatus
import com.example.core.TelemetrySnapshot
import com.example.ui.LilithViewModel
import com.example.ui.dashboard.LilithDashboard
import com.example.ui.screens.AsmLabScreen
import com.example.ui.screens.BlackBoxScreen
import com.example.ui.screens.BlueprintScreen
import com.example.ui.screens.BotStudioScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CloudApiScreen
import com.example.ui.screens.IdeScreen
import com.example.ui.screens.KnowledgeScreen
import com.example.ui.screens.MathsLabScreen
import com.example.ui.screens.ModelsScreen
import com.example.ui.screens.OrbSkinScreen
import com.example.ui.screens.PluginsScreen
import com.example.ui.screens.RagMemScreen
import com.example.ui.screens.ReLabScreen
import com.example.ui.screens.SandboxScreen
import com.example.ui.screens.ScratchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkillsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LilithTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LilithTheme {
                LilithRootApp()
            }
        }
    }
}

@Composable
fun LilithRootApp(vm: LilithViewModel = viewModel()) {
    val tiles by vm.tiles.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val vaultEntries by vm.vaultEntries.collectAsStateWithLifecycle()
    val snapshots by vm.snapshots.collectAsStateWithLifecycle()
    val gotchas by vm.gotchas.collectAsStateWithLifecycle()
    val blueprintTasks by vm.blueprintTasks.collectAsStateWithLifecycle()
    val memoryEntries by vm.memoryEntries.collectAsStateWithLifecycle()
    val skills by vm.skills.collectAsStateWithLifecycle()
    val bots by vm.bots.collectAsStateWithLifecycle()
    val modelBundles by vm.modelBundles.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val toastBanner by vm.toastBanner.collectAsStateWithLifecycle()
    val inAppOrbMinimized by vm.inAppOrbMinimized.collectAsStateWithLifecycle()
    val isBusyChat by vm.isBusyChat.collectAsStateWithLifecycle()
    val isScanningModels by vm.isScanningModels.collectAsStateWithLifecycle()

    val backStack = remember { mutableStateListOf("dashboard") }
    val currentRoute = backStack.lastOrNull() ?: "dashboard"

    fun navigate(route: String) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    BackHandler(enabled = backStack.size > 1 || inAppOrbMinimized) {
        if (inAppOrbMinimized) {
            vm.restoreFromInAppOrb()
        } else {
            popBack()
        }
    }

    LaunchedEffect(toastBanner) {
        if (toastBanner != null) {
            delay(2800)
            vm.clearBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        when (currentRoute) {
            "dashboard" -> LilithDashboard(
                tiles = tiles,
                telemetry = telemetry,
                settings = settings,
                avatarFile = vm.repo.avatarFile,
                onTileClick = { tile -> navigate(tile.route) },
                onCrestClick = { vm.toggleMinimizeToOrb() },
                onMoveTile = vm::moveTile,
                onCreateTile = vm::createCustomTile,
                onDeleteCustomTile = vm::deleteCustomTile
            )
            "chat" -> ChatScreen(
                messages = messages,
                settings = settings,
                isBusy = isBusyChat,
                onSend = vm::sendChat,
                onClear = vm::clearChat,
                onReasoningChange = vm::setReasoningEffort,
                onOpenVault = { navigate("vault") },
                onBack = ::popBack
            )
            "voice" -> VoiceScreen(
                settings = settings,
                telemetry = telemetry,
                onUpdateVoice = vm::updateVoice,
                onSpeakPreview = { text ->
                    vm.voiceEngine.speakWithProsody(text, settings.voiceBlend, settings.whisperMode)
                },
                onStopSpeaking = { vm.voiceEngine.stopSpeaking() },
                onStartDbMonitor = { mode -> vm.voiceEngine.startDbMonitor(mode) },
                onStopDbMonitor = { vm.voiceEngine.stopDbMonitor() },
                onSendTranscript = { text ->
                    vm.sendChat(text)
                    navigate("chat")
                },
                onBack = ::popBack
            )
            "models" -> ModelsScreen(
                bundles = modelBundles,
                settings = settings,
                isScanning = isScanningModels,
                onScanFolder = vm::scanModelFolder,
                onActivateBundle = vm::setActiveBundle,
                onToggleOpt = vm::updateOptimizations,
                onBack = ::popBack
            )
            "cloud_api" -> CloudApiScreen(
                settings = settings,
                vaultEntries = vaultEntries,
                onSelectRoute = vm::selectProvider,
                onOpenVault = { navigate("vault") },
                onBack = ::popBack
            )
            "orb_skin" -> OrbSkinScreen(
                settings = settings,
                avatarFile = vm.repo.avatarFile,
                onUpdateOrb = vm::updateOrb,
                onSaved = vm::showBanner,
                onBack = ::popBack
            )
            "ide" -> IdeScreen(
                workspaceDir = vm.repo.workspaceDir,
                onSnapshotAndToast = { msg ->
                    vm.captureSnapshot("IDE Save", msg)
                    vm.showBanner(msg)
                },
                onBack = ::popBack
            )
            "sandbox" -> SandboxScreen(
                workspaceDir = vm.repo.workspaceDir,
                cloudClient = vm.repo.cloudClient,
                onCompleteWizard = vm::completeWizard,
                onBack = ::popBack
            )
            "browser" -> BrowserScreen(
                settings = settings,
                telemetry = telemetry,
                cloudClient = vm.repo.cloudClient,
                onToggleAdblock = vm::setAdblock,
                onSaveToKnowledge = { url, md ->
                    vm.addMemory("SHORT", url, md.take(800), "BROWSER")
                },
                onBack = ::popBack
            )
            "knowledge" -> KnowledgeScreen(
                cloudClient = vm.repo.cloudClient,
                onIndexMemory = { title, content ->
                    vm.addMemory("SHORT", title, content, "KNOWLEDGE")
                },
                onSaveSkill = vm::saveSkill,
                onBack = ::popBack
            )
            "skills" -> SkillsScreen(
                skills = skills,
                onToggleSkill = vm::saveSkill,
                onDeleteSkill = vm::deleteSkill,
                onSaveSkill = vm::saveSkill,
                onBack = ::popBack
            )
            "re_lab" -> ReLabScreen(onBack = ::popBack)
            "asm_lab" -> AsmLabScreen(onBack = ::popBack)
            "maths_lab" -> MathsLabScreen(onBack = ::popBack)
            "black_box" -> BlackBoxScreen(
                snapshots = snapshots,
                gotchas = gotchas,
                onCapture = vm::captureSnapshot,
                onRollback = vm::rollbackSnapshot,
                onClearGotchas = vm::clearGotchas,
                onBack = ::popBack
            )
            "blueprint" -> BlueprintScreen(
                tasks = blueprintTasks,
                onSaveTask = vm::saveBlueprintTask,
                onDeleteTask = vm::deleteBlueprintTask,
                onBack = ::popBack
            )
            "scratch" -> ScratchScreen(
                settings = settings,
                onSaveScratch = vm::saveScratch,
                onPromoteToMemory = { text ->
                    vm.addMemory("SHORT", "Scratch Promotion", text.take(800), "SCRATCH")
                },
                onBack = ::popBack
            )
            "rag_mem" -> RagMemScreen(
                entries = memoryEntries,
                onAddMemory = vm::addMemory,
                onDeleteMemory = vm::deleteMemory,
                onConsolidate = vm::consolidateMemory,
                onBack = ::popBack
            )
            "plugins" -> PluginsScreen(
                telemetry = telemetry,
                gotchas = gotchas,
                settings = settings,
                onBack = ::popBack
            )
            "bot_studio" -> BotStudioScreen(
                bots = bots,
                skills = skills,
                settings = settings,
                repo = vm.repo,
                onSaveBot = vm::saveBot,
                onDeleteBot = vm::deleteBot,
                onBack = ::popBack
            )
            "vault" -> VaultScreen(
                entries = vaultEntries,
                onSaveKey = vm::saveVaultKey,
                onDeleteKey = vm::deleteVaultKey,
                onBack = ::popBack
            )
            "settings" -> SettingsScreen(
                settings = settings,
                onCreateTile = vm::createCustomTile,
                onResetTiles = vm::resetDashboardTiles,
                onCaptureSnapshot = vm::captureSnapshot,
                onBack = ::popBack
            )
            else -> LilithDashboard(
                tiles = tiles,
                telemetry = telemetry,
                settings = settings,
                avatarFile = vm.repo.avatarFile,
                onTileClick = { tile -> navigate(tile.route) },
                onCrestClick = { vm.toggleMinimizeToOrb() },
                onMoveTile = vm::moveTile,
                onCreateTile = vm::createCustomTile,
                onDeleteCustomTile = vm::deleteCustomTile
            )
        }

        AnimatedVisibility(
            visible = inAppOrbMinimized,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            InAppMinimizedOrbOverlay(
                telemetry = telemetry,
                avatarFile = vm.repo.avatarFile,
                onRestore = { vm.restoreFromInAppOrb() }
            )
        }

        AnimatedVisibility(
            visible = toastBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) {
            GlassCard(accentColor = NeonCyan) {
                Text(
                    text = toastBanner.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun InAppMinimizedOrbOverlay(
    telemetry: TelemetrySnapshot,
    avatarFile: File,
    onRestore: () -> Unit
) {
    var offsetX by remember { mutableFloatStateOf(40f) }
    var offsetY by remember { mutableFloatStateOf(260f) }
    val ringColor = when (telemetry.status) {
        OrbStatus.SPEAKING -> NeonGreen
        OrbStatus.WORKING -> NeonCyan
        OrbStatus.IDLE -> NeonRed
    }
    val avatarModel: Any = remember(telemetry.avatarVersion, avatarFile.exists()) {
        if (avatarFile.exists()) avatarFile else R.drawable.img_lilith_orb_clean
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack.copy(alpha = 0.88f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount.x
                        offsetY += dragAmount.y
                    }
                }
        ) {
            AsyncImage(
                model = avatarModel,
                contentDescription = "Floating orb — tap to restore LILITH workspace",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, ringColor, CircleShape)
                    .clickable(onClick = onRestore)
            )
            if (telemetry.status == OrbStatus.SPEAKING && !telemetry.ttsEnabled && telemetry.speechBubbleText.isNotBlank()) {
                GlassCard(
                    accentColor = NeonGreen,
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .widthIn(max = 220.dp)
                ) {
                    Text(
                        text = telemetry.speechBubbleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "ORB MINIMIZED · TAP ORB TO EXPAND",
                style = MaterialTheme.typography.labelSmall,
                color = ringColor
            )
            Text(
                text = "Grant System Overlay in ORB SKIN to float above other apps",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary.copy(alpha = 0.5f),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
