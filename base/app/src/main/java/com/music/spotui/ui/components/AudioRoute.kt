package com.music.spotui.ui.components

import android.bluetooth.BluetoothClass
import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Where this phone's sound goes: its speaker, a Bluetooth device or something on a cable; and what [look] that has. */
data class AudioRoute(val kind: Kind, val name: String, val look: Look = Look.PHONE) {
    enum class Kind { SPEAKER, BLUETOOTH, WIRED }
    enum class Look { PHONE, HEADPHONES, EARBUDS, SPEAKER, CAR, TV, USB, BLUETOOTH }

    companion object {
        private val BLUETOOTH = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER, AudioDeviceInfo.TYPE_HEARING_AID)
        private val HEADPHONES = setOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET)
        private val TV = setOf(AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC)
        private val CABLE = HEADPHONES + TV + setOf(AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_ACCESSORY,
            AudioDeviceInfo.TYPE_LINE_ANALOG, AudioDeviceInfo.TYPE_LINE_DIGITAL, AudioDeviceInfo.TYPE_AUX_LINE, AudioDeviceInfo.TYPE_DOCK)
        private val MUSIC by lazy { android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build() }

        /**
         * The output media plays on now. Each name is read on its own: without
         * BLUETOOTH_CONNECT the product name throws, and the route must still be known
         * (the mini player then says "Bluetooth" instead of showing nothing).
         */
        fun current(context: Context): AudioRoute = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            // What music really goes to, when the system says: a speaker can be connected and not chosen.
            val outs = (if (android.os.Build.VERSION.SDK_INT >= 33) runCatching { am.getAudioDevicesForAttributes(MUSIC) }.getOrNull() else null)
                ?.takeIf { it.isNotEmpty() } ?: am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
            fun nameOf(device: AudioDeviceInfo) = runCatching { device.productName?.toString().orEmpty() }.getOrDefault("")
                // Without a name of its own a device gives the phone's.
                .takeUnless { it == android.os.Build.MODEL }.orEmpty()
            outs.firstOrNull { it.type in BLUETOOTH }?.let {
                val name = nameOf(it)
                return@runCatching AudioRoute(Kind.BLUETOOTH, name, lookOf(it.type, bluetoothClass(context, it, name), name))
            }
            outs.firstOrNull { it.type in CABLE }?.let { val name = nameOf(it); return@runCatching AudioRoute(Kind.WIRED, name, lookOf(it.type, null, name)) }
            AudioRoute(Kind.SPEAKER, "")
        }.getOrDefault(AudioRoute(Kind.SPEAKER, ""))

        /** What the Bluetooth device says it is; null without the permission to ask. */
        private fun bluetoothClass(context: Context, device: AudioDeviceInfo, name: String): Int? = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 31 &&
                context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != android.content.pm.PackageManager.PERMISSION_GRANTED) return null
            val paired = context.getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter?.bondedDevices.orEmpty()
            val address = if (android.os.Build.VERSION.SDK_INT >= 28) device.address else ""
            (paired.firstOrNull { address.isNotBlank() && it.address.equals(address, true) }
                ?: paired.firstOrNull { name.isNotBlank() && it.name == name })?.bluetoothClass?.deviceClass
        }.getOrNull()

        /** A device's looks from its [type], what it says over Bluetooth ([deviceClass]), else its [name]. */
        internal fun lookOf(type: Int, deviceClass: Int?, name: String): Look {
            when (type) {
                in TV -> return Look.TV
                in HEADPHONES -> return Look.HEADPHONES
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> return Look.SPEAKER
                AudioDeviceInfo.TYPE_HEARING_AID -> return Look.EARBUDS
            }
            val words = name.lowercase()
            fun says(vararg w: String) = w.any { it in words }
            val buds = says("buds", "airpods", "earbud", "earphone", " ear", "ear (", "pods") && !says("airpods max")
            // Headphones and earbuds share one class: only the name tells them apart.
            when (deviceClass) {
                BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO -> return Look.CAR
                BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER, BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO,
                BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO -> return Look.SPEAKER
                BluetoothClass.Device.AUDIO_VIDEO_VIDEO_DISPLAY_AND_LOUDSPEAKER, BluetoothClass.Device.AUDIO_VIDEO_VIDEO_MONITOR,
                BluetoothClass.Device.AUDIO_VIDEO_SET_TOP_BOX -> return Look.TV
                BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES -> return if (buds) Look.EARBUDS else Look.HEADPHONES
            }
            return when {
                buds -> Look.EARBUDS
                says("headphone", "headset", "airpods max", "wh-", "quietcomfort", "studio pro") -> Look.HEADPHONES
                says("speaker", "soundbar", "boombox", "soundlink", "soundcore motion", "flip", "charge", "boom", "sonos", "homepod", "echo") -> Look.SPEAKER
                Regex("\\bcar\\b").containsMatchIn(words) || says("handsfree", "hands-free", "uconnect", "carplay") -> Look.CAR
                says("tv", "bravia", "roku", "chromecast") -> Look.TV
                deviceClass == BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_HEADSET -> Look.HEADPHONES
                deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> Look.CAR
                type in BLUETOOTH -> Look.BLUETOOTH
                else -> Look.USB
            }
        }

        /**
         * The system's own output picker (speaker, headphones, Bluetooth), as the
         * official app opens it; Bluetooth settings where the picker does not exist.
         */
        fun pickOutput(context: Context) {
            val shown = runCatching {
                if (android.os.Build.VERSION.SDK_INT >= 34)
                    android.media.MediaRouter2.getInstance(context).showSystemOutputSwitcher()
                else {
                    context.sendBroadcast(android.content.Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG")
                        .setPackage("com.android.systemui")
                        .putExtra("com.android.systemui.extra.package_name", context.packageName))
                    true
                }
            }.getOrDefault(false)
            if (!shown) openBluetooth(context)
        }

        fun openBluetooth(context: Context) {
            runCatching {
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}

/** [AudioRoute.current], kept up to date as headphones come and go. */
@Composable
fun rememberAudioRoute(): AudioRoute {
    val context = LocalContext.current
    var route by remember { mutableStateOf(AudioRoute.current(context)) }
    DisposableEffect(Unit) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) { route = AudioRoute.current(context) }
            override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) { route = AudioRoute.current(context) }
        }
        am.registerAudioDeviceCallback(cb, null)
        // Another output chosen among those connected; read again once the sound has moved.
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        val read = Runnable { route = AudioRoute.current(context) }
        val router = context.getSystemService(Context.MEDIA_ROUTER_SERVICE) as? MediaRouter
        fun moved() { main.removeCallbacks(read); read.run(); main.postDelayed(read, 700) }
        val chosen = object : MediaRouter.SimpleCallback() {
            override fun onRouteSelected(r: MediaRouter?, type: Int, info: MediaRouter.RouteInfo?) = moved()
            override fun onRouteChanged(r: MediaRouter?, info: MediaRouter.RouteInfo?) = moved()
        }
        router?.addCallback(MediaRouter.ROUTE_TYPE_LIVE_AUDIO, chosen)
        onDispose { am.unregisterAudioDeviceCallback(cb); router?.removeCallback(chosen); main.removeCallbacks(read) }
    }
    return route
}

/** Its thin glyph. */
val AudioRoute.Look.icon: androidx.compose.ui.graphics.vector.ImageVector get() = when (this) {
    AudioRoute.Look.PHONE -> SeamIcons.phone
    AudioRoute.Look.HEADPHONES -> SeamIcons.headphones
    AudioRoute.Look.EARBUDS -> SeamIcons.earbuds
    AudioRoute.Look.SPEAKER -> SeamIcons.speaker
    AudioRoute.Look.CAR -> SeamIcons.car
    AudioRoute.Look.TV -> SeamIcons.tv
    AudioRoute.Look.USB -> SeamIcons.usb
    AudioRoute.Look.BLUETOOTH -> SeamIcons.bluetooth
}

/** What to call the output; null for this phone's speaker. */
@Composable
fun AudioRoute.label(): String? = when (kind) {
    AudioRoute.Kind.SPEAKER -> null
    AudioRoute.Kind.BLUETOOTH -> name.ifBlank { androidx.compose.ui.res.stringResource(app.myspoti.engine.R.string.label_bluetooth) }
    AudioRoute.Kind.WIRED -> name.takeIf { look != AudioRoute.Look.HEADPHONES && it.isNotBlank() }
        ?: androidx.compose.ui.res.stringResource(app.myspoti.engine.R.string.headphones)
}
