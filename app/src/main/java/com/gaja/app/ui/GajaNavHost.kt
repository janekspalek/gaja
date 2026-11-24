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
                onRecent = { vm.planTrip(it.from, it.to); nav.navigate(Dest.OPTIONS) },
                onProfile = { nav.navigate(Dest.ABOUT) },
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
            )
        }

        composable(Dest.DETAIL) {
            val route = state.selected
            val dest = (state.routes as? com.gaja.app.ui.journey.RoutesState.Loaded)?.result?.to
            if (route == null || dest == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                RouteDetailScreen(route, dest, state.departAt, onBack = { nav.popBackStack() },
                    onStart = { nav.navigate(Dest.TRIP) })
            }
        }

        composable(Dest.TRIP) {
            val route = state.selected
            val dest = (state.routes as? com.gaja.app.ui.journey.RoutesState.Loaded)?.result?.to
            if (route == null || dest == null) {
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                TripScreen(route, dest, onEnd = { nav.popBackStack(Dest.HOME, inclusive = false) })
            }
        }

        composable(Dest.ABOUT) {
            AboutScreen(vm.usingMock, container.mapboxConfigured, onBack = { nav.popBackStack() })
        }
    }
}
