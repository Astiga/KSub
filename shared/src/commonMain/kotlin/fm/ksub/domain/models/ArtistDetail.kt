package fm.ksub.domain.models

/**
 * Domain model representing detailed artist information including albums and tracks.
 * Artist fields are delegated to [artist], so `artistDetail.name` and friends read as before.
 */
data class ArtistDetail(
    val artist: Artist,
    val albums: List<Album> = emptyList(),
    val tracks: List<Track> = emptyList()
) : ArtistInfo by artist
