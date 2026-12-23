package com.example.starter.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlacesDao {
    @Query("SELECT * FROM places ORDER BY name COLLATE NOCASE")
    fun all(): Flow<List<Place>>

    @Query("SELECT * FROM places WHERE id = :id")
    fun one(id: Int): Flow<Place?>

    @Insert
    suspend fun add(places: List<Place>)

    @Query("DELETE FROM places")
    suspend fun clear()

    /** In one step, so the screen never shows an empty list in between. */
    @Transaction
    suspend fun replaceAll(places: List<Place>) {
        clear()
        add(places)
    }
}

@Database(entities = [Place::class], version = 1)
abstract class PlacesDatabase : RoomDatabase() {
    abstract fun places(): PlacesDao

    companion object {
        fun open(context: Context): PlacesDatabase =
            Room.databaseBuilder(context, PlacesDatabase::class.java, "places.db").build()
    }
}
