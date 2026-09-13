package com.taka.encfilereader.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.taka.encfilereader.ui.states.HistoryUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDrawer(
    padding: PaddingValues,
    histories: List<HistoryUiState>,
    onItem: (item: HistoryUiState) -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier
            .fillMaxWidth(fraction = 0.7f)
            .padding(padding),
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        Text(
            text = "履歴",
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium
        )

        HorizontalDivider()

        if (histories.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 4.dp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(2.dp)
            ) {
                items(histories) { item ->
                    HistoryItem(item) {
                        onItem(item)
                    }
                }
            }
        }
    }
}