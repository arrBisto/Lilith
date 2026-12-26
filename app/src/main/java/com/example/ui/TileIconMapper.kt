package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schema
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.ui.graphics.vector.ImageVector

fun tileIconForName(name: String): ImageVector =
    when (name.lowercase()) {
        "chat" -> Icons.AutoMirrored.Rounded.Chat
        "mic" -> Icons.Rounded.Mic
        "memory" -> Icons.Rounded.Memory
        "cloud" -> Icons.Rounded.Cloud
        "blur" -> Icons.Rounded.BlurOn
        "code" -> Icons.Rounded.Code
        "terminal" -> Icons.Rounded.Terminal
        "public" -> Icons.Rounded.Public
        "psychology" -> Icons.Rounded.Psychology
        "auto_awesome" -> Icons.Rounded.AutoAwesome
        "bug_report" -> Icons.Rounded.BugReport
        "developer_board" -> Icons.Rounded.DeveloperBoard
        "functions" -> Icons.Rounded.Functions
        "shield" -> Icons.Rounded.Shield
        "schema" -> Icons.Rounded.Schema
        "layers" -> Icons.Rounded.Layers
        "hub" -> Icons.Rounded.Hub
        "extension" -> Icons.Rounded.Extension
        "smart_toy" -> Icons.Rounded.SmartToy
        "lock" -> Icons.Rounded.Lock
        "settings" -> Icons.Rounded.Settings
        else -> Icons.Rounded.AutoAwesome
    }

val AvailableTileIcons = listOf(
    "auto_awesome", "chat", "code", "terminal", "shield",
    "memory", "cloud", "public", "psychology", "smart_toy",
    "lock", "functions", "bug_report", "developer_board", "hub"
)
