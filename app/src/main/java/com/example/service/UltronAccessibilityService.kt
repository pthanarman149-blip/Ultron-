package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UltronAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
        super.onDestroy()
    }

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
    fun performRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun openNotifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
    fun openQuickSettings(): Boolean = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
    fun openPowerDialogAction(): Boolean = performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)

    fun splitScreenAction(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
        } else {
            false
        }
    }

    fun takeScreenshotAction(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }
    }

    fun lockScreenAction(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    fun powerMenuAndSelect(keywords: List<String>): Boolean {
        val opened = performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
        if (!opened) return false
        mainHandler.postDelayed({
            for (keyword in keywords) {
                if (tapByText(keyword)) break
            }
        }, 700L)
        return true
    }

    fun scrollScreen(forward: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val scrollable = findFirstScrollable(root)
        if (scrollable != null) {
            val action = if (forward) {
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
            } else {
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            }
            if (scrollable.performAction(action)) return true
        }
        return swipeDirection(if (forward) "up" else "down")
    }

    fun swipeDirection(direction: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return false
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels.toFloat().coerceAtLeast(400f)
        val h = metrics.heightPixels.toFloat().coerceAtLeast(600f)
        val path = Path()
        when (direction.lowercase()) {
            "left" -> {
                path.moveTo(w * 0.82f, h * 0.5f)
                path.lineTo(w * 0.18f, h * 0.5f)
            }
            "right" -> {
                path.moveTo(w * 0.18f, h * 0.5f)
                path.lineTo(w * 0.82f, h * 0.5f)
            }
            "up" -> {
                path.moveTo(w * 0.5f, h * 0.72f)
                path.lineTo(w * 0.5f, h * 0.28f)
            }
            else -> {
                path.moveTo(w * 0.5f, h * 0.28f)
                path.lineTo(w * 0.5f, h * 0.72f)
            }
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 260L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    fun tapByText(targetText: String): Boolean {
        return performNodeActionByText(targetText, AccessibilityNodeInfo.ACTION_CLICK)
    }

    fun longPressByText(targetText: String): Boolean {
        return performNodeActionByText(targetText, AccessibilityNodeInfo.ACTION_LONG_CLICK)
    }

    private fun performNodeActionByText(targetText: String, nodeAction: Int): Boolean {
        val query = targetText.trim()
        if (query.isBlank()) return false

        val roots = getAllWindowRoots()
        for (root in roots) {
            val directMatches = root.findAccessibilityNodeInfosByText(query)
            for (node in directMatches) {
                if (performOnClickableAncestor(node, nodeAction)) return true
            }
            val fuzzyMatch = findNodeByTextOrDesc(root, query)
            if (fuzzyMatch != null && performOnClickableAncestor(fuzzyMatch, nodeAction)) {
                return true
            }
        }
        return false
    }

    private fun performOnClickableAncestor(start: AccessibilityNodeInfo, nodeAction: Int): Boolean {
        var current: AccessibilityNodeInfo? = start
        while (current != null) {
            val isTargetActionable = if (nodeAction == AccessibilityNodeInfo.ACTION_LONG_CLICK) {
                current.isLongClickable || current.isClickable
            } else {
                current.isClickable
            }
            if (isTargetActionable) {
                if (current.performAction(nodeAction)) return true
            }
            current = current.parent
        }
        return false
    }

    private fun getAllWindowRoots(): List<AccessibilityNodeInfo> {
        val roots = mutableListOf<AccessibilityNodeInfo>()
        rootInActiveWindow?.let { roots.add(it) }
        try {
            windows?.forEach { win ->
                win.root?.let { root ->
                    if (roots.none { it == root }) roots.add(root)
                }
            }
        } catch (_: Exception) {
        }
        return roots
    }

    private fun findNodeByTextOrDesc(
        node: AccessibilityNodeInfo,
        query: String
    ): AccessibilityNodeInfo? {
        val text = node.text?.toString().orEmpty()
        val desc = node.contentDescription?.toString().orEmpty()
        if (text.contains(query, ignoreCase = true) || desc.contains(query, ignoreCase = true)) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findNodeByTextOrDesc(child, query)
            if (found != null) return found
        }
        return null
    }

    fun typeIntoFocusedField(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstEditable(root)
            ?: return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun readScreenSummary(maxItems: Int = 18): String {
        val root = rootInActiveWindow ?: return "No active screen content available."
        val collected = LinkedHashSet<String>()
        collectReadableText(root, collected, maxItems)
        return if (collected.isEmpty()) {
            "No readable text elements detected on the current screen."
        } else {
            collected.joinToString(" • ")
        }
    }

    private fun findFirstScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findFirstScrollable(child)
            if (found != null) return found
        }
        return null
    }

    private fun findFirstEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findFirstEditable(child)
            if (found != null) return found
        }
        return null
    }

    private fun collectReadableText(
        node: AccessibilityNodeInfo,
        out: MutableSet<String>,
        limit: Int
    ) {
        if (out.size >= limit) return
        val label = (node.text ?: node.contentDescription)?.toString()?.trim().orEmpty()
        if (label.length in 2..120) {
            out.add(label)
        }
        for (i in 0 until node.childCount) {
            if (out.size >= limit) break
            val child = node.getChild(i) ?: continue
            collectReadableText(child, out, limit)
        }
    }

    companion object {
        @Volatile
        var instance: UltronAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
