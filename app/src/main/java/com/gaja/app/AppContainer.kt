package com.gaja.app

import android.content.Context
import com.gaja.app.data.PathParser
import com.gaja.app.data.TransitRepository
import com.gaja.app.data.mock.MockTransitRepository
import com.gaja.app.data.mock.SampleStations
import com.gaja.app.data.saved.SavedStore
import com.gaja.app.data.remote.RemoteTransitRepository
import com.gaja.app.data.remote.SeoulPathApi
import com.gaja.app.location.LocationProvider
import kotlinx.serialization.json.Json

/** Hand-rolled dependency container (no Hilt needed at this size). */
class AppContainer(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true        // the API sometimes sends numbers where strings are expected
        coerceInputValues = true
        explicitNulls = false
    }
    private val parser = PathParser(json)

    private val mock = MockTransitRepository(context, parser, json)

    /** Live API only when USE_MOCK is off and a key is configured. */
    val usingMock: Boolean = BuildConfig.USE_MOCK || BuildConfig.SEOUL_API_KEY.isBlank()

    val transit: TransitRepository =
        if (usingMock) mock
        else RemoteTransitRepository(
            SeoulPathApi.create(json, BuildConfig.DEBUG), parser, BuildConfig.SEOUL_API_KEY, mock,
            com.gaja.app.data.remote.RouteShapeRepository.create(json, BuildConfig.SEOUL_API_KEY, context.cacheDir, BuildConfig.DEBUG),
            lazy { com.gaja.app.data.SubwayNetwork.load(context.assets.open("subway/stations.json").bufferedReader().use { it.readText() }, json) },
        )

    /** Live Seoul bus arrivals; null in mock mode. */
    val liveBus: com.gaja.app.data.remote.LiveBusRepository? =
        if (usingMock) null else com.gaja.app.data.remote.LiveBusRepository.create(json, BuildConfig.SEOUL_API_KEY, BuildConfig.DEBUG)

    val location = LocationProvider(context)

    /** Station exits, facilities and train times: always sample data. */
    val stations = SampleStations(context, json)

    val saved = SavedStore(context, json)

    val mapboxConfigured: Boolean =
        context.getString(R.string.mapbox_access_token).isNotBlank()
}
