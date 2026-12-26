package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.AsmEngine
import com.example.core.AsmLineResult
import com.example.core.AsmVmState
import com.example.core.BinaryInspector
import com.example.core.BinaryReport
import com.example.core.MathsEngine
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

@Composable
fun ReLabScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var report by remember { mutableStateOf<BinaryReport?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            var name = uri.lastPathSegment ?: "binary"
            var size = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nameIdx >= 0) name = c.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) size = c.getLong(sizeIdx)
                }
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(4096)
                val read = stream.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            } ?: ByteArray(0)
            report = BinaryInspector.inspect(name, bytes, if (size > 0) size else bytes.size.toLong())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "RE LAB", badge = "REA", accentColor = NeonRed, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(accentColor = NeonRed, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionLabel("STATIC BINARY INSPECTOR (ELF / APK / GGUF / PE)", NeonRed)
                        Text(
                            text = "Select any binary via SAF to parse headers, architecture, endianness, entry point, and first 256 bytes hex dump.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        NeonButton(
                            text = "OPEN BINARY FILE",
                            accentColor = NeonRed,
                            onClick = { picker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            report?.let { r ->
                item {
                    GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(r.fileName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                StatusBadge(r.format, NeonCyan)
                            }
                            Text("Arch: ${r.arch} · ${r.endian}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("Size: ${r.sizeBytes} bytes · Entry: ${r.entryPointHex} · Sections/Tensors: ${r.sectionCount}", style = MaterialTheme.typography.labelSmall, color = NeonGreen)
                            r.notes.forEach { note ->
                                Text("• $note", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
                item {
                    GlassCard(accentColor = NeonAmber, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionLabel("HEX DUMP (FIRST 256 BYTES)", NeonAmber)
                            Text(
                                text = r.hexDump,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AsmLabScreen(onBack: () -> Unit) {
    var source by remember {
        mutableStateOf("MOV X0, #12\nMOV X1, #30\nADD X0, X0, X1\nMUL X2, X0, #2\nRET")
    }
    var encoded by remember { mutableStateOf<List<AsmLineResult>>(emptyList()) }
    var vmState by remember { mutableStateOf<AsmVmState?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "ASM LAB", badge = "0x7F", accentColor = NeonAmber, onBack = onBack)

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
                        SectionLabel("ARM64 ASSEMBLER & REGISTER VM", NeonAmber)
                        NeonTextField(
                            value = source,
                            onValueChange = { source = it },
                            label = "ARM64 OPS (MOV, ADD, SUB, MUL, NOP, BRK, SVC, RET)",
                            accentColor = NeonAmber,
                            singleLine = false,
                            minLines = 5,
                            maxLines = 10,
                            mono = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeonButton(
                                text = "ASSEMBLE",
                                accentColor = NeonCyan,
                                onClick = { encoded = AsmEngine.assemble(source) },
                                modifier = Modifier.weight(1f)
                            )
                            NeonButton(
                                text = "EMULATE",
                                accentColor = NeonGreen,
                                onClick = {
                                    encoded = AsmEngine.assemble(source)
                                    vmState = AsmEngine.emulate(source)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (encoded.isNotEmpty()) {
                item {
                    GlassCard(accentColor = NeonCyan, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SectionLabel("LITTLE-ENDIAN OPCODES", NeonCyan)
                            encoded.forEachIndexed { idx, line ->
                                Text(
                                    text = "0x%04X  %-12s  %s%s".format(
                                        idx * 4,
                                        line.hexLe,
                                        line.source,
                                        if (line.error != null) "  [ERR: ${line.error}]" else ""
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (line.error == null) TextPrimary else NeonRed
                                )
                            }
                        }
                    }
                }
            }

            vmState?.let { vm ->
                item {
                    GlassCard(
                        accentColor = if (vm.verifiedDone) NeonGreen else NeonRed,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionLabel("SANDBOX RESULT", if (vm.verifiedDone) NeonGreen else NeonRed)
                                StatusBadge(
                                    text = if (vm.verifiedDone) "VERIFIED_DONE" else "FAULT",
                                    accentColor = if (vm.verifiedDone) NeonGreen else NeonRed
                                )
                            }
                            Text(
                                text = "PC=0x%04X · ${vm.flags} · insns=${vm.executedInsns}/${AsmEngine.MAX_INSNS}".format(vm.pc),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = vm.registers.mapIndexed { i, v -> "X$i=$v (0x%X)".format(v) }.joinToString("  "),
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonGreen
                            )
                            Text(
                                text = vm.trace.joinToString("\n"),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(OledBlack)
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MathsLabScreen(onBack: () -> Unit) {
    var mode by remember { mutableStateOf("CALC") }
    var expr by remember { mutableStateOf("x^2 + 3*sin(x)") }
    var paramX by remember { mutableStateOf("1.5") }
    var paramB by remember { mutableStateOf("3.0") }
    var output by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
    ) {
        ModuleHeader(title = "MATHS LAB", badge = "SOLVER", accentColor = NeonSky, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CALC", "QUAD", "ORBIT", "UNITS").forEach { m ->
                        NeonChip(
                            label = m,
                            selected = mode == m,
                            accentColor = NeonSky,
                            onClick = {
                                mode = m
                                output = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                GlassCard(accentColor = NeonSky, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (mode) {
                            "CALC" -> {
                                NeonTextField(value = expr, onValueChange = { expr = it }, label = "f(x)", accentColor = NeonSky, mono = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NeonTextField(value = paramX, onValueChange = { paramX = it }, label = "x / a", accentColor = NeonCyan, modifier = Modifier.weight(1f), mono = true)
                                    NeonTextField(value = paramB, onValueChange = { paramB = it }, label = "b (upper)", accentColor = NeonCyan, modifier = Modifier.weight(1f), mono = true)
                                }
                                NeonButton(
                                    text = "EVAL / DIFF / INTEGRATE",
                                    accentColor = NeonGreen,
                                    onClick = {
                                        val a = paramX.toDoubleOrNull() ?: 0.0
                                        val b = paramB.toDoubleOrNull() ?: 1.0
                                        output = runCatching {
                                            val fx = MathsEngine.eval(expr, a)
                                            val dfx = MathsEngine.differentiate(expr, a)
                                            val integral = MathsEngine.integrateSimpson(expr, a, b)
                                            "f($a) = ${MathsEngine.format(fx)}\nf'($a) = ${MathsEngine.format(dfx)}\n∫[$a,$b] f(x)dx ≈ ${MathsEngine.format(integral)}"
                                        }.getOrElse { "Syntax error: ${it.message}" }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            "QUAD" -> {
                                var qa by remember { mutableStateOf("1") }
                                var qb by remember { mutableStateOf("-5") }
                                var qc by remember { mutableStateOf("6") }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NeonTextField(value = qa, onValueChange = { qa = it }, label = "a", accentColor = NeonSky, modifier = Modifier.weight(1f), mono = true)
                                    NeonTextField(value = qb, onValueChange = { qb = it }, label = "b", accentColor = NeonSky, modifier = Modifier.weight(1f), mono = true)
                                    NeonTextField(value = qc, onValueChange = { qc = it }, label = "c", accentColor = NeonSky, modifier = Modifier.weight(1f), mono = true)
                                }
                                NeonButton(
                                    text = "SOLVE ax² + bx + c = 0",
                                    accentColor = NeonGreen,
                                    onClick = {
                                        output = MathsEngine.solveQuadratic(
                                            qa.toDoubleOrNull() ?: 1.0,
                                            qb.toDoubleOrNull() ?: 0.0,
                                            qc.toDoubleOrNull() ?: 0.0
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            "ORBIT" -> {
                                var mass by remember { mutableStateOf("5.972e24") }
                                var radius by remember { mutableStateOf("6.371e6") }
                                NeonTextField(value = mass, onValueChange = { mass = it }, label = "MASS (kg, Earth=5.972e24)", accentColor = NeonSky, mono = true)
                                NeonTextField(value = radius, onValueChange = { radius = it }, label = "RADIUS (m, Earth=6.371e6)", accentColor = NeonSky, mono = true)
                                NeonButton(
                                    text = "COMPUTE ESCAPE & CIRCULAR VELOCITY",
                                    accentColor = NeonGreen,
                                    onClick = {
                                        val m = mass.toDoubleOrNull() ?: 5.972e24
                                        val r = radius.toDoubleOrNull() ?: 6.371e6
                                        val ve = MathsEngine.escapeVelocity(m, r)
                                        val vc = MathsEngine.orbitalVelocity(m, r, r)
                                        output = "Escape v_e = ${MathsEngine.format(ve)} m/s (${MathsEngine.format(ve / 1000.0)} km/s)\nCircular v_c = ${MathsEngine.format(vc)} m/s (${MathsEngine.format(vc / 1000.0)} km/s)"
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            "UNITS" -> {
                                var v by remember { mutableStateOf("1") }
                                var fUnit by remember { mutableStateOf("AU") }
                                var tUnit by remember { mutableStateOf("km") }
                                NeonTextField(value = v, onValueChange = { v = it }, label = "VALUE", accentColor = NeonSky, mono = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NeonTextField(value = fUnit, onValueChange = { fUnit = it }, label = "FROM (m/km/cm/mi/ft/AU)", accentColor = NeonCyan, modifier = Modifier.weight(1f))
                                    NeonTextField(value = tUnit, onValueChange = { tUnit = it }, label = "TO", accentColor = NeonCyan, modifier = Modifier.weight(1f))
                                }
                                NeonButton(
                                    text = "CONVERT",
                                    accentColor = NeonGreen,
                                    onClick = {
                                        output = MathsEngine.convertUnit(v.toDoubleOrNull() ?: 0.0, fUnit.trim(), tUnit.trim())
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (output.isNotBlank()) {
                            Text(
                                text = output,
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonGreen,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OledBlack)
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
