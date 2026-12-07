package com.happypuppy.daycounter.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.happypuppy.daycounter.data.database.AppDatabase
import com.happypuppy.daycounter.data.database.getIosDatabaseBuilder
import com.happypuppy.daycounter.data.preferences.createIosDataStore
import com.happypuppy.daycounter.platform.AppVersionProvider
import com.happypuppy.daycounter.platform.HapticsController
import com.happypuppy.daycounter.platform.IosAppVersionProvider
import com.happypuppy.daycounter.platform.IosHapticsController
import com.happypuppy.daycounter.platform.IosStoreReviewOpener
import com.happypuppy.daycounter.platform.PlatformCapabilities
import com.happypuppy.daycounter.platform.StoreReviewOpener
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val iosModule = module {
    includes(sharedModule)

    single<AppDatabase> { getIosDatabaseBuilder().build() }
    single<DataStore<Preferences>> { createIosDataStore() }
    single<HapticsController> { IosHapticsController() }
    single<AppVersionProvider> { IosAppVersionProvider() }
    single<StoreReviewOpener> { IosStoreReviewOpener() }
    single { PlatformCapabilities(supportsDynamicColor = false) }
}

fun initIosKoin() {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin {
            modules(iosModule)
        }
    }
}
