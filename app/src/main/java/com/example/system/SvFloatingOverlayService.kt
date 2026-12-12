package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.ui.OrbVisualState
import com.example.ui.SvLiveStateBus
import com.example.ui.components.ParticleAiOrb
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SvAiTheme
import kotlin.math.roundToInt

/**
 * Android System-Wide Floating AI Orb & Expandable Assistant Overlay Service.
 * - Requires user-granted SYSTEM_ALERT_WINDOW overlay permission.
 * - Runs as a compliant specialUse Foreground Service while active, syncing in real time
 *   with SvLiveStateBus for live orb state, voice trigger, and quick directives.
 */
class SvFloatingOverlayService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    companion object {
        const val CHANNEL_ID = "aextra_floating_orb_channel"
        const val NOTIFICATION_ID = 7041
        const val ACTION_STOP = "com.example.action.STOP_FLOATING_ORB"
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isExpandedState by mutableStateOf(false)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        createNotificationChannel()
        val notification = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (!SvFloatingOverlayController.canDrawOverlays(this)) {
            SvLiveStateBus.setServiceRunning(false)
            stopSelf()
            return
        }

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 280
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@SvFloatingOverlayService)
            setViewTreeViewModelStoreOwner(this@SvFloatingOverlayService)
            setViewTreeSavedStateRegistryOwner(this@SvFloatingOverlayService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val liveSnapshot by SvLiveStateBus.snapshot.collectAsStateWithLifecycle()
                SvAiTheme(darkTheme = liveSnapshot.darkTheme, accentHex = liveSnapshot.accentHex) {
                    SystemOverlayContent(
                        expanded = isExpandedState,
                        assistantName = liveSnapshot.assistantName,
                        orbState = liveSnapshot.orbState,
                        progressPct = liveSnapshot.progressPct,
                        micAmplitude = liveSnapshot.micAmplitude,
                        activeAgentsCount = liveSnapshot.runningAgentsCount,
                        agentSummary = liveSnapshot.activeAgentSummary,
                        lastReply = liveSnapshot.lastReplyPreview,
                        orbSizeDp = liveSnapshot.orbSizeDp,
                        orbOpacity = liveSnapshot.orbOpacity,
                        reducedMotion = liveSnapshot.reducedMotion,
                        onDrag = { dx, dy ->
                            params.x += dx.roundToInt()
                            params.y += dy.roundToInt()
                            runCatching { windowManager?.updateViewLayout(this, params) }
                        },
                        onToggleExpanded = { expand ->
                            isExpandedState = expand
                            params.flags = if (expand) {
                                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            } else {
                                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                            }
                            runCatching { windowManager?.updateViewLayout(this, params) }
                        },
                        onStartVoice = { SvLiveStateBus.onToggleVoice?.invoke() },
                        onSendPrompt = { prompt -> SvLiveStateBus.onSendPrompt?.invoke(prompt) },
                        onOpenFullApp = {
                            val launch = Intent(this@SvFloatingOverlayService, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                            startActivity(launch)
                        },
                        onStopOverlay = { stopSelf() }
                    )
                }
            }
        }
        overlayView = composeView
        runCatching {
            windowManager?.addView(composeView, params)
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            SvLiveStateBus.setServiceRunning(true)
        }.onFailure {
            SvLiveStateBus.setServiceRunning(false)
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        SvLiveStateBus.setServiceRunning(false)
        overlayView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        overlayView = null
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        store.clear()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm?.getNotificationChannel(CHANNEL_ID) == null) {
                nm?.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Aextra Floating Orb",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Keeps the user-authorized floating AI orb accessible across apps."
                    }
                )
            }
        }
    }

    private fun buildForegroundNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, SvFloatingOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_aextra_foreground)
            .setContentTitle("Aextra AI Floating Orb Active")
            .setContentText("Tap to return to workspace or stop the floating bubble.")
            .setContentIntent(openIntent)
            .addAction(0, "Stop Bubble", stopIntent)
            .setOngoing(true)
            .build()
    }
}

@Composable
private fun SystemOverlayContent(
    expanded: Boolean,
    assistantName: String,
    orbState: OrbVisualState,
    progressPct: Float,
    micAmplitude: Float,
    activeAgentsCount: Int,
    agentSummary: String,
    lastReply: String,
    orbSizeDp: Int,
    orbOpacity: Float,
    reducedMotion: Boolean,
    onDrag: (Float, Float) -> Unit,
    onToggleExpanded: (Boolean) -> Unit,
    onStartVoice: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onOpenFullApp: () -> Unit,
    onStopOverlay: () -> Unit
) {
    val pal = LocalSvPalette.current

    if (!expanded) {
        val sizeDp = orbSizeDp.dp
        Box(
            modifier = Modifier
                .size(sizeDp)
                .alpha(orbOpacity)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(pal.panel, pal.bg)))
                .border(1.5.dp, pal.pri.copy(alpha = 0.8f), CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                }
                .clickable { onToggleExpanded(true) },
            contentAlignment = Alignment.Center
        ) {
            ParticleAiOrb(
                orbState = orbState,
                size = sizeDp - 6.dp,
                micAmplitude = micAmplitude,
                progressPct = progressPct,
                activeAgentsCount = activeAgentsCount,
                opacity = orbOpacity,
                reducedMotion = reducedMotion
            )
        }
    } else {
        var prompt by remember { mutableStateOf("") }
        Surface(
            modifier = Modifier
                .width(292.dp)
                .alpha(orbOpacity.coerceAtLeast(0.88f)),
            shape = RoundedCornerShape(16.dp),
            color = pal.panel.copy(alpha = 0.96f),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, pal.pri.copy(alpha = 0.7f)),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount.x, dragAmount.y)
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ParticleAiOrb(
                        orbState = orbState,
                        size = 32.dp,
                        micAmplitude = micAmplitude,
                        progressPct = progressPct,
                        reducedMotion = reducedMotion
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = assistantName.uppercase(),
                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            color = pal.white
                        )
                        Text(
                            text = "${orbState.label} · $activeAgentsCount AGENTS",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                            color = pal.pri
                        )
                    }
                    IconButton(onClick = onOpenFullApp, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open Full App", tint = pal.pri, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onToggleExpanded(false) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Minimize, contentDescription = "Collapse to Orb", tint = pal.textMed, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onStopOverlay, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close Overlay", tint = pal.red, modifier = Modifier.size(16.dp))
                    }
                }

                Text(
                    text = agentSummary,
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                    color = pal.green,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (lastReply.isNotBlank()) {
                    Text(
                        text = lastReply,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = pal.text,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.bg.copy(alpha = 0.72f))
                            .padding(8.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onStartVoice,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.green.copy(alpha = 0.16f))
                            .border(1.dp, pal.green, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice", tint = pal.green, modifier = Modifier.size(18.dp))
                    }
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = { Text("Quick command...", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (prompt.isNotBlank()) {
                                onSendPrompt(prompt)
                                prompt = ""
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.pri.copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = pal.pri, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

object SvFloatingOverlayController {
    fun canDrawOverlays(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
    }

    fun openOverlayPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun startOverlay(context: Context): Boolean {
        if (!canDrawOverlays(context)) return false
        val intent = Intent(context, SvFloatingOverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
        return true
    }

    fun stopOverlay(context: Context) {
        context.stopService(Intent(context, SvFloatingOverlayService::class.java))
        SvLiveStateBus.setServiceRunning(false)
    }
}
