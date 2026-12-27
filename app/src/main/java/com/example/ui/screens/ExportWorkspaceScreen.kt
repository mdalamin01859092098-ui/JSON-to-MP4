package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExportJobEntity
import com.example.data.local.ProjectEntity
import com.example.data.model.AspectRatioSpec
import com.example.data.model.CodecCapability
import com.example.data.model.ExportFps
import com.example.data.model.ExportProgressState
import com.example.data.model.ExportResolution
import com.example.data.model.QcSeverity
import com.example.data.model.QualityReport
import com.example.data.model.StudioTab
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatFileSize
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.InkMuted
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle

@Composable
fun ExportWorkspaceScreen(
    project: ProjectEntity?,
    codec: CodecCapability,
    qualityReport: QualityReport?,
    exportProgress: ExportProgressState,
    exportHistory: List<ExportJobEntity>,
    onUpdateProject: ((ProjectEntity) -> ProjectEntity) -> Unit,
    onExportMp4: () -> Unit,
    onExportPng: () -> Unit,
    onExportSrt: () -> Unit,
    onExportJson: () -> Unit,
    onCancelExport: () -> Unit,
    onDismissBanner: () -> Unit,
    onShareExport: (ExportJobEntity) -> Unit,
    onSharePath: (String, String) -> Unit,
    onDeleteExport: (ExportJobEntity) -> Unit,
    onJumpToTab: (StudioTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Export Center", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Real on-device rendering via MediaCodec + MediaMuxer — zero cloud servers",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
            }
        }

        // Live Render Progress / Result Card
        when (exportProgress) {
            is ExportProgressState.Running -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CyanPrimary.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, CyanPrimary),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Exporting ${exportProgress.format}… ${(exportProgress.progress * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = CyanPrimary)
                                TextButton(onClick = onCancelExport) { Text("Cancel", color = CrimsonLive) }
                            }
                            LinearProgressIndicator(
                                progress = { exportProgress.progress.coerceIn(0f, 1f) },
                                color = CyanPrimary,
                                trackColor = CyanPrimary.copy(alpha = 0.2f),
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            )
                            Text(exportProgress.statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            is ExportProgressState.Success -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = EmeraldContainer.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, EmeraldVerified),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldVerified)
                                    Text("${exportProgress.format} Ready (${formatFileSize(exportProgress.fileSizeBytes)})", style = MaterialTheme.typography.titleMedium)
                                }
                                IconButton(onClick = onDismissBanner) {
                                    Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = exportProgress.fileName + if (exportProgress.savedToGallery) " • Saved to device gallery" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA7F3D0),
                            )
                            Button(
                                onClick = { onSharePath(exportProgress.filePath, exportProgress.format) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share / Save File")
                            }
                        }
                    }
                }
            }
            is ExportProgressState.Error -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF3E1212)),
                        border = BorderStroke(1.dp, CrimsonLive),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Error, contentDescription = null, tint = CrimsonLive)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${exportProgress.format} Export Error", style = MaterialTheme.typography.titleSmall)
                                Text(exportProgress.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFECACA))
                            }
                            IconButton(onClick = onDismissBanner) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            ExportProgressState.Idle -> Unit
        }

        // Output Settings Card
        if (project != null) {
            item {
                val res = ExportResolution.fromId(project.resolutionId)
                val fps = ExportFps.fromValue(project.fps)
                val aspect = AspectRatioSpec.fromId(project.aspectRatioId)
                val (outW, outH) = aspect.resolveDimensions(res.baseHeight, project.customWidth, project.customHeight)

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Render Settings",
                            subtitle = "Target output: ${outW}×${outH} • ${fps.label} • ${aspect.id}",
                            trailing = {
                                StatusBadge(
                                    text = if (codec.supportsMp4Export) "H.264 READY" else "NO AVC",
                                    tint = if (codec.supportsMp4Export) EmeraldVerified else CrimsonLive,
                                    containerColor = if (codec.supportsMp4Export) EmeraldContainer else Color(0xFF3E1212),
                                )
                            },
                        )

                        Text("Resolution", style = MaterialTheme.typography.titleSmall, color = InkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportResolution.entries.forEach { r ->
                                FilterChip(
                                    selected = res == r,
                                    onClick = { onUpdateProject { it.copy(resolutionId = r.id) } },
                                    label = { Text(r.label) },
                                )
                            }
                        }

                        Text("Frame Rate", style = MaterialTheme.typography.titleSmall, color = InkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportFps.entries.forEach { f ->
                                FilterChip(
                                    selected = fps == f,
                                    onClick = { onUpdateProject { it.copy(fps = f.value) } },
                                    label = { Text(f.label) },
                                )
                            }
                        }

                        Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = InkMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AspectRatioSpec.entries.forEach { a ->
                                FilterChip(
                                    selected = aspect == a,
                                    onClick = { onUpdateProject { it.copy(aspectRatioId = a.id) } },
                                    label = { Text(a.id) },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = project.watermarkText,
                            onValueChange = { v -> onUpdateProject { it.copy(watermarkText = v) } },
                            label = { Text("Watermark Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Export Action Buttons
                        Button(
                            onClick = onExportMp4,
                            enabled = exportProgress !is ExportProgressState.Running && codec.supportsMp4Export,
                            modifier = Modifier.fillMaxWidth().testTag("export_mp4_button"),
                        ) {
                            Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Render & Export MP4 (${res.id})")
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onExportPng,
                                enabled = exportProgress !is ExportProgressState.Running,
                                modifier = Modifier.weight(1f).testTag("export_center_png_button"),
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PNG")
                            }
                            OutlinedButton(
                                onClick = onExportSrt,
                                modifier = Modifier.weight(1f).testTag("export_srt_button"),
                            ) {
                                Icon(Icons.Filled.Subtitles, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SRT")
                            }
                            OutlinedButton(
                                onClick = onExportJson,
                                modifier = Modifier.weight(1f).testTag("export_json_button"),
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("JSON")
                            }
                        }

                        Text(
                            text = "Note: On-device MP4 renders crisp silent H.264 video frames. Offline TTS/recorded voiceovers play in-app and can be attached separately. ${codec.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                        )
                    }
                }
            }
        }

        // Automatic Quality Control Report
        if (qualityReport != null) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Quality Control Report", style = MaterialTheme.typography.titleLarge)
                                Text("Est. MP4 size: ~${qualityReport.estimatedSizeMb} MB • ${qualityReport.passedCount} passed, ${qualityReport.warnCount} warnings", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            }
                            val scoreColor = when {
                                qualityReport.blockerCount > 0 -> CrimsonLive
                                qualityReport.overallScore >= 85 -> EmeraldVerified
                                else -> AmberCaution
                            }
                            StatusBadge(
                                text = "${qualityReport.overallScore}/100",
                                tint = scoreColor,
                                containerColor = scoreColor.copy(alpha = 0.14f),
                            )
                        }

                        qualityReport.items.forEach { item ->
                            val (icon, tint) = when (item.severity) {
                                QcSeverity.PASS -> Icons.Filled.CheckCircle to EmeraldVerified
                                QcSeverity.WARN -> Icons.Filled.Warning to AmberCaution
                                QcSeverity.BLOCKER -> Icons.Filled.Error to CrimsonLive
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tint.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (item.severity != QcSeverity.PASS) onJumpToTab(item.targetTab) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(icon, contentDescription = item.severity.name, tint = tint, modifier = Modifier.size(18.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${item.category}: ${item.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                        if (item.severity != QcSeverity.PASS) {
                                            Text("Fix: ${item.suggestion}", style = MaterialTheme.typography.bodySmall, color = tint)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Exported Files History
        item {
            SectionHeader(
                title = "Downloaded / Local Exports (${exportHistory.size})",
                subtitle = "Real files stored locally — tap Share to send or save externally",
            )
        }
        if (exportHistory.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, StudioOutlineSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, tint = CyanPrimary)
                        Text("No exports yet. Render an MP4, PNG, SRT, or JSON above.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                }
            }
        } else {
            items(exportHistory, key = { it.id }) { job ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, StudioOutlineSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(CyanPrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(job.format, style = MaterialTheme.typography.labelSmall, color = CyanPrimary, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${formatFileSize(job.fileSizeBytes)} • ${job.resolution}" + if (job.savedToGallery) " • Gallery" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                            )
                        }
                        IconButton(onClick = { onShareExport(job) }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share exported file", tint = CyanPrimary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteExport(job) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete export", tint = InkMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
