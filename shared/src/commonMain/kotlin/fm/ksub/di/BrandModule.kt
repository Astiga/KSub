package fm.ksub.di

import fm.ksub.brand.BrandConfig
import fm.ksub.brand.KSubBrandConfig
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * The brand half of the Koin graph. Supplied by the app that starts Koin, separate from the
 * brand-free [commonModule]. KSub apps pass this; a branded overlay passes its own.
 */
val brandModule: Module = module {
    single<BrandConfig> { KSubBrandConfig() }
}
