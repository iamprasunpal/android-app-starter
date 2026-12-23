package com.example.starter.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** One item in the list. The same class is read from the server and saved on the phone. */
@Serializable
@Entity(tableName = "places")
data class Place(
    @PrimaryKey val id: Int,
    val name: String,
    val area: String,
    val emoji: String,
    val summary: String,
    val details: String,
)
