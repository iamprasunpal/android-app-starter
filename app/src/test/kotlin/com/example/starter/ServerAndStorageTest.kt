package com.example.starter

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.starter.data.PlacesDatabase
import com.example.starter.data.PlacesRepository
import com.example.starter.data.placesApi
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.net.InetSocketAddress

/** Uses a real web server and a real database, with the sample file that the app downloads. */
@RunWith(AndroidJUnit4::class)
class ServerAndStorageTest {
    private var status = 200
    private var body = File("../sample-api/places.json").readText()
    private val server = HttpServer.create(InetSocketAddress("localhost", 0), 0).apply {
        createContext("/places.json") {
            val bytes = body.toByteArray()
            it.sendResponseHeaders(status, bytes.size.toLong())
            it.responseBody.use { out -> out.write(bytes) }
        }
        start()
    }
    private val database =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PlacesDatabase::class.java).build()
    private val repository =
        PlacesRepository(placesApi("http://localhost:${server.address.port}/"), database.places())

    @After fun after() {
        server.stop(0)
        database.close()
    }

    @Test fun `the sample list is downloaded and saved in order`() = runTest {
        assertTrue(repository.refresh())
        val names = repository.places.first().map { it.name }
        assertEquals(12, names.size)
        assertEquals(names.sortedBy { it.lowercase() }, names)
        assertEquals("Howrah Bridge", repository.place(1).first()?.name)
    }

    @Test fun `broken answers keep the saved list`() = runTest {
        repository.refresh()
        for ((newStatus, newBody) in listOf(500 to "[]", 404 to "", 200 to "<html>", 200 to "[{\"id\": 1}]")) {
            status = newStatus
            body = newBody
            assertFalse("$newStatus $newBody", repository.refresh())
            assertEquals(12, repository.places.first().size)
        }
    }

    @Test fun `new fields from the server are ignored`() = runTest {
        body = """[{"id":7,"name":"A","area":"B","emoji":"C","summary":"D","details":"E","price":5}]"""
        assertTrue(repository.refresh())
        assertEquals(listOf("A"), repository.places.first().map { it.name })
    }
}
