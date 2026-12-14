package com.task.a31daysandroidai.ui.router

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.R
import com.task.a31daysandroidai.data.models.ModelState
import com.task.a31daysandroidai.data.router.Kind
import com.task.a31daysandroidai.data.router.NetworkState
import com.task.a31daysandroidai.ui.settings.RouteLogScreen
import com.task.a31daysandroidai.ui.settings.SettingsScreen

/** Day 14's two tabs. */
enum class RouterTab(val label: String, @param:DrawableRes val icon: Int) {
    CHAT("Chat", R.drawable.ic_chat),
    SETTINGS("Settings", R.drawable.ic_settings),
}

/** Examples on the empty chat, one per kind. */
private val SUGGESTIONS = listOf(
    Kind.SHORT to "What's the capital of Bulgaria?",
    Kind.SUMMARY to "The team meeting moved from Tuesday to Thursday at 10:00 because two people are travelling. " +
        "Bring the Q3 numbers; the client call is still on Friday.",
    Kind.JSON to "Priya is 29 and lives in Pune. Give name, age and city.",
)

/** Day 14 as a small app of its own: a Chat tab and a Settings tab, with the route log inside Settings. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RouterScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: RouterViewModel = viewModel(factory = RouterViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(RouterTab.CHAT) }
    var routeLogOpen by rememberSaveable { mutableStateOf(false) }

    // Back closes the route log, then goes from Settings to Chat, then leaves Day 14.
    BackHandler(enabled = routeLogOpen) { routeLogOpen = false }
    BackHandler(enabled = !routeLogOpen && tab != RouterTab.CHAT) { tab = RouterTab.CHAT }

    // Background = the activity stops, but not for a rotation: reloading a gigabyte for that would be a waste.
    LifecycleStartEffect(viewModel) {
        viewModel.onEvent(RouterEvent.AppStarted)
        onStopOrDispose {
            if (activity?.isChangingConfigurations != true) viewModel.onEvent(RouterEvent.AppStopped)
        }
    }

    // Android 13+: without this permission the download still runs, just without a visible notification.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onEvent(RouterEvent.DownloadClicked)
    }
    val onEvent = { event: RouterEvent ->
        // Offline, the ViewModel shows an error instead of downloading: no point asking for the permission first.
        val needsAsking = event == RouterEvent.DownloadClicked && uiState.online && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsking) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) else viewModel.onEvent(event)
    }

    RouterTheme {
        val imeVisible = WindowInsets.isImeVisible
        Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
                // With the tabs hidden, the content itself must stay above the keyboard and the gesture bar.
                val bottomInsets = if (imeVisible) {
                    Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom))
                } else {
                    Modifier
                }
                Box(Modifier.weight(1f).then(bottomInsets)) {
                    when {
                        tab == RouterTab.CHAT -> ChatTab(uiState, onEvent, onOpenSettings = { tab = RouterTab.SETTINGS })
                        routeLogOpen -> Column {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                                IconButton(onClick = { routeLogOpen = false }) {
                                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back to settings")
                                }
                                Text("Route log", style = MaterialTheme.typography.titleMedium)
                            }
                            RouteLogScreen()
                        }
                        else -> SettingsScreen(onOpenRouteLog = { routeLogOpen = true })
                    }
                }
                // The keyboard needs the room more than the tabs do.
                if (!imeVisible) RouterNavigationBar(tab) { tab = it; routeLogOpen = false }
            }
        }
    }
}

@Composable
private fun RouterNavigationBar(selected: RouterTab, onSelect: (RouterTab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 0.dp) {
        RouterTab.entries.forEach { entry ->
            NavigationBarItem(
                selected = selected == entry,
                onClick = { onSelect(entry) },
                icon = { Icon(painterResource(entry.icon), contentDescription = null) },
                label = { Text(entry.label, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}

@Composable
fun ChatTab(uiState: RouterUiState, onEvent: (RouterEvent) -> Unit, onOpenSettings: () -> Unit) {
    val listState = rememberLazyListState()
    // Follow the newest message, and the reply as it grows.
    val last = uiState.messages.lastOrNull()
    LaunchedEffect(uiState.messages.size, last?.text?.length, last?.blocked, last?.error) {
        if (uiState.messages.isNotEmpty()) listState.animateScrollToItem(uiState.messages.lastIndex)
    }

    Column(Modifier.fillMaxSize()) {
        StatusRow(uiState, onEvent)
        AnimatedVisibility(
            visible = uiState.modelText != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            ModelCard(uiState, onEvent)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (uiState.messages.isEmpty()) {
                EmptyChat(onEvent)
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(uiState.messages, key = { it.id }) { message ->
                        if (message.fromUser) UserBubble(message) else ReplyBubble(message, uiState, onEvent, onOpenSettings)
                    }
                }
            }
        }
        Composer(uiState, onEvent)
    }
}

/** Pills for where answers can come from right now. */
@Composable
private fun StatusRow(uiState: RouterUiState, onEvent: (RouterEvent) -> Unit) {
    val colors = RouterTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
        ) {
            val net = uiState.network
            if (net != null) {
                val icon = when {
                    !net.online -> R.drawable.ic_wifi_off
                    net.metered -> R.drawable.ic_cellular
                    else -> R.drawable.ic_wifi
                }
                StatusPill(icon, uiState.networkText, colors.cloudContainer, colors.onCloudContainer)
            }
            if (uiState.privateAvailable) {
                StatusPill(R.drawable.ic_phone, "On-device ready", colors.deviceContainer, colors.onDeviceContainer)
            }
        }
        AnimatedVisibility(visible = uiState.messages.isNotEmpty()) {
            IconButton(onClick = { onEvent(RouterEvent.ClearClicked) }, enabled = !uiState.sending) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = "Clear the chat")
            }
        }
    }
}

@Composable
private fun StatusPill(@DrawableRes icon: Int, text: String, container: Color, content: Color) {
    Surface(color = container, contentColor = content, shape = PillShape) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/** The on-device model: download, progress, loading or why it failed. */
@Composable
private fun ModelCard(uiState: RouterUiState, onEvent: (RouterEvent) -> Unit) {
    val colors = RouterTheme.colors
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(Modifier.padding(16.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.deviceContainer),
                ) {
                    Icon(
                        painterResource(if (uiState.modelReady) R.drawable.ic_phone else R.drawable.ic_download),
                        contentDescription = null,
                        tint = colors.onDeviceContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text("On-device model", style = MaterialTheme.typography.titleSmall)
                    Text(
                        uiState.modelText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            AnimatedVisibility(visible = uiState.downloadError != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        Icon(painterResource(R.drawable.ic_wifi_off), contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(
                            uiState.downloadError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }
            val progress = uiState.downloadProgress
            when {
                progress != null -> LinearProgressIndicator(
                    progress = { progress },
                    color = colors.device,
                    trackColor = colors.deviceContainer,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
                uiState.modelState == ModelState.Waiting || uiState.modelState == ModelState.Checking ||
                    uiState.device == DeviceStatus.Loading -> LinearProgressIndicator(
                    color = colors.device,
                    trackColor = colors.deviceContainer,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
            }
            when {
                uiState.canDownload -> Button(onClick = { onEvent(RouterEvent.DownloadClicked) }, shape = PillShape) {
                    Icon(painterResource(R.drawable.ic_download), contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        if (uiState.modelState is ModelState.Failed) "Try again" else "Download",
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                uiState.canCancelDownload -> OutlinedButton(onClick = { onEvent(RouterEvent.CancelDownloadClicked) }, shape = PillShape) {
                    Text("Cancel download")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyChat(onEvent: (RouterEvent) -> Unit) {
    val colors = RouterTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp).clip(CircleShape).background(colors.userBubble),
        ) {
            Icon(painterResource(R.drawable.ic_sparkle), contentDescription = null, tint = colors.onUserBubble)
        }
        Spacer(Modifier.height(16.dp))
        Text("Phone or cloud, picked for you", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            "Each answer comes from wherever suits it right now: your network, battery, heat and settings decide.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            SUGGESTIONS.forEach { (kind, text) ->
                SuggestionChip(
                    onClick = { onEvent(RouterEvent.SuggestionClicked(text, kind)) },
                    label = { Text(kind.label + ": " + text.take(28) + if (text.length > 28) "…" else "") },
                    shape = PillShape,
                )
            }
        }
    }
}

@Composable
private fun UserBubble(message: ChatMessage) {
    val colors = RouterTheme.colors
    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp, bottom = 4.dp)) {
            if (message.private) {
                Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = colors.private, modifier = Modifier.size(12.dp))
                Spacer(Modifier.size(4.dp))
            }
            Text(
                message.kind.label + if (message.private) " · private" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            Modifier
                .widthIn(max = 300.dp)
                .clip(UserBubbleShape)
                .background(colors.userBubble)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(message.text, style = MaterialTheme.typography.bodyLarge, color = colors.onUserBubble)
        }
    }
}

@Composable
private fun ReplyBubble(
    message: ChatMessage,
    uiState: RouterUiState,
    onEvent: (RouterEvent) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = RouterTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.widthIn(max = 330.dp)) {
        message.source?.let { source ->
            if (message.onDevice) StatusPill(R.drawable.ic_phone, source, colors.deviceContainer, colors.onDeviceContainer)
            else StatusPill(R.drawable.ic_cloud, source, colors.cloudContainer, colors.onCloudContainer)
        }
        val (container, content) = when {
            message.error != null -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
            message.blocked != null -> colors.privateContainer to MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.surfaceContainerLowest to MaterialTheme.colorScheme.onSurface
        }
        Surface(
            shape = ReplyBubbleShape,
            color = container,
            contentColor = content,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, ReplyBubbleShape),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    message.blocked != null -> {
                        Text(message.blocked, style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (uiState.canDownload) {
                                Button(onClick = { onEvent(RouterEvent.DownloadClicked) }, shape = PillShape) { Text("Download the model") }
                            }
                            if (uiState.offerSettings(message)) {
                                OutlinedButton(onClick = onOpenSettings, shape = PillShape) { Text("Settings") }
                            }
                        }
                    }
                    message.error != null -> {
                        if (message.text.isNotEmpty()) Text(message.text, style = MaterialTheme.typography.bodyLarge)
                        Text(message.error, style = MaterialTheme.typography.bodyLarge)
                        FilledTonalButton(
                            onClick = { onEvent(RouterEvent.RetryClicked(message.id)) },
                            enabled = !uiState.sending,
                            shape = PillShape,
                        ) { Text("Retry") }
                    }
                    message.stopped -> Text(
                        "Stopped.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    message.text.isEmpty() -> TypingDots()
                    else -> SelectionContainer { Text(message.text, style = MaterialTheme.typography.bodyLarge) }
                }
            }
        }
    }
}

/** Three dots that pulse while the first words are on their way. */
@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
        repeat(3) { i ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(600, delayMillis = i * 150, easing = LinearEasing), RepeatMode.Reverse),
                label = "dot$i",
            )
            Box(Modifier.size(8.dp).alpha(alpha).clip(CircleShape).background(MaterialTheme.colorScheme.onSurfaceVariant))
        }
    }
}

/** The floating input card: kind, private switch, text and send. */
@Composable
private fun Composer(uiState: RouterUiState, onEvent: (RouterEvent) -> Unit) {
    val colors = RouterTheme.colors
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Kind.entries.forEach { kind ->
                    FilterChip(
                        selected = uiState.kind == kind,
                        onClick = { onEvent(RouterEvent.KindSelected(kind)) },
                        label = { Text(kind.label) },
                        shape = PillShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(if (uiState.private) colors.privateContainer else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .alpha(if (uiState.canTogglePrivate) 1f else 0.6f),
            ) {
                Icon(
                    painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    tint = if (uiState.private) colors.private else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("Keep this private", style = MaterialTheme.typography.titleSmall)
                    Text(uiState.privateHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = uiState.private,
                    onCheckedChange = { onEvent(RouterEvent.PrivateChanged(it)) },
                    enabled = uiState.canTogglePrivate,
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.private, checkedThumbColor = Color.White),
                )
            }

            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = uiState.text,
                    onValueChange = { onEvent(RouterEvent.TextChanged(it)) },
                    placeholder = { Text(if (uiState.kind == Kind.SHORT) "Ask anything…" else "Paste the text…") },
                    maxLines = 5,
                    shape = MaterialTheme.shapes.large,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f),
                )
                if (uiState.sending) {
                    FilledIconButton(
                        onClick = { onEvent(RouterEvent.StopClicked) },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.size(56.dp),
                    ) { Icon(painterResource(R.drawable.ic_stop), contentDescription = "Stop") }
                } else {
                    val enabled = uiState.canSend
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                if (enabled) colors.userBubble
                                else Brush.linearGradient(List(2) { MaterialTheme.colorScheme.surfaceContainerHighest }),
                            ),
                    ) {
                        IconButton(onClick = { onEvent(RouterEvent.SendClicked) }, enabled = enabled) {
                            Icon(
                                painterResource(R.drawable.ic_send),
                                contentDescription = "Send",
                                tint = if (enabled) colors.onUserBubble else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun ChatTabPreview() {
    RouterTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ChatTab(
                uiState = RouterUiState(
                    network = NetworkState(online = true, metered = true),
                    modelState = ModelState.Downloading(doneMb = 210, totalMb = 584),
                    downloadWifiOnly = false,
                    messages = listOf(
                        ChatMessage(0, fromUser = true, text = "What's the capital of Bulgaria?", kind = Kind.SHORT, private = false),
                        ChatMessage(1, fromUser = false, text = "Sofia.", kind = Kind.SHORT, private = false, source = "Cloud · on-device model not ready"),
                        ChatMessage(2, fromUser = true, text = "My diary entry…", kind = Kind.SUMMARY, private = true),
                        ChatMessage(
                            3, fromUser = false, text = "", kind = Kind.SUMMARY, private = true,
                            blocked = "The on-device model isn't downloaded yet, and the cloud isn't available.",
                        ),
                    ),
                ),
                onEvent = {},
                onOpenSettings = {},
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 860)
@Composable
private fun EmptyChatDarkPreview() {
    RouterTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ChatTab(
                uiState = RouterUiState(
                    network = NetworkState(online = false, metered = false),
                    modelState = ModelState.Ready,
                    device = DeviceStatus.Ready("Device · gemma3-1b-it-int4 (GPU)"),
                    private = true,
                ),
                onEvent = {},
                onOpenSettings = {},
            )
        }
    }
}
