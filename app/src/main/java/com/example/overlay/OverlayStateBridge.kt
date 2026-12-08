package com.example.overlay

import com.example.domain.model.ConsoleLogLine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OverlaySnapshot(
    val isConnected: Boolean = false,
    val isRunning: Boolean = false,
    val regionCode: String = "BD",
    val guildUid: String = "",
    val totalGlory: Int = 0,
    val onlineBots: Int = 0,
    val totalBots: Int = 0,
    val totalMatches: Int = 0,
    val creationPercent: Int? = null,
    val statusText: String = "Offline",
    val stagePrompt: String = "",
    val isActiveSummary: Boolean = false,
    val summaryLines: List<ConsoleLogLine> = emptyList(),
    val terminalLines: List<ConsoleLogLine> = emptyList()
)

object OverlayStateBridge {

    private val _snapshot = MutableStateFlow(OverlaySnapshot())
    val snapshot: StateFlow<OverlaySnapshot> = _snapshot.asStateFlow()

    private val _overlayActive = MutableStateFlow(false)
    val overlayActive: StateFlow<Boolean> = _overlayActive.asStateFlow()

    @Volatile
    var onToggleStartStop: (() -> Unit)? = null

    @Volatile
    var onCommandSubmitted: ((String) -> Unit)? = null

    fun publishSnapshot(next: OverlaySnapshot) {
        _snapshot.value = next
    }

    fun setOverlayActive(active: Boolean) {
        _overlayActive.value = active
    }
}
