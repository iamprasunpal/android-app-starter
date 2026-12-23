package com.example.starter

import androidx.lifecycle.SavedStateHandle
import com.example.starter.data.Place
import com.example.starter.data.PlacesApi
import com.example.starter.data.PlacesDao
import com.example.starter.data.PlacesRepository
import com.example.starter.ui.PlacesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.SerializationException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

val bridge = Place(1, "Howrah Bridge", "Howrah", "🌉", "A busy bridge.", "It opened in 1943.")
val books = Place(2, "College Street", "Central Kolkata", "📚", "Book stalls.", "Boi Para.")

private class FakeApi(var answer: () -> List<Place>) : PlacesApi {
    override suspend fun places() = answer()
}

private class FakeDao(start: List<Place> = emptyList()) : PlacesDao {
    val saved = MutableStateFlow(start)
    override fun all() = saved
    override fun one(id: Int) = saved.map { all -> all.find { it.id == id } }
    override suspend fun add(places: List<Place>) { saved.value += places }
    override suspend fun clear() { saved.value = emptyList() }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlacesTest {
    @Before fun before() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun after() = Dispatchers.resetMain()

    @Test fun `a new list replaces the saved one`() = runTest {
        val dao = FakeDao(listOf(bridge))
        assertTrue(PlacesRepository(FakeApi { listOf(books, books) }, dao).refresh())
        assertEquals(listOf(books), dao.saved.value)
    }

    @Test fun `the saved list stays when the server cannot be used`() = runTest {
        listOf(IOException("offline"), SerializationException("not a list")).forEach { problem ->
            val dao = FakeDao(listOf(bridge))
            assertFalse(PlacesRepository(FakeApi { throw problem }, dao).refresh())
            assertEquals(listOf(bridge), dao.saved.value)
        }
    }

    @Test fun `search looks in names and areas`() = runTest {
        val model = PlacesViewModel(PlacesRepository(FakeApi { listOf(bridge, books) }, FakeDao()), SavedStateHandle())
        suspend fun found(text: String): List<Place> {
            model.search(text)
            return model.state.first { it.search == text && it.hasPlaces }.places
        }

        assertEquals(listOf(bridge), found(" bridge "))
        assertEquals(listOf(books), found("KOLKATA"))
        assertEquals(emptyList<Place>(), found("beach"))
        assertEquals(listOf(bridge, books), found(""))
    }

    @Test fun `the search comes back after Android closes the app`() = runTest {
        val repository = PlacesRepository(FakeApi { listOf(bridge, books) }, FakeDao())
        val model = PlacesViewModel(repository, SavedStateHandle(mapOf("search" to "book")))
        assertEquals("book", model.state.first { it.hasPlaces }.search)
    }

    @Test fun `trying again clears the offline message`() = runTest {
        val api = FakeApi { throw IOException("offline") }
        val model = PlacesViewModel(PlacesRepository(api, FakeDao(listOf(bridge))), SavedStateHandle())
        assertTrue(model.state.first { !it.loading }.offline)

        api.answer = { listOf(bridge, books) }
        model.refresh()
        val state = model.state.first { it.places.size == 2 }
        assertFalse(state.offline)
    }
}
