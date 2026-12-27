package com.example.data.local

import com.example.data.model.TemplateLibrary
import com.example.engine.JsonProductionEngine
import kotlinx.coroutines.flow.Flow

class StudioRepository(private val dao: StudioDao) {

    val projects: Flow<List<ProjectEntity>> = dao.observeProjects()
    val mediaAssets: Flow<List<MediaAssetEntity>> = dao.observeMediaAssets()
    val exportJobs: Flow<List<ExportJobEntity>> = dao.observeExportJobs()

    fun observeScenes(projectId: Long): Flow<List<SceneEntity>> = dao.observeScenes(projectId)
    fun observeClaims(projectId: Long): Flow<List<ClaimEntity>> = dao.observeClaims(projectId)

    suspend fun getProjectById(id: Long): ProjectEntity? = dao.getProjectById(id)
    suspend fun getScenes(projectId: Long): List<SceneEntity> = dao.getScenes(projectId)

    suspend fun insertProject(project: ProjectEntity): Long = dao.insertProject(project)
    suspend fun updateProject(project: ProjectEntity) = dao.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteProject(project: ProjectEntity) = dao.deleteProject(project)

    suspend fun insertScene(scene: SceneEntity): Long = dao.insertScene(scene)
    suspend fun insertScenes(scenes: List<SceneEntity>) = dao.insertScenes(scenes)
    suspend fun updateScene(scene: SceneEntity) = dao.updateScene(scene)
    suspend fun deleteScene(scene: SceneEntity) = dao.deleteScene(scene)
    suspend fun replaceScenes(projectId: Long, scenes: List<SceneEntity>) {
        dao.deleteScenesForProject(projectId)
        dao.insertScenes(scenes.mapIndexed { idx, s -> s.copy(id = 0, projectId = projectId, orderIndex = idx) })
    }

    suspend fun insertClaim(claim: ClaimEntity): Long = dao.insertClaim(claim)
    suspend fun insertClaims(claims: List<ClaimEntity>) = dao.insertClaims(claims)
    suspend fun updateClaim(claim: ClaimEntity) = dao.updateClaim(claim)
    suspend fun deleteClaim(claim: ClaimEntity) = dao.deleteClaim(claim)

    suspend fun insertMediaAsset(asset: MediaAssetEntity): Long = dao.insertMediaAsset(asset)
    suspend fun deleteMediaAsset(asset: MediaAssetEntity) = dao.deleteMediaAsset(asset)

    suspend fun insertExportJob(job: ExportJobEntity): Long = dao.insertExportJob(job)
    suspend fun deleteExportJob(job: ExportJobEntity) = dao.deleteExportJob(job)

    suspend fun ensureStarterProjectsSeeded() {
        if (dao.getProjectCount() > 0) return

        // Starter Project 1: Broadcast News & Data Explainer Template (editable, clearly marked placeholders)
        val starterScenes = listOf(
            SceneEntity(
                projectId = 0,
                orderIndex = 0,
                title = "Grid Resilience: The Next Decade",
                subtitle = "Local-first explainer template • Replace with verified sources",
                narration = "What happens when cities demand twice the power on the hottest days? Let's unpack the core engineering shifts shaping reliable energy.",
                visualSuggestion = "Wide broadcast opener with subtle grid overlay and title strap",
                lowerThird = "SPECIAL REPORT  |  ENERGY INFRASTRUCTURE",
                tickerText = "TEMPLATE PROJECT • INSERT VERIFIED LOCAL SOURCES BEFORE PUBLISHING • ZERO CLOUD UPLOAD",
                durationSec = 5.0f,
                transitionId = "wipe_bar",
                animationId = "lower_third_slide",
                backgroundStyleId = "grid",
                chartDataCsv = "2022:38,2023:49,2024:62,2025:74",
                roleTag = "HOOK",
            ),
            SceneEntity(
                projectId = 0,
                orderIndex = 1,
                title = "Why Peak Demand Spikes Matter",
                subtitle = "Context & core tension — replace illustrative chart values",
                narration = "Most grids are built for extreme afternoons rather than average mornings. That hidden gap drives equipment stress and upgrade budgets.",
                visualSuggestion = "Animated bar chart comparing seasonal peak load profiles (placeholder data)",
                lowerThird = "DATA VISUALIZATION  |  ILLUSTRATIVE PLACEHOLDER",
                tickerText = "NOTE: CHART VALUES ARE ILLUSTRATIVE PLACEHOLDERS — UPDATE FROM YOUR OFFICIAL DATASET",
                durationSec = 5.5f,
                transitionId = "slide_left",
                animationId = "data_pulse",
                backgroundStyleId = "chart",
                chartDataCsv = "Spring:44,Summer:92,Autumn:48,Winter:76",
                roleTag = "CONTEXT",
            ),
            SceneEntity(
                projectId = 0,
                orderIndex = 2,
                title = "Regional Weather Impact",
                subtitle = "Tracking heat domes & storm corridors visually",
                narration = "Here is the question engineers watch closely: how do shifting storm corridors affect transmission lines? Notice how radar patterns map to load centers.",
                visualSuggestion = "Animated weather radar sweep with regional monitoring rings",
                lowerThird = "FORECAST DESK  |  METEOROLOGICAL CONTEXT",
                tickerText = "OFFLINE MODE • ATTACH LOCAL METEOROLOGICAL REPORT FOR VERIFIED FIGURES",
                durationSec = 5.0f,
                transitionId = "fade",
                animationId = "slow_push",
                backgroundStyleId = "radar",
                chartDataCsv = "North:55,Central:80,Coast:62,Inland:88",
                roleTag = "INTERRUPT",
            ),
            SceneEntity(
                projectId = 0,
                orderIndex = 3,
                title = "Three Practical Takeaways",
                subtitle = "Storage, flexible scheduling, and transparent sourcing",
                narration = "To close the loop we opened earlier: combining local storage, flexible scheduling, and clear public reporting builds durable grids communities trust.",
                visualSuggestion = "Clean closing slate with checklist summary and source note",
                lowerThird = "SUMMARY  |  OPEN LOOP RESOLVED",
                tickerText = "EXPORT READY • CHECK QUALITY CONTROL & FACT-CHECK LEDGER BEFORE RENDERING MP4",
                durationSec = 5.0f,
                transitionId = "fade",
                animationId = "hold_clean",
                backgroundStyleId = "template",
                chartDataCsv = "Storage:82,Grid:68,Flex:75,Source:95",
                roleTag = "CONCLUSION",
            ),
        )

        val starterProject = ProjectEntity(
            title = "Grid Resilience Brief",
            topic = "Modern electrical grid resilience and peak demand planning",
            audience = "General civic & technology viewers",
            hookText = "What happens when cities demand twice the power on the hottest days?",
            conclusionText = "Local storage, flexible demand, and verified public reporting keep power dependable.",
            moduleId = "news",
            templateId = TemplateLibrary.allTemplates[1].id, // International News Broadcast
            aspectRatioId = "16:9",
            resolutionId = "720p",
            fps = 30,
            watermarkText = "CREATIVE STUDIO",
            showWatermark = true,
            showSubtitles = true,
            showTicker = true,
        )
        val p1Id = dao.insertProject(starterProject)
        val savedScenes = starterScenes.map { it.copy(projectId = p1Id) }
        dao.insertScenes(savedScenes)
        val rawJson = JsonProductionEngine.exportProjectToJson(starterProject.copy(id = p1Id), savedScenes)
        dao.updateProject(starterProject.copy(id = p1Id, rawJson = rawJson))

        dao.insertClaims(
            listOf(
                ClaimEntity(
                    projectId = p1Id,
                    statement = "Add verified regional peak-demand statistic from your local utility or energy agency before publishing.",
                    categoryId = "ESTIMATE",
                    verificationStatusId = "NEEDS_SOURCE",
                    sourceTitle = "",
                    sourceNote = "Illustrative placeholder created automatically by the starter template.",
                ),
                ClaimEntity(
                    projectId = p1Id,
                    statement = "Grid storage and flexible demand scheduling can reduce peak-hour stress during extreme weather.",
                    categoryId = "FACT",
                    verificationStatusId = "UNVERIFIED",
                    sourceTitle = "",
                    sourceNote = "Attach an engineering report or government brief to mark Source Attached.",
                ),
            )
        )

        // Starter Project 2: Cinematic Documentary Template
        val docProject = ProjectEntity(
            title = "Alpine Watershed Study",
            topic = "How mountain snowpack feeds downstream ecosystems",
            audience = "Documentary & science enthusiasts",
            hookText = "Every river in the valley begins as quiet winter light locked high above the treeline.",
            conclusionText = "Understanding seasonal snowmelt lets communities protect watersheds before dry months arrive.",
            moduleId = "documentary",
            templateId = "documentary_cinematic",
            aspectRatioId = "21:9",
            resolutionId = "720p",
            fps = 24,
            watermarkText = "DOC UNIT",
            showWatermark = true,
            showSubtitles = true,
            showTicker = false,
        )
        val p2Id = dao.insertProject(docProject)
        val docScenes = listOf(
            SceneEntity(
                projectId = p2Id,
                orderIndex = 0,
                title = "Above the Treeline",
                subtitle = "Chapter I • Quiet winter storage",
                narration = "Every river in the valley begins as quiet winter light locked high above the treeline.",
                visualSuggestion = "Slow push aerial twilight mountain vista with anamorphic bars",
                lowerThird = "CHAPTER I  |  SOURCE ELEVATION",
                tickerText = "",
                durationSec = 5.5f,
                transitionId = "fade",
                animationId = "slow_push",
                backgroundStyleId = "cinema",
                roleTag = "HOOK",
            ),
            SceneEntity(
                projectId = p2Id,
                orderIndex = 1,
                title = "Mapping the Basin",
                subtitle = "Chapter II • Elevation contours & runoff paths",
                narration = "As temperatures shift, contour lines reveal where meltwater accelerates first and where reservoirs absorb the surge.",
                visualSuggestion = "Topographic contour map animation fading from twilight footage",
                lowerThird = "CARTOGRAPHY  |  WATERSHED MODEL",
                tickerText = "",
                durationSec = 5.0f,
                transitionId = "zoom_in",
                animationId = "type_reveal",
                backgroundStyleId = "map",
                roleTag = "SECTION",
            ),
            SceneEntity(
                projectId = p2Id,
                orderIndex = 2,
                title = "Stewardship Ahead",
                subtitle = "Chapter III • Data-guided conservation",
                narration = "Communities that measure snowpack carefully gain months of foresight for agriculture, wildlife, and drinking water.",
                visualSuggestion = "Clean editorial end frame with source credits",
                lowerThird = "CLOSING  |  WATERSHED DISPATCH",
                tickerText = "",
                durationSec = 5.0f,
                transitionId = "fade",
                animationId = "hold_clean",
                backgroundStyleId = "template",
                roleTag = "CONCLUSION",
            ),
        )
        dao.insertScenes(docScenes)
        val docJson = JsonProductionEngine.exportProjectToJson(docProject.copy(id = p2Id), docScenes)
        dao.updateProject(docProject.copy(id = p2Id, rawJson = docJson))
        dao.insertClaim(
            ClaimEntity(
                projectId = p2Id,
                statement = "Seasonal snowpack timing directly affects summer river flow availability across alpine basins.",
                categoryId = "FACT",
                verificationStatusId = "NEEDS_SOURCE",
                sourceNote = "Add local hydrology agency bulletin to verify figures.",
            )
        )
    }
}
