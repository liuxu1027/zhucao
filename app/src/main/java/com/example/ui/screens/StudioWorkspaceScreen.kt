package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.EditRoad
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CatalogRegistry
import com.example.ui.components.BomSummarySheet
import com.example.ui.components.FurnitureCatalogSheet
import com.example.ui.components.LightingAtmosphereSheet
import com.example.ui.components.MaterialsPaletteSheet
import com.example.ui.components.ThreeStudioWebView
import com.example.viewmodel.StudioSheet
import com.example.viewmodel.StudioTool
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel
import com.example.viewmodel.TransformMode
import kotlinx.coroutines.delay

@Composable
fun StudioWorkspaceScreen(
  uiState: StudioUiState,
  viewModel: StudioViewModel,
  onNavigateBack: () -> Unit,
) {
  val context = LocalContext.current
  var resetCamTrigger by remember { mutableIntStateOf(0) }
  var showRenameDialog by remember { mutableStateOf(false) }
  var renameText by remember(uiState.projectName) { mutableStateOf(uiState.projectName) }

  val glbPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      viewModel.importLocalGlbModel(uri)
    }
  }

  BackHandler(enabled = uiState.openSheet != StudioSheet.NONE) {
    viewModel.setOpenSheet(StudioSheet.NONE)
  }

  LaunchedEffect(uiState.statusMessage) {
    if (uiState.statusMessage != null) {
      delay(2600)
      viewModel.clearStatusMessage()
    }
  }

  val documentJson = remember(uiState.docRevision) {
    viewModel.encodeDocumentJson(uiState.document)
  }

  val selectedFurniture = remember(uiState.selection, uiState.document.furniture) {
    if (uiState.selection.entityType == "furniture") {
      uiState.document.furniture.firstOrNull { it.id == uiState.selection.id }
    } else null
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // Full-bleed Three.js 2D/3D Canvas
    ThreeStudioWebView(
      documentJson = documentJson,
      docRevision = uiState.docRevision,
      is2DMode = uiState.is2DMode,
      activeTool = uiState.activeTool,
      transformMode = uiState.transformMode,
      wallSnapEnabled = uiState.wallSnapEnabled,
      showCeiling = uiState.showCeiling,
      resetCameraTrigger = resetCamTrigger,
      onEngineEvent = viewModel::handleEngineEvent,
      modifier = Modifier.fillMaxSize(),
    )

    // Top Floating Studio Toolbar
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.testTag("back_to_gallery_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回方案列表")
          }

          Text(
            text = uiState.projectName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f)
              .clickable {
                renameText = uiState.projectName
                showRenameDialog = true
              }
              .padding(horizontal = 4.dp, vertical = 8.dp),
          )

          // 2D / 3D Mode Toggle Pill
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
          ) {
            Row(modifier = Modifier.padding(3.dp)) {
              CameraModePill(
                label = "2D",
                selected = uiState.is2DMode,
                onClick = { viewModel.setCameraMode(true) },
                modifier = Modifier.testTag("toggle_2d_button"),
              )
              CameraModePill(
                label = "3D",
                selected = !uiState.is2DMode,
                onClick = { viewModel.setCameraMode(false) },
                modifier = Modifier.testTag("toggle_3d_button"),
              )
            }
          }

          IconButton(
            onClick = viewModel::undo,
            enabled = uiState.canUndo,
            modifier = Modifier.testTag("undo_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Rounded.Undo,
              contentDescription = "撤销",
              tint = if (uiState.canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            )
          }

          IconButton(
            onClick = viewModel::redo,
            enabled = uiState.canRedo,
            modifier = Modifier.testTag("redo_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Rounded.Redo,
              contentDescription = "重做",
              tint = if (uiState.canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            )
          }

          IconButton(
            onClick = { resetCamTrigger++ },
            modifier = Modifier.testTag("reset_camera_button"),
          ) {
            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "重置视角")
          }
        }
      }

      // Active tool contextual hint pill
      val hintText = when (uiState.activeTool) {
        StudioTool.DRAW_WALL -> "2D 画墙模式：拖动或点击两点绘制墙体（自动吸附端点与直角）"
        StudioTool.ADD_DOOR -> "门洞放置：点击任意墙体即可自动开洞安装房门"
        StudioTool.ADD_WINDOW -> "窗户放置：点击任意墙体即可自动开窗"
        StudioTool.MEASURE -> "空间测距：依次点击空间中两点即可标注距离"
        StudioTool.SELECT -> null
      }
      if (hintText != null) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
          modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              hintText,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (uiState.activeTool == StudioTool.MEASURE && uiState.document.measurements.isNotEmpty()) {
              Spacer(Modifier.width(8.dp))
              Text(
                "清空测距",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.clickable(onClick = viewModel::clearMeasurements),
              )
            }
          }
        }
      }
    }

    // Left Compact Drafting Tool Rail
    Surface(
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.93f),
      shape = MaterialTheme.shapes.medium,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shadowElevation = 4.dp,
      modifier = Modifier
        .align(Alignment.CenterStart)
        .padding(start = 12.dp),
    ) {
      Column(
        modifier = Modifier.padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        ToolRailButton(
          icon = Icons.Rounded.NearMe,
          label = "选择",
          selected = uiState.activeTool == StudioTool.SELECT,
          onClick = { viewModel.setTool(StudioTool.SELECT) },
          tag = "tool_select",
        )
        ToolRailButton(
          icon = Icons.Rounded.EditRoad,
          label = "画墙",
          selected = uiState.activeTool == StudioTool.DRAW_WALL,
          onClick = { viewModel.setTool(StudioTool.DRAW_WALL) },
          tag = "tool_draw_wall",
        )
        ToolRailButton(
          icon = Icons.Rounded.DoorFront,
          label = "加门",
          selected = uiState.activeTool == StudioTool.ADD_DOOR,
          onClick = { viewModel.setTool(StudioTool.ADD_DOOR) },
          tag = "tool_add_door",
        )
        ToolRailButton(
          icon = Icons.Rounded.Window,
          label = "加窗",
          selected = uiState.activeTool == StudioTool.ADD_WINDOW,
          onClick = { viewModel.setTool(StudioTool.ADD_WINDOW) },
          tag = "tool_add_window",
        )
        ToolRailButton(
          icon = Icons.Rounded.Straighten,
          label = "测距",
          selected = uiState.activeTool == StudioTool.MEASURE,
          onClick = { viewModel.setTool(StudioTool.MEASURE) },
          tag = "tool_measure",
        )
        ToolRailButton(
          icon = Icons.Rounded.Layers,
          label = "吊顶",
          selected = uiState.showCeiling,
          onClick = viewModel::toggleCeiling,
          tag = "tool_ceiling",
        )
      }
    }

    // Bottom Dock + Contextual Selection Inspector
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Status toast snackbar
      AnimatedVisibility(
        visible = uiState.statusMessage != null,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        Snackbar(
          containerColor = MaterialTheme.colorScheme.onBackground,
          contentColor = Color.White,
        ) {
          Text(uiState.statusMessage ?: "")
        }
      }

      // Selection Inspector Card
      if (selectedFurniture != null) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(selectedFurniture.label, style = MaterialTheme.typography.titleMedium)
                Text(
                  "坐标 (${"%.2f".format(selectedFurniture.x)}, ${"%.2f".format(selectedFurniture.z)}) · 比例 ${"%.2f".format(selectedFurniture.scale)}x",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = viewModel::rotateSelectedFurniture90) {
                Icon(Icons.Rounded.RotateRight, contentDescription = "旋转90度", tint = MaterialTheme.colorScheme.primary)
              }
              IconButton(
                onClick = viewModel::deleteSelectedEntity,
                modifier = Modifier.testTag("delete_selected_button"),
              ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除选中家具", tint = MaterialTheme.colorScheme.error)
              }
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TransformMode.entries.forEach { mode ->
                FilterChip(
                  selected = uiState.transformMode == mode,
                  onClick = { viewModel.setTransformMode(mode) },
                  label = { Text(mode.label) },
                )
              }
              FilterChip(
                selected = uiState.wallSnapEnabled,
                onClick = viewModel::toggleWallSnap,
                label = { Text("贴墙吸附") },
              )
              if (selectedFurniture.customGlbBase64 == null) {
                FilterChip(
                  selected = false,
                  onClick = { viewModel.setOpenSheet(StudioSheet.MATERIALS) },
                  label = { Text("换面料:${CatalogRegistry.materialName(selectedFurniture.fabricId)}") },
                )
              }
            }

            if (uiState.transformMode == TransformMode.SCALE) {
              Slider(
                value = selectedFurniture.scale.toFloat(),
                onValueChange = { viewModel.updateSelectedFurnitureScale(it.toDouble()) },
                valueRange = 0.5f..2.0f,
                modifier = Modifier.height(32.dp),
              )
            }
          }
        }
      } else if (uiState.selection.entityType == "wall" || uiState.selection.entityType == "opening") {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              if (uiState.selection.entityType == "wall") "已选中墙体段（可替换墙漆或删除）" else "已选中门窗洞口",
              style = MaterialTheme.typography.titleMedium,
            )
            Row {
              if (uiState.selection.entityType == "wall") {
                TextButton(onClick = { viewModel.setOpenSheet(StudioSheet.MATERIALS) }) {
                  Text("换墙漆")
                }
              }
              TextButton(onClick = viewModel::deleteSelectedEntity) {
                Text("删除", color = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }

      // Bottom Studio Dock
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          DockActionButton(
            icon = Icons.Rounded.Chair,
            label = "家具库",
            active = uiState.openSheet == StudioSheet.FURNITURE,
            onClick = { viewModel.setOpenSheet(StudioSheet.FURNITURE) },
            tag = "dock_furniture",
          )
          DockActionButton(
            icon = Icons.Rounded.FormatPaint,
            label = "材质软装",
            active = uiState.openSheet == StudioSheet.MATERIALS,
            onClick = { viewModel.setOpenSheet(StudioSheet.MATERIALS) },
            tag = "dock_materials",
          )
          DockActionButton(
            icon = Icons.Rounded.WbSunny,
            label = "灯光氛围",
            active = uiState.openSheet == StudioSheet.LIGHTING,
            onClick = { viewModel.setOpenSheet(StudioSheet.LIGHTING) },
            tag = "dock_lighting",
          )
          DockActionButton(
            icon = Icons.Rounded.ReceiptLong,
            label = "清单(${"%.0f".format(uiState.bom.floorAreaSqm)}㎡)",
            active = uiState.openSheet == StudioSheet.BOM,
            onClick = { viewModel.setOpenSheet(StudioSheet.BOM) },
            tag = "dock_bom",
          )
        }
      }
    }
  }

  // Modal Sheets
  when (uiState.openSheet) {
    StudioSheet.FURNITURE -> {
      FurnitureCatalogSheet(
        isImportingModel = uiState.isImportingModel,
        onDismiss = { viewModel.setOpenSheet(StudioSheet.NONE) },
        onSelectCatalogItem = viewModel::addCatalogFurniture,
        onImportGlbClicked = {
          glbPickerLauncher.launch(arrayOf("model/gltf-binary", "model/gltf+json", "application/octet-stream", "*/*"))
        },
      )
    }
    StudioSheet.MATERIALS -> {
      MaterialsPaletteSheet(
        activeWallMaterialId = uiState.document.wallMaterialId,
        activeFloorMaterialId = uiState.document.floorMaterialId,
        activeFabricMaterialId = selectedFurniture?.fabricId,
        hasSelectedWall = uiState.selection.entityType == "wall",
        hasSelectedFurniture = selectedFurniture != null,
        onDismiss = { viewModel.setOpenSheet(StudioSheet.NONE) },
        onApplyMaterial = viewModel::applyMaterial,
      )
    }
    StudioSheet.LIGHTING -> {
      LightingAtmosphereSheet(
        lighting = uiState.document.lighting,
        onDismiss = { viewModel.setOpenSheet(StudioSheet.NONE) },
        onUpdateLighting = { preset, az, indoor, shadows ->
          viewModel.updateLighting(preset, az, indoor, shadows)
        },
      )
    }
    StudioSheet.BOM -> {
      BomSummarySheet(
        projectName = uiState.projectName,
        bom = uiState.bom,
        onDismiss = { viewModel.setOpenSheet(StudioSheet.NONE) },
        onShareBom = {
          val text = viewModel.formatBomShareText()
          val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${uiState.projectName} - 材料清单")
            putExtra(Intent.EXTRA_TEXT, text)
          }
          context.startActivity(Intent.createChooser(intent, "分享装修材料清单"))
        },
      )
    }
    StudioSheet.NONE -> Unit
  }

  if (showRenameDialog) {
    AlertDialog(
      onDismissRequest = { showRenameDialog = false },
      title = { Text("修改方案名称") },
      text = {
        OutlinedTextField(
          value = renameText,
          onValueChange = { renameText = it },
          singleLine = true,
          label = { Text("方案名称") },
        )
      },
      confirmButton = {
        TextButton(onClick = {
          uiState.activeProjectId?.let { id ->
            viewModel.renameProject(id, renameText)
          }
          showRenameDialog = false
        }) { Text("保存") }
      },
      dismissButton = {
        TextButton(onClick = { showRenameDialog = false }) { Text("取消") }
      },
    )
  }
}

@Composable
private fun CameraModePill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
    shape = RoundedCornerShape(8.dp),
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}

@Composable
private fun ToolRailButton(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .testTag(tag),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun DockActionButton(
  icon: ImageVector,
  label: String,
  active: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag(tag),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(22.dp),
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
