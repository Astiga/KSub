package fm.ksub.network.models.subsonic.serializers

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.serializer
import fm.ksub.network.models.subsonic.SubsonicResponse
import fm.ksub.network.models.subsonic.SubsonicResponseData

/**
 * Utility class to convert JSON responses to SubsonicResponse objects.
 * This handles the dynamic field names for different response types.
 */
object SubsonicResponseConverter {
    // Initialize JSON configuration
    val jsonConfig = Json {
        isLenient = true
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    /**
     * Convert a JSON string to a SubsonicResponse object.
     */
    inline fun <reified T> fromJson(jsonString: String): SubsonicResponse<T> {
        val jsonObj = jsonConfig.decodeFromString<JsonObject>(jsonString)
        val subsonicResponseObj = jsonObj["subsonic-response"]?.jsonObject ?: JsonObject(emptyMap())

        val status = subsonicResponseObj["status"]?.let {
            if (it is JsonPrimitive) it.content else ""
        } ?: ""

        val version = subsonicResponseObj["version"]?.let {
            if (it is JsonPrimitive) it.content else ""
        } ?: ""

        val serverVersion = subsonicResponseObj["serverVersion"]?.let {
            if (it is JsonPrimitive) it.content else null
        }

        // Parse error object if present
        val error = subsonicResponseObj["error"]?.jsonObject?.let { errorObj ->
            val code = errorObj["code"]?.let {
                if (it is JsonPrimitive) it.content.toIntOrNull() ?: 0 else 0
            } ?: 0
            val message = errorObj["message"]?.let {
                if (it is JsonPrimitive) it.content else "Unknown error"
            } ?: "Unknown error"
            fm.ksub.network.models.subsonic.SubsonicError(code, message)
        }

        // Find the data field based on the type T
        val data = findDataElement<T>(subsonicResponseObj)

        val responseData = SubsonicResponseData(
            status = status,
            version = version,
            serverVersion = serverVersion,
            error = error,
            data = data
        )

        return SubsonicResponse(responseData)
    }

    /**
     * Find the data element in the JSON object based on the type T.
     */
    inline fun <reified T> findDataElement(jsonObject: JsonObject): T? {
        // Map of known types to their field names in the JSON
        val typeFieldMap = mapOf(
            "GetIndexes" to "indexes",
            "MusicFolders" to "musicFolders",
            "Directory" to "directory",
            // Add more mappings as needed for other response types
            "License" to "license",
            "AlbumWithSongsID3" to "album",
            "ArtistWithAlbumsID3" to "artist",
            "PlaylistsResponse" to "playlists",
            "PlaylistWithEntries" to "playlist",
            "SearchResult3" to "searchResult3"
        )

        val typeName = T::class.simpleName ?: ""
        val fieldName = typeFieldMap[typeName]

        // If we have a registered field name, try to find it in the JSON
        if (fieldName != null) {
            val dataElement = jsonObject[fieldName]
            if (dataElement != null) {
                return try {
                    jsonConfig.decodeFromJsonElement(serializer<T>(), dataElement)
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
        }

        // If we don't have a registered field name or couldn't find it in the JSON,
        // try to find a field that matches the type name (case-insensitive)
        val lowerTypeName = typeName.lowercase()
        for ((key, value) in jsonObject) {
            if (key.lowercase().contains(lowerTypeName)) {
                return try {
                    jsonConfig.decodeFromJsonElement(serializer<T>(), value)
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }
        }
        return null
    }
}
