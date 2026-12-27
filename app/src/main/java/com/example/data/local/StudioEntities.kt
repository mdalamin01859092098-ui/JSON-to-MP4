package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val topic: String,
    val audience: String,
    val hookText: String,
    val conclusionText: String,
    val moduleId: String,
    val templateId: String,
    val aspectRatioId: String = "16:9",
    val customWidth: Int = 1280,
    val customHeight: Int = 720,
    val resolutionId: String = "720p",
    val fps: Int = 30,
    val watermarkText: String = "CREATIVE STUDIO",
    val showWatermark: Boolean = true,
    val showSubtitles: Boolean = true,
    val showTicker: Boolean = true,
    val rawJson: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "scenes",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId")],
)
data class SceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val orderIndex: Int,
    val title: String,
    val subtitle: String,
    val narration: String,
    val visualSuggestion: String,
    val lowerThird: String,
    val tickerText: String,
    val durationSec: Float = 5.0f,
    val transitionId: String = "fade",
    val animationId: String = "kinetic_rise",
    val backgroundStyleId: String = "template",
    val chartDataCsv: String = "Q1:38,Q2:64,Q3:52,Q4:79",
    val mediaUri: String? = null,
    val voiceoverUri: String? = null,
    val audioOffsetSec: Float = 0f,
    val volume: Float = 1.0f,
    val roleTag: String = "SECTION",
)

@Entity(
    tableName = "claims",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId")],
)
data class ClaimEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val statement: String,
    val categoryId: String = "FACT",
    val verificationStatusId: String = "NEEDS_SOURCE",
    val sourceTitle: String = "",
    val sourceNote: String = "",
    val attachmentUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "media_assets")
data class MediaAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long? = null,
    val name: String,
    val type: String, // IMAGE, AUDIO, VIDEO, DOCUMENT
    val uri: String,
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "export_jobs")
data class ExportJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val projectTitle: String,
    val fileName: String,
    val filePath: String,
    val format: String, // MP4, PNG, SRT, JSON
    val resolution: String,
    val fps: Int,
    val durationSec: Float,
    val fileSizeBytes: Long,
    val savedToGallery: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
