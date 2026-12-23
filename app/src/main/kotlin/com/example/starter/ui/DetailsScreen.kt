package com.example.starter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.example.starter.R
import com.example.starter.data.Place

/** The place is null for a moment while it is read from the phone, or if the server removed it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(place: Place?, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                    }
                },
            )
        },
    ) { space ->
        if (place == null) return@Scaffold
        Box(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(space),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                EmojiTile(place.emoji, size = 112)
                Column {
                    Text(
                        place.name,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(place.area, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                }
                Text(place.details, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun DetailsScreenPreview() {
    AppTheme {
        DetailsScreen(Place(1, "Howrah Bridge", "Howrah", "🌉", "", "It opened in 1943 and has no nuts or bolts."), {})
    }
}
