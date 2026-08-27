package fm.ksub.network

import androidx.datastore.preferences.core.stringPreferencesKey

object ApiConstants {

    const val API_VERSION = "1.2.0"

    object Endpoints {
        const val PING = "rest/ping"
        const val GET_LICENSE = "rest/getLicense"
        const val GET_USER = "rest/getUser"
        const val GET_MUSIC_FOLDERS = "rest/getMusicFolders"
        const val GET_INDEXES = "rest/getIndexes"
        const val STREAM = "rest/stream"
        const val GET_MUSIC_DIRECTORY = "rest/getMusicDirectory"
        const val GET_COVER_ART = "rest/getCoverArt"
        const val GET_ALBUM_LIST_2 = "rest/getAlbumList2"
        const val GET_ALBUM = "rest/getAlbum"
        const val GET_ARTIST = "rest/getArtist"
        const val GET_PLAYLISTS = "rest/getPlaylists"
        const val GET_PLAYLIST = "rest/getPlaylist"
        const val SEARCH3 = "rest/search3"

    }

    object Datastore{
        val USERNAME_TOKEN = stringPreferencesKey("username_token")
        val PASSWORD_TOKEN = stringPreferencesKey("password_token")
        val HOST_TOKEN = stringPreferencesKey("host_token")
    }
}
