package com.example.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.OrbStatus
import com.example.core.TelemetrySnapshot
import com.example.data.LilithSettings
import com.example.data.TileEntity
import com.example.ui.AvailableTileIcons
import com.example.ui.theme.GlassCard
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonPaletteHexes
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonRed
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OledBlack
import com.example.ui.theme.StatusBadge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.NeonChip
import com.example.ui.theme.NeonTextField
import com.example.ui.theme.neonColorForHex
import com.example.ui.tileIconForName
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val HexagonShape: Shape = GenericShape { size, _ ->
    val r = size.minDimension / 2f
    val cx = size.width / 2f
    val cy = size.height / 2f
    for (i in 0..5) {
        val angle = (60.0 * i - 30.0) * PI / 180.0
        val x = (cx + r * cos(angle)).toFloat()
        val y = (cy + r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@Composable
fun LilithDashboard(
    tiles: List<TileEntity>,
    telemetry: TelemetrySnapshot,
    settings: LilithSettings,
    avatarFile: File,
    onTileClick: (TileEntity) -> Unit,
    onCrestClick: () -> Unit,
    onMoveTile: (Int, Int) -> Unit,
    onCreateTile: (String, String, String, String, String) -> Unit,
    onDeleteCustomTile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var reorderMode by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val statusColor = when (telemetry.status) {
        OrbStatus.SPEAKING -> NeonGreen
        OrbStatus.WORKING -> NeonCyan
        OrbStatus.IDLE -> NeonRed
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(statusColor.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width / 2f, 240f),
                    radius = size.width * 0.85f
                ),
                center = Offset(size.width / 2f, 240f),
                radius = size.width * 0.85f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonPurple.copy(alpha = 0.06f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.8f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.8f),
                radius = size.width * 0.65f
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Telemetry Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(statusColor, CircleShape)
                    )
                    Text(
                        text = "LILITH // BRAIN.LOCAL",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianGlass)
                        .border(0.8.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = telemetry.formatBarText(),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("lilith_tile_grid"),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(span = { GridItemSpan(3) }) {
                    AvatarCrestHeader(
                        statusColor = statusColor,
                        telemetry = telemetry,
                        settings = settings,
                        avatarFile = avatarFile,
                        reorderMode = reorderMode,
                        onToggleReorder = { reorderMode = !reorderMode },
                        onOpenCreateTile = { showCreateDialog = true },
                        onCrestClick = onCrestClick
                    )
                }

                itemsIndexed(tiles, key = { _, tile -> tile.id }) { index, tile ->
                    LilithTileCard(
                        tile = tile,
                        reorderMode = reorderMode,
                        canMoveLeft = index > 0,
                        canMoveRight = index < tiles.lastIndex,
                        onMoveLeft = { onMoveTile(index, index - 1) },
                        onMoveRight = { onMoveTile(index, index + 1) },
                        onDelete = { onDeleteCustomTile(tile.id) },
                        onClick = { onTileClick(tile) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTileDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, badge, route, accentHex, icon ->
                onCreateTile(title, badge, route, accentHex, icon)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun AvatarCrestHeader(
    statusColor: Color,
    telemetry: TelemetrySnapshot,
    settings: LilithSettings,
    avatarFile: File,
    reorderMode: Boolean,
    onToggleReorder: () -> Unit,
    onOpenCreateTile: () -> Unit,
    onCrestClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "orb_pulse")
    val pulseDuration = (1100 / settings.orbPulseSpeed.coerceAtLeast(0.4f)).toInt()
    val pulseScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(pulseDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = if (telemetry.status == OrbStatus.IDLE) 0.55f else 0.35f,
        targetValue = if (telemetry.status == OrbStatus.IDLE) 0.72f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                if (telemetry.status == OrbStatus.SPEAKING) 420 else pulseDuration,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    val avatarShape = if (settings.orbShape == "HEX") HexagonShape else CircleShape
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_lilith_orb_clean)
    } else {
        null
    }
    val modelSource: Any = remember(telemetry.avatarVersion, avatarFile.exists()) {
        if (avatarFile.exists()) avatarFile else R.drawable.img_lilith_orb_clean
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(144.dp)
                .testTag("avatar_crest_orb")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, color = statusColor),
                    onClick = onCrestClick
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(
                    color = statusColor.copy(alpha = glowAlpha * 0.25f * settings.orbGlow),
                    radius = r * (0.95f * pulseScale)
                )
                drawCircle(
                    color = statusColor.copy(alpha = glowAlpha * 0.85f),
                    radius = r * 0.82f,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
            AsyncImage(
                model = modelSource,
                contentDescription = "LILITH crest — tap to minimize into floating orb",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(110.dp)
                    .clip(avatarShape)
                    .border(1.5.dp, statusColor.copy(alpha = 0.9f), avatarShape)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "TAP CREST → FLOAT ORB · ${telemetry.activeFiber}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )

        AnimatedVisibility(
            visible = telemetry.status == OrbStatus.SPEAKING && !telemetry.ttsEnabled && telemetry.speechBubbleText.isNotBlank()
        ) {
            GlassCard(
                accentColor = NeonGreen,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 8.dp, end = 8.dp)
            ) {
                Text(
                    text = telemetry.speechBubbleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MODULES // NEON GLASS GRID",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = onToggleReorder,
                    modifier = Modifier.testTag("toggle_reorder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Toggle tile reorder mode",
                        tint = if (reorderMode) NeonGreen else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onOpenCreateTile,
                    modifier = Modifier.testTag("create_tile_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create dynamic neon tile",
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LilithTileCard(
    tile: TileEntity,
    reorderMode: Boolean,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    val accent = neonColorForHex(tile.accentHex)
    GlassCard(
        accentColor = accent,
        cornerRadius = 14.dp,
        borderWidth = 1.4.dp,
        glowAlpha = 0.25f,
        onClick = if (reorderMode) null else onClick,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.90f)
            .testTag("tile_${tile.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                StatusBadge(text = tile.badge, accentColor = accent)
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = tileIconForName(tile.iconName),
                    contentDescription = tile.title,
                    tint = accent,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    ),
                    color = TextPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (reorderMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (canMoveLeft) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Move tile left",
                            tint = accent,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { onMoveLeft() }
                        )
                    }
                    if (tile.isCustom) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete custom tile",
                            tint = NeonRed,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onDelete() }
                        )
                    }
                    if (canMoveRight) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowForward,
                            contentDescription = "Move tile right",
                            tint = accent,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { onMoveRight() }
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun CreateTileDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var badge by remember { mutableStateOf("CUSTOM") }
    var targetRoute by remember { mutableStateOf("chat") }
    var selectedHex by remember { mutableStateOf(NeonPaletteHexes.first()) }
    var selectedIcon by remember { mutableStateOf(AvailableTileIcons.first()) }

    val routeOptions = listOf("chat", "ide", "sandbox", "browser", "bot_studio", "maths_lab", "asm_lab", "re_lab", "vault")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceHigh,
        title = {
            Text(
                text = "CREATE DYNAMIC TILE",
                style = MaterialTheme.typography.titleMedium,
                color = NeonCyan
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "TILE TITLE",
                    accentColor = NeonCyan,
                    testTag = "custom_tile_title"
                )
                NeonTextField(
                    value = badge,
                    onValueChange = { badge = it },
                    label = "BADGE TEXT",
                    accentColor = NeonGreen
                )
                Text("TARGET MODULE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    routeOptions.take(3).forEach { r ->
                        NeonChip(
                            label = r.uppercase(),
                            selected = targetRoute == r,
                            accentColor = NeonCyan,
                            onClick = { targetRoute = r },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    routeOptions.drop(3).take(3).forEach { r ->
                        NeonChip(
                            label = r.uppercase(),
                            selected = targetRoute == r,
                            accentColor = NeonCyan,
                            onClick = { targetRoute = r },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text("NEON BORDER", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonPaletteHexes.forEach { hex ->
                        val c = neonColorForHex(hex)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selectedHex == hex) 2.5.dp else 0.dp,
                                    color = if (selectedHex == hex) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedHex = hex }
                        )
                    }
                }
                Text("ICON", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AvailableTileIcons.take(6).forEach { icon ->
                        IconButton(onClick = { selectedIcon = icon }) {
                            Icon(
                                imageVector = tileIconForName(icon),
                                contentDescription = icon,
                                tint = if (selectedIcon == icon) neonColorForHex(selectedHex) else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onCreate(title, badge, targetRoute, selectedHex, selectedIcon)
                    }
                },
                modifier = Modifier.testTag("confirm_create_tile")
            ) {
                Text("CREATE", color = NeonGreen)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = TextSecondary)
            }
        }
    )
}
