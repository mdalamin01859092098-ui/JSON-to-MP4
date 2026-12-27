package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MediaAssetEntity
import com.example.data.local.ProjectEntity
import com.example.data.model.AspectRatioSpec
import com.example.data.model.GraphicDesignState
import com.example.data.model.GraphicWidgetType
import com.example.engine.LocalExportEngine
import com.example.engine.SceneCanvasRenderer
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioOutlineSubtle
import com.example.ui.theme.StudioVoid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class GradientPreset(val label: String, val startHex: Long, val endHex: Long, val accentHex: Long)

private val gradientPresets = listOf(
    GradientPreset("Broadcast Cyan", 0xFF091B3A, 0xFF05080F, 0xFF38BDF8),
    GradientPreset("Breaking Crimson", 0xFF28080D, 0xFF090A10, 0xFFEF4444),
    GradientPreset("Market Emerald", 0xFF052E24, 0xFF050C0B, 0xFF10B981),
    GradientPreset("Editorial Gold", 0xFF231B0E, 0xFF0A0C12, 0xFFF59E0B),
    GradientPreset("Cinema Violet", 0xFF22144A, 0xFF080712, 0xFFA78BFA),
    GradientPreset("Weather Deep", 0xFF083344, 0xFF07111F, 0xFF22D3EE),
)

@Composable
fun DesignWorkspaceScreen(
    project: ProjectEntity?,
    designState: GraphicDesignState,
    mediaAssets: List<MediaAssetEntity>,
    onUpdateDesign: ((GraphicDesignState) -> GraphicDesignState) -> Unit,
    onUpdateProjectAspect: (String) -> Unit,
    onAddMediaAsset: (name: String, type: String, uri: String, attachGraphic: Boolean) -> Unit,
    onDeleteAsset: (MediaAssetEntity) -> Unit,
    onExportPng: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val aspect = AspectRatioSpec.fromId(project?.aspectRatioId ?: "16:9")
    val previewRatio = (aspect.widthRatio / aspect.heightRatio).coerceIn(0.75f, 2.3f)

    var bgBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(designState.imageUri) {
        bgBitmap = withContext(Dispatchers.IO) {
            LocalExportEngine.decodeScaledBitmap(context, designState.imageUri, 1080, 1080)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onAddMediaAsset("Graphic Photo ${mediaAssets.size + 1}", "IMAGE", uri.toString(), true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Graphic & Thumbnail", style = MaterialTheme.typography.headlineLarge)
                    Text("Layers, gradients, weather cards & transparent PNG export", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
                Button(
                    onClick = onExportPng,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("export_png_button"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PNG")
                }
            }
        }

        // Live Graphic Canvas
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 280.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (designState.transparentBackground) Color(0xFF1F2937) else StudioVoid),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .aspectRatio(previewRatio)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp)),
                ) {
                    drawIntoCanvas { canvas ->
                        SceneCanvasRenderer.renderGraphicDesign(
                            canvas = canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            state = designState,
                            bgBitmap = bgBitmap,
                        )
                    }
                }
            }
        }

        // Aspect Ratio Reflow Selector
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AspectRatioSpec.entries.filter { it != AspectRatioSpec.CUSTOM }.forEach { spec ->
                    FilterChip(
                        selected = aspect == spec,
                        onClick = { onUpdateProjectAspect(spec.id) },
                        label = { Text(spec.id) },
                    )
                }
            }
        }

        // Text & Style Inspector
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, StudioOutline),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Typography & Composition", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = designState.kicker,
                        onValueChange = { v -> onUpdateDesign { it.copy(kicker = v) } },
                        label = { Text("Badge / Kicker") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = designState.headline,
                        onValueChange = { v -> onUpdateDesign { it.copy(headline = v) } },
                        label = { Text("Main Headline") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("graphic_headline_input"),
                    )
                    OutlinedTextField(
                        value = designState.subheadline,
                        onValueChange = { v -> onUpdateDesign { it.copy(subheadline = v) } },
                        label = { Text("Supporting Line") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text("Gradient Palettes", style = MaterialTheme.typography.titleSmall, color = InkMuted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        gradientPresets.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(preset.startHex.toInt()),
                                border = BorderStroke(
                                    width = if (designState.accentColorHex == preset.accentHex) 2.dp else 1.dp,
                                    color = if (designState.accentColorHex == preset.accentHex) CyanPrimary else StudioOutline,
                                ),
                                modifier = Modifier.clickable {
                                    onUpdateDesign {
                                        it.copy(
                                            bgStartColorHex = preset.startHex,
                                            bgEndColorHex = preset.endHex,
                                            accentColorHex = preset.accentHex,
                                        )
                                    }
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(preset.accentHex.toInt())))
                                    Text(preset.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }

                    Text("Graphic Widget Layer", style = MaterialTheme.typography.titleSmall, color = InkMuted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GraphicWidgetType.entries.forEach { wt ->
                            FilterChip(
                                selected = designState.widgetType == wt,
                                onClick = { onUpdateDesign { it.copy(widgetType = wt) } },
                                label = { Text(wt.label) },
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Font Scale", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(86.dp))
                        Slider(
                            value = designState.fontScale,
                            onValueChange = { v -> onUpdateDesign { it.copy(fontScale = v) } },
                            valueRange = 0.65f..1.45f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Crop Zoom", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(86.dp))
                        Slider(
                            value = designState.imageCropZoom,
                            onValueChange = { v -> onUpdateDesign { it.copy(imageCropZoom = v) } },
                            valueRange = 1.0f..2.2f,
                            modifier = Modifier.weight(1f),
                        )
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
                            Text("Pick Photo")
                        }
                        if (designState.imageUri != null) {
                            OutlinedButton(onClick = { onUpdateDesign { it.copy(imageUri = null) } }) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }

        // Layer Visibility & Text Effects
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, StudioOutline),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Layers, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                        Text("Layers & Effects", style = MaterialTheme.typography.titleLarge)
                    }
                    LayerToggleRow("Headline Text Layer", designState.layerHeadlineVisible) { v -> onUpdateDesign { it.copy(layerHeadlineVisible = v) } }
                    LayerToggleRow("Badge & Resolution Tag", designState.layerBadgeVisible) { v -> onUpdateDesign { it.copy(layerBadgeVisible = v) } }
                    LayerToggleRow("Data / Weather Widget Layer", designState.layerWidgetVisible) { v -> onUpdateDesign { it.copy(layerWidgetVisible = v) } }
                    LayerToggleRow("Corner Frame & Glow Shape", designState.layerShapeVisible) { v -> onUpdateDesign { it.copy(layerShapeVisible = v) } }
                    LayerToggleRow("Text Drop Shadow", designState.showShadow) { v -> onUpdateDesign { it.copy(showShadow = v) } }
                    LayerToggleRow("Text Accent Outline", designState.showOutline) { v -> onUpdateDesign { it.copy(showOutline = v) } }
                    LayerToggleRow("Transparent PNG Background", designState.transparentBackground) { v -> onUpdateDesign { it.copy(transparentBackground = v) } }
                }
            }
        }

        // Local Media Library
        item {
            SectionHeader(
                title = "Local Media Library (${mediaAssets.size})",
                subtitle = "Zero-permission Photo Picker references stay strictly on device",
            )
        }
        if (mediaAssets.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, StudioOutlineSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No imported assets yet. Tap 'Pick Photo' above to use your own image inside graphics or video scenes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            items(mediaAssets, key = { it.id }) { asset ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, StudioOutlineSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (asset.type == "IMAGE") {
                                onUpdateDesign { it.copy(imageUri = asset.uri) }
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${asset.type} • Tap to apply", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        IconButton(onClick = { onDeleteAsset(asset) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete asset", tint = InkMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
