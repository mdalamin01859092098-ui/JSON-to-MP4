package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.model.AnimationPreset
import com.example.data.model.AspectRatioSpec
import com.example.data.model.BackgroundStyle
import com.example.data.model.TemplateLibrary
import com.example.data.model.TransitionType
import com.example.engine.LocalExportEngine
import com.example.engine.SceneCanvasRenderer
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioVoid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TimelineWorkspaceScreen(
    project: ProjectEntity?,
    scenes: List<SceneEntity>,
    selectedSceneIndex: Int,
    isPlaying: Boolean,
    isRecordingVoiceover: Boolean,
    onTogglePlayback: () -> Unit,
    onSelectScene: (Int) -> Unit,
    onAddScene: () -> Unit,
    onUpdateScene: (SceneEntity) -> Unit,
    onDuplicateScene: (SceneEntity) -> Unit,
    onDeleteScene: (SceneEntity) -> Unit,
    onMoveScene: (SceneEntity, Int) -> Unit,
    onUpdateProject: ((ProjectEntity) -> ProjectEntity) -> Unit,
    onAddMediaAsset: (name: String, type: String, uri: String, attachScene: Boolean) -> Unit,
    onSpeakPreview: (String) -> Unit,
    onSynthesizeTts: (SceneEntity) -> Unit,
    onToggleRecording: (SceneEntity) -> Unit,
    onPlayVoiceover: (String, Float) -> Unit,
    onQuickExportMp4: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    if (project == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Create or open a project in Studio first.", color = InkMuted)
        }
        return
    }

    val template = TemplateLibrary.getById(project.templateId)
    val orderedScenes = remember(scenes) { scenes.sortedBy { it.orderIndex } }
    val safeIndex = selectedSceneIndex.coerceIn(0, (orderedScenes.size - 1).coerceAtLeast(0))
    val activeScene = orderedScenes.getOrNull(safeIndex)
    val aspectSpec = AspectRatioSpec.fromId(project.aspectRatioId)
    val totalDuration = remember(orderedScenes) {
        orderedScenes.sumOf { it.durationSec.toDouble() }.toFloat().coerceAtLeast(1f)
    }

    var localClockSec by remember { mutableFloatStateOf(0f) }
    var globalClockSec by remember { mutableFloatStateOf(0f) }
    var showCustomRatioDialog by remember { mutableStateOf(false) }

    // Load active scene bitmap off main thread
    var activeBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(activeScene?.mediaUri) {
        activeBitmap = withContext(Dispatchers.IO) {
            LocalExportEngine.decodeScaledBitmap(context, activeScene?.mediaUri, 960, 540)
        }
    }

    // Smooth real-time frame clock
    LaunchedEffect(isPlaying, safeIndex, activeScene?.durationSec) {
        if (!isPlaying || activeScene == null) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    localClockSec += dt
                    globalClockSec += dt
                    if (localClockSec >= activeScene.durationSec.coerceAtLeast(1f)) {
                        localClockSec = 0f
                        if (orderedScenes.size > 1) {
                            val nextIdx = (safeIndex + 1) % orderedScenes.size
                            onSelectScene(nextIdx)
                        }
                    }
                }
                lastNs = ns
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onAddMediaAsset("Scene Background", "IMAGE", uri.toString(), true)
        }
    }

    val audioFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && activeScene != null) {
            onUpdateScene(activeScene.copy(voiceoverUri = uri.toString()))
            onNotify("Attached local audio narration")
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && activeScene != null) {
            onToggleRecording(activeScene)
        } else {
            onNotify("Microphone permission denied. You can still generate offline voiceover via Text-to-Speech or import audio.")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Aspect Ratio Quick Badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${template.name} • ${orderedScenes.size} scenes • ${String.format("%.1f", totalDuration)}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        maxLines = 1,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(
                        text = "${aspectSpec.id}",
                        tint = CyanPrimary,
                        containerColor = CyanPrimary.copy(alpha = 0.14f),
                    )
                    Button(
                        onClick = onQuickExportMp4,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("preview_quick_export_button"),
                    ) {
                        Text("Export", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Live Animated Canvas Preview Viewport
        item {
            val previewRatio = when (aspectSpec) {
                AspectRatioSpec.CUSTOM -> (project.customWidth.toFloat() / project.customHeight.coerceAtLeast(1)).coerceIn(0.6f, 2.4f)
                else -> (aspectSpec.widthRatio / aspectSpec.heightRatio).coerceIn(0.7f, 2.4f)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 300.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioVoid),
                contentAlignment = Alignment.Center,
            ) {
                if (activeScene != null) {
                    Canvas(
                        modifier = Modifier
                            .aspectRatio(previewRatio)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp)),
                    ) {
                        drawIntoCanvas { canvas ->
                            SceneCanvasRenderer.renderSceneFrame(
                                canvas = canvas.nativeCanvas,
                                width = size.width,
                                height = size.height,
                                scene = activeScene,
                                template = template,
                                sceneLocalTimeSec = localClockSec,
                                globalTimeSec = globalClockSec,
                                showSubtitles = project.showSubtitles,
                                showTicker = project.showTicker,
                                showWatermark = project.showWatermark,
                                watermarkText = project.watermarkText,
                                bgBitmap = activeBitmap,
                            )
                        }
                    }
                } else {
                    Text("Add a scene to preview", color = InkMuted)
                }
            }
        }

        // Transport Controls + Scrubber
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = String.format("00:%02d.%d", localClockSec.toInt(), ((localClockSec % 1f) * 10).toInt()),
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanPrimary,
                        fontFamily = JetBrainsMonoFontFamily,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            localClockSec = 0f
                            onSelectScene((safeIndex - 1).coerceAtLeast(0))
                        }) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous scene")
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CyanPrimary,
                            modifier = Modifier
                                .testTag("preview_play_pause_button")
                                .clickable { onTogglePlayback() },
                        ) {
                            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Play or pause preview",
                                    tint = StudioVoid,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        IconButton(onClick = {
                            localClockSec = 0f
                            if (orderedScenes.isNotEmpty()) onSelectScene((safeIndex + 1) % orderedScenes.size)
                        }) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Next scene")
                        }
                    }
                    Text(
                        text = String.format("00:%02d.0", (activeScene?.durationSec ?: 0f).toInt()),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted,
                        fontFamily = JetBrainsMonoFontFamily,
                    )
                }
                if (activeScene != null) {
                    Slider(
                        value = localClockSec.coerceIn(0f, activeScene.durationSec.coerceAtLeast(1f)),
                        onValueChange = { localClockSec = it },
                        valueRange = 0f..activeScene.durationSec.coerceAtLeast(1f),
                    )
                }
            }
        }

        // Aspect Ratio Reflow Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AspectRatioSpec.entries.forEach { ratio ->
                    FilterChip(
                        selected = aspectSpec == ratio,
                        onClick = {
                            if (ratio == AspectRatioSpec.CUSTOM) {
                                showCustomRatioDialog = true
                            } else {
                                onUpdateProject { it.copy(aspectRatioId = ratio.id) }
                            }
                        },
                        label = { Text(ratio.id) },
                        modifier = Modifier.testTag("aspect_chip_${ratio.id}"),
                    )
                }
            }
        }

        // Timeline Scene Track
        item {
            SectionHeader(
                title = "Scene Timeline",
                subtitle = "Tap to inspect • Reorder, duplicate or add scenes",
                trailing = {
                    Button(
                        onClick = onAddScene,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_scene_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scene")
                    }
                },
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(orderedScenes, key = { _, s -> s.id }) { idx, s ->
                    val selected = idx == safeIndex
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CyanPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CyanPrimary else StudioOutlineSubtle),
                        modifier = Modifier
                            .width(142.dp)
                            .testTag("timeline_scene_$idx")
                            .clickable {
                                localClockSec = 0f
                                onSelectScene(idx)
                            },
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("SC ${idx + 1}", style = MaterialTheme.typography.labelSmall, color = if (selected) CyanPrimary else InkMuted)
                                Text("${String.format("%.1f", s.durationSec)}s", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            }
                            Text(
                                text = s.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${s.roleTag} • ${s.backgroundStyleId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Active Scene Inspector & Audio/Voiceover Panel
        if (activeScene != null) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Scene ${safeIndex + 1} Inspector", style = MaterialTheme.typography.titleLarge)
                            Row {
                                IconButton(onClick = { onMoveScene(activeScene, -1) }, enabled = safeIndex > 0) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Move scene earlier", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMoveScene(activeScene, 1) }, enabled = safeIndex < orderedScenes.lastIndex) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Move scene later", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDuplicateScene(activeScene) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate scene", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteScene(activeScene) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete scene", tint = CrimsonLive, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        OutlinedTextField(
                            value = activeScene.title,
                            onValueChange = { onUpdateScene(activeScene.copy(title = it)) },
                            label = { Text("Scene Headline") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("scene_title_input"),
                        )
                        OutlinedTextField(
                            value = activeScene.subtitle,
                            onValueChange = { onUpdateScene(activeScene.copy(subtitle = it)) },
                            label = { Text("Supporting Subtitle") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = activeScene.narration,
                            onValueChange = { onUpdateScene(activeScene.copy(narration = it)) },
                            label = { Text("Narration & Synced Captions (SRT)") },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("scene_narration_input"),
                        )
                        OutlinedTextField(
                            value = activeScene.lowerThird,
                            onValueChange = { onUpdateScene(activeScene.copy(lowerThird = it)) },
                            label = { Text("Lower-Third Strap") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = activeScene.tickerText,
                            onValueChange = { onUpdateScene(activeScene.copy(tickerText = it)) },
                            label = { Text("News Ticker Message") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = activeScene.chartDataCsv,
                            onValueChange = { onUpdateScene(activeScene.copy(chartDataCsv = it)) },
                            label = { Text("Chart Data (Label:Value,...)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Duration: ${String.format("%.1f", activeScene.durationSec)}s", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(110.dp))
                            Slider(
                                value = activeScene.durationSec.coerceIn(1.5f, 30f),
                                onValueChange = { onUpdateScene(activeScene.copy(durationSec = it)) },
                                valueRange = 1.5f..30f,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Text("Background Visual", style = MaterialTheme.typography.titleSmall, color = InkMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BackgroundStyle.entries.forEach { bg ->
                                FilterChip(
                                    selected = activeScene.backgroundStyleId == bg.id,
                                    onClick = { onUpdateScene(activeScene.copy(backgroundStyleId = bg.id)) },
                                    label = { Text(bg.label) },
                                )
                            }
                        }

                        Text("Transition & Animation", style = MaterialTheme.typography.titleSmall, color = InkMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TransitionType.entries.forEach { tr ->
                                FilterChip(
                                    selected = activeScene.transitionId == tr.id,
                                    onClick = { onUpdateScene(activeScene.copy(transitionId = tr.id)) },
                                    label = { Text(tr.label) },
                                )
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AnimationPreset.entries.forEach { an ->
                                FilterChip(
                                    selected = activeScene.animationId == an.id,
                                    onClick = { onUpdateScene(activeScene.copy(animationId = an.id)) },
                                    label = { Text(an.label) },
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Scene Image")
                            }
                            if (activeScene.mediaUri != null) {
                                TextButton(onClick = { onUpdateScene(activeScene.copy(mediaUri = null)) }) {
                                    Text("Clear Image", color = AmberCaution)
                                }
                            }
                        }
                    }
                }
            }

            // Audio & Voiceover Studio Panel
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Audio & Voiceover Studio",
                            subtitle = "Offline TTS synthesis, local mic recording & sync",
                            trailing = {
                                if (!activeScene.voiceoverUri.isNullOrBlank()) {
                                    StatusBadge("ATTACHED", EmeraldVerified, EmeraldVerified.copy(alpha = 0.14f))
                                }
                            },
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    if (isRecordingVoiceover) {
                                        onToggleRecording(activeScene)
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (granted) onToggleRecording(activeScene)
                                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecordingVoiceover) CrimsonLive else CyanPrimary,
                                ),
                                modifier = Modifier.weight(1f).testTag("record_voiceover_button"),
                            ) {
                                Icon(
                                    imageVector = if (isRecordingVoiceover) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = "Record voiceover",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRecordingVoiceover) "Stop Rec" else "Record Mic")
                            }
                            OutlinedButton(
                                onClick = { onSynthesizeTts(activeScene) },
                                modifier = Modifier.weight(1f).testTag("tts_synthesize_button"),
                            ) {
                                Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Offline TTS")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onSpeakPreview(activeScene.narration) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Speak")
                            }
                            OutlinedButton(
                                onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Import Audio")
                            }
                            if (!activeScene.voiceoverUri.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { onPlayVoiceover(activeScene.voiceoverUri, activeScene.volume) },
                                ) {
                                    Text("Play")
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Sync Offset: ${String.format("%.1f", activeScene.audioOffsetSec)}s", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(115.dp))
                            Slider(
                                value = activeScene.audioOffsetSec.coerceIn(-2f, 5f),
                                onValueChange = { onUpdateScene(activeScene.copy(audioOffsetSec = it)) },
                                valueRange = -2f..5f,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Volume: ${(activeScene.volume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(115.dp))
                            Slider(
                                value = activeScene.volume.coerceIn(0f, 1f),
                                onValueChange = { onUpdateScene(activeScene.copy(volume = it)) },
                                valueRange = 0f..1f,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Project-wide overlay toggles
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Subtitles Overlay", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = project.showSubtitles, onCheckedChange = { v -> onUpdateProject { it.copy(showSubtitles = v) } })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Scrolling News Ticker", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = project.showTicker, onCheckedChange = { v -> onUpdateProject { it.copy(showTicker = v) } })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Broadcast Watermark", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = project.showWatermark, onCheckedChange = { v -> onUpdateProject { it.copy(showWatermark = v) } })
                        }
                    }
                }
            }
        }
    }

    if (showCustomRatioDialog) {
        var cw by remember { mutableStateOf(project.customWidth.toString()) }
        var ch by remember { mutableStateOf(project.customHeight.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomRatioDialog = false },
            title = { Text("Custom Frame Dimensions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cw, onValueChange = { cw = it.filter(Char::isDigit) }, label = { Text("Width (px, 320–2560)") }, singleLine = true)
                    OutlinedTextField(value = ch, onValueChange = { ch = it.filter(Char::isDigit) }, label = { Text("Height (px, 320–2560)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val w = cw.toIntOrNull()?.coerceIn(320, 2560) ?: 1280
                    val h = ch.toIntOrNull()?.coerceIn(320, 2560) ?: 720
                    onUpdateProject { it.copy(aspectRatioId = AspectRatioSpec.CUSTOM.id, customWidth = w, customHeight = h) }
                    showCustomRatioDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showCustomRatioDialog = false }) { Text("Cancel") } },
        )
    }
}
