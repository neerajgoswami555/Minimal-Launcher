package com.soft.minimallauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Date
import java.util.Locale

private val SwipeDistance = 56.dp

@Composable
fun LauncherScreen(
    state: LauncherState,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenApp: (AppInfo) -> Unit,
    onAppInfo: (AppInfo) -> Unit,
    onToggleHome: (AppInfo) -> Unit,
    onSetDefault: () -> Unit,
) {
    // Back never leaves a launcher; it only closes the app list.
    BackHandler(onBack = onCloseDrawer)

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedVisibility(visible = !state.drawerOpen, enter = fadeIn(), exit = fadeOut()) {
            HomeScreen(state, onOpenDrawer, onOpenApp, onAppInfo, onToggleHome, onSetDefault)
        }
        AnimatedVisibility(
            visible = state.drawerOpen,
            enter = slideInVertically { it / 4 } + fadeIn(),
            exit = slideOutVertically { it / 4 } + fadeOut(),
        ) {
            AppDrawer(state, onCloseDrawer, onSearch, onOpenApp, onAppInfo, onToggleHome)
        }
    }
}

@Composable
private fun HomeScreen(
    state: LauncherState,
    onOpenDrawer: () -> Unit,
    onOpenApp: (AppInfo) -> Unit,
    onAppInfo: (AppInfo) -> Unit,
    onToggleHome: (AppInfo) -> Unit,
    onSetDefault: () -> Unit,
) {
    val openDrawer by rememberUpdatedState(onOpenDrawer)
    Column(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged < -SwipeDistance.toPx()) openDrawer() },
                ) { _, amount -> dragged += amount }
            }
            .safeDrawingPadding()
            .padding(horizontal = 32.dp, vertical = 24.dp)
    ) {
        Clock()
        Spacer(Modifier.weight(1f))
        if (state.homeApps.isEmpty()) {
            Text(
                stringResource(R.string.home_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            )
        } else {
            state.homeApps.forEach { app ->
                AppRow(app, true, 26, onOpenApp, onAppInfo, onToggleHome)
            }
        }
        Spacer(Modifier.weight(1f))
        if (!state.isDefault) {
            Text(
                stringResource(R.string.set_default),
                modifier = Modifier
                    .clickable(onClick = onSetDefault)
                    .padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 16.sp,
            )
        }
    }
}

@Composable
private fun Clock() {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                now = Date()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    val datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")
    Text(
        DateFormat.getTimeFormat(context).format(now),
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 56.sp,
        fontWeight = FontWeight.Light,
    )
    Text(
        DateFormat.format(datePattern, now).toString(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 18.sp,
    )
}

@Composable
private fun AppDrawer(
    state: LauncherState,
    onClose: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenApp: (AppInfo) -> Unit,
    onAppInfo: (AppInfo) -> Unit,
    onToggleHome: (AppInfo) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // Local text keeps the cursor steady while the results update.
    var text by remember { mutableStateOf("") }

    val close by rememberUpdatedState(onClose)
    val swipePx = with(LocalDensity.current) { SwipeDistance.toPx() }
    val pullDownToClose = remember(swipePx) {
        object : NestedScrollConnection {
            private var pulled = 0f

            override fun onPostScroll(
                consumed: Offset, available: Offset, source: NestedScrollSource,
            ): Offset {
                // Only count a finger pulling down while the list is already at the top.
                if (source == NestedScrollSource.UserInput) {
                    pulled = if (available.y > 0f) pulled + available.y else 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pulled > swipePx) close()
                pulled = 0f
                return Velocity.Zero
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 32.dp)
    ) {
        BasicTextField(
            value = text,
            onValueChange = {
                text = it
                onSearch(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp)
                .focusRequester(focusRequester),
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall.copy(
                color = MaterialTheme.colorScheme.onBackground,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(
                onGo = { if (text.isNotBlank()) state.results.firstOrNull()?.let(onOpenApp) },
            ),
            decorationBox = { field ->
                Box {
                    if (text.isEmpty()) {
                        Text(
                            stringResource(R.string.search_apps),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    }
                    field()
                }
            },
        )
        if (state.results.isEmpty() && text.isNotBlank()) {
            Text(
                stringResource(R.string.no_apps_found),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 18.sp,
            )
        }
        LazyColumn(
            Modifier
                .fillMaxSize()
                .nestedScroll(pullDownToClose)
        ) {
            items(state.results, key = { it.key }) { app ->
                AppRow(app, app.key in state.homeKeys, 20, onOpenApp, onAppInfo, onToggleHome)
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AppRow(
    app: AppInfo,
    onHome: Boolean,
    textSize: Int,
    onOpen: (AppInfo) -> Unit,
    onInfo: (AppInfo) -> Unit,
    onToggleHome: (AppInfo) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Text(
            app.label,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onLongClick = { menuOpen = true }) { onOpen(app) }
                .padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = textSize.sp,
            maxLines = 1,
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (onHome) R.string.remove_from_home else R.string.add_to_home
                        )
                    )
                },
                onClick = {
                    menuOpen = false
                    onToggleHome(app)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.app_info)) },
                onClick = {
                    menuOpen = false
                    onInfo(app)
                },
            )
        }
    }
}
