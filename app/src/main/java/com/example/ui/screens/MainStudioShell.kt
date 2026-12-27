package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CodecCapability
import com.example.data.model.StudioTab
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.viewmodel.StudioViewModel

@Composable
fun MainStudioShell(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val createSection by viewModel.createSection.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val scenes by viewModel.scenes.collectAsStateWithLifecycle()
    val claims by viewModel.claims.collectAsStateWithLifecycle()
    val mediaAssets by viewModel.mediaAssets.collectAsStateWithLifecycle()
    val exportJobs by viewModel.exportJobs.collectAsStateWithLifecycle()
    val selectedSceneIndex by viewModel.selectedSceneIndex.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecordingVoiceover.collectAsStateWithLifecycle()
    val graphicState by viewModel.graphicState.collectAsStateWithLifecycle()
    val jsonDraft by viewModel.jsonDraft.collectAsStateWithLifecycle()
    val jsonValidation by viewModel.jsonValidation.collectAsStateWithLifecycle()
    val lastSummary by viewModel.lastBlueprintSummary.collectAsStateWithLifecycle()
    val retentionReport by viewModel.retentionReport.collectAsStateWithLifecycle()
    val qualityReport by viewModel.qualityReport.collectAsStateWithLifecycle()
    val codec by viewModel.codecCapability.collectAsStateWithLifecycle()
    val exportProgress by viewModel.exportProgress.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back press from secondary tabs returns to Studio Home
    BackHandler(enabled = activeTab != StudioTab.STUDIO || showSettings) {
        if (showSettings) viewModel.setShowSettings(false)
        else viewModel.selectTab(StudioTab.STUDIO)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        Spacer(Modifier.height(12.dp))
                        StudioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(modifier = Modifier.fillMaxSize().widthIn(max = 920.dp)) {
                        when (activeTab) {
                            StudioTab.STUDIO -> StudioHomeScreen(
                                projects = projects,
                                activeProject = activeProject,
                                sceneCount = scenes.size,
                                claimCount = claims.size,
                                exportCount = exportJobs.size,
                                jsonDraft = jsonDraft,
                                jsonValidation = jsonValidation,
                                onUpdateJsonDraft = viewModel::updateJsonDraft,
                                onClearJson = viewModel::clearJsonDraft,
                                onLoadExampleJson = viewModel::loadExampleJson,
                                onImportJsonToPreview = { viewModel.importJsonToTimeline(asNewProject = true) },
                                onImportJsonAndExportMp4 = { viewModel.importJsonAndRenderMp4(asNewProject = true) },
                                onApplyTemplate = viewModel::applyTemplate,
                                onOpenProject = { id -> viewModel.openProject(id, goToTimeline = true) },
                                onCreateProject = { title, topic -> viewModel.createNewProject(title, topic) },
                                onDeleteProject = { viewModel.deleteProject(it) },
                                onLaunchModule = { viewModel.launchModule(it) },
                                onNavigateTab = { tab, sec ->
                                    sec?.let { viewModel.selectCreateSection(it) }
                                    viewModel.selectTab(tab)
                                },
                                onOpenSettings = { viewModel.setShowSettings(true) },
                                onNotify = viewModel::notify,
                            )
                            StudioTab.CREATE -> CreateWorkspaceScreen(
                                activeSection = createSection,
                                activeProject = activeProject,
                                claims = claims,
                                retentionReport = retentionReport,
                                lastBlueprintSummary = lastSummary,
                                jsonDraft = jsonDraft,
                                jsonValidation = jsonValidation,
                                onSelectSection = viewModel::selectCreateSection,
                                onGenerateBlueprint = viewModel::generateScriptBlueprint,
                                onAddClaim = viewModel::addClaim,
                                onUpdateClaim = viewModel::updateClaim,
                                onDeleteClaim = viewModel::deleteClaim,
                                onUpdateJsonDraft = viewModel::updateJsonDraft,
                                onClearJson = viewModel::clearJsonDraft,
                                onLoadExampleJson = viewModel::loadExampleJson,
                                onSyncJsonFromTimeline = viewModel::syncCurrentProjectToJson,
                                onImportJsonToTimeline = viewModel::importJsonToTimeline,
                                onImportJsonAndExportMp4 = { viewModel.importJsonAndRenderMp4(asNewProject = true) },
                                onApplyTemplate = viewModel::applyTemplate,
                                onNotify = viewModel::notify,
                            )
                            StudioTab.TIMELINE -> TimelineWorkspaceScreen(
                                project = activeProject,
                                scenes = scenes,
                                selectedSceneIndex = selectedSceneIndex,
                                isPlaying = isPlaying,
                                isRecordingVoiceover = isRecording,
                                onTogglePlayback = viewModel::togglePlayback,
                                onSelectScene = viewModel::selectSceneIndex,
                                onAddScene = viewModel::addScene,
                                onUpdateScene = viewModel::updateScene,
                                onDuplicateScene = viewModel::duplicateScene,
                                onDeleteScene = viewModel::deleteScene,
                                onMoveScene = viewModel::moveScene,
                                onUpdateProject = viewModel::updateProjectSettings,
                                onAddMediaAsset = { name, type, uri, attachScene ->
                                    viewModel.addMediaAsset(name, type, uri, attachToActiveScene = attachScene)
                                },
                                onSpeakPreview = viewModel::speakNarrationPreview,
                                onSynthesizeTts = viewModel::synthesizeSceneTts,
                                onToggleRecording = viewModel::toggleVoiceoverRecording,
                                onPlayVoiceover = viewModel::playVoiceover,
                                onQuickExportMp4 = {
                                    viewModel.selectTab(StudioTab.EXPORT)
                                    viewModel.startMp4Export()
                                },
                                onNotify = viewModel::notify,
                            )
                            StudioTab.DESIGN -> DesignWorkspaceScreen(
                                project = activeProject,
                                designState = graphicState,
                                mediaAssets = mediaAssets,
                                onUpdateDesign = viewModel::updateGraphicState,
                                onUpdateProjectAspect = { ratioId ->
                                    viewModel.updateProjectSettings { it.copy(aspectRatioId = ratioId) }
                                },
                                onAddMediaAsset = { name, type, uri, attachGraphic ->
                                    viewModel.addMediaAsset(name, type, uri, attachToGraphic = attachGraphic)
                                },
                                onDeleteAsset = viewModel::deleteMediaAsset,
                                onExportPng = viewModel::exportGraphicPng,
                            )
                            StudioTab.EXPORT -> ExportWorkspaceScreen(
                                project = activeProject,
                                codec = codec,
                                qualityReport = qualityReport,
                                exportProgress = exportProgress,
                                exportHistory = exportJobs,
                                onUpdateProject = viewModel::updateProjectSettings,
                                onExportMp4 = viewModel::startMp4Export,
                                onExportPng = viewModel::exportGraphicPng,
                                onExportSrt = viewModel::exportSrt,
                                onExportJson = viewModel::exportJson,
                                onCancelExport = viewModel::cancelExport,
                                onDismissBanner = viewModel::dismissExportBanner,
                                onShareExport = { job ->
                                    viewModel.buildShareIntent(job.filePath, job.format)?.let { intent ->
                                        context.startActivity(android.content.Intent.createChooser(intent, "Share ${job.format}"))
                                    }
                                },
                                onSharePath = { path, fmt ->
                                    viewModel.buildShareIntent(path, fmt)?.let { intent ->
                                        context.startActivity(android.content.Intent.createChooser(intent, "Share $fmt"))
                                    }
                                },
                                onDeleteExport = viewModel::deleteExportJob,
                                onJumpToTab = viewModel::selectTab,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        StudioSettingsDialog(
            codec = codec,
            projectCount = projects.size,
            exportCount = exportJobs.size,
            onClearExports = viewModel::clearLocalExportsCache,
            onDismiss = { viewModel.setShowSettings(false) },
        )
    }
}

@Composable
private fun StudioSettingsDialog(
    codec: CodecCapability,
    projectCount: Int,
    exportCount: Int,
    onClearExports: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Studio Settings & Privacy") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Zero-Cost & Local Architecture", style = MaterialTheme.typography.titleSmall, color = CyanPrimary)
                Text(
                    "All projects, scripts, fact-check notes, media references, and rendered exports stay on this device. No external AI APIs, subscriptions, accounts, or cloud uploads are required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = StudioOutlineSubtle)
                Spacer(Modifier.height(10.dp))
                Text("On-Device Encoder Capability", style = MaterialTheme.typography.titleSmall, color = CyanPrimary)
                Text(
                    text = if (codec.supportsMp4Export) {
                        "Encoder: ${codec.h264EncoderName}\nMax Resolution: ${codec.maxWidth}×${codec.maxHeight}\nMax FPS: ${codec.maxFrameRate}"
                    } else codec.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = StudioOutlineSubtle)
                Spacer(Modifier.height(10.dp))
                Text("Local Storage", style = MaterialTheme.typography.titleSmall, color = CyanPrimary)
                Text("$projectCount local project(s) • $exportCount exported file(s)", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = onClearExports, modifier = Modifier.fillMaxWidth()) {
                    Text("Clear Local Export Cache")
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = StudioOutlineSubtle)
                Spacer(Modifier.height(10.dp))
                Text("Open-Source Licenses", style = MaterialTheme.typography.titleSmall, color = CyanPrimary)
                Text(
                    "AndroidX Jetpack Compose, Material 3, Room, Lifecycle, Coroutines, Coil (Apache 2.0) • Fonts: Space Grotesk, Inter, JetBrains Mono (SIL OFL 1.1).",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        },
    )
}

private fun tabIcon(tab: StudioTab, selected: Boolean): ImageVector = when (tab) {
    StudioTab.STUDIO -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    StudioTab.CREATE -> if (selected) Icons.Filled.Code else Icons.Outlined.Code
    StudioTab.TIMELINE -> if (selected) Icons.Filled.VideoSettings else Icons.Outlined.VideoSettings
    StudioTab.DESIGN -> if (selected) Icons.Filled.Brush else Icons.Outlined.Brush
    StudioTab.EXPORT -> if (selected) Icons.Filled.FileDownload else Icons.Outlined.FileDownload
}
