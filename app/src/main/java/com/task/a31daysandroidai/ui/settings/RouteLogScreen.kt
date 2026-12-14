package com.task.a31daysandroidai.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.data.router.Decision
import com.task.a31daysandroidai.data.router.Kind
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme

@Composable
fun RouteLogScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: RouteLogViewModel = viewModel(factory = RouteLogViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RouteLogContent(uiState.decisions, modifier, contentPadding)
}

@Composable
fun RouteLogContent(
    decisions: List<Decision>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    if (decisions.isEmpty()) {
        Text(
            "No answers yet. The router's last 50 decisions show up here.",
            modifier = modifier.padding(contentPadding).padding(16.dp),
        )
        return
    }
    LazyColumn(modifier.fillMaxSize(), contentPadding = contentPadding) {
        itemsIndexed(decisions) { i, d ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        "${d.kind.label} · ${d.routeText()}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(d.timeText(), style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    d.why + if (d.fellBack) " · fell back" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (d.fellBack) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteLogPreview() {
    _31DaysAndroidAITheme {
        RouteLogContent(
            listOf(
                Decision(Kind.SHORT, "DEVICE", "offline", fellBack = false, totalMs = 1340),
                Decision(Kind.SUMMARY, "CLOUD", "better in the cloud for this task", fellBack = true, totalMs = 9400),
            ),
        )
    }
}
