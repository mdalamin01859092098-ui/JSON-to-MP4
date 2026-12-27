package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClaimEntity
import com.example.data.local.ProjectEntity
import com.example.data.model.ClaimCategory
import com.example.data.model.CreateSection
import com.example.data.model.RetentionReport
import com.example.data.model.TemplateLibrary
import com.example.data.model.VerificationStatus
import com.example.engine.JsonProductionEngine
import com.example.engine.JsonValidationResult
import com.example.ui.components.OfflineFactCheckBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TemplateMiniPreview
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle

@Composable
fun CreateWorkspaceScreen(
    activeSection: CreateSection,
    activeProject: ProjectEntity?,
    claims: List<ClaimEntity>,
    retentionReport: RetentionReport?,
    lastBlueprintSummary: String?,
    jsonDraft: String,
    jsonValidation: JsonValidationResult,
    onSelectSection: (CreateSection) -> Unit,
    onGenerateBlueprint: (topic: String, audience: String, tone: String, sceneCount: Int) -> Unit,
    onAddClaim: (statement: String, categoryId: String, statusId: String, sourceTitle: String, sourceNote: String) -> Unit,
    onUpdateClaim: (ClaimEntity) -> Unit,
    onDeleteClaim: (ClaimEntity) -> Unit,
    onUpdateJsonDraft: (String) -> Unit,
    onClearJson: () -> Unit,
    onLoadExampleJson: () -> Unit,
    onSyncJsonFromTimeline: () -> Unit,
    onImportJsonToTimeline: (asNew: Boolean) -> Unit,
    onImportJsonAndExportMp4: () -> Unit,
    onApplyTemplate: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("JSON & Creation", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Paste any JSON prompt → Preview → Export real MP4 locally",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
            )
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CreateSection.entries.forEachIndexed { idx, sec ->
                    SegmentedButton(
                        selected = activeSection == sec,
                        onClick = { onSelectSection(sec) },
                        shape = SegmentedButtonDefaults.itemShape(idx, CreateSection.entries.size),
                        modifier = Modifier.testTag("create_tab_${sec.name.lowercase()}"),
                    ) {
                        Text(sec.label, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (activeSection) {
            CreateSection.SCRIPT -> ScriptRetentionPane(
                retentionReport = retentionReport,
                lastSummary = lastBlueprintSummary,
                onGenerate = onGenerateBlueprint,
            )
            CreateSection.CREDIBILITY -> CredibilityLedgerPane(
                claims = claims,
                onAddClaim = onAddClaim,
                onUpdateClaim = onUpdateClaim,
                onDeleteClaim = onDeleteClaim,
                onNotify = onNotify,
            )
            CreateSection.JSON -> JsonProductionPane(
                jsonDraft = jsonDraft,
                validation = jsonValidation,
                onUpdateDraft = onUpdateJsonDraft,
                onClearDraft = onClearJson,
                onLoadExample = onLoadExampleJson,
                onSyncFromTimeline = onSyncJsonFromTimeline,
                onImport = onImportJsonToTimeline,
                onRenderMp4 = onImportJsonAndExportMp4,
                onNotify = onNotify,
            )
            CreateSection.TEMPLATES -> TemplateLibraryPane(
                activeTemplateId = activeProject?.templateId ?: "breaking_news",
                onApplyTemplate = onApplyTemplate,
            )
        }
    }
}

@Composable
private fun ScriptRetentionPane(
    retentionReport: RetentionReport?,
    lastSummary: String?,
    onGenerate: (String, String, String, Int) -> Unit,
) {
    var topic by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf("Documentary") }
    var sceneCount by remember { mutableFloatStateOf(5f) }
    val tones = listOf("Documentary", "News", "Educational", "Investigative", "Storytelling", "Shorts")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, StudioOutline),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Topic-to-Storyboard Planner",
                        subtitle = "Runs 100% locally — zero external AI API, zero fabricated stats",
                    )
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Enter Production Topic") },
                        placeholder = { Text("e.g., How Urban Microgrids Handle Heatwaves") },
                        modifier = Modifier.fillMaxWidth().testTag("script_topic_input"),
                        maxLines = 2,
                    )
                    OutlinedTextField(
                        value = audience,
                        onValueChange = { audience = it },
                        label = { Text("Intended Audience (Optional)") },
                        placeholder = { Text("Auto-inferred if left blank") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tones.forEach { t ->
                            FilterChip(
                                selected = selectedTone == t,
                                onClick = { selectedTone = t },
                                label = { Text(t) },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Scenes: ${sceneCount.toInt()}", style = MaterialTheme.typography.titleSmall)
                        Slider(
                            value = sceneCount,
                            onValueChange = { sceneCount = it },
                            valueRange = 3f..8f,
                            steps = 4,
                            modifier = Modifier.weight(1f).padding(start = 12.dp),
                        )
                    }
                    Button(
                        onClick = { onGenerate(topic, audience, selectedTone, sceneCount.toInt()) },
                        modifier = Modifier.fillMaxWidth().testTag("generate_blueprint_button"),
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Local Storyboard & Claims")
                    }
                }
            }
        }

        if (!lastSummary.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyanPrimary.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = lastSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        if (retentionReport != null) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Audience Retention Analysis", style = MaterialTheme.typography.titleLarge)
                                Text("Non-clickbait hook, pacing & open-loop audit", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            }
                            StatusBadge(
                                text = "${retentionReport.score}/100",
                                tint = if (retentionReport.score >= 80) EmeraldVerified else AmberCaution,
                                containerColor = if (retentionReport.score >= 80) EmeraldContainer else Color(0xFF3A2807),
                            )
                        }
                        RetentionBar("Opening Hook & Curiosity Gap", retentionReport.hookStrength, CyanPrimary)
                        RetentionBar("Scene Pacing (${retentionReport.estimatedWordsPerMin} WPM)", retentionReport.pacingScore, EmeraldVerified)
                        RetentionBar("Open Loops Resolved (${retentionReport.detectedLoops})", retentionReport.loopClarity, Color(0xFFA78BFA))
                        RetentionBar("Subtitle & Narration Readability", retentionReport.readabilityScore, AmberCaution)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge("${retentionReport.detectedQuestions} Questions", CyanPrimary, CyanPrimary.copy(alpha = 0.12f))
                            StatusBadge("${retentionReport.detectedPatternInterrupts} Interrupts", EmeraldVerified, EmeraldVerified.copy(alpha = 0.12f))
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Coaching Notes", style = MaterialTheme.typography.titleSmall, color = CyanPrimary)
                            retentionReport.coachingTips.forEach { tip ->
                                Text("• $tip", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RetentionBar(label: String, score: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$score%", style = MaterialTheme.typography.labelMedium, color = color)
        }
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = color.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
        )
    }
}

@Composable
private fun CredibilityLedgerPane(
    claims: List<ClaimEntity>,
    onAddClaim: (String, String, String, String, String) -> Unit,
    onUpdateClaim: (ClaimEntity) -> Unit,
    onDeleteClaim: (ClaimEntity) -> Unit,
    onNotify: (String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var claimAwaitingDoc by remember { mutableStateOf<ClaimEntity?>(null) }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = claimAwaitingDoc
        if (uri != null && target != null) {
            onUpdateClaim(
                target.copy(
                    attachmentUri = uri.toString(),
                    verificationStatusId = VerificationStatus.USER_VERIFIED.id,
                    sourceTitle = target.sourceTitle.ifBlank { uri.lastPathSegment ?: "Attached Document" },
                )
            )
            onNotify("Attached local source document")
        }
        claimAwaitingDoc = null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OfflineFactCheckBanner("Offline Mode — Live external fact-checking is unavailable. Verify claims with your own source documents.")
        }
        item {
            SectionHeader(
                title = "Fact-Check Ledger (${claims.size})",
                subtitle = "Distinguish facts, opinions, estimates & predictions",
                trailing = {
                    Button(
                        onClick = { showAddDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_claim_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                },
            )
        }
        items(claims, key = { it.id }) { claim ->
            val cat = ClaimCategory.fromId(claim.categoryId)
            val status = VerificationStatus.fromId(claim.verificationStatusId)
            val statusColor = when (status) {
                VerificationStatus.USER_VERIFIED -> EmeraldVerified
                VerificationStatus.NEEDS_SOURCE -> AmberCaution
                VerificationStatus.UNVERIFIED -> CrimsonLive
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(cat.label.uppercase(), CyanPrimary, CyanPrimary.copy(alpha = 0.14f))
                            StatusBadge(status.label.uppercase(), statusColor, statusColor.copy(alpha = 0.14f))
                        }
                        IconButton(onClick = { onDeleteClaim(claim) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete claim", tint = InkMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(claim.statement, style = MaterialTheme.typography.bodyMedium)
                    if (claim.sourceTitle.isNotBlank()) {
                        Text("Source: ${claim.sourceTitle}", style = MaterialTheme.typography.labelMedium, color = EmeraldVerified)
                    }
                    if (claim.sourceNote.isNotBlank()) {
                        Text(claim.sourceNote, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                claimAwaitingDoc = claim
                                docPicker.launch(arrayOf("application/pdf", "text/*", "image/*"))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Attach Source")
                        }
                        if (status != VerificationStatus.USER_VERIFIED) {
                            TextButton(
                                onClick = {
                                    onUpdateClaim(claim.copy(verificationStatusId = VerificationStatus.USER_VERIFIED.id, sourceTitle = claim.sourceTitle.ifBlank { "Manually verified" }))
                                },
                            ) {
                                Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(15.dp), tint = EmeraldVerified)
                                Spacer(Modifier.width(4.dp))
                                Text("Mark Verified", color = EmeraldVerified)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var statement by remember { mutableStateOf("") }
        var source by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(ClaimCategory.FACT) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Claim to Ledger") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = statement,
                        onValueChange = { statement = it },
                        label = { Text("Claim or Statement") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ClaimCategory.entries.forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
                        }
                    }
                    OutlinedTextField(
                        value = source,
                        onValueChange = { source = it },
                        label = { Text("Primary Source (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Verification Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val status = if (source.isNotBlank()) VerificationStatus.USER_VERIFIED.id else VerificationStatus.NEEDS_SOURCE.id
                    onAddClaim(statement, category.id, status, source, note)
                    showAddDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun JsonProductionPane(
    jsonDraft: String,
    validation: JsonValidationResult,
    onUpdateDraft: (String) -> Unit,
    onClearDraft: () -> Unit,
    onLoadExample: () -> Unit,
    onSyncFromTimeline: () -> Unit,
    onImport: (asNew: Boolean) -> Unit,
    onRenderMp4: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val jsonFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    onUpdateDraft(text)
                    onNotify("Loaded JSON file locally")
                }
            } catch (e: Exception) {
                onNotify("Could not read file: ${e.message}")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Paste JSON Prompt",
                subtitle = "Works with ```json code fences, flexible keys & root scene arrays",
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val text = clipboard.getText()?.text
                        if (!text.isNullOrBlank()) {
                            onUpdateDraft(text)
                            onNotify("Pasted JSON from clipboard")
                        } else {
                            onNotify("Clipboard is empty. Copy your JSON prompt first.")
                        }
                    },
                    modifier = Modifier.testTag("paste_json_clipboard_button"),
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Paste")
                }
                OutlinedButton(onClick = onLoadExample, modifier = Modifier.testTag("load_example_json_button")) {
                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Example")
                }
                OutlinedButton(onClick = { jsonFilePicker.launch(arrayOf("application/json", "text/plain")) }) {
                    Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("File")
                }
                OutlinedButton(onClick = onSyncFromTimeline) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Sync")
                }
                if (jsonDraft.isNotBlank()) {
                    TextButton(onClick = onClearDraft) { Text("Clear") }
                }
            }
        }
        item {
            OutlinedTextField(
                value = jsonDraft,
                onValueChange = onUpdateDraft,
                label = { Text("Production JSON Prompt") },
                placeholder = { Text("Tap 'Paste' above or long-press here to paste your JSON...") },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                minLines = 10,
                maxLines = 18,
                modifier = Modifier.fillMaxWidth().testTag("json_editor_input"),
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (validation.isValid) EmeraldContainer.copy(alpha = 0.5f) else Color(0xFF3E1212),
                border = BorderStroke(1.dp, if (validation.isValid) EmeraldVerified else CrimsonLive),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (validation.isValid) Icons.Filled.CheckCircle else Icons.Filled.Error,
                            contentDescription = null,
                            tint = if (validation.isValid) EmeraldVerified else CrimsonLive,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (validation.isValid) {
                                "Valid JSON • \"${validation.title}\" • ${validation.scenes.size} scenes • ${String.format("%.1f", validation.totalDurationSec)}s"
                            } else {
                                "Validation Needed (${validation.errors.size} issue)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    validation.errors.forEach { err ->
                        Text("• $err", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFECACA))
                    }
                    validation.warnings.forEach { warn ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = AmberCaution, modifier = Modifier.size(13.dp))
                            Text(warn, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFDE68A))
                        }
                    }
                }
            }
        }
        item {
            Button(
                onClick = onRenderMp4,
                enabled = validation.isValid,
                modifier = Modifier.fillMaxWidth().testTag("json_render_mp4_button"),
            ) {
                Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Build & Export MP4 Now")
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onImport(true) },
                    enabled = validation.isValid,
                    modifier = Modifier.weight(1f).testTag("import_json_new_button"),
                ) {
                    Text("Preview as New")
                }
                OutlinedButton(
                    onClick = { onImport(false) },
                    enabled = validation.isValid,
                    modifier = Modifier.weight(1f).testTag("import_json_replace_button"),
                ) {
                    Text("Replace Active")
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, StudioOutlineSubtle),
            ) {
                Text(
                    text = "Tip: ${JsonProductionEngine.schemaExplanation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun TemplateLibraryPane(
    activeTemplateId: String,
    onApplyTemplate: (String) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") TemplateLibrary.allTemplates
        else TemplateLibrary.allTemplates.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TemplateLibrary.categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(filtered.chunked(2)) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tpl ->
                        val isActive = tpl.id == activeTemplateId
                        val accent = Color(tpl.accentHex.toInt())
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) accent else StudioOutlineSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("template_card_${tpl.id}")
                                .clickable { onApplyTemplate(tpl.id) },
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                TemplateMiniPreview(template = tpl, modifier = Modifier.fillMaxWidth())
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "#${tpl.indexNumber} ${tpl.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                    )
                                    if (isActive) {
                                        StatusBadge("ACTIVE", EmeraldVerified, EmeraldContainer)
                                    }
                                }
                                Text(
                                    text = tpl.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = tpl.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
