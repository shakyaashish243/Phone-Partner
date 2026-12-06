package com.example.partner

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class PartnerAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile var instance: PartnerAccessibilityService? = null
    }

    private var nodes: List<AccessibilityNodeInfo> = emptyList()

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: android.content.Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun dump(): String {
        val root = rootInActiveWindow ?: return "(screen nahi dikh rahi)"
        val list = mutableListOf<AccessibilityNodeInfo>()
        val sb = StringBuilder()
        fun walk(n: AccessibilityNodeInfo) {
            if (list.size >= 150) return
            val t = (n.text ?: n.contentDescription)?.toString()
            if (!t.isNullOrBlank() || n.isClickable || n.isEditable) {
                sb.append("[").append(list.size).append("] ").append(t ?: "")
                if (n.isClickable) sb.append(" (tap)")
                if (n.isEditable) sb.append(" (input)")
                sb.append("\n")
                list.add(n)
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { walk(it) }
        }
        walk(root)
        nodes = list
        return sb.toString().take(6000)
    }

    fun click(i: Int): String {
        var n = nodes.getOrNull(i) ?: return "invalid element"
        while (!n.isClickable) n = n.parent ?: return "not clickable"
        return if (n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) "clicked" else "click failed"
    }

    fun type(i: Int, text: String): String {
        val n = nodes.getOrNull(i) ?: return "invalid element"
        n.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val b = Bundle()
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        return if (n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b)) "typed" else "type failed"
    }

    fun scroll(): String {
        val root = rootInActiveWindow ?: return "no screen"
        fun find(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
            if (n.isScrollable) return n
            for (i in 0 until n.childCount) n.getChild(i)?.let { c -> find(c)?.let { return it } }
            return null
        }
        val s = find(root) ?: return "nothing to scroll"
        return if (s.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) "scrolled" else "scroll failed"
    }
}
