package com.eyadmkv.mawja

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.eyadmkv.mawja.core.model.Station
import com.eyadmkv.mawja.core.playback.CarLibrary
import com.eyadmkv.mawja.core.playback.CarLibrarySource
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.flow.first

@HiltAndroidApp
class MawjaApplication : Application(), SingletonImageLoader.Factory {

    val graph: AppGraph by lazy { AppGraph(this) }

    override fun onCreate() {
        super.onCreate()
        // The car may start the service before any screen exists, so the tree's source is filled in
        // here rather than from a screen: stations from the cache the app already keeps, favourites
        // from the same table the Favourites screen reads.
        CarLibrary.source = object : CarLibrarySource {
            override suspend fun stations(): List<Station> {
                val country = graph.countryStore.countryCode.first()
                return graph.stationRepository.cachedTopInCountry(country)
            }

            override suspend fun favorites(): List<Station> = graph.stationRepository.favorites()
        }
    }

    /** Station artwork comes from the directory over the network, so Coil needs a fetcher. */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory()) }
            .crossfade(true)
            .build()
}
