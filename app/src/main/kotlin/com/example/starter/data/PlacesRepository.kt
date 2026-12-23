package com.example.starter.data

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** Screens always show what is saved on the phone. The server only updates that copy. */
class PlacesRepository(private val api: PlacesApi, private val saved: PlacesDao) {
    val places: Flow<List<Place>> = saved.all()

    fun place(id: Int): Flow<Place?> = saved.one(id)

    /** Gets the newest list. Gives false, and keeps the saved list, when that doesn't work. */
    suspend fun refresh(): Boolean = try {
        saved.replaceAll(api.places().distinctBy { it.id })
        true
    } catch (_: IOException) {
        false
    } catch (_: HttpException) {
        false
    } catch (_: SerializationException) {
        false
    }
}
