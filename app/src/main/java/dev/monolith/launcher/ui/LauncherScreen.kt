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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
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

private enum class KeyMode {
    ABC, SYM, KAOMOJI, EMOJI
}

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
    var showKeyboard by remember { mutableStateOf(false) }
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
        showKeyboard = false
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
                            showKeyboard = false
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
                                showKeyboard = false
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
                                showKeyboard = true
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
                keyboardVisible = showKeyboard,
                onToggleKeyboard = { showKeyboard = !showKeyboard },
                onQueryChange = { searchQuery = it },
                onClose = {
                    drawerOpen = false
                    showKeyboard = false
                    searchQuery = ""
                },
                onLaunchApp = { pkg ->
                    drawerOpen = false
                    showKeyboard = false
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
    keyboardVisible: Boolean,
    onToggleKeyboard: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (AppEntry) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copiedNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedNotice) {
        if (copiedNotice != null) {
            delay(1500L)
            copiedNotice = null
        }
    }

    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }

    var cursorVisible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            cursorVisible = !cursorVisible
            delay(500L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MonoColors.Black)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MonoColors.BorderActive)
                .background(MonoColors.Surface)
                .clickable { onToggleKeyboard() }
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
                if (copiedNotice != null) {
                    Text(
                        text = "COPIED: $copiedNotice",
                        style = MonoType.LabelMono,
                        color = MonoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (query.isEmpty()) {
                    Text(
                        text = if (cursorVisible) "_" else " ",
                        style = MonoType.AppItem,
                        color = MonoColors.TextPrimary
                    )
                    Text(
                        text = " FILTER PACKAGES",
                        style = MonoType.AppItem,
                        color = MonoColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = query + if (cursorVisible) "_" else "",
                        style = MonoType.AppItem,
                        color = MonoColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (query.isNotEmpty()) {
                    Text(
                        text = "[CPY]",
                        style = MonoType.LabelMono,
                        color = MonoColors.TextPrimary,
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString(query))
                            copiedNotice = query
                        }
                    )
                    Text(
                        text = "[CLR]",
                        style = MonoType.LabelMono,
                        color = MonoColors.TextSecondary,
                        modifier = Modifier.clickable { onQueryChange("") }
                    )
                }
                Text(
                    text = "[ESC]",
                    style = MonoType.LabelMono,
                    color = MonoColors.TextSecondary,
                    modifier = Modifier.clickable { onClose() }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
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

        if (keyboardVisible) {
            Spacer(modifier = Modifier.height(10.dp))
            MonolithKeyboard(
                canGo = filtered.isNotEmpty(),
                onKey = { char -> onQueryChange(query + char) },
                onCopyItem = { item ->
                    clipboard.setText(AnnotatedString(item))
                    copiedNotice = item
                    onQueryChange(query + item)
                },
                onBackspace = {
                    if (query.isNotEmpty()) onQueryChange(query.dropLast(1))
                },
                onClear = { onQueryChange("") },
                onGo = {
                    filtered.firstOrNull()?.let { onLaunchApp(it.packageName) }
                },
                onHide = onToggleKeyboard
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MonolithKeyboard(
    canGo: Boolean,
    onKey: (String) -> Unit,
    onCopyItem: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onGo: () -> Unit,
    onHide: () -> Unit
) {
    var mode by remember { mutableStateOf(KeyMode.ABC) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MonoColors.Border)
            .background(MonoColors.Black)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        when (mode) {
            KeyMode.ABC -> {
                val r1 = listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P")
                val r2 = listOf("A", "S", "D", "F", "G", "H", "J", "K", "L")
                val r3 = listOf("Z", "X", "C", "V", "B", "N", "M")

                KeyRow(r1) { onKey(it.lowercase(Locale.getDefault())) }
                Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                    KeyRow(r2) { onKey(it.lowercase(Locale.getDefault())) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    r3.forEach { key ->
                        KeyCap(
                            label = key,
                            modifier = Modifier.weight(1f),
                            onClick = { onKey(key.lowercase(Locale.getDefault())) }
                        )
                    }
                    DelKey(
                        modifier = Modifier.weight(1.6f),
                        onClick = onBackspace,
                        onLongClick = onClear
                    )
                }
            }

            KeyMode.SYM -> {
                val r1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
                val r2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
                val r3 = listOf("*", "'", ":", ";", "!", "?", ".", ",")

                KeyRow(r1) { onKey(it) }
                KeyRow(r2) { onKey(it) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    r3.forEach { key ->
                        KeyCap(
                            label = key,
                            modifier = Modifier.weight(1f),
                            onClick = { onKey(key) }
                        )
                    }
                    DelKey(
                        modifier = Modifier.weight(1.8f),
                        onClick = onBackspace,
                        onLongClick = onClear
                    )
                }
            }

            KeyMode.KAOMOJI -> {
                val rows = listOf(
                    listOf("T^T", "(¬_¬)", "¯\\_(ツ)_/¯", "(╥_╥)"),
                    listOf("(•_•)", "ಠ_ಠ", "(ง'̀-'́)ง", "ʕ•ᴥ•ʔ"),
                    listOf(">_<", "—_—", "(≧▽≦)", "(╯°□°)╯︵┻━┻")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEach { doodle ->
                            KeyCap(
                                label = doodle,
                                modifier = Modifier.weight(1f),
                                isCompact = true,
                                onClick = { onCopyItem(doodle) }
                            )
                        }
                    }
                }
            }

            KeyMode.EMOJI -> {
                val rows = listOf(
                    listOf("🖤", "💀", "⚡", "🔥", "⚔️", "🌙"),
                    listOf("👁️", "✅", "❌", "📌", "🔒", "🎯"),
                    listOf("💻", "📱", "🎧", "☕", "🥀", "🗿")
                )
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEach { emo ->
                            KeyCap(
                                label = emo,
                                modifier = Modifier.weight(1f),
                                onClick = { onCopyItem(emo) }
                            )
                        }
                    }
                }
            }
        }

        // Bottom control row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeyCap(
                label = if (mode == KeyMode.SYM) "ABC" else "123",
                modifier = Modifier.weight(1.2f),
                isAction = true,
                onClick = { mode = if (mode == KeyMode.SYM) KeyMode.ABC else KeyMode.SYM }
            )
            KeyCap(
                label = if (mode == KeyMode.KAOMOJI) "ABC" else "^_^",
                modifier = Modifier.weight(1.1f),
                isAction = true,
                onClick = { mode = if (mode == KeyMode.KAOMOJI) KeyMode.ABC else KeyMode.KAOMOJI }
            )
            KeyCap(
                label = if (mode == KeyMode.EMOJI) "ABC" else "EMO",
                modifier = Modifier.weight(1.1f),
                isAction = true,
                onClick = { mode = if (mode == KeyMode.EMOJI) KeyMode.ABC else KeyMode.EMOJI }
            )
            KeyCap(
                label = "SPACE",
                modifier = Modifier.weight(2.2f),
                onClick = { onKey(" ") }
            )
            KeyCap(
                label = "v",
                modifier = Modifier.weight(0.9f),
                isAction = true,
                onClick = onHide
            )
            KeyCap(
                label = "GO",
                modifier = Modifier.weight(1.3f),
                isHighlighted = canGo,
                onClick = onGo
            )
        }
    }
}

@Composable
private fun KeyRow(keys: List<String>, onKey: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        keys.forEach { key ->
            KeyCap(
                label = key,
                modifier = Modifier.weight(1f),
                onClick = { onKey(key) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DelKey(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .border(1.dp, MonoColors.Border)
            .background(MonoColors.SurfaceElevated)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "DEL",
            style = MonoType.LabelMono,
            color = MonoColors.TextPrimary
        )
    }
}

@Composable
private fun KeyCap(
    label: String,
    modifier: Modifier = Modifier,
    isAction: Boolean = false,
    isHighlighted: Boolean = false,
    isCompact: Boolean = false,
    onClick: () -> Unit
) {
    val borderColor = if (isHighlighted) MonoColors.BorderActive else MonoColors.Border
    val bgColor = when {
        isHighlighted -> MonoColors.SurfaceElevated
        isAction -> MonoColors.Black
        else -> MonoColors.Surface
    }
    Box(
        modifier = modifier
            .height(44.dp)
            .border(1.dp, borderColor)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = if (isCompact || label.length > 1) MonoType.LabelMono else MonoType.AppItem,
            color = MonoColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
