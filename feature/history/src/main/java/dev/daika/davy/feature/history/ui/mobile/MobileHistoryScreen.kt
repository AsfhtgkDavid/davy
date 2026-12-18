package dev.daika.davy.feature.history.ui.mobile

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.daika.davy.core.domain.model.Anime
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.component.EmptyState
import dev.daika.davy.feature.history.HistoryScreenViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileHistoryScreen(
    onBackPressed: () -> Unit,
    onAnimeSelected: (Anime) -> Unit,
    historyScreenViewModel: HistoryScreenViewModel = hiltViewModel()
) {
    val history by historyScreenViewModel.history.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.history_continue_watching),
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { paddingValues ->
        if (history.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.history_empty_title),
                subtitle = stringResource(R.string.history_empty_subtitle),
                modifier = Modifier.padding(paddingValues)
            )
        } else {
            MobileHistoryList(
                history = history,
                onAnimeSelected = onAnimeSelected,
                onRemoveHistoryItem = historyScreenViewModel::removeItem,
                onHistoryItemUpdate = historyScreenViewModel::refreshHistoryItem,
                modifier = Modifier.padding(paddingValues)
            )
        }
    }
}
