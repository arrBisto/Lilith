package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.provider.Settings
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.TelemetryState
import com.example.data.LilithSettings
import com.example.ui.dashboard.HexagonShape
import com.example.ui.theme.GlassCard
import com.example.ui.theme.ModuleHeader
import com.example.ui.theme.NeonButton
import com.example.ui.theme.NeonChip
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SectionLabel
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun OrbSkinScreen(
    settings: LilithSettings,
    avatarFile: File,
    onUpdateOrb: (String?, Float?, Float?) -> Unit,
    onSaved: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember {
        mutableStateOf<Bitmap?>(
            if (avatarFile.exists()) {
                BitmapFactory.decodeFile(avatarFile.absolutePath)
            } else {
                BitmapFactory.decodeResource(context.resources, R.drawable.img_lilith_orb_clean)
            }
        )
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                }
                if (bmp != null) {
                    withContext(Dispatchers.Main) {
                        sourceBitmap = bmp
                        scale = 1f
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            }
        }
    }

    val maskShape = if (settings.orbShape == "HEX") HexagonShape else CircleShape

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(
            title = "ORB SKIN",
            badge = "ORB",
            accentColor = NeonRed,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentColor = NeonRed, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionLabel("INTERACTIVE MASK CROPPER", NeonRed)
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .clip(maskShape)
                                .background(OledBlack)
                                .border(2.dp, NeonRed, maskShape)
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        scale = (scale * zoom).coerceIn(0.8f, 3.5f)
                                        offsetX += pan.x
                                        offsetY += pan.y
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            sourceBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Pinch and drag to crop avatar orb",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(
                                            scaleX = scale,
                                            scaleY = scale,
                                            translationX = offsetX,
                                            translationY = offsetY
                                        )
                                )
                            }
                        }
                        Text(
                            text = "Pinch to zoom · Drag to position inside mask",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeonChip(
                                label = "CIRCLE",
                                selected = settings.orbShape == "CIRCLE",
                                accentColor = NeonRed,
                                onClick = { onUpdateOrb("CIRCLE", null, null) },
                                modifier = Modifier.weight(1f)
                            )
                            NeonChip(
                                label = "HEXAGON",
                                selected = settings.orbShape == "HEX",
                                accentColor = NeonRed,
                                onClick = { onUpdateOrb("HEX", null, null) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeonButton(
                                text = "PICK IMAGE",
                                accentColor = NeonCyan,
                                onClick = {
                                    picker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                            NeonButton(
                                text = "SAVE ORB",
                                accentColor = NeonGreen,
                                onClick = {
                                    val bmp = sourceBitmap ?: return@NeonButton
                                    scope.launch(Dispatchers.IO) {
                                        val size = 512
                                        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                                        val canvas = Canvas(out)
                                        val path = Path().apply {
                                            if (settings.orbShape == "HEX") {
                                                val r = size / 2f
                                                for (i in 0..5) {
                                                    val a = Math.toRadians(60.0 * i - 30.0)
                                                    val x = (r + r * Math.cos(a)).toFloat()
                                                    val y = (r + r * Math.sin(a)).toFloat()
                                                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                                                }
                                                close()
                                            } else {
                                                addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW)
                                            }
                                        }
                                        canvas.clipPath(path)
                                        val fitScale = size.toFloat() / minOf(bmp.width, bmp.height).toFloat()
                                        val matrix = Matrix().apply {
                                            postTranslate(-bmp.width / 2f, -bmp.height / 2f)
                                            postScale(fitScale * scale, fitScale * scale)
                                            postTranslate(size / 2f + offsetX * 1.4f, size / 2f + offsetY * 1.4f)
                                        }
                                        canvas.drawBitmap(bmp, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                                        FileOutputStream(avatarFile).use {
                                            out.compress(Bitmap.CompressFormat.PNG, 95, it)
                                        }
                                        TelemetryState.bumpAvatarVersion()
                                        withContext(Dispatchers.Main) {
                                            onSaved("Saved cropped orb skin to internal storage.")
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        NeonButton(
                            text = "RESET DEFAULT LILITH",
                            accentColor = NeonRed,
                            onClick = {
                                if (avatarFile.exists()) avatarFile.delete()
                                sourceBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_lilith_orb_clean)
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                                TelemetryState.bumpAvatarVersion()
                                onSaved("Restored default LILITH brand emblem.")
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionLabel("GLOW & OVERLAY PERMISSION", NeonCyan)
                        Text("Glow Intensity: ${(settings.orbGlow * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Slider(
                            value = settings.orbGlow,
                            onValueChange = { onUpdateOrb(null, it, null) },
                            valueRange = 0.2f..1f,
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )
                        Text("Pulse Speed: ${"%.1f".format(settings.orbPulseSpeed)}x", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Slider(
                            value = settings.orbPulseSpeed,
                            onValueChange = { onUpdateOrb(null, null, it) },
                            valueRange = 0.4f..2.5f,
                            colors = SliderDefaults.colors(thumbColor = NeonGreen, activeTrackColor = NeonGreen)
                        )
                        val canOverlay = Settings.canDrawOverlays(context)
                        NeonButton(
                            text = if (canOverlay) "SYSTEM OVERLAY: GRANTED" else "GRANT SYSTEM OVERLAY",
                            accentColor = if (canOverlay) NeonGreen else NeonRed,
                            onClick = {
                                if (!canOverlay) {
                                    val i = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(i)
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
