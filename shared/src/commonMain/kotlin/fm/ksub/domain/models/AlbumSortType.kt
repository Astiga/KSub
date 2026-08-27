package fm.ksub.domain.models

/**
 * Sort types for album lists.
 * Maps to Subsonic API type parameter values.
 */
enum class AlbumSortType(val apiValue: String) {
    RECENTLY_ADDED("newest"),
    NAME_AZ("alphabeticalByName"),
    RECENTLY_PLAYED("recent")
}
