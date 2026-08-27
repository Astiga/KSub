package fm.ksub.di

import fm.ksub.brand.BrandConfig
import fm.ksub.logging.AppLogger
import fm.ksub.logging.createAppLogger
import fm.ksub.logging.logDirectory
import fm.ksub.player.MediaPlayerController
import fm.ksub.utils.PlatformContext
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val androidModule = module {
    // Platform Context
    single {
        PlatformContext(androidContext().applicationContext)
    }

    // Logger
    single<AppLogger> { createAppLogger(logDirectory(), get<BrandConfig>().clientName) }

    // Media Player Controller
    single {
        MediaPlayerController(
            platformContext = get(),
            playQueueManager = get(),
            logger = get()
        )
    }
}