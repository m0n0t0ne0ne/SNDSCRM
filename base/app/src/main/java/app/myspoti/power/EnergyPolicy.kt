package app.myspoti.power

/** Playback transport and listening events are independent of this visual policy. */
data class EnergyPolicy(
    val saverEnabled: Boolean = false,
    val oledBlack: Boolean = false,
    val allowBackgroundLookups: Boolean = true,
    val progressFps: Int = 30,
    /** 0 = no preference: the LTPO screen already drops its rate when nothing moves. */
    val displayRefreshCap: Float = 0f,
) {
    companion object {
        /**
         * Only the app's own switch turns the saver on: Android's battery saver is not
         * followed (it already lowers the screen's refresh rate by itself).
         */
        fun resolve(manualSaver: Boolean, blackPreference: Boolean): EnergyPolicy {
            val saver = manualSaver
            return EnergyPolicy(
                saverEnabled = saver,
                oledBlack = blackPreference,
                allowBackgroundLookups = !saver,
                progressFps = if (saver) 20 else 30,
                displayRefreshCap = if (saver) 60f else 0f,
            )
        }
    }
}

data class EnergyState(
    val manualSaver: Boolean = false,
    /** AMOLED appearance stays user-controlled while saver limits visual work. */
    val blackPreference: Boolean = false,
) {
    val policy: EnergyPolicy get() = EnergyPolicy.resolve(manualSaver, blackPreference)
}
