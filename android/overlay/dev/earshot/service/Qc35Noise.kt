package dev.earshot.service

import dev.earshot.bt.BmapRequester
import dev.earshot.core.HeadphoneCommandException
import dev.earshot.core.HeadphoneState
import dev.earshot.core.ListeningMode
import dev.earshot.core.ModeMeaning
import dev.earshot.protocol.BmapPacket
import dev.earshot.protocol.FunctionAddress
import dev.earshot.protocol.qcultra2.BoseModel
import dev.earshot.protocol.qcultra2.Replies

/** QC35 uses the legacy ANR register. Off does not enable microphone passthrough. */
internal object Qc35Noise {
    val address = FunctionAddress(1, 6)
    private val modes = listOf(
        ListeningMode(1, "High", true, false, true, meaning = ModeMeaning.QUIET),
        ListeningMode(3, "Low", true, false, true, meaning = ModeMeaning.CUSTOM),
        ListeningMode(0, "Off", true, false, true, meaning = ModeMeaning.OFF),
    )

    fun supports(model: BoseModel) = model == BoseModel.QC35 || model == BoseModel.QC35_II

    fun read(state: HeadphoneState, payload: ByteArray): HeadphoneState {
        val level = payload.firstOrNull()?.toInt()?.takeIf { it in 0..3 } ?: return state
        return state.copy(
            modes = modes,
            currentModeIndex = level,
            capabilities = state.capabilities.copy(
                listeningModes = true,
                noiseCancelling = true,
                liveNoiseControl = false,
                batteryOnly = false,
                supportNote = null,
            ),
        )
    }

    suspend fun select(c: BmapRequester, state: HeadphoneState, index: Int): HeadphoneState {
        if (state.modes.none { it.index == index }) {
            throw HeadphoneCommandException("This headset has not reported that noise mode.")
        }
        if (state.currentModeIndex == index) return state
        Replies.require(c.request(BmapPacket.setGet(address, byteArrayOf(index.toByte()))), address)
        val reply = Replies.require(c.request(BmapPacket.get(address)), address)
        val confirmed = read(state, reply.payload)
        if (confirmed.currentModeIndex != index) {
            throw HeadphoneCommandException("The headphones did not confirm the noise mode. Refresh to try again.")
        }
        return confirmed
    }
}
