package fm.ksub.player


interface MediaPlayerListener {

    fun onReady()
    fun onAudioCompleted()
    fun onError()
    fun onError(errorMessage: String) { onError() } // New overload with detailed error message
    fun onTrackChanged(trackId: String)
    fun onBufferingStateChanged(isBuffering: Boolean) { /* Optional implementation */ }
    fun onPlaybackStateChanged(isPlaying: Boolean) { /* Optional implementation */ }

    // New event-driven callbacks with default implementations for backward compatibility
    fun onPositionChanged(position: Long, duration: Long?) { /* Optional implementation */ }
    fun onDurationChanged(duration: Long?) { /* Optional implementation */ }
    fun onPlaybackStarted() { onPlaybackStateChanged(true) } // Default to existing callback
    fun onPlaybackPaused() { onPlaybackStateChanged(false) } // Default to existing callback
    fun onSeekCompleted(position: Long) { /* Optional implementation */ }
}
