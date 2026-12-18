package com.gaja.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gaja.app.AppContainer
import com.gaja.app.ui.about.AboutScreen
import com.gaja.app.ui.detail.RouteDetailScreen
import com.gaja.app.ui.explore.HomeScreen
import com.gaja.app.ui.journey.JourneyViewModel
import com.gaja.app.ui.options.RouteOptionsScreen
import com.gaja.app.ui.search.SearchField
import com.gaja.app.ui.search.SearchScreen
import com.gaja.app.ui.splash.PermissionScreen
import com.gaja.app.ui.splash.SplashScreen
import com.gaja.app.ui.trip.TripScreen
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.gaja.app.domain.SavedKind
import com.gaja.app.domain.SavedPlace
import com.gaja.app.domain.Station
import com.gaja.app.domain.Stop
import com.gaja.app.ui.station.StationScreen
import com.gaja.app.ui.theme.Background
import kotlinx.coroutines.launch

private object Dest {
    const val SPLASH = "splash"
    const val PERMISSION = "permission"
    const val HOME = "home"
    const val SEARCH = "search/{field}"
    fun search(f: SearchField) = "search/${f.name}"
    const val OPTIONS = "options"
    const val DETAIL = "detail"
    const val TRIP = "trip"
    const val ABOUT = "about"
    const val STATION = "station/{id}"
    fun station(id: String) = "station/$id"
}

@Composable
fun GajaNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("gaja", Context.MODE_PRIVATE)
    // Activity-scoped: shared by every journey screen.
    val vm: JourneyViewModel = viewModel(factory = viewModelFactory { initializer { JourneyViewModel(container) } })
    val state by vm.state.collectAsStateWithLifecycle()

    val start = if (prefs.getBoolean("onboarded", false)) Dest.HOME else Dest.SPLASH
    fun goHome() {
        prefs.edit { putBoolean("onboarded", true) }
        vm.refreshLocation()
        nav.navigate(Dest.HOME) { popUpTo(0) }
    }

    val scope = rememberCoroutineScope()
    /** Opens the Station screen for a stop on a route, if we have details for it. */
    fun openStationFor(stop: Stop) {
        scope.launch {
            val st = container.stations.forStop(stop.local ?: stop.name, stop.location)
            if (st != null) nav.navigate(Dest.station(st.id))
            else Toast.makeText(context, "${stop.name} isn't a station we have details for", Toast.LENGTH_SHORT).show()
        }
    }
    fun openSaved(s: SavedPlace) {
        if (s.stationId != null) nav.navigate(Dest.station(s.stationId))
        else { vm.planTo(s.place); nav.navigate(Dest.OPTIONS) }
    }

    NavHost(nav, startDestination = start) {
        composable(Dest.SPLASH) {
            SplashScreen(onGetStarted = {
                if (container.location.hasPermission()) goHome() else nav.navigate(Dest.PERMISSION)
            })
        }
        composable(Dest.PERMISSION) { PermissionScreen(onDone = ::goHome) }

        composable(Dest.HOME) {
            HomeScreen(
                state = state,
                usingMock = vm.usingMock,
                onSearch = { nav.navigate(Dest.search(SearchField.TO)) },
                onPlace = { vm.planTo(it); nav.navigate(Dest.OPTIONS) },
                onRecent = {
                    // "Current location" in a stored trip means wherever the user is now.
                    if (it.from.id == "current") vm.planTo(it.to) else vm.planTrip(it.from, it.to)
                    nav.navigate(Dest.OPTIONS)
                },
                onProfile = { nav.navigate(Dest.ABOUT) },
                onStation = { nav.navigate(Dest.station(it)) },
                onOpenSaved = ::openSaved,
                onSetSlot = { kind -> nav.navigate(Dest.search(if (kind == SavedKind.WORK) SearchField.WORK else SearchField.HOME)) },
                onAddPlace = { nav.navigate(Dest.search(SearchField.SAVE)) },
                onRename = { sp, label -> vm.rename(sp.id, label) },
                onRemove = { vm.removeSaved(it.id) },
                onClearRecents = vm::clearRecents,
                onClearRides = vm::clearRides,
                onRefreshNearby = vm::refreshNearby,
                onLocate = vm::refreshLocation,
            )
        }

        composable(Dest.SEARCH) { entry ->
            val field = SearchField.valueOf(entry.arguments?.getString("field") ?: SearchField.TO.name)
            val cameFromOptions = nav.previousBackStackEntry?.destination?.route == Dest.OPTIONS
            SearchScreen(
                field = field,
                recents = state.recents.map { it.to }.distinctBy { it.id },
                search = vm::search,
                onPick = { place ->
                    when (field) {
                        SearchField.HOME -> { vm.setSlot(SavedKind.HOME, place); nav.popBackStack(); return@SearchScreen }
                        SearchField.WORK -> { vm.setSlot(SavedKind.WORK, place); nav.popBackStack(); return@SearchScreen }
                        SearchField.SAVE -> { vm.savePlace(place); nav.popBackStack(); return@SearchScreen }
                        else -> Unit
                    }
                    if (field == SearchField.FROM) vm.setFrom(place) else if (cameFromOptions) vm.setTo(place) else vm.planTo(place)
                    if (cameFromOptions) nav.popBackStack()
                    else nav.navigate(Dest.OPTIONS) { popUpTo(Dest.HOME) }
                },
                onCurrentLocation = { vm.setFrom(null); nav.popBackStack() },
                onBack = { nav.popBackStack() },
            )
        }

        composable(Dest.OPTIONS) {
            RouteOptionsScreen(
                state = state,
                onBack = { nav.popBackStack() },
                onEditFrom = { nav.navigate(Dest.search(SearchField.FROM)) },
                onEditTo = { nav.navigate(Dest.search(SearchField.TO)) },
                onSwap = vm::swap,
                onPreference = vm::setPreference,
                onRetry = vm::retry,
                onOpen = { vm.select(it); nav.navigate(Dest.DETAIL) },
                onRefreshWaits = vm::refreshWaits,
                onDemo = vm::useDemoData,
            )
        }

        composable(Dest.DETAIL) {
            val route = state.selected
            val dest = (state.routes as? com.gaja.app.ui.journey.RoutesState.Loaded)?.result?.to
            if (route == null || dest == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                RouteDetailScreen(route, dest, state.departAt, onBack = { nav.popBackStack() },
                    onStart = { vm.recordRide(route, dest); nav.navigate(Dest.TRIP) }, onStation = ::openStationFor,
                    loadArrivals = container.liveBus?.let { live -> { leg, after -> live.arrivals(leg, after) } },
                    toward = { leg -> runCatching { container.subway.value.toward(leg) }.getOrNull() })
            }
        }

        composable(Dest.TRIP) {
            val route = state.selected
            val dest = (state.routes as? com.gaja.app.ui.journey.RoutesState.Loaded)?.result?.to
            if (route == null || dest == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                TripScreen(route, dest, remember { container.location.updates() }, onEnd = { nav.popBackStack(Dest.HOME, inclusive = false) })
            }
        }

        composable(Dest.STATION) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            val station by produceState<Station?>(null, id) { value = container.stations.byId(id) }
            station?.let { st ->
                StationScreen(
                    station = st,
                    user = state.seoulUser,
                    saved = state.isStationSaved(st.id),
                    onBack = { nav.popBackStack() },
                    onToggleSaved = { vm.toggleStation(st) },
                    onDirections = { vm.planTo(st.asPlace()); nav.navigate(Dest.OPTIONS) },
                    loadBuses = container.liveBus?.let { live -> { live.nearby(st.location, radius = 300).departures } },
                )
            } ?: Box(Modifier.fillMaxSize().background(Background))
        }

        composable(Dest.ABOUT) {
            AboutScreen(vm.usingMock, container.mapboxConfigured, onBack = { nav.popBackStack() })
        }
    }
}
