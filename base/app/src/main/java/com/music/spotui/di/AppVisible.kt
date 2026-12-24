package com.music.spotui.di

/** Whether the app is on screen: look-ups at the start of a song happen then, not in the background. */
object AppVisible {
    /** Set by the activity's onStart / onStop; nothing is on screen before the first start. */
    @Volatile var now = false
}
