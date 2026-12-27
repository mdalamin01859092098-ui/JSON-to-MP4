package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ClaimEntity
import com.example.data.local.ExportJobEntity
import com.example.data.local.MediaAssetEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.local.StudioDatabase
import com.example.data.local.StudioRepository
import com.example.data.model.AspectRatioSpec
import com.example.data.model.CodecCapability
import com.example.data.model.CreateSection
import com.example.data.model.CreativeModule
import com.example.data.model.ExportProgressState
import com.example.data.model.ExportResolution
import com.example.data.model.GraphicDesignState
import com.example.data.model.QualityReport
import com.example.data.model.RetentionReport
import com.example.data.model.StudioTab
import com.example.data.model.TemplateLibrary
import com.example.engine.ContentIntelligenceEngine
import com.example.engine.JsonProductionEngine
import com.example.engine.JsonValidationResult
import com.example.engine.LocalAudioManager
import com.example.engine.LocalExportEngine
import com.example.engine.QualityControlEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val db = StudioDatabase.getInstance(application)
    private val repository = StudioRepository(db.studioDao())
    val audioManager = LocalAudioManager(application)

    private val _activeTab = MutableStateFlow(StudioTab.STUDIO)
    val activeTab: StateFlow<StudioTab> = _activeTab.asStateFlow()

    private val _createSection = MutableStateFlow(CreateSection.JSON)
    val createSection: StateFlow<CreateSection> = _createSection.asStateFlow()

    private val _activeProjectId = MutableStateFlow<Long?>(null)
    val activeProjectId: StateFlow<Long?> = _activeProjectId.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _isPlaying = MutableStateFlow(true)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _selectedSceneIndex = MutableStateFlow(0)
    val selectedSceneIndex: StateFlow<Int> = _selectedSceneIndex.asStateFlow()

    private val _isRecordingVoiceover = MutableStateFlow(false)
    val isRecordingVoiceover: StateFlow<Boolean> = _isRecordingVoiceover.asStateFlow()

    private val _graphicState = MutableStateFlow(GraphicDesignState())
    val graphicState: StateFlow<GraphicDesignState> = _graphicState.asStateFlow()

    private val _jsonDraft = MutableStateFlow(JsonProductionEngine.exampleJson)
    val jsonDraft: StateFlow<String> = _jsonDraft.asStateFlow()

    private val _jsonValidation = MutableStateFlow(JsonProductionEngine.validateAndParse(JsonProductionEngine.exampleJson))
    val jsonValidation: StateFlow<JsonValidationResult> = _jsonValidation.asStateFlow()

    private val _lastBlueprintSummary = MutableStateFlow<String?>(null)
    val lastBlueprintSummary: StateFlow<String?> = _lastBlueprintSummary.asStateFlow()

    private val _exportProgress = MutableStateFlow<ExportProgressState>(ExportProgressState.Idle)
    val exportProgress: StateFlow<ExportProgressState> = _exportProgress.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private var exportJobHandle: Job? = null

    val codecCapability: StateFlow<CodecCapability> = MutableStateFlow(LocalExportEngine.probeCodecCapabilities())

    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProject: StateFlow<ProjectEntity?> = combine(projects, _activeProjectId) { list, id ->
        if (id != null) list.firstOrNull { it.id == id } ?: list.firstOrNull() else list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val scenes: StateFlow<List<SceneEntity>> = activeProject
        .flatMapLatest { proj ->
            if (proj == null) flowOf(emptyList()) else repository.observeScenes(proj.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val claims: StateFlow<List<ClaimEntity>> = activeProject
        .flatMapLatest { proj ->
            if (proj == null) flowOf(emptyList()) else repository.observeClaims(proj.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaAssets: StateFlow<List<MediaAssetEntity>> = repository.mediaAssets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exportJobs: StateFlow<List<ExportJobEntity>> = repository.exportJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val qualityReport: StateFlow<QualityReport?> = combine(activeProject, scenes, claims, codecCapability) { p, s, c, codec ->
        if (p == null) null else QualityControlEngine.inspectProject(p, s, c, codec)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val retentionReport: StateFlow<RetentionReport?> = combine(activeProject, scenes) { p, s ->
        if (p == null) null else ContentIntelligenceEngine.analyzeRetention(p.hookText, p.conclusionText, s)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            repository.ensureStarterProjectsSeeded()
            audioManager.ensureTts()
        }
    }

    fun selectTab(tab: StudioTab) {
        _activeTab.value = tab
    }

    fun selectCreateSection(section: CreateSection) {
        _createSection.value = section
    }

    fun setShowSettings(show: Boolean) {
        _showSettings.value = show
    }

    fun togglePlayback() {
        _isPlaying.value = !_isPlaying.value
    }

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun selectSceneIndex(index: Int) {
        val maxIdx = (scenes.value.size - 1).coerceAtLeast(0)
        _selectedSceneIndex.value = index.coerceIn(0, maxIdx)
    }

    fun openProject(projectId: Long, goToTimeline: Boolean = true) {
        _activeProjectId.value = projectId
        _selectedSceneIndex.value = 0
        viewModelScope.launch {
            val proj = repository.getProjectById(projectId)
            if (proj != null) {
                val pScenes = repository.getScenes(projectId)
                val tpl = TemplateLibrary.getById(proj.templateId)
                _graphicState.value = _graphicState.value.copy(
                    headline = proj.title.uppercase(),
                    kicker = tpl.badgeLabel,
                    subheadline = proj.topic.take(80),
                    bgStartColorHex = tpl.bgTopHex,
                    bgEndColorHex = tpl.bgBottomHex,
                    accentColorHex = tpl.accentHex,
                    textColorHex = tpl.textHex,
                    badgeText = "${proj.resolutionId} • ${proj.aspectRatioId}",
                )
                val json = if (proj.rawJson.isNotBlank()) proj.rawJson else JsonProductionEngine.exportProjectToJson(proj, pScenes)
                _jsonDraft.value = json
                _jsonValidation.value = JsonProductionEngine.validateAndParse(json)
            }
        }
        if (goToTimeline) _activeTab.value = StudioTab.TIMELINE
    }

    fun launchModule(module: CreativeModule) {
        val proj = activeProject.value
        if (proj != null && module.defaultTemplateId != proj.templateId) {
            val tpl = TemplateLibrary.getById(module.defaultTemplateId)
            viewModelScope.launch {
                repository.updateProject(
                    proj.copy(
                        moduleId = module.id,
                        templateId = tpl.id,
                        showTicker = tpl.showTickerDefault,
                        aspectRatioId = if (module == CreativeModule.SOCIAL_MEDIA) "9:16" else proj.aspectRatioId,
                    )
                )
            }
        }
        module.targetCreateSection?.let { _createSection.value = it }
        _activeTab.value = module.targetTab
        notify("Opened ${module.title}")
    }

    fun createNewProject(title: String, topic: String, templateId: String = "breaking_news", aspectId: String = "16:9") {
        viewModelScope.launch {
            val tpl = TemplateLibrary.getById(templateId)
            val cleanTitle = title.trim().ifBlank { "Untitled Production" }
            val proj = ProjectEntity(
                title = cleanTitle,
                topic = topic.trim().ifBlank { cleanTitle },
                audience = "General audience",
                hookText = "Opening question about $cleanTitle?",
                conclusionText = "Summary of verified takeaways.",
                moduleId = "video",
                templateId = tpl.id,
                aspectRatioId = aspectId,
                showTicker = tpl.showTickerDefault,
            )
            val newId = repository.insertProject(proj)
            val defaultScenes = listOf(
                SceneEntity(
                    projectId = newId,
                    orderIndex = 0,
                    title = cleanTitle,
                    subtitle = "Opening scene • Edit text or attach media",
                    narration = "Welcome to $cleanTitle. Replace this narration with your own verified script.",
                    visualSuggestion = "Strong opener using ${tpl.name} styling.",
                    lowerThird = "${tpl.badgeLabel}  |  $cleanTitle",
                    tickerText = if (tpl.showTickerDefault) "LOCAL PRODUCTION • ATTACH VERIFIED SOURCES BEFORE EXPORT" else "",
                    durationSec = 5.0f,
                    transitionId = tpl.defaultTransition.id,
                    animationId = tpl.defaultAnimation.id,
                    backgroundStyleId = tpl.defaultBackground.id,
                    roleTag = "HOOK",
                ),
                SceneEntity(
                    projectId = newId,
                    orderIndex = 1,
                    title = "Core Point & Evidence",
                    subtitle = "Add data or visual notes here",
                    narration = "Present your key context clearly and distinguish verified facts from estimates.",
                    visualSuggestion = "Supporting chart, map, or uploaded media.",
                    lowerThird = "KEY EVIDENCE  |  SOURCE REQUIRED",
                    tickerText = if (tpl.showTickerDefault) "ILLUSTRATIVE DATA • REPLACE WITH PRIMARY SOURCE" else "",
                    durationSec = 5.0f,
                    transitionId = "slide_left",
                    animationId = "data_pulse",
                    backgroundStyleId = "chart",
                    roleTag = "EVIDENCE",
                ),
            )
            repository.insertScenes(defaultScenes)
            openProject(newId, goToTimeline = true)
            notify("Created \"$cleanTitle\" locally")
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            repository.deleteProject(project)
            if (_activeProjectId.value == project.id) {
                _activeProjectId.value = null
            }
            notify("Deleted \"${project.title}\"")
        }
    }

    fun applyTemplate(templateId: String) {
        val proj = activeProject.value ?: return
        val tpl = TemplateLibrary.getById(templateId)
        viewModelScope.launch {
            repository.updateProject(
                proj.copy(
                    templateId = tpl.id,
                    showTicker = tpl.showTickerDefault,
                )
            )
            _graphicState.value = _graphicState.value.copy(
                kicker = tpl.badgeLabel,
                bgStartColorHex = tpl.bgTopHex,
                bgEndColorHex = tpl.bgBottomHex,
                accentColorHex = tpl.accentHex,
                textColorHex = tpl.textHex,
            )
            notify("Applied template: ${tpl.name}")
        }
    }

    fun updateProjectSettings(update: (ProjectEntity) -> ProjectEntity) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            val next = update(proj)
            repository.updateProject(next)
            _graphicState.value = _graphicState.value.copy(
                badgeText = "${next.resolutionId} • ${next.aspectRatioId}",
            )
        }
    }

    // Script & Content Intelligence Generator (100% local, zero API)
    fun generateScriptBlueprint(topic: String, audience: String, tone: String, sceneCount: Int) {
        val bp = ContentIntelligenceEngine.generateBlueprint(topic, audience, tone, sceneCount)
        _lastBlueprintSummary.value = bp.analysisSummary
        viewModelScope.launch {
            val tpl = TemplateLibrary.getById(bp.recommendedTemplateId)
            val newProj = ProjectEntity(
                title = bp.title,
                topic = bp.topic,
                audience = bp.audience,
                hookText = bp.hook,
                conclusionText = bp.conclusion,
                moduleId = "script",
                templateId = tpl.id,
                aspectRatioId = if (tone == "Shorts") "9:16" else "16:9",
                showTicker = tpl.showTickerDefault,
            )
            val pid = repository.insertProject(newProj)
            val sceneRows = bp.scenes.map { it.copy(projectId = pid) }
            repository.insertScenes(sceneRows)
            repository.insertClaims(bp.claims.map { it.copy(projectId = pid) })
            val json = JsonProductionEngine.exportProjectToJson(newProj.copy(id = pid), sceneRows)
            repository.updateProject(newProj.copy(id = pid, rawJson = json))
            _jsonDraft.value = json
            _jsonValidation.value = JsonProductionEngine.validateAndParse(json)
            _activeProjectId.value = pid
            _selectedSceneIndex.value = 0
            notify("Generated ${sceneRows.size}-scene blueprint with ${bp.claims.size} source-check items")
        }
    }

    // Scene CRUD & Reordering
    fun addScene() {
        val proj = activeProject.value ?: return
        val current = scenes.value
        val tpl = TemplateLibrary.getById(proj.templateId)
        viewModelScope.launch {
            val nextIdx = current.size
            repository.insertScene(
                SceneEntity(
                    projectId = proj.id,
                    orderIndex = nextIdx,
                    title = "Scene ${nextIdx + 1}: New Point",
                    subtitle = "Tap Edit to customize text & graphics",
                    narration = "Add clear, verified narration for this section.",
                    visualSuggestion = "Supporting graphic or user image",
                    lowerThird = "${tpl.badgeLabel}  |  SECTION ${nextIdx + 1}",
                    tickerText = if (proj.showTicker) "EDIT TICKER TEXT IN SCENE INSPECTOR" else "",
                    durationSec = 5.0f,
                    transitionId = tpl.defaultTransition.id,
                    animationId = tpl.defaultAnimation.id,
                    backgroundStyleId = tpl.defaultBackground.id,
                )
            )
            _selectedSceneIndex.value = nextIdx
            notify("Added Scene ${nextIdx + 1}")
        }
    }

    fun updateScene(scene: SceneEntity) {
        viewModelScope.launch {
            repository.updateScene(scene)
        }
    }

    fun duplicateScene(scene: SceneEntity) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            val list = scenes.value.sortedBy { it.orderIndex }.toMutableList()
            val insertAt = (list.indexOfFirst { it.id == scene.id } + 1).coerceIn(0, list.size)
            list.add(insertAt, scene.copy(id = 0, title = "${scene.title} (Copy)"))
            repository.replaceScenes(proj.id, list)
            _selectedSceneIndex.value = insertAt
            notify("Duplicated scene")
        }
    }

    fun deleteScene(scene: SceneEntity) {
        if (scenes.value.size <= 1) {
            notify("At least one scene is required on the timeline.")
            return
        }
        viewModelScope.launch {
            repository.deleteScene(scene)
            _selectedSceneIndex.value = (_selectedSceneIndex.value - 1).coerceAtLeast(0)
            notify("Removed scene")
        }
    }

    fun moveScene(scene: SceneEntity, direction: Int) {
        val proj = activeProject.value ?: return
        val list = scenes.value.sortedBy { it.orderIndex }.toMutableList()
        val idx = list.indexOfFirst { it.id == scene.id }
        val target = idx + direction
        if (idx < 0 || target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        viewModelScope.launch {
            repository.replaceScenes(proj.id, list)
            _selectedSceneIndex.value = target
        }
    }

    // Credibility / Fact-Check Ledger
    fun addClaim(statement: String, categoryId: String, statusId: String, sourceTitle: String, sourceNote: String) {
        val proj = activeProject.value ?: return
        if (statement.isBlank()) return
        viewModelScope.launch {
            repository.insertClaim(
                ClaimEntity(
                    projectId = proj.id,
                    statement = statement.trim(),
                    categoryId = categoryId,
                    verificationStatusId = statusId,
                    sourceTitle = sourceTitle.trim(),
                    sourceNote = sourceNote.trim(),
                )
            )
            notify("Added claim to Fact-Check Ledger")
        }
    }

    fun updateClaim(claim: ClaimEntity) {
        viewModelScope.launch {
            repository.updateClaim(claim)
        }
    }

    fun deleteClaim(claim: ClaimEntity) {
        viewModelScope.launch {
            repository.deleteClaim(claim)
            notify("Removed claim")
        }
    }

    // JSON Production Studio
    fun updateJsonDraft(text: String) {
        _jsonDraft.value = text
        _jsonValidation.value = JsonProductionEngine.validateAndParse(text)
    }

    fun loadExampleJson() {
        updateJsonDraft(JsonProductionEngine.exampleJson)
        notify("Loaded documented example JSON")
    }

    fun syncCurrentProjectToJson() {
        val proj = activeProject.value ?: return
        val json = JsonProductionEngine.exportProjectToJson(proj, scenes.value)
        updateJsonDraft(json)
        notify("Synced active timeline to JSON")
    }

    fun importJsonToTimeline(asNewProject: Boolean = false) {
        val res = JsonProductionEngine.validateAndParse(_jsonDraft.value)
        _jsonValidation.value = res
        if (!res.isValid) {
            notify("Fix JSON validation errors before importing.")
            return
        }
        viewModelScope.launch {
            if (asNewProject || activeProject.value == null) {
                val p = ProjectEntity(
                    title = res.title,
                    topic = res.title,
                    audience = "Imported JSON production",
                    hookText = res.hookText,
                    conclusionText = res.conclusionText,
                    moduleId = "video",
                    templateId = res.templateId,
                    aspectRatioId = res.aspectRatioId,
                    resolutionId = res.resolutionId,
                    fps = res.fps,
                    watermarkText = res.watermarkText,
                    rawJson = _jsonDraft.value,
                )
                val newId = repository.insertProject(p)
                repository.insertScenes(res.scenes.mapIndexed { idx, s -> s.copy(projectId = newId, orderIndex = idx) })
                _activeProjectId.value = newId
            } else {
                val current = activeProject.value!!
                repository.updateProject(
                    current.copy(
                        title = res.title,
                        templateId = res.templateId,
                        aspectRatioId = res.aspectRatioId,
                        resolutionId = res.resolutionId,
                        fps = res.fps,
                        watermarkText = res.watermarkText,
                        hookText = res.hookText,
                        conclusionText = res.conclusionText,
                        rawJson = _jsonDraft.value,
                    )
                )
                repository.replaceScenes(current.id, res.scenes)
            }
            _selectedSceneIndex.value = 0
            _activeTab.value = StudioTab.TIMELINE
            notify("Imported ${res.scenes.size} scenes to timeline (original JSON preserved)")
        }
    }

    fun importJsonAndRenderMp4(asNewProject: Boolean = true) {
        val res = JsonProductionEngine.validateAndParse(_jsonDraft.value)
        _jsonValidation.value = res
        if (!res.isValid) {
            notify("Fix JSON errors first: ${res.errors.firstOrNull().orEmpty()}")
            return
        }
        viewModelScope.launch {
            val targetProject: ProjectEntity
            val sceneRows: List<SceneEntity>
            if (asNewProject || activeProject.value == null) {
                val p = ProjectEntity(
                    title = res.title,
                    topic = res.title,
                    audience = "Imported JSON production",
                    hookText = res.hookText,
                    conclusionText = res.conclusionText,
                    moduleId = "video",
                    templateId = res.templateId,
                    aspectRatioId = res.aspectRatioId,
                    resolutionId = res.resolutionId,
                    fps = res.fps,
                    watermarkText = res.watermarkText,
                    rawJson = _jsonDraft.value,
                )
                val newId = repository.insertProject(p)
                sceneRows = res.scenes.mapIndexed { idx, s -> s.copy(projectId = newId, orderIndex = idx) }
                repository.insertScenes(sceneRows)
                targetProject = p.copy(id = newId)
                _activeProjectId.value = newId
            } else {
                val current = activeProject.value!!
                targetProject = current.copy(
                    title = res.title,
                    templateId = res.templateId,
                    aspectRatioId = res.aspectRatioId,
                    resolutionId = res.resolutionId,
                    fps = res.fps,
                    watermarkText = res.watermarkText,
                    hookText = res.hookText,
                    conclusionText = res.conclusionText,
                    rawJson = _jsonDraft.value,
                )
                repository.updateProject(targetProject)
                repository.replaceScenes(current.id, res.scenes)
                sceneRows = repository.getScenes(current.id)
            }
            _selectedSceneIndex.value = 0
            _activeTab.value = StudioTab.EXPORT
            startMp4ExportFor(targetProject, sceneRows)
        }
    }

    private fun startMp4ExportFor(proj: ProjectEntity, sceneList: List<SceneEntity>) {
        if (sceneList.isEmpty()) {
            notify("Add at least one scene before exporting MP4.")
            return
        }
        exportJobHandle?.cancel()
        exportJobHandle = viewModelScope.launch {
            _exportProgress.value = ExportProgressState.Running("MP4", 0f, "Initializing H.264 encoder...")
            try {
                val out = LocalExportEngine.exportVideoMp4(
                    context = getApplication(),
                    project = proj,
                    scenes = sceneList,
                ) { pct, msg ->
                    _exportProgress.value = ExportProgressState.Running("MP4", pct, msg)
                }
                repository.insertExportJob(
                    ExportJobEntity(
                        projectId = proj.id,
                        projectTitle = proj.title,
                        fileName = out.fileName,
                        filePath = out.filePath,
                        format = out.format,
                        resolution = proj.resolutionId,
                        fps = proj.fps,
                        durationSec = out.durationSec,
                        fileSizeBytes = out.fileSizeBytes,
                        savedToGallery = out.savedToGallery,
                    )
                )
                _exportProgress.value = ExportProgressState.Success(out.format, out.fileName, out.filePath, out.fileSizeBytes, out.savedToGallery)
                notify(if (out.savedToGallery) "Saved MP4 to Movies/CreativeStudio!" else "Exported MP4 locally!")
            } catch (e: Exception) {
                _exportProgress.value = ExportProgressState.Error("MP4", e.message ?: "Rendering failed.")
                notify("Export failed: ${e.message}")
            }
        }
    }

    fun clearJsonDraft() {
        _jsonDraft.value = ""
        _jsonValidation.value = JsonProductionEngine.validateAndParse("")
    }

    // Media Library (Zero-permission Photo Picker / SAF)
    fun addMediaAsset(name: String, type: String, uri: String, mimeType: String = "", attachToActiveScene: Boolean = false, attachToGraphic: Boolean = false) {
        val proj = activeProject.value
        viewModelScope.launch {
            repository.insertMediaAsset(
                MediaAssetEntity(
                    projectId = proj?.id,
                    name = name.ifBlank { "Local $type" },
                    type = type,
                    uri = uri,
                    mimeType = mimeType,
                )
            )
            if (attachToActiveScene) {
                val activeScene = scenes.value.getOrNull(_selectedSceneIndex.value)
                if (activeScene != null && type == "IMAGE") {
                    repository.updateScene(activeScene.copy(mediaUri = uri))
                } else if (activeScene != null && type == "AUDIO") {
                    repository.updateScene(activeScene.copy(voiceoverUri = uri))
                }
            }
            if (attachToGraphic && type == "IMAGE") {
                _graphicState.value = _graphicState.value.copy(imageUri = uri)
            }
            notify("Saved $name locally to Media Library")
        }
    }

    fun deleteMediaAsset(asset: MediaAssetEntity) {
        viewModelScope.launch {
            repository.deleteMediaAsset(asset)
        }
    }

    // Graphic Design Studio
    fun updateGraphicState(transform: (GraphicDesignState) -> GraphicDesignState) {
        _graphicState.value = transform(_graphicState.value)
    }

    // Voiceover Audio (Local TTS & Mic Recording)
    fun speakNarrationPreview(text: String) {
        audioManager.speakPreview(text)
    }

    fun synthesizeSceneTts(scene: SceneEntity) {
        audioManager.synthesizeSceneToWav(scene.id, scene.narration) { result ->
            result.onSuccess { uri ->
                viewModelScope.launch {
                    repository.updateScene(scene.copy(voiceoverUri = uri))
                    notify("Offline TTS audio saved for \"${scene.title}\"")
                }
            }.onFailure { err ->
                notify(err.message ?: "Offline TTS failed.")
            }
        }
    }

    fun toggleVoiceoverRecording(scene: SceneEntity) {
        if (_isRecordingVoiceover.value) {
            val uri = audioManager.stopRecording()
            _isRecordingVoiceover.value = false
            if (uri != null) {
                viewModelScope.launch {
                    repository.updateScene(scene.copy(voiceoverUri = uri))
                    notify("Saved local voiceover recording")
                }
            } else {
                notify("Recording too short — nothing saved.")
            }
        } else {
            val res = audioManager.startRecording(scene.id)
            res.onSuccess {
                _isRecordingVoiceover.value = true
                notify("Recording microphone locally… Tap Stop when finished.")
            }.onFailure { err ->
                notify("Mic start failed: ${err.message}")
            }
        }
    }

    fun playVoiceover(uri: String, volume: Float) {
        audioManager.playAudioUri(uri, volume)
    }

    // Real Local Exports (MP4, PNG, SRT, JSON)
    fun startMp4Export() {
        val proj = activeProject.value ?: return
        val sceneList = scenes.value
        if (sceneList.isEmpty()) {
            notify("Add at least one scene before exporting MP4.")
            return
        }
        exportJobHandle?.cancel()
        exportJobHandle = viewModelScope.launch {
            _exportProgress.value = ExportProgressState.Running("MP4", 0f, "Initializing H.264 encoder...")
            try {
                val out = LocalExportEngine.exportVideoMp4(
                    context = getApplication(),
                    project = proj,
                    scenes = sceneList,
                ) { pct, msg ->
                    _exportProgress.value = ExportProgressState.Running("MP4", pct, msg)
                }
                repository.insertExportJob(
                    ExportJobEntity(
                        projectId = proj.id,
                        projectTitle = proj.title,
                        fileName = out.fileName,
                        filePath = out.filePath,
                        format = out.format,
                        resolution = proj.resolutionId,
                        fps = proj.fps,
                        durationSec = out.durationSec,
                        fileSizeBytes = out.fileSizeBytes,
                        savedToGallery = out.savedToGallery,
                    )
                )
                _exportProgress.value = ExportProgressState.Success(out.format, out.fileName, out.filePath, out.fileSizeBytes, out.savedToGallery)
                notify(if (out.savedToGallery) "Saved MP4 to Movies/CreativeStudio!" else "Exported MP4 locally!")
            } catch (e: Exception) {
                _exportProgress.value = ExportProgressState.Error("MP4", e.message ?: "Rendering failed.")
                notify("Export failed: ${e.message}")
            }
        }
    }

    fun exportGraphicPng() {
        val proj = activeProject.value
        val aspect = AspectRatioSpec.fromId(proj?.aspectRatioId ?: "16:9")
        val res = ExportResolution.fromId(proj?.resolutionId ?: "720p")
        exportJobHandle?.cancel()
        exportJobHandle = viewModelScope.launch {
            _exportProgress.value = ExportProgressState.Running("PNG", 0.35f, "Rendering graphic composition...")
            try {
                val out = LocalExportEngine.exportGraphicPng(
                    context = getApplication(),
                    projectTitle = proj?.title ?: "creative_graphic",
                    designState = _graphicState.value,
                    aspectRatio = aspect,
                    resolution = res,
                    customW = proj?.customWidth ?: 1280,
                    customH = proj?.customHeight ?: 720,
                )
                repository.insertExportJob(
                    ExportJobEntity(
                        projectId = proj?.id ?: 0L,
                        projectTitle = proj?.title ?: "Graphic Design",
                        fileName = out.fileName,
                        filePath = out.filePath,
                        format = out.format,
                        resolution = "${aspect.id} ${res.id}",
                        fps = 0,
                        durationSec = 0f,
                        fileSizeBytes = out.fileSizeBytes,
                        savedToGallery = out.savedToGallery,
                    )
                )
                _exportProgress.value = ExportProgressState.Success(out.format, out.fileName, out.filePath, out.fileSizeBytes, out.savedToGallery)
                notify(if (out.savedToGallery) "Saved PNG to Pictures/CreativeStudio!" else "Exported PNG locally!")
            } catch (e: Exception) {
                _exportProgress.value = ExportProgressState.Error("PNG", e.message ?: "PNG export failed.")
            }
        }
    }

    fun exportSrt() {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            try {
                val out = LocalExportEngine.exportSubtitlesSrt(getApplication(), proj, scenes.value)
                repository.insertExportJob(
                    ExportJobEntity(
                        projectId = proj.id,
                        projectTitle = proj.title,
                        fileName = out.fileName,
                        filePath = out.filePath,
                        format = out.format,
                        resolution = "UTF-8",
                        fps = 0,
                        durationSec = out.durationSec,
                        fileSizeBytes = out.fileSizeBytes,
                    )
                )
                _exportProgress.value = ExportProgressState.Success(out.format, out.fileName, out.filePath, out.fileSizeBytes, false)
                notify("Exported ${out.fileName}")
            } catch (e: Exception) {
                _exportProgress.value = ExportProgressState.Error("SRT", e.message ?: "SRT export failed.")
            }
        }
    }

    fun exportJson() {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            try {
                val out = LocalExportEngine.exportProjectJsonFile(getApplication(), proj, scenes.value)
                repository.insertExportJob(
                    ExportJobEntity(
                        projectId = proj.id,
                        projectTitle = proj.title,
                        fileName = out.fileName,
                        filePath = out.filePath,
                        format = out.format,
                        resolution = "JSON",
                        fps = 0,
                        durationSec = out.durationSec,
                        fileSizeBytes = out.fileSizeBytes,
                    )
                )
                _exportProgress.value = ExportProgressState.Success(out.format, out.fileName, out.filePath, out.fileSizeBytes, false)
                notify("Exported ${out.fileName}")
            } catch (e: Exception) {
                _exportProgress.value = ExportProgressState.Error("JSON", e.message ?: "JSON export failed.")
            }
        }
    }

    fun cancelExport() {
        exportJobHandle?.cancel()
        _exportProgress.value = ExportProgressState.Idle
        notify("Export canceled")
    }

    fun dismissExportBanner() {
        _exportProgress.value = ExportProgressState.Idle
    }

    fun deleteExportJob(job: ExportJobEntity) {
        viewModelScope.launch {
            try { File(job.filePath).delete() } catch (_: Exception) {}
            repository.deleteExportJob(job)
        }
    }

    fun buildShareIntent(filePath: String, format: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) {
            notify("File no longer exists on device.")
            return null
        }
        val uri = FileProvider.getUriForFile(getApplication(), "${getApplication<Application>().packageName}.fileprovider", file)
        val mime = when (format.uppercase()) {
            "MP4" -> "video/mp4"
            "PNG" -> "image/png"
            "SRT" -> "text/plain"
            "JSON" -> "application/json"
            else -> "*/*"
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun clearLocalExportsCache() {
        viewModelScope.launch {
            val dir = File(getApplication<Application>().filesDir, "exports")
            dir.listFiles()?.forEach { it.delete() }
            exportJobs.value.forEach { repository.deleteExportJob(it) }
            notify("Cleared local export cache")
        }
    }

    fun notify(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }
}
