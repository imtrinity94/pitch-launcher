package com.imtrinity94.pitch.ui

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telephony.TelephonyManager
import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

/** Room for the phone's bars, the same whether its top bar is shown or hidden behind [TopBar]. */
val WindowInsets.Companion.room: WindowInsets
    @OptIn(ExperimentalLayoutApi::class) @Composable get() = safeDrawing.union(statusBarsIgnoringVisibility)

/** What the top bar tells. Strengths run from 0 to 4, and -1 is no such connection. */
private class Signs(context: Context) {
    var battery by mutableStateOf(-1)
    var charging by mutableStateOf(false)
    var wifi by mutableStateOf(-1)
    var mobile by mutableStateOf(-1)
    private val phone = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    fun power(i: Intent?) {
        val of = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 0) ?: 0
        if (i == null || of <= 0) return
        battery = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / of
        charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    }

    fun net(c: NetworkCapabilities?) {
        wifi = when {
            c == null || !c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> -1
            Build.VERSION.SDK_INT < 29 || c.signalStrength == NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED -> 4
            // About -55 dBm is as good as it gets, and below -88 hardly anything comes through.
            else -> ((c.signalStrength + 97) / 9).coerceIn(1, 4)
        }
    }

    fun cell() {
        val there = runCatching { phone?.simState == TelephonyManager.SIM_STATE_READY }.getOrDefault(false)
        mobile = if (!there || Build.VERSION.SDK_INT < 28) -1 else runCatching { phone?.signalStrength?.level }.getOrNull() ?: -1
    }
}

/**
 * Pitch's own time, signal and battery for the white page, where the phone's top bar is hidden. One UI sometimes paints that
 * bar white on white whatever an app asks for. The phone's bar, with its notifications, comes back with a swipe from the top. After each of the [returns] from another app the phone's
 * own bar takes a moment to fade, so this one waits for it.
 */
@SuppressLint("MissingPermission")
@Composable
fun TopBar(now: Long, returns: Int) {
    val context = LocalContext.current
    val look = LocalLook.current
    val signs = remember { Signs(context) }
    DisposableEffect(Unit) {
        val power = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) = signs.power(i) }
        signs.power(context.registerReceiver(power, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
        val nets = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val seen = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) { signs.net(c) }
            override fun onLost(n: Network) { signs.net(null) }
        }
        val heard = runCatching { nets!!.registerDefaultNetworkCallback(seen, Handler(Looper.getMainLooper())) }.isSuccess
        onDispose { context.unregisterReceiver(power); if (heard) runCatching { nets!!.unregisterNetworkCallback(seen) } }
    }
    DisposableEffect(now) { signs.cell(); onDispose {} }
    val seen = remember { Animatable(0f) }
    LaunchedEffect(returns) { seen.snapTo(0f); delay(300); seen.animateTo(1f, tween(150)) }
    val high = with(LocalDensity.current) { WindowInsets.room.getTop(this).toDp() }
    val time = SimpleDateFormat(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm", Locale.getDefault()).format(now)
    Row(
        Modifier.fillMaxWidth().graphicsLayer { alpha = seen.value }.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).height(high).padding(horizontal = 28.dp),
        Arrangement.spacedBy(7.dp), Alignment.CenterVertically,
    ) {
        Say(time, 14.sp, weight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        if (signs.mobile >= 0) Canvas(Modifier.size(13.dp).semantics { contentDescription = "Mobile signal ${signs.mobile} of 4" }) {
            val p = Path().apply { moveTo(0f, size.height); lineTo(size.width, size.height); lineTo(size.width, 0f); close() }
            drawPath(p, look.ink, alpha = 0.25f)
            clipRect(right = size.width * signs.mobile / 4) { drawPath(p, look.ink) }
        }
        if (signs.wifi >= 0) Canvas(Modifier.size(17.dp, 13.dp).semantics { contentDescription = "Wi-Fi ${signs.wifi} of 4" }) {
            // A fan with its point at the bottom, filled from there.
            fun fan(r: Float, alpha: Float) = drawArc(look.ink, 225f, 90f, true, Offset(size.width / 2 - r, size.height - r), Size(r * 2, r * 2), alpha)
            fan(size.height, 0.25f)
            fan(size.height * signs.wifi / 4, 1f)
        }
        if (signs.charging) Canvas(Modifier.size(8.dp, 13.dp)) {
            val w = size.width; val h = size.height
            drawPath(Path().apply { moveTo(w * 0.62f, 0f); lineTo(0f, h * 0.58f); lineTo(w * 0.44f, h * 0.58f); lineTo(w * 0.34f, h); lineTo(w, h * 0.4f); lineTo(w * 0.54f, h * 0.4f); close() }, look.ink)
        }
        if (signs.battery >= 0) Say("${signs.battery}%", 14.sp, Modifier.semantics { contentDescription = "Battery ${signs.battery} percent" + if (signs.charging) ", charging" else "" }, FontWeight.Medium)
    }
}
