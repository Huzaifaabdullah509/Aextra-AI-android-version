package com.example.system

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

data class AccessibilityNodeItem(
    val label: String,
    val viewId: String,
    val className: String,
    val boundsSummary: String = "",
    val enabled: Boolean = true,
    val clickable: Boolean,
    val editable: Boolean,
    val scrollable: Boolean,
    val redactedSensitive: Boolean = false
)

data class AccessibilitySnapshot(
    val connected: Boolean = false,
    val activePackage: String = "None",
    val visibleLabels: List<String> = emptyList(),
    val interactiveNodes: List<AccessibilityNodeItem> = emptyList(),
    val redactedFieldCount: Int = 0,
    val updatedAt: Long = 0L
)

/**
 * Thread-safe bridge between Android's opt-in SvAccessibilityService and SV AI UI/Automation.
 * - Redacts password/PIN/OTP fields so sensitive credentials never enter snapshots or logs.
 * - Enforces bounded recursion and supports explicit node lookup by text, viewId, edit, and scroll.
 */
object SvAccessibilityBridge {
    private val _snapshot = MutableStateFlow(AccessibilitySnapshot())
    val snapshot: StateFlow<AccessibilitySnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var serviceRef: WeakReference<SvAccessibilityService>? = null

    fun attach(service: SvAccessibilityService) {
        serviceRef = WeakReference(service)
        _snapshot.value = _snapshot.value.copy(connected = true, updatedAt = System.currentTimeMillis())
    }

    fun detach() {
        serviceRef = null
        _snapshot.value = AccessibilitySnapshot(connected = false)
    }

    fun updateScreen(
        pkg: String,
        labels: List<String>,
        nodes: List<AccessibilityNodeItem>,
        redactedCount: Int
    ) {
        _snapshot.value = AccessibilitySnapshot(
            connected = true,
            activePackage = pkg,
            visibleLabels = labels.take(24),
            interactiveNodes = nodes.take(30),
            redactedFieldCount = redactedCount,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun clearCapturedSnapshot() {
        _snapshot.value = _snapshot.value.copy(
            visibleLabels = emptyList(),
            interactiveNodes = emptyList(),
            redactedFieldCount = 0,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun refreshNow(): Boolean {
        val svc = serviceRef?.get() ?: return false
        svc.captureCurrentWindow()
        return true
    }

    fun performBack(): Boolean = serviceRef?.get()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK) == true
    fun performHome(): Boolean = serviceRef?.get()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME) == true
    fun performRecents(): Boolean = serviceRef?.get()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS) == true
    fun performNotifications(): Boolean = serviceRef?.get()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS) == true

    fun clickNodeByText(targetText: String): Boolean {
        val query = targetText.trim()
        if (query.isEmpty()) return false
        val svc = serviceRef?.get() ?: return false
        val root = svc.rootInActiveWindow ?: return false
        val matches = root.findAccessibilityNodeInfosByText(query).orEmpty()
        for (node in matches) {
            if (clickRecursiveUp(node)) return true
        }
        return false
    }

    fun clickNodeByViewId(viewIdOrSuffix: String): Boolean {
        val query = viewIdOrSuffix.trim().lowercase()
        if (query.isEmpty()) return false
        val svc = serviceRef?.get() ?: return false
        val root = svc.rootInActiveWindow ?: return false
        val target = findNodeByViewId(root, query, depth = 0) ?: return false
        return clickRecursiveUp(target)
    }

    fun inputTextIntoNode(targetHintOrId: String, textToSet: String): Boolean {
        val svc = serviceRef?.get() ?: return false
        val root = svc.rootInActiveWindow ?: return false
        val target = findEditableNode(root, targetHintOrId.trim().lowercase(), depth = 0) ?: return false
        if (target.isPassword) return false // Never programmatically overwrite password fields
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, textToSet)
        }
        return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun scrollWindow(forward: Boolean): Boolean {
        val svc = serviceRef?.get() ?: return false
        val root = svc.rootInActiveWindow ?: return false
        val scrollable = findScrollableNode(root, depth = 0) ?: return false
        val action = if (forward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        return scrollable.performAction(action)
    }

    private fun findNodeByViewId(node: AccessibilityNodeInfo?, query: String, depth: Int): AccessibilityNodeInfo? {
        if (node == null || depth > 24) return null
        val id = node.viewIdResourceName.orEmpty().lowercase()
        if (id.isNotEmpty() && (id == query || id.endsWith("/$query") || query in id)) {
            return node
        }
        for (i in 0 until node.childCount) {
            val hit = findNodeByViewId(node.getChild(i), query, depth + 1)
            if (hit != null) return hit
        }
        return null
    }

    private fun findEditableNode(node: AccessibilityNodeInfo?, query: String, depth: Int): AccessibilityNodeInfo? {
        if (node == null || depth > 24) return null
        if (node.isEditable && node.isEnabled) {
            val hint = nodeHintText(node).lowercase()
            val text = if (node.isPassword) "" else node.text?.toString().orEmpty().lowercase()
            val id = node.viewIdResourceName.orEmpty().lowercase()
            if (query.isEmpty() || query in hint || query in text || query in id) {
                return node
            }
        }
        for (i in 0 until node.childCount) {
            val hit = findEditableNode(node.getChild(i), query, depth + 1)
            if (hit != null) return hit
        }
        return null
    }

    private fun findScrollableNode(node: AccessibilityNodeInfo?, depth: Int): AccessibilityNodeInfo? {
        if (node == null || depth > 24) return null
        if (node.isScrollable && node.isEnabled) return node
        for (i in 0 until node.childCount) {
            val hit = findScrollableNode(node.getChild(i), depth + 1)
            if (hit != null) return hit
        }
        return null
    }

    private fun clickRecursiveUp(node: AccessibilityNodeInfo?): Boolean {
        var cur = node
        var hops = 0
        while (cur != null && hops < 6) {
            if (cur.isClickable && cur.isEnabled) {
                return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            cur = cur.parent
            hops++
        }
        return false
    }

    internal fun nodeHintText(node: AccessibilityNodeInfo): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) node.hintText?.toString().orEmpty() else ""
}

class SvAccessibilityService : AccessibilityService() {

    private val sensitiveFieldKeywords = listOf("password", "passcode", "pin", "otp", "cvv", "secret", "token")

    override fun onServiceConnected() {
        super.onServiceConnected()
        SvAccessibilityBridge.attach(this)
        captureCurrentWindow()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        captureCurrentWindow(event?.packageName?.toString())
    }

    fun captureCurrentWindow(eventPkg: String? = null) {
        val root = rootInActiveWindow ?: return
        val pkg = eventPkg ?: root.packageName?.toString() ?: "unknown"
        val labels = mutableListOf<String>()
        val nodes = mutableListOf<AccessibilityNodeItem>()
        val redacted = intArrayOf(0)
        collectTree(root, labels, nodes, redacted, depth = 0, maxLabels = 24, maxNodes = 30)
        SvAccessibilityBridge.updateScreen(pkg, labels, nodes, redacted[0])
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        SvAccessibilityBridge.detach()
        super.onDestroy()
    }

    private fun collectTree(
        node: AccessibilityNodeInfo?,
        labels: MutableList<String>,
        nodes: MutableList<AccessibilityNodeItem>,
        redactedCounter: IntArray,
        depth: Int,
        maxLabels: Int,
        maxNodes: Int
    ) {
        if (node == null || depth > 28 || (labels.size >= maxLabels && nodes.size >= maxNodes)) return

        val viewIdShort = node.viewIdResourceName?.substringAfterLast('/').orEmpty()
        val hintTextValue = SvAccessibilityBridge.nodeHintText(node).trim()
        val lowerMeta = "${viewIdShort.lowercase()} ${hintTextValue.lowercase()}"
        val isSensitive = node.isPassword || sensitiveFieldKeywords.any { it in lowerMeta }

        val txt = if (isSensitive) {
            redactedCounter[0]++
            null
        } else {
            node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                ?: node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                ?: hintTextValue.takeIf { it.isNotEmpty() }
        }

        if (txt != null && txt !in labels && labels.size < maxLabels) {
            labels.add(txt.take(60))
        }

        if ((node.isClickable || node.isEditable || node.isScrollable) && nodes.size < maxNodes) {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            nodes.add(
                AccessibilityNodeItem(
                    label = if (isSensitive) "[REDACTED_SENSITIVE_FIELD]" else txt?.take(50) ?: viewIdShort.ifEmpty { "Control" },
                    viewId = viewIdShort,
                    className = node.className?.toString()?.substringAfterLast('.') ?: "View",
                    boundsSummary = "[${rect.left},${rect.top}..${rect.right},${rect.bottom}]",
                    enabled = node.isEnabled,
                    clickable = node.isClickable,
                    editable = node.isEditable,
                    scrollable = node.isScrollable,
                    redactedSensitive = isSensitive
                )
            )
        }

        for (i in 0 until node.childCount) {
            if (labels.size >= maxLabels && nodes.size >= maxNodes) break
            collectTree(node.getChild(i), labels, nodes, redactedCounter, depth + 1, maxLabels, maxNodes)
        }
    }
}
