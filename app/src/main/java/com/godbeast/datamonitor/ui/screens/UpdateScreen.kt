package com.godbeast.datamonitor.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.godbeast.datamonitor.BuildConfig
import com.godbeast.datamonitor.R
import com.godbeast.datamonitor.data.update.ApkInstaller
import com.godbeast.datamonitor.data.update.AppReleaseInfo
import com.godbeast.datamonitor.data.update.ChangelogCategory
import com.godbeast.datamonitor.data.update.ChangelogSection
import com.godbeast.datamonitor.ui.components.WavyDownloadProgressView
import com.godbeast.datamonitor.ui.viewmodels.UpdatePhase
import com.godbeast.datamonitor.ui.viewmodels.UpdateUiState
import com.godbeast.datamonitor.ui.viewmodels.UpdateViewModel
import java.util.Locale

private val FeatureBlue = Color(0xFF4C8DFF)
private val FixAmber = Color(0xFFE0A030)
private val PerfGreen = Color(0xFF34C759)

@Composable
fun UpdateScreen(
    viewModel: UpdateViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    BackHandler(onBack = onClose)

    val installSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onReturnedFromInstallSettings()
    }

    // Also resume installation if the user toggled "Allow from this source" and pressed Back
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onReturnedFromInstallSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val latest = uiState.latestRelease ?: return
    val currentVersion = BuildConfig.VERSION_NAME

    val appIconBitmap = remember(context) {
        runCatching {
            context.packageManager.getApplicationIcon(context.packageName).toBitmap(128, 128).asImageBitmap()
        }.getOrNull()
    }

    // The download stays visible at 100% while Android asks for install permission.
    val phase = if (uiState.needsInstallPermissionPrompt) UpdatePhase.Installing else uiState.phase
    val headerTitle = when (phase) {
        is UpdatePhase.Downloading -> stringResource(R.string.update_screen_title_downloading)
        UpdatePhase.Installing -> stringResource(R.string.update_screen_title_installing)
        else -> stringResource(R.string.update_screen_title_available)
    }

    val headerSubtitle = "${stringResource(R.string.app_name)} · v$currentVersion → v${latest.versionClean}"

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = stringResource(R.string.cd_app_icon),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = headerTitle,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
                        label = "UpdateHeaderTitle",
                    ) { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedContent(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                targetState = phase,
                // Keep one animation running through all progress events and the handoff to Android.
                contentKey = {
                    when (it) {
                        is UpdatePhase.Downloading, UpdatePhase.Installing -> UpdatePhase.Downloading::class
                        else -> it::class
                    }
                },
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f)) togetherWith
                        (fadeOut(tween(180)) + scaleOut(targetScale = 0.98f))
                },
                label = "UpdatePhaseContent",
            ) { current ->
                when (current) {
                    is UpdatePhase.Downloading, UpdatePhase.Installing -> {
                        val download = (current as? UpdatePhase.Downloading)?.progress
                        val status = when {
                            uiState.needsInstallPermissionPrompt -> R.string.update_perm_install_title
                            download == null -> R.string.update_status_confirm_install
                            download.bytesDownloaded == 0L -> R.string.update_status_connecting
                            else -> R.string.update_status_downloading_apk
                        }
                        WavyDownloadProgressView(
                            progress = download,
                            status = stringResource(status),
                        )
                    }
                    is UpdatePhase.Error -> Box(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = current.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                    }
                    UpdatePhase.Overview -> LatestUpdateOverview("v$currentVersion", latest)
                }
            }

            UpdateActions(uiState, viewModel, onClose)
        }
    }

    if (uiState.needsInstallPermissionPrompt) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissInstallPermissionPrompt() },
            title = { Text(stringResource(R.string.update_perm_install_title)) },
            text = { Text(stringResource(R.string.update_perm_install_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        installSettingsLauncher.launch(ApkInstaller.createUnknownSourcesIntent(context))
                    },
                ) {
                    Text(stringResource(R.string.update_perm_install_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissInstallPermissionPrompt() }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun UpdateActions(state: UpdateUiState, viewModel: UpdateViewModel, onClose: () -> Unit) {
    val downloading = state.phase is UpdatePhase.Downloading
    val readyToInstall = state.phase == UpdatePhase.Overview && state.downloadedApk != null
    val action = when {
        downloading || state.phase == UpdatePhase.Installing || state.needsInstallPermissionPrompt -> null
        state.phase is UpdatePhase.Error -> R.string.update_btn_retry
        readyToInstall -> R.string.update_btn_install
        state.latestRelease?.apkDownloadUrl != null -> R.string.update_btn_download
        else -> null
    }
    val buttonModifier = Modifier.fillMaxWidth().height(46.dp)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (action != null) {
            Button(
                onClick = if (readyToInstall) viewModel::triggerInstall else viewModel::startDownload,
                modifier = buttonModifier,
                shape = CircleShape,
            ) {
                if (action == R.string.update_btn_download) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(action), fontWeight = FontWeight.Bold)
            }
        }
        OutlinedButton(
            onClick = if (downloading) viewModel::cancelDownload else onClose,
            modifier = buttonModifier,
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(
                text = stringResource(if (downloading) R.string.update_btn_cancel else R.string.update_btn_close),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun LatestUpdateOverview(
    currentVersion: String,
    release: AppReleaseInfo,
) {
    val metaText = buildList {
        if (release.relativeDate.isNotBlank()) add(release.relativeDate)
        if (release.apkSizeBytes > 0L) {
            add(String.format(Locale.ENGLISH, "%.1f MB", release.apkSizeBytes / (1024.0 * 1024.0)))
        }
    }.joinToString(" · ")

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VersionPill(
                    text = currentVersion,
                    bg = MaterialTheme.colorScheme.surfaceContainerHighest,
                    fg = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "→",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                VersionPill(
                    text = "v${release.versionClean}",
                    bg = MaterialTheme.colorScheme.primaryContainer,
                    fg = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = metaText,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (release.apkDownloadUrl == null) {
            Text(stringResource(R.string.update_no_apk), style = MaterialTheme.typography.bodySmall)
        }
        if (release.sections.isEmpty()) {
            Text(
                text = stringResource(R.string.update_no_changelog_entries),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp),
            )
        }
        release.sections.forEach { ChangelogCategoryCard(it) }
    }
}

@Composable
private fun VersionPill(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

@Composable
private fun ChangelogCategoryCard(section: ChangelogSection) {
    val (accent: Color, icon: ImageVector) = when (section.category) {
        ChangelogCategory.NEW -> FeatureBlue to Icons.Rounded.AutoAwesome
        ChangelogCategory.FIXES -> FixAmber to Icons.Rounded.BugReport
        ChangelogCategory.PERFORMANCE -> PerfGreen to Icons.Rounded.Speed
        ChangelogCategory.OTHER -> MaterialTheme.colorScheme.secondary to Icons.Rounded.Tune
    }

    var showAll by remember(section) { mutableStateOf(false) }
    val collapseThreshold = 6
    val visibleItems = if (showAll || section.items.size <= collapseThreshold) {
        section.items
    } else {
        section.items.take(collapseThreshold)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = accent.copy(alpha = 0.2f),
                    modifier = Modifier.size(24.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = section.items.size.toString(),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            visibleItems.forEachIndexed { idx, itemText ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = highlightIssueRefs(itemText, FeatureBlue),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp,
                    )
                }
                if (idx < visibleItems.lastIndex || section.items.size > collapseThreshold) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                }
            }

            if (section.items.size > collapseThreshold) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAll = !showAll }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (showAll) {
                            stringResource(R.string.update_show_less)
                        } else {
                            stringResource(R.string.update_show_all, section.items.size)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showAll) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

private val issueRef = Regex("#[0-9]+")

private fun highlightIssueRefs(text: String, accentColor: Color) = buildAnnotatedString {
    var lastIndex = 0
    issueRef.findAll(text).forEach { match ->
        append(text.substring(lastIndex, match.range.first))
        withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.SemiBold)) {
            append(match.value)
        }
        lastIndex = match.range.last + 1
    }
    if (lastIndex < text.length) {
        append(text.substring(lastIndex))
    }
}
