package com.example.ui.screens

import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Storage
import java.text.NumberFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DbStats
import com.example.data.pack.PackDescriptor
import com.example.data.pack.PackInstallState
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UiLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.vm.SettingsViewModel
import kotlinx.coroutines.launch

private data class DataLicenseSource(
    val name: String,
    val license: String,
    val role: String,
    val url: String,
)

private val LICENSE_SOURCES = listOf(
    DataLicenseSource(
        name = "Kaikki.org / Wiktionary",
        license = "CC BY-SA 4.0",
        role = "Structured definitions, examples, IPA phonetics, verb forms (V1/V2/V3/V-ing), EN synonyms & antonyms.",
        url = "https://kaikki.org/",
    ),
    DataLicenseSource(
        name = "WordNet Bahasa (wn-msa)",
        license = "MIT License",
        role = "Indonesian semantic links, synsets, synonyms & antonyms filtered to Indonesian/Both (I/B) verified tags.",
        url = "https://github.com/wn-msa/wn-msa",
    ),
    DataLicenseSource(
        name = "FreeDict (eng-ind / ind-eng)",
        license = "GPL / CC BY-SA",
        role = "Concise 1-line short glosses for instant autocomplete and direct ID↔EN translation mappings.",
        url = "https://freedict.org/",
    ),
)

@Composable
fun AboutScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val packState by viewModel.packState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var manifestUrlInput by remember { mutableStateOf("") }
    var showRemoveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(prefs.packManifestUrl) {
        if (manifestUrlInput.isBlank() && prefs.packManifestUrl.isNotBlank()) {
            manifestUrlInput = prefs.packManifestUrl
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importPackUri(uri) {
                scope.launch {
                    snackbarHostState.showSnackbar(strings.packInstalledToast)
                }
            }
        }
    }

    if (showRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = { Text(strings.packRemoveDialogTitle) },
            text = { Text(strings.packRemoveDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveDialog = false
                        viewModel.removeInstalledPack {
                            scope.launch {
                                snackbarHostState.showSnackbar(strings.packRemovedToast)
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_remove_pack_button"),
                ) {
                    Text(
                        text = strings.packRemoveButton,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) {
                    Text(strings.historyCancel)
                }
            },
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .testTag("about_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            // Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("about_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.detailBackDesc,
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 2.dp,
                        color = Color(0xFFEEF2F5),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_kamus_foreground),
                            contentDescription = strings.appName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.aboutTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = strings.aboutTagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Preferences Card: UI Language & Theme Mode
            item(key = "preferences") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = strings.settingsSectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        // Language Switcher
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.settingsLanguageLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val langs = listOf(
                                    UiLanguage.EN to strings.settingsLanguageEn,
                                    UiLanguage.ID to strings.settingsLanguageId,
                                )
                                langs.forEachIndexed { index, (lang, label) ->
                                    SegmentedButton(
                                        selected = prefs.uiLanguage == lang,
                                        onClick = { viewModel.setUiLanguage(lang) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = langs.size,
                                        ),
                                        modifier = Modifier.testTag("lang_toggle_${lang.code}"),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }

                        // Theme Switcher
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.settingsThemeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                val modes = listOf(
                                    ThemeMode.SYSTEM to strings.settingsThemeSystem,
                                    ThemeMode.LIGHT to strings.settingsThemeLight,
                                    ThemeMode.DARK to strings.settingsThemeDark,
                                )
                                modes.forEachIndexed { index, (mode, label) ->
                                    SegmentedButton(
                                        selected = prefs.themeMode == mode,
                                        onClick = { viewModel.setThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = modes.size,
                                        ),
                                        modifier = Modifier.testTag("theme_toggle_${mode.key}"),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Offline Dictionary Pack Manager (one-tap GitHub Release download + local import)
            item(key = "pack_manager") {
                OfflinePackManagerCard(
                    packState = packState,
                    defaultPack = viewModel.defaultPack,
                    stats = stats,
                    manifestUrl = manifestUrlInput,
                    onManifestUrlChange = { manifestUrlInput = it },
                    onDefaultDownloadClick = {
                        viewModel.downloadDefaultPack {
                            scope.launch {
                                snackbarHostState.showSnackbar(strings.packInstalledToast)
                            }
                        }
                    },
                    onCustomDownloadClick = {
                        viewModel.downloadPack(manifestUrlInput) {
                            scope.launch {
                                snackbarHostState.showSnackbar(strings.packInstalledToast)
                            }
                        }
                    },
                    onImportClick = {
                        importLauncher.launch(
                            arrayOf(
                                "application/octet-stream",
                                "application/gzip",
                                "application/x-gzip",
                                "application/x-sqlite3",
                                "*/*",
                            ),
                        )
                    },
                    onCancelClick = viewModel::cancelPackOperation,
                    onRemoveClick = { showRemoveDialog = true },
                    formatBytes = { bytes -> Formatter.formatShortFileSize(context, bytes) },
                )
            }

            // Offline DB Stats
            item(key = "db_stats") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = strings.dbStatsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        StatRow(strings.dbEntriesLabel, stats?.entryCount?.toString() ?: "...")
                        StatRow(strings.dbInflectionsLabel, stats?.inflectionCount?.toString() ?: "...")
                        StatRow(strings.dbVersionLabel, stats?.seedVersion ?: "...")
                        if (stats?.isFullPack == true && (stats?.installedSizeBytes ?: 0L) > 0L) {
                            StatRow(
                                strings.packSizeLabel,
                                Formatter.formatShortFileSize(context, stats?.installedSizeBytes ?: 0L),
                            )
                        }
                        StatRow(strings.dbStorageLabel, strings.dbStorageValue, isLast = true)
                    }
                }
            }

            // Data Sources & Licenses (Roadmap Mandatory Attribution)
            item(key = "licenses") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = strings.licensesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.licensesSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        LICENSE_SOURCES.forEachIndexed { idx, source ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { uriHandler.openUri(source.url) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("license_source_$idx"),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = source.name,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = strings.licenseOpenLink,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = source.license,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = source.role,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (idx < LICENSE_SOURCES.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Architecture & Zero-Bloat Notes
            item(key = "notes") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoNoteCard(
                        icon = Icons.Rounded.Layers,
                        title = strings.architectureNoteTitle,
                        body = strings.architectureNoteBody,
                    )
                    InfoNoteCard(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = strings.ttsNoticeTitle,
                        body = strings.ttsNoticeBody,
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun OfflinePackManagerCard(
    packState: PackInstallState,
    defaultPack: PackDescriptor,
    stats: DbStats?,
    manifestUrl: String,
    onManifestUrlChange: (String) -> Unit,
    onDefaultDownloadClick: () -> Unit,
    onCustomDownloadClick: () -> Unit,
    onImportClick: () -> Unit,
    onCancelClick: () -> Unit,
    onRemoveClick: () -> Unit,
    formatBytes: (Long) -> String,
) {
    val strings = LocalAppStrings.current
    val numberFmt = remember { NumberFormat.getIntegerInstance() }
    var showCustomSource by remember { mutableStateOf(false) }

    val isInstalled = packState is PackInstallState.Installed || stats?.isFullPack == true
    val installedVersion = (packState as? PackInstallState.Installed)?.meta?.packVersion
        ?: stats?.seedVersion?.takeIf { stats.isFullPack }
    val isLatestInstalled = isInstalled && installedVersion == defaultPack.packVersion
    val isBusy = packState is PackInstallState.CheckingManifest ||
        packState is PackInstallState.Downloading ||
        packState is PackInstallState.Verifying ||
        packState is PackInstallState.Installing

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_pack_manager_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isInstalled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header row + status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isInstalled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isInstalled) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.CloudDownload
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.packCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isInstalled && !installedVersion.isNullOrBlank()) {
                            Text(
                                text = if (isLatestInstalled) {
                                    strings.packUpToDateLabel(installedVersion)
                                } else {
                                    "v$installedVersion"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isInstalled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                ) {
                    Text(
                        text = if (isInstalled) strings.packStatusInstalled else strings.packStatusStarter,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isInstalled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = if (isInstalled) strings.packSubtitleInstalled else strings.packSubtitleStarter,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Compact metrics strip (no URL input clutter)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    val entriesCount = if (isInstalled && (stats?.entryCount ?: 0) > 0) {
                        stats!!.entryCount
                    } else {
                        defaultPack.entryCount
                    }
                    val formsCount = if (isInstalled && (stats?.inflectionCount ?: 0) > 0) {
                        stats!!.inflectionCount
                    } else {
                        defaultPack.inflectionCount
                    }
                    val sizeBytes = if (isInstalled && (stats?.installedSizeBytes ?: 0L) > 0L) {
                        stats!!.installedSizeBytes
                    } else {
                        defaultPack.compressedBytes
                    }

                    PackMetricColumn(
                        value = numberFmt.format(entriesCount),
                        label = strings.packMetricEntries,
                        modifier = Modifier.weight(1f),
                    )
                    PackMetricColumn(
                        value = numberFmt.format(formsCount),
                        label = strings.packMetricForms,
                        modifier = Modifier.weight(1f),
                    )
                    PackMetricColumn(
                        value = formatBytes(sizeBytes),
                        label = if (isInstalled) strings.packSizeLabel else strings.packMetricSize,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Active download/verify progress
            AnimatedVisibility(visible = isBusy) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val statusText = when (packState) {
                        PackInstallState.CheckingManifest -> strings.packStateChecking
                        is PackInstallState.Downloading -> {
                            val label = if (packState.totalBytes > 0L) {
                                "${formatBytes(packState.downloadedBytes)} / ${formatBytes(packState.totalBytes)}"
                            } else {
                                formatBytes(packState.downloadedBytes)
                            }
                            strings.packStateDownloading(label)
                        }
                        PackInstallState.Verifying -> strings.packStateVerifying
                        PackInstallState.Installing -> strings.packStateInstalling
                        else -> ""
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (packState is PackInstallState.Downloading && packState.totalBytes > 0L) {
                        val fraction = (packState.downloadedBytes.toFloat() / packState.totalBytes.toFloat())
                            .coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    }
                    TextButton(
                        onClick = onCancelClick,
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("pack_cancel_button"),
                    ) {
                        Text(strings.packCancelButton)
                    }
                }
            }

            if (packState is PackInstallState.Error) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = packState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (!isBusy) {
                // One-tap primary Download button (no manifest URL typing needed)
                if (!isLatestInstalled) {
                    Button(
                        onClick = onDefaultDownloadClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("pack_download_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isInstalled) {
                                strings.packUpdateButton(defaultPack.packVersion)
                            } else {
                                strings.packDownloadFullButton(formatBytes(defaultPack.compressedBytes))
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }

                // Secondary actions: local .db/.gz import & optional revert
                OutlinedButton(
                    onClick = onImportClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pack_import_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.packImportButton, maxLines = 1)
                }

                if (isInstalled) {
                    TextButton(
                        onClick = onRemoveClick,
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 48.dp)
                            .testTag("pack_remove_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.packRemoveButton,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                        )
                    }
                }

                // Collapsible advanced option for custom manifest URLs
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showCustomSource = !showCustomSource }
                        .padding(horizontal = 4.dp)
                        .testTag("pack_custom_source_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.packCustomSourceToggle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = if (showCustomSource) {
                            Icons.Rounded.ExpandLess
                        } else {
                            Icons.Rounded.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }

                AnimatedVisibility(visible = showCustomSource) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = manifestUrl,
                            onValueChange = onManifestUrlChange,
                            label = { Text(strings.packManifestUrlLabel) },
                            placeholder = { Text(strings.packManifestUrlPlaceholder) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pack_manifest_url_input"),
                        )
                        OutlinedButton(
                            onClick = onCustomDownloadClick,
                            enabled = manifestUrl.trim().startsWith("https://", ignoreCase = true),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pack_custom_download_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.packCustomDownloadButton, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackMetricColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    isLast: Boolean = false,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (!isLast) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun InfoNoteCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp),
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
