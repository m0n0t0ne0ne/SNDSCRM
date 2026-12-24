package com.music.spotui.ui.components

import android.bluetooth.BluetoothClass
import android.media.AudioDeviceInfo
import com.music.spotui.ui.components.AudioRoute.Companion.lookOf
import com.music.spotui.ui.components.AudioRoute.Look
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioRouteLookTest {
    private val bt = AudioDeviceInfo.TYPE_BLUETOOTH_A2DP

    @Test fun aBluetoothDeviceIsWhatItSaysItIs() {
        assertEquals(Look.SPEAKER, lookOf(bt, BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER, "Kitchen"))
        assertEquals(Look.CAR, lookOf(bt, BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO, "My ride"))
        assertEquals(Look.HEADPHONES, lookOf(bt, BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES, "WH-1000XM5"))
        assertEquals(Look.EARBUDS, lookOf(bt, BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES, "Pixel Buds Pro"))
    }

    @Test fun itsNameTellsWhenItMayNotBeAsked() {
        assertEquals(Look.SPEAKER, lookOf(bt, null, "JBL Flip 6"))
        assertEquals(Look.EARBUDS, lookOf(bt, null, "Nothing Ear (2)"))
        assertEquals(Look.HEADPHONES, lookOf(bt, null, "AirPods Max"))
        assertEquals(Look.CAR, lookOf(bt, null, "My Car"))
        assertEquals(Look.BLUETOOTH, lookOf(bt, null, "Oscar"))
        assertEquals(Look.BLUETOOTH, lookOf(bt, null, ""))
        assertEquals(Look.BLUETOOTH, lookOf(bt, null, "XJ-9"))
    }

    @Test fun aCableIsNotAlwaysHeadphones() {
        assertEquals(Look.HEADPHONES, lookOf(AudioDeviceInfo.TYPE_WIRED_HEADSET, null, ""))
        assertEquals(Look.TV, lookOf(AudioDeviceInfo.TYPE_HDMI, null, ""))
        assertEquals(Look.USB, lookOf(AudioDeviceInfo.TYPE_USB_DEVICE, null, "FiiO K3"))
    }
}
