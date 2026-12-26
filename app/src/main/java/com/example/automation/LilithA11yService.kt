package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class A11yTelemetry(
    val connected: Boolean = false,
    val lastPackage: String = "",
    val lastNodesCount: Int = 0,
    val lastGestureMs: Long = 0L
)

class LilithA11yService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _telemetry.value = _telemetry.value.copy(connected = true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString().orEmpty()
        val count = rootInActiveWindow?.let { countNodes(it, 0, 200) } ?: 0
        _telemetry.value = _telemetry.value.copy(
            connected = true,
            lastPackage = pkg,
            lastNodesCount = count
        )
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        _telemetry.value = _telemetry.value.copy(connected = false)
        super.onDestroy()
    }

    private fun countNodes(node: AccessibilityNodeInfo, acc: Int, limit: Int): Int {
        if (acc >= limit) return acc
        var total = acc + 1
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            total = countNodes(child, total, limit)
            if (total >= limit) break
        }
        return total
    }

    fun dispatchTap(x: Float, y: Float, durationMs: Long = 45L): Boolean {
        val start = System.currentTimeMillis()
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val ok = dispatchGesture(gesture, null, null)
        _telemetry.value = _telemetry.value.copy(lastGestureMs = System.currentTimeMillis() - start)
        return ok
    }

    companion object {
        @Volatile
        var instance: LilithA11yService? = null
            private set

        private val _telemetry = MutableStateFlow(A11yTelemetry())
        val telemetry: StateFlow<A11yTelemetry> = _telemetry.asStateFlow()
    }
}
