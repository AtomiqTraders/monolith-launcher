package dev.monolith.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.monolith.launcher.data.AppEntry
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SystemStatus(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isOnline: Boolean = true
)

@Composable
fun LauncherScreen(
    apps: List<AppEntry>,
    pinnedPackages: List<String>,
    systemStatus: SystemStatus,
    isDefaultLauncher: Boolean,
    onLaunchApp: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onOpenHomeSettings: () -> Unit
) {
    var drawerOpen by remember { mutableStateOf(false) }
    var autoFocusSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAppForMenu by remember { mutableStateOf<AppEntry?>(null) }

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L)
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val secFormat = remember { SimpleDateFormat("ss", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE // dd MMM yyyy", Locale.getDefault()) }

    val pinnedApps = remember(apps, pinnedPackages) {
        val map = apps.associateBy { it.packageName }
        pinnedPackages.mapNotNull { map[it] }
    }

    BackHandler(enabled = drawerOpen) {
        drawerOpen = false
        searchQuery = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoColors.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount < -28f) {
                            autoFocusSearch = false
                            drawerOpen = true
                        }
                    }
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            TilingWindow(
                title = "SYS::STATUS",
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateFormat.format(now).uppercase(Locale.getDefault()),
                        style = MonoType.LabelMono,
                        color = MonoColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (systemStatus.isOnline) "NET:OK" else "NET:OFF",
                            style = MonoType.LabelMono,
                            color = if (systemStatus.isOnline) MonoColors.TextSecondary else MonoColors.TextMuted
                        )
                        val batPrefix = if (systemStatus.isCharging) "CHG" else "BAT"
                        Text(
                            text = "$batPrefix:${systemStatus.batteryPercent}%",
                            style = MonoType.LabelMono,
                            color = MonoColors.TextPrimary
                        )
                    }
                }
            }

            TilingWindow(
                title = "TIME::CORE",
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 26.dp)
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeFormat.format(now),
                            style = MonoType.ClockLarge
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ":${secFormat.format(now)}",
                            style = MonoType.ClockSeconds,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${apps.size} PACKAGES INDEXED // ${pinnedApps.size} PINNED",
                        style = MonoType.LabelMono,
                        color = MonoColors.TextMuted
                    )
                }
            }

            TilingWindow(
                title = "WORKSPACE::PINNED",
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (pinnedApps.isEmpty()) {
                        Text(
                            text = "NO PINNED APPS — LONG PRESS IN DRAWER TO PIN",
                            style = MonoType.LabelMono,
                            color = MonoColors.TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        pinnedApps.forEachIndexed { idx, app ->
                            PinnedAppRow(
                                index = idx + 1,
                                app = app,
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { selectedAppForMenu = app }
                            )
                            if (idx < pinnedApps.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = MonoColors.Border)
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isDefaultLauncher) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MonoColors.Border)
                            .background(MonoColors.Surface)
                            .clickable { onOpenHomeSettings() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "[!] SET MONOLITH AS DEFAULT LAUNCHER ->",
                            style = MonoType.LabelMono,
                            color = MonoColors.TextPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, MonoColors.Border)
                            .background(MonoColors.Surface)
                            .clickable {
                                autoFocusSearch = false
                                drawerOpen = true
                            }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "[ ALL APPS ]",
                            style = MonoType.LabelMono,
                            color = MonoColors.TextPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, MonoColors.BorderActive)
                            .background(MonoColors.SurfaceElevated)
                            .clickable {
                                autoFocusSearch = true
                                drawerOpen = true
                            }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "[ > SEARCH ]",
                            style = MonoType.LabelMono,
                            color = MonoColors.TextPrimary
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 }
        ) {
            AppDrawerOverlay(
                apps = apps,
                query = searchQuery,
                autoFocus = autoFocusSearch,
                onQueryChange = { searchQuery = it },
                onClose = {
                    drawerOpen = false
                    searchQuery = ""
                },
                onLaunchApp = { pkg ->
                    drawerOpen = false
                    searchQuery = ""
                    onLaunchApp(pkg)
                },
                onLongPressApp = { app ->
                    selectedAppForMenu = app
                }
            )
        }

        selectedAppForMenu?.let { app ->
            AppContextDialog(
                app = app,
                onDismiss = { selectedAppForMenu = null },
                onTogglePin = {
                    onTogglePin(app.packageName)
                    selectedAppForMenu = null
                },
                onAppInfo = {
                    onAppInfo(app.packageName)
                    selectedAppForMenu = null
                },
                onUninstall = {
                    onUninstallApp(app.packageName)
                    selectedAppForMenu = null
                }
            )
        }
    }
}

@Composable
private fun TilingWindow(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .border(1.dp, MonoColors.Border)
            .background(MonoColors.Surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MonoColors.Black)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MonoType.LabelMono,
                color = MonoColors.TextMuted
            )
            Text(
                text = "[]",
                style = MonoType.LabelMono,
                color = MonoColors.TextMuted
            )
        }
        HorizontalDivider(thickness = 1.dp, color = MonoColors.Border)
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedAppRow(
    index: Int,
    app: AppEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = index.toString().padStart(2, '0'),
                style = MonoType.IndexMono
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = app.label.uppercase(Locale.getDefault()),
                style = MonoType.AppItem,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "->",
            style = MonoType.IndexMono
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawerOverlay(
    apps: List<AppEntry>,
    query: String,
    autoFocus: Boolean,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (AppEntry) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }

    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoColors.Black)
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MonoColors.BorderActive)
                .background(MonoColors.Surface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "> ",
                    style = MonoType.AppItem,
                    color = MonoColors.TextSecondary
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "FILTER PACKAGES...",
                            style = MonoType.AppItem,
                            color = MonoColors.TextMuted
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MonoType.AppItem,
                        cursorBrush = SolidColor(MonoColors.TextPrimary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                if (filtered.size == 1) {
                                    onLaunchApp(filtered.first().packageName)
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "[ESC]",
                style = MonoType.LabelMono,
                color = MonoColors.TextSecondary,
                modifier = Modifier.clickable { onClose() }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, MonoColors.Border)
                .background(MonoColors.Surface)
        ) {
            itemsIndexed(filtered, key = { _, item -> item.packageName }) { idx, app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onLaunchApp(app.packageName) },
                            onLongClick = { onLongPressApp(app) }
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.label,
                        style = MonoType.AppItem,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (app.isPinned) {
                        Text(
                            text = "[PIN]",
                            style = MonoType.LabelMono,
                            color = MonoColors.TextMuted
                        )
                    }
                }
                if (idx < filtered.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = MonoColors.Border)
                }
            }
        }
    }
}

@Composable
private fun AppContextDialog(
    app: AppEntry,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MonoColors.BorderActive)
                .background(MonoColors.Black)
        ) {
            Text(
                text = "APP // ${app.label.uppercase(Locale.getDefault())}",
                style = MonoType.LabelMono,
                color = MonoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(14.dp)
            )
            HorizontalDivider(thickness = 1.dp, color = MonoColors.Border)

            DialogActionRow(
                label = if (app.isPinned) "UNPIN FROM WORKSPACE" else "PIN TO WORKSPACE",
                onClick = onTogglePin
            )
            HorizontalDivider(thickness = 1.dp, color = MonoColors.Border)
            DialogActionRow(label = "APP INFO", onClick = onAppInfo)
            HorizontalDivider(thickness = 1.dp, color = MonoColors.Border)
            DialogActionRow(label = "UNINSTALL", onClick = onUninstall)
            HorizontalDivider(thickness = 1.dp, color = MonoColors.Border)
            DialogActionRow(label = "CANCEL", onClick = onDismiss, muted = true)
        }
    }
}

@Composable
private fun DialogActionRow(
    label: String,
    onClick: () -> Unit,
    muted: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            style = MonoType.LabelMono,
            color = if (muted) MonoColors.TextMuted else MonoColors.TextPrimary
        )
    }
}
