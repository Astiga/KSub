package fm.ksub.domain.usecases

import fm.ksub.network.models.subsonic.MusicDirectoryChild

interface DirectoryCacheUseCase {
    fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>)
    fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>?
    fun hasDirectoryContents(directoryId: String): Boolean
}

class DirectoryCacheUseCaseImpl : DirectoryCacheUseCase {
    private val directoryCache = mutableMapOf<String, List<MusicDirectoryChild?>>()

    override fun storeDirectoryContents(directoryId: String, contents: List<MusicDirectoryChild?>) {
        directoryCache[directoryId] = contents
    }

    override fun getDirectoryContents(directoryId: String): List<MusicDirectoryChild?>? {
        return directoryCache[directoryId]
    }

    override fun hasDirectoryContents(directoryId: String): Boolean {
        return directoryCache.containsKey(directoryId)
    }
}