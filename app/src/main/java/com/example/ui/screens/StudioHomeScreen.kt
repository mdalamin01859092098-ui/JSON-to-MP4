package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ProjectEntity
import com.example.data.model.CreateSection
import com.example.data.model.CreativeModule
import com.example.data.model.StudioTab
import com.example.data.model.TemplateLibrary
import com.example.engine.JsonValidationResult
import com.example.ui.components.OfflinePrivacyPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TemplateMiniPreview
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioVoid

@Composable
fun StudioHomeScreen(
    projects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    sceneCount: Int,
    claimCount: Int,
    exportCount: Int,
    jsonDraft: String,
    jsonValidation: JsonValidationResult,
    onUpdateJsonDraft: (String) -> Unit,
    onClearJson: () -> Unit,
    onLoadExampleJson: () -> Unit,
    onImportJsonToPreview: () -> Unit,
    onImportJsonAndExportMp4: () -> Unit,
    onApplyTemplate: (String) -> Unit,
    onOpenProject: (Long) -> Unit,
    onCreateProject: (title: String, topic: String) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onLaunchModule: (CreativeModule) -> Unit,
    onNavigateTab: (StudioTab, CreateSection?) -> Unit,
    onOpenSettings: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var showNewDialog by remember { mutableStateOf(false) }
    var showAllModules by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Clean Executive Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CREATIVE STUDIO",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    OfflinePrivacyPill()
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Open studio settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Front-and-Center 1-2-3 Workflow: Paste JSON -> Preview -> Export MP4
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.55f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF0E2236),
                                    Color(0xFF101722),
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Stepper Pill Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WorkflowStepChip("1. Paste JSON", active = true)
                        Text("›", color = InkMuted, fontSize = 14.sp)
                        WorkflowStepChip("2. Preview", active = jsonValidation.isValid)
                        Text("›", color = InkMuted, fontSize = 14.sp)
                        WorkflowStepChip("3. Export MP4", active = false)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Paste Your JSON Prompt Here",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "Supports copied ChatGPT / Gemini JSON blocks, arrays, or custom scene prompts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                        )
                    }

                    // Giant One-Tap Clipboard Paste Button Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val text = clipboard.getText()?.text
                                if (!text.isNullOrBlank()) {
                                    onUpdateJsonDraft(text)
                                    onNotify("Pasted JSON from clipboard")
                                } else {
                                    onNotify("Clipboard is empty. Copy your JSON prompt first.")
                                }
                            },
                            modifier = Modifier.weight(1.4f).testTag("home_paste_clipboard_button"),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Paste JSON", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onLoadExampleJson,
                            border = BorderStroke(1.dp, StudioOutline),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 10.dp),
                        ) {
                            Text("Example", maxLines = 1, color = Color.White)
                        }
                        if (jsonDraft.isNotBlank()) {
                            TextButton(onClick = onClearJson) {
                                Text("Clear", color = InkMuted)
                            }
                        }
                    }

                    // Unmistakable Inline Paste Box
                    OutlinedTextField(
                        value = jsonDraft,
                        onValueChange = onUpdateJsonDraft,
                        placeholder = {
                            Text(
                                "Paste your copied JSON here…\n{ \"title\": \"...\", \"scenes\": [ ... ] }",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = InkMuted,
                            )
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            color = Color(0xFFE2E8F0),
                        ),
                        minLines = 5,
                        maxLines = 8,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = StudioVoid.copy(alpha = 0.85f),
                            unfocusedContainerColor = StudioVoid.copy(alpha = 0.7f),
                            focusedBorderColor = CyanPrimary,
                            unfocusedBorderColor = StudioOutline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_json_input"),
                    )

                    // Live Clean Validation Feedback
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (jsonValidation.isValid) EmeraldContainer.copy(alpha = 0.65f) else Color(0xFF3A1515),
                        border = BorderStroke(
                            1.dp,
                            if (jsonValidation.isValid) EmeraldVerified.copy(alpha = 0.7f) else CrimsonLive.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (jsonValidation.isValid) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                contentDescription = null,
                                tint = if (jsonValidation.isValid) EmeraldVerified else CrimsonLive,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (jsonValidation.isValid) {
                                    "Ready: \"${jsonValidation.title}\" • ${jsonValidation.scenes.size} scenes • ${String.format("%.1f", jsonValidation.totalDurationSec)}s"
                                } else {
                                    jsonValidation.errors.firstOrNull() ?: "Paste valid JSON to build your video."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (jsonValidation.isValid) Color(0xFFA7F3D0) else Color(0xFFFECACA),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Action Buttons: Preview OR One-Tap Export MP4
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onImportJsonToPreview,
                            enabled = jsonValidation.isValid,
                            border = BorderStroke(1.dp, if (jsonValidation.isValid) CyanPrimary else StudioOutline),
                            modifier = Modifier.weight(1f).testTag("home_preview_json_button"),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (jsonValidation.isValid) CyanPrimary else InkMuted)
                            Spacer(Modifier.width(5.dp))
                            Text("Preview", color = if (jsonValidation.isValid) Color.White else InkMuted)
                        }
                        Button(
                            onClick = onImportJsonAndExportMp4,
                            enabled = jsonValidation.isValid,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldVerified,
                                contentColor = StudioVoid,
                            ),
                            modifier = Modifier.weight(1.25f).testTag("home_export_mp4_button"),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export MP4", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Visual Template Strip (Quick Pick without clutter)
        item {
            SectionHeader(
                title = "Broadcast Styles (20)",
                subtitle = "Tap any style to apply instantly",
                trailing = {
                    TextButton(onClick = { onNavigateTab(StudioTab.CREATE, CreateSection.TEMPLATES) }) {
                        Text("See All")
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(TemplateLibrary.allTemplates.take(8), key = { it.id }) { tpl ->
                    val isActive = tpl.id == activeProject?.templateId
                    val accent = Color(tpl.accentHex.toInt())
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) accent else StudioOutlineSubtle),
                        modifier = Modifier
                            .width(154.dp)
                            .clickable { onApplyTemplate(tpl.id) },
                    ) {
                        Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TemplateMiniPreview(template = tpl, modifier = Modifier.fillMaxWidth())
                            Text(
                                text = tpl.name,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Quick Secondary Actions Row (Clean & Balanced)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickActionTile(
                    icon = Icons.Filled.Description,
                    title = "Script Builder",
                    subtitle = "$claimCount claims tracked",
                    accent = Color(0xFFA78BFA),
                    onClick = { onNavigateTab(StudioTab.CREATE, CreateSection.SCRIPT) },
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Filled.Brush,
                    title = "Thumbnail",
                    subtitle = "Export PNG cover",
                    accent = CyanPrimary,
                    onClick = { onNavigateTab(StudioTab.DESIGN, null) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Recent Local Projects
        item {
            SectionHeader(
                title = "Your Projects (${projects.size})",
                subtitle = "$sceneCount scenes • $exportCount exports saved locally",
                trailing = {
                    TextButton(onClick = { showNewDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                },
            )
        }

        if (projects.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, StudioOutlineSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(28.dp))
                        Text("No projects yet", style = MaterialTheme.typography.titleMedium)
                        Text("Paste a JSON prompt above or tap New.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                }
            }
        } else {
            items(projects, key = { it.id }) { proj ->
                val tpl = TemplateLibrary.getById(proj.templateId)
                val isActive = proj.id == activeProject?.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isActive) StudioSurfaceElevated else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (isActive) CyanPrimary.copy(alpha = 0.55f) else StudioOutlineSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_row_${proj.id}")
                        .clickable { onOpenProject(proj.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(tpl.accentHex.toInt()).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Movie, contentDescription = null, tint = Color(tpl.accentHex.toInt()), modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = proj.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${tpl.name} • ${proj.aspectRatioId} • ${proj.resolutionId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onDeleteProject(proj) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete ${proj.title}",
                                tint = InkMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Collapsible All 16 Studio Modules Drawer (keeps home super clean!)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, StudioOutlineSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAllModules = !showAllModules },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("All 16 Studio Modules", style = MaterialTheme.typography.titleMedium)
                        Text("News, Weather, Documentary, Subtitles, Audio & more", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Icon(
                        imageVector = if (showAllModules) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (showAllModules) "Collapse modules" else "Expand modules",
                        tint = CyanPrimary,
                    )
                }
            }
            AnimatedVisibility(visible = showAllModules) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CreativeModule.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { mod ->
                                ModuleLauncherCard(
                                    module = mod,
                                    onClick = { onLaunchModule(mod) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        NewProjectDialog(
            onDismiss = { showNewDialog = false },
            onCreate = { title, topic ->
                showNewDialog = false
                onCreateProject(title, topic)
            },
        )
    }
}

@Composable
private fun WorkflowStepChip(label: String, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (active) CyanPrimary.copy(alpha = 0.22f) else StudioVoid.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, if (active) CyanPrimary.copy(alpha = 0.7f) else StudioOutlineSubtle),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) CyanPrimary else InkMuted,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ModuleLauncherCard(
    module: CreativeModule,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icon = moduleIcon(module)
    val tpl = TemplateLibrary.getById(module.defaultTemplateId)
    val accent = Color(tpl.accentHex.toInt())

    Surface(
        modifier = modifier
            .testTag("module_card_${module.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(13.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, StudioOutlineSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = module.title, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = module.shortTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = module.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Local Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Created offline inside your device database — no cloud upload or account required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project Title") },
                    placeholder = { Text("e.g., City Transit Update") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_title_input"),
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic / Summary") },
                    placeholder = { Text("Brief angle or audience goal") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, topic) },
                modifier = Modifier.testTag("confirm_new_project_button"),
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun moduleIcon(mod: CreativeModule): ImageVector = when (mod) {
    CreativeModule.VIDEO_PRODUCTION -> Icons.Filled.Movie
    CreativeModule.GRAPHIC_DESIGN -> Icons.Filled.Brush
    CreativeModule.SCRIPT_WRITING -> Icons.Filled.Description
    CreativeModule.DOCUMENTARY -> Icons.Filled.Theaters
    CreativeModule.STORYTELLING -> Icons.Filled.MenuBook
    CreativeModule.NEWS_PRODUCTION -> Icons.Filled.Newspaper
    CreativeModule.WEATHER_REPORT -> Icons.Filled.Cloud
    CreativeModule.EDUCATIONAL -> Icons.Filled.School
    CreativeModule.INFOGRAPHICS -> Icons.Filled.AutoAwesomeMosaic
    CreativeModule.DATA_VIZ -> Icons.Filled.BarChart
    CreativeModule.PRESENTATION -> Icons.Filled.Slideshow
    CreativeModule.SOCIAL_MEDIA -> Icons.Filled.Smartphone
    CreativeModule.MOTION_GRAPHICS -> Icons.Filled.Waves
    CreativeModule.SUBTITLES -> Icons.Filled.Subtitles
    CreativeModule.AUDIO_VOICEOVER -> Icons.Filled.Mic
    CreativeModule.THUMBNAIL -> Icons.Filled.Image
}
