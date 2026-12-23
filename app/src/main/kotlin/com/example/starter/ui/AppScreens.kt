package com.example.starter.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.starter.data.PlacesRepository
import kotlinx.serialization.Serializable

@Serializable
private data object PlacesRoute

@Serializable
private data class DetailsRoute(val id: Int)

/** Every screen in the app, and how to get from one to another. */
@Composable
fun AppScreens(repository: PlacesRepository) {
    val navigation = rememberNavController()

    NavHost(navigation, startDestination = PlacesRoute) {
        composable<PlacesRoute> {
            val model = viewModel { PlacesViewModel(repository, createSavedStateHandle()) }
            val state by model.state.collectAsStateWithLifecycle()
            PlacesScreen(
                state = state,
                onSearch = model::search,
                onRefresh = model::refresh,
                onOpen = { navigation.navigate(DetailsRoute(it.id)) { launchSingleTop = true } },
            )
        }
        composable<DetailsRoute> { entry ->
            val id = entry.toRoute<DetailsRoute>().id
            val place by remember(id) { repository.place(id) }.collectAsStateWithLifecycle(null)
            DetailsScreen(place, onBack = { navigation.popBackStack(PlacesRoute, inclusive = false) })
        }
    }
}
