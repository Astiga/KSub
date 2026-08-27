package fm.ksub.domain.models

/**
 * Domain model representing detailed playlist information including tracks.
 * Playlist fields are delegated to [playlist], so `playlistDetail.name` and friends read as before.
 */
data class PlaylistDetail(
    val playlist: Playlist,
    val tracks: List<Track>
) : PlaylistInfo by playlist
