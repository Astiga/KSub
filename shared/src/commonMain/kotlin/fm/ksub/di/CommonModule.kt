package fm.ksub.di

import androidx.compose.material3.SnackbarHostState
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import fm.ksub.decompose.MusicRootImpl
import fm.ksub.domain.playqueue.PlayQueueManager
import fm.ksub.domain.usecases.AuthenticationUseCase
import fm.ksub.domain.usecases.AuthenticationUseCaseImpl
import fm.ksub.domain.usecases.BrowserNavigationUseCase
import fm.ksub.domain.usecases.BrowserNavigationUseCaseImpl
import fm.ksub.domain.usecases.DirectoryCacheUseCase
import fm.ksub.domain.usecases.DirectoryCacheUseCaseImpl
import fm.ksub.domain.usecases.AlbumDetailUseCase
import fm.ksub.domain.usecases.AlbumDetailUseCaseImpl
import fm.ksub.domain.usecases.ArtistDetailUseCase
import fm.ksub.domain.usecases.ArtistDetailUseCaseImpl
import fm.ksub.domain.models.Album
import fm.ksub.domain.models.Artist
import fm.ksub.domain.models.Playlist
import fm.ksub.domain.usecases.AlbumListUseCase
import fm.ksub.domain.usecases.AlbumListUseCaseImpl
import fm.ksub.domain.usecases.ArtistListUseCase
import fm.ksub.domain.usecases.ArtistListUseCaseImpl
import fm.ksub.domain.usecases.EntityListCache
import fm.ksub.domain.usecases.EntityListCacheImpl
import fm.ksub.domain.usecases.PlaylistListUseCase
import fm.ksub.domain.usecases.PlaylistListUseCaseImpl
import fm.ksub.domain.usecases.PlaylistDetailUseCase
import fm.ksub.domain.usecases.PlaylistDetailUseCaseImpl
import fm.ksub.localpersistence.LocalPersistenceComponents
import fm.ksub.localpersistence.LocalPersistenceImp
import fm.ksub.localpersistence.createDataStore
import fm.ksub.network.album.AlbumApi
import fm.ksub.network.album.AlbumApiImpl
import fm.ksub.network.artist.ArtistApi
import fm.ksub.network.artist.ArtistApiImpl
import fm.ksub.network.playlist.PlaylistApi
import fm.ksub.network.playlist.PlaylistApiImpl
import fm.ksub.network.search.SearchApi
import fm.ksub.network.search.SearchApiImpl
import fm.ksub.network.browser.BrowserApi
import fm.ksub.network.browser.BrowserApiImpl
import fm.ksub.network.BaseUrlProvider
import fm.ksub.network.login.LoginApi
import fm.ksub.network.login.LoginApiImpl
import fm.ksub.utils.BaseApi
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val commonModule = module {
    single<DataStore<Preferences>> { createDataStore() }
    single<LocalPersistenceComponents> { LocalPersistenceImp(get()) }

    // Play Queue Manager
    single<PlayQueueManager> { PlayQueueManager() }

    // Snackbar Host State
    single<SnackbarHostState> { SnackbarHostState() }

    single<LoginApi> {
        LoginApiImpl(get())
    }
    single { BaseUrlProvider(get(), get()) }
    single<BrowserApi> { BrowserApiImpl(get()) }
    single<AuthenticationUseCase> { AuthenticationUseCaseImpl(get(), get(), get()) }
    single<BrowserNavigationUseCase> { BrowserNavigationUseCaseImpl(get(), get(), get()) }
    single<DirectoryCacheUseCase> { DirectoryCacheUseCaseImpl() }
    single<AlbumApi> { AlbumApiImpl(get()) }
    single<ArtistApi> { ArtistApiImpl(get()) }
    single<PlaylistApi> { PlaylistApiImpl(get()) }
    single<SearchApi> { SearchApiImpl(get()) }
    single<EntityListCache<Artist>> { EntityListCacheImpl() }
    single<EntityListCache<Album>> { EntityListCacheImpl() }
    single<EntityListCache<Playlist>> { EntityListCacheImpl() }
    factory<AlbumListUseCase> { AlbumListUseCaseImpl(get(), get(), get()) }
    factory<ArtistListUseCase> { ArtistListUseCaseImpl(get(), get()) }
    factory<PlaylistListUseCase> { PlaylistListUseCaseImpl(get(), get()) }
    factory<AlbumDetailUseCase> { AlbumDetailUseCaseImpl(get()) }
    factory<ArtistDetailUseCase> { ArtistDetailUseCaseImpl(get(), get()) }
    factory<PlaylistDetailUseCase> { PlaylistDetailUseCaseImpl(get()) }
    singleOf(::BaseApi)
    factory { (componentContext: com.arkivanov.decompose.ComponentContext) ->
        MusicRootImpl(
            componentContext = componentContext,
            api = null,
            mediaPlayerController = get()
        )
    }
}
