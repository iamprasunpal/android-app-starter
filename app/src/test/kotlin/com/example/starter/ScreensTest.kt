package com.example.starter

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.starter.data.Place
import com.example.starter.ui.AppTheme
import com.example.starter.ui.DetailsScreen
import com.example.starter.ui.PlacesScreen
import com.example.starter.ui.PlacesState
import com.example.starter.ui.brandColors
import com.example.starter.ui.contrast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreensTest {
    @get:Rule val screen = createComposeRule()

    private val opened = mutableListOf<Place>()
    private val searches = mutableListOf<String>()
    private var refreshes = 0

    private fun show(state: PlacesState) = screen.setContent {
        AppTheme { PlacesScreen(state, { searches += it }, { refreshes++ }, { opened += it }) }
    }

    @Test fun `the list opens places and searches`() {
        show(PlacesState(listOf(bridge, books), loading = false, hasPlaces = true))
        screen.onNodeWithText("College Street").performClick()
        screen.onNodeWithText("Search places").performTextInput("boi")
        assertEquals(listOf(books), opened)
        assertEquals(listOf("boi"), searches)
    }

    @Test fun `a search without results says so and can be cleared`() {
        show(PlacesState(search = "beach", loading = false, hasPlaces = true))
        screen.onNodeWithText("Nothing found for “beach”").assertIsDisplayed()
        screen.onNodeWithContentDescription("Clear search").performClick()
        assertEquals(listOf(""), searches)
    }

    @Test fun `offline with a saved list still shows it`() {
        show(PlacesState(listOf(bridge), loading = false, offline = true, hasPlaces = true))
        screen.onNodeWithText("Can't connect. Showing the saved list.").assertIsDisplayed()
        screen.onNodeWithText("Howrah Bridge").assertIsDisplayed()
    }

    @Test fun `offline on the first start offers to try again`() {
        show(PlacesState(loading = false, offline = true))
        screen.onNodeWithText("Try again").performClick()
        assertEquals(1, refreshes)
    }

    @Test fun `details can go back`() {
        var back = 0
        screen.setContent { AppTheme { DetailsScreen(bridge, { back++ }) } }
        screen.onNodeWithText("It opened in 1943.").assertIsDisplayed()
        screen.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, back)
    }

    @Test fun `texts are readable with any brand colour`() {
        val colours = listOf(0xFF2563EB, 0xFFFFEB3B, 0xFFFFFFFF, 0xFF000000, 0xFF808080, 0xFFFF0000, 0xFF00FF88)
        for (colour in colours) for (dark in listOf(false, true)) {
            val c = brandColors(Color(colour), dark)
            for ((text, on) in listOf(
                c.onPrimary to c.primary,
                c.primary to c.surfaceContainerLow,
                c.onPrimaryContainer to c.primaryContainer,
                c.onSurface to c.surface,
                c.onSurfaceVariant to c.surfaceContainerLow,
                c.onSurfaceVariant to c.surfaceContainerHighest,
            )) {
                assertTrue("#${colour.toString(16)} dark=$dark: ${contrast(text, on)}", contrast(text, on) >= 4.5f)
            }
        }
    }
}
