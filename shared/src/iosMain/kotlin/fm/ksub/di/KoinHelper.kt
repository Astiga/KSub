package fm.ksub.di

import org.koin.core.context.startKoin
import org.koin.core.module.Module

object KoinHelper {
    fun initKoin(brandModule: Module = fm.ksub.di.brandModule) {
        startKoin {
            modules(commonModule, iosModule, brandModule)
        }
    }
}
