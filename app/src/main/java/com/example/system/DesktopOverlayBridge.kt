package com.example.system

import android.content.Context
import com.example.data.local.PairedDeviceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class DesktopOverlayConfig(
    val alwaysOnTop: Boolean = true,
    val systemTrayEnabled: Boolean = true,
    val globalHotkey: String = "Ctrl+Shift+Space",
    val clickThroughIdleOrb: Boolean = false,
    val autoStartOnLogin: Boolean = false,
    val screenAwareConsent: Boolean = false,
    val orbOpacity: Float = 0.94f,
    val reducedMotion: Boolean = false,
    val darkTheme: Boolean = true
)

/**
 * Coordinates native Desktop Floating Orb, System Tray, Multi-Monitor & Global Hotkey settings
 * for Ubuntu (Wayland/X11) and Windows desktop companion daemons, and exports a standalone
 * PySide6 native desktop overlay shell script (`sv_desktop_companion.py`).
 */
object DesktopOverlayBridge {

    private fun escapeJsonString(value: String): String = buildString {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    fun buildOverlayPolicyJson(config: DesktopOverlayConfig): String {
        val hotkey = escapeJsonString(config.globalHotkey.trim().ifBlank { "Ctrl+Shift+Space" })
        val opacity = String.format(Locale.US, "%.2f", config.orbOpacity.coerceIn(0.35f, 1.0f))
        return "{" +
            "\"always_on_top\":${config.alwaysOnTop}," +
            "\"system_tray_enabled\":${config.systemTrayEnabled}," +
            "\"global_hotkey\":\"$hotkey\"," +
            "\"click_through_idle_orb\":${config.clickThroughIdleOrb}," +
            "\"auto_start_on_login\":${config.autoStartOnLogin}," +
            "\"screen_aware_consent\":${config.screenAwareConsent}," +
            "\"orb_opacity\":$opacity," +
            "\"reduced_motion\":${config.reducedMotion}," +
            "\"dark_theme\":${config.darkTheme}" +
            "}"
    }

    suspend fun syncOverlayPolicy(
        device: PairedDeviceEntity,
        config: DesktopOverlayConfig
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(device.authorized) { "Host '${device.name}' authorization is revoked." }
            val cleanBase = device.endpointUrl.trim().trimEnd('/')
            require(cleanBase.isNotEmpty()) { "Missing endpoint URL for '${device.name}'." }
            val payload = buildOverlayPolicyJson(config)
            val conn = (URL("$cleanBase/v1/companion/overlay").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                if (device.authToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${device.authToken}")
                }
                doOutput = true
                connectTimeout = 1500
                readTimeout = 3000
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use(BufferedReader::readText).orEmpty()
            conn.disconnect()
            check(code in 200..299) { "Desktop daemon returned HTTP $code" }
            "Synced desktop overlay policy (${config.globalHotkey}) to ${device.name}. ${body.take(60)}".trim()
        }
    }

    fun generateNativeDesktopCompanionScript(config: DesktopOverlayConfig): String {
        val flagClickThrough = if (config.clickThroughIdleOrb) "True" else "False"
        val flagTop = if (config.alwaysOnTop) "True" else "False"
        val flagTray = if (config.systemTrayEnabled) "True" else "False"
        val hotkey = config.globalHotkey.replace("\"", "").ifBlank { "Ctrl+Shift+Space" }
        return """
            #!/usr/bin/env python3
            \"\"\"
            Aextra AI / SV AI Native Desktop Floating Orb & System Tray Shell (Ubuntu & Windows)
            Install runtime: pip install PySide6 websockets pynput
            \"\"\"
            import sys
            from PySide6.QtCore import Qt, QTimer, QPoint
            from PySide6.QtGui import QPainter, QColor, QAction
            from PySide6.QtWidgets import QApplication, QWidget, QSystemTrayIcon, QMenu

            ALWAYS_ON_TOP = $flagTop
            SYSTEM_TRAY = $flagTray
            CLICK_THROUGH_IDLE = $flagClickThrough
            GLOBAL_HOTKEY = "$hotkey"
            ORB_OPACITY = ${config.orbOpacity}

            class FloatingOrbWindow(QWidget):
                def __init__(self):
                    super().__init__()
                    flags = Qt.FramelessWindowHint | Qt.Tool
                    if ALWAYS_ON_TOP:
                        flags |= Qt.WindowStaysOnTopHint
                    if CLICK_THROUGH_IDLE:
                        flags |= Qt.WindowTransparentForInput
                    self.setWindowFlags(flags)
                    self.setAttribute(Qt.WA_TranslucentBackground)
                    self.resize(96, 96)
                    self.setWindowOpacity(ORB_OPACITY)
                    self._drag_pos = QPoint()
                    self._phase = 0.0
                    self._timer = QTimer(self)
                    self._timer.timeout.connect(self._tick)
                    self._timer.start(${if (config.reducedMotion) 120 else 30})

                def _tick(self):
                    self._phase += 0.08
                    self.update()

                def paintEvent(self, event):
                    p = QPainter(self)
                    p.setRenderHint(QPainter.Antialiasing)
                    p.setBrush(QColor(7, 4, 15, 225))
                    p.setPen(QColor(0, 212, 255, 220))
                    p.drawEllipse(8, 8, 80, 80)
                    p.setBrush(QColor(0, 255, 136, 180))
                    p.setPen(Qt.NoPen)
                    p.drawEllipse(34, 34, 28, 28)

                def mousePressEvent(self, event):
                    if event.button() == Qt.LeftButton:
                        self._drag_pos = event.globalPosition().toPoint() - self.frameGeometry().topLeft()

                def mouseMoveEvent(self, event):
                    if event.buttons() & Qt.LeftButton:
                        self.move(event.globalPosition().toPoint() - self._drag_pos)

            def main():
                app = QApplication(sys.argv)
                orb = FloatingOrbWindow()
                orb.show()
                if SYSTEM_TRAY and QSystemTrayIcon.isSystemTrayAvailable():
                    tray = QSystemTrayIcon(app)
                    menu = QMenu()
                    toggle_act = QAction("Toggle Floating Orb", menu)
                    toggle_act.triggered.connect(lambda: orb.hide() if orb.isVisible() else orb.show())
                    quit_act = QAction("Quit Aextra AI Companion", menu)
                    quit_act.triggered.connect(app.quit)
                    menu.addAction(toggle_act)
                    menu.addAction(quit_act)
                    tray.setContextMenu(menu)
                    tray.setToolTip(f"Aextra AI · Hotkey {GLOBAL_HOTKEY}")
                    tray.show()
                sys.exit(app.exec())

            if __name__ == "__main__":
                main()
        """.trimIndent()
    }

    fun exportCompanionScriptToAppStorage(context: Context, config: DesktopOverlayConfig): File {
        val dir = File(context.filesDir, "desktop_companion").apply { mkdirs() }
        val file = File(dir, "sv_desktop_companion.py")
        file.writeText(generateNativeDesktopCompanionScript(config))
        return file
    }
}
