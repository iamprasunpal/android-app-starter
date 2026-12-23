package com.example.starter

import android.app.Application
import com.example.starter.data.PlacesDatabase
import com.example.starter.data.PlacesRepository
import com.example.starter.data.placesApi

class MainApplication : Application() {
    /** Shared by every screen, and made the first time one of them needs it. */
    val places by lazy {
        PlacesRepository(placesApi(BuildConfig.API_URL), PlacesDatabase.open(this).places())
    }
}
