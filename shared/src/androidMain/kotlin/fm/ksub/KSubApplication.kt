package fm.ksub

import android.app.Application
import fm.ksub.di.androidModule
import fm.ksub.di.commonModule
import fm.ksub.player.notification.PlayerServiceLocator
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.module.Module

/**
 * Android entry point. [brandModule] defaults to KSub's own; a branded overlay subclasses this and
 * supplies its own, mirroring the overlay's iOS entry point.
 */
open class KSubApplication(
    // Fully qualified: a bare `brandModule` here would resolve to this parameter.
    private val brandModule: Module = fm.ksub.di.brandModule,
) : Application() {
    override fun onCreate() {
        super.onCreate()

        PlayerServiceLocator.init(applicationContext)

        startKoin {
            androidLogger()
            androidContext(this@KSubApplication)
            modules(commonModule, androidModule, brandModule)
        }
    }
}
