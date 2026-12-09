package tw.local.callassist

import android.accessibilityservice.AccessibilityService
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

class LineService : AccessibilityService() {
    private val phoneAudio by lazy { getSystemService(AudioManager::class.java) }
    private val handler = Handler(Looper.getMainLooper())
    private var acted = false
    private var confirmed = false
    private var menuOpenedAt: Long? = null
    private var lastMode = AudioManager.MODE_NORMAL
    private val inspect = Runnable { checkWindow() }
    private val modeListener = AudioManager.OnModeChangedListener { mode ->
        if (mode != lastMode) resetCall()
        lastMode = mode
        schedule()
    }

    override fun onServiceConnected() {
        phoneAudio.addOnModeChangedListener(mainExecutor, modeListener)
        schedule()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.packageName?.toString() in packages) schedule()
    }

    private fun schedule() {
        if (!handler.hasCallbacks(inspect)) handler.postDelayed(inspect, 160)
    }

    private fun checkWindow() {
        val mode = phoneAudio.mode
        if (mode != AudioManager.MODE_IN_COMMUNICATION && mode != AudioManager.MODE_IN_CALL) {
            resetCall()
            return
        }
        if (confirmed) return
        val root = rootInActiveWindow ?: return
        val app = root.packageName?.toString() ?: return
        if (app !in packages) return
        val isLine = app == LINE
        if (!isLine && getSharedPreferences("status", MODE_PRIVATE).getBoolean("samsungNative", false)) return
        if (isLine && mode != AudioManager.MODE_IN_COMMUNICATION) return
        if (!isLine && mode != AudioManager.MODE_IN_CALL) return
        val source = if (isLine) "LINE" else "三星電話"
        val startLabels = if (isLine) CallRules.start else CallRules.samsungStart
        val pending = ArrayDeque<AccessibilityNodeInfo>()
        pending.addLast(root)
        val labels = mutableSetOf<String>()
        val targets = mutableListOf<AccessibilityNodeInfo>()
        val more = mutableListOf<AccessibilityNodeInfo>()
        var count = 0
        while (pending.isNotEmpty() && count++ < 450) {
            val node = pending.removeFirst()
            if (node.packageName?.toString() != app || node.isEditable) continue
            if (node.isVisibleToUser) {
                val names = listOfNotNull(node.text, node.contentDescription)
                    .map { it.toString().trim().lowercase(Locale.ROOT) }
                labels.addAll(names)
                if (names.any { it in startLabels }) targets.add(node)
                if (!isLine && names.any { it in CallRules.samsungMore }) more.add(node)
            }
            for (index in 0 until node.childCount) node.getChild(index)?.let(pending::addLast)
        }
        if (pending.isNotEmpty()) return
        val menuRecent = menuOpenedAt?.let { SystemClock.elapsedRealtime() - it < 2500 } == true
        when (if (isLine) CallRules.decide(labels, true) else CallRules.samsung(labels, menuRecent)) {
            CallRules.Decision.OPEN_MENU -> {
                if (acted || menuOpenedAt != null) return
                val button = more.mapNotNull(::buttonFor).distinct().singleOrNull() ?: return
                if (button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    menuOpenedAt = SystemClock.elapsedRealtime()
                    schedule()
                }
            }
            CallRules.Decision.RECORDING -> {
                acted = true
                confirmed = true
                status("$source 畫面顯示已開始錄製")
            }
            CallRules.Decision.START -> {
                if (acted) return
                val target = targets.mapNotNull(::buttonFor).distinct().singleOrNull() ?: return
                if (target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    acted = true
                    status("$source 已送出開始錄製操作，請確認錄音檔")
                    schedule()
                }
            }
            CallRules.Decision.WAIT -> Unit
        }
    }

    private fun buttonFor(label: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = label
        repeat(3) {
            val node = current ?: return null
            if (node.packageName != label.packageName || !node.isVisibleToUser || !node.isEnabled ||
                node.isSelected || (node.isCheckable && node.isChecked)) return null
            if (node.isClickable) return node
            // Only climb small label wrappers, never broad containers.
            current = node.parent?.takeIf { it.childCount <= 2 }
        }
        return null
    }

    private fun resetCall() {
        acted = false
        confirmed = false
        menuOpenedAt = null
    }

    private fun status(message: String) {
        getSharedPreferences("status", MODE_PRIVATE).edit()
            .putString("message", message).putLong("time", System.currentTimeMillis()).apply()
    }

    override fun onInterrupt() { handler.removeCallbacks(inspect) }
    override fun onDestroy() {
        phoneAudio.removeOnModeChangedListener(modeListener)
        handler.removeCallbacks(inspect)
        super.onDestroy()
    }
    companion object {
        private const val LINE = "jp.naver.line.android"
        private val packages = setOf(LINE, "com.samsung.android.incallui")
    }
}
