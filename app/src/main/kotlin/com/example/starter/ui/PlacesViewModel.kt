package com.example.starter.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.starter.data.Place
import com.example.starter.data.PlacesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlacesState(
    val places: List<Place> = emptyList(),
    val search: String = "",
    val loading: Boolean = true,
    val offline: Boolean = false,
    /** True when the list has items, even if the search hides all of them. */
    val hasPlaces: Boolean = false,
)

class PlacesViewModel(
    private val repository: PlacesRepository,
    private val memory: SavedStateHandle,
) : ViewModel() {
    private val search = memory.getStateFlow(SEARCH, "")
    private val loading = MutableStateFlow(false)
    private val offline = MutableStateFlow(false)

    val state: StateFlow<PlacesState> =
        combine(repository.places, search, loading, offline) { places, search, loading, offline ->
            val words = search.trim()
            PlacesState(
                places = places.filter {
                    words.isEmpty() || it.name.contains(words, ignoreCase = true) || it.area.contains(words, ignoreCase = true)
                },
                search = search,
                loading = loading,
                offline = offline,
                hasPlaces = places.isNotEmpty(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlacesState())

    init {
        refresh()
    }

    fun refresh() {
        if (loading.value) return
        loading.value = true
        viewModelScope.launch {
            offline.value = !repository.refresh()
            loading.value = false
        }
    }

    /** Kept when the phone closes the app in the background. */
    fun search(text: String) {
        memory[SEARCH] = text
    }

    private companion object {
        const val SEARCH = "search"
    }
}
