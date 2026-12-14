package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.DesignProjectEntity
import com.example.data.FloorPlanRepository
import com.example.model.BillOfMaterials
import com.example.model.BomCalculator
import com.example.model.CatalogFurnitureSpec
import com.example.model.FloorPlanDocument
import com.example.model.FurnitureInstance
import com.example.model.MeasurementLine
import com.example.model.OpeningItem
import com.example.model.PresetTemplate
import com.example.model.PresetTemplates
import com.example.model.WallSegment
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

enum class StudioTool {
  SELECT,
  DRAW_WALL,
  ADD_DOOR,
  ADD_WINDOW,
  MEASURE,
}

enum class TransformMode(val wireValue: String, val label: String) {
  TRANSLATE("translate", "移动"),
  ROTATE("rotate", "旋转"),
  SCALE("scale", "缩放"),
}

enum class StudioSheet {
  NONE,
  FURNITURE,
  MATERIALS,
  LIGHTING,
  BOM,
}

data class StudioSelection(
  val entityType: String? = null, // "furniture" | "wall" | "opening" | "floor"
  val id: String? = null,
)

data class StudioUiState(
  val activeProjectId: String? = null,
  val projectName: String = "未命名户型",
  val document: FloorPlanDocument = PresetTemplates.blankDocument(),
  val bom: BillOfMaterials = BomCalculator.calculate(PresetTemplates.blankDocument()),
  val is2DMode: Boolean = false,
  val activeTool: StudioTool = StudioTool.SELECT,
  val transformMode: TransformMode = TransformMode.TRANSLATE,
  val wallSnapEnabled: Boolean = true,
  val showCeiling: Boolean = false,
  val selection: StudioSelection = StudioSelection(),
  val openSheet: StudioSheet = StudioSheet.NONE,
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val statusMessage: String? = null,
  val isImportingModel: Boolean = false,
  val docRevision: Int = 0,
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: FloorPlanRepository

  val savedProjects: StateFlow<List<DesignProjectEntity>>

  private val _uiState = MutableStateFlow(StudioUiState())
  val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

  private val undoStack = ArrayDeque<FloorPlanDocument>()
  private val redoStack = ArrayDeque<FloorPlanDocument>()

  init {
    val dao = AppDatabase.getInstance(application).designProjectDao()
    repository = FloorPlanRepository(dao)
    savedProjects = repository.allProjects.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )
    viewModelScope.launch {
      repository.seedInitialProjectIfEmpty()
    }
  }

  fun encodeDocumentJson(doc: FloorPlanDocument): String = repository.encodeDocument(doc)

  fun createFromTemplate(template: PresetTemplate, onReady: (String) -> Unit) {
    val newId = "proj_${UUID.randomUUID().toString().take(8)}"
    val newName = "${template.title}方案"
    viewModelScope.launch {
      repository.saveDocument(newId, newName, template.document)
      loadProjectIntoStudio(newId, newName, template.document)
      onReady(newId)
    }
  }

  fun createBlankProject(onReady: (String) -> Unit) {
    val newId = "proj_${UUID.randomUUID().toString().take(8)}"
    val blank = PresetTemplates.blankDocument()
    val newName = "空白新建户型"
    viewModelScope.launch {
      repository.saveDocument(newId, newName, blank)
      loadProjectIntoStudio(newId, newName, blank, startIn2D = true)
      onReady(newId)
    }
  }

  fun openProject(project: DesignProjectEntity, onReady: (String) -> Unit) {
    val doc = repository.decodeDocument(project.documentJson)
    loadProjectIntoStudio(project.id, project.name, doc, startIn2D = doc.walls.isEmpty())
    onReady(project.id)
  }

  fun duplicateProject(project: DesignProjectEntity) {
    val newId = "proj_${UUID.randomUUID().toString().take(8)}"
    val doc = repository.decodeDocument(project.documentJson)
    viewModelScope.launch {
      repository.saveDocument(newId, "${project.name} (副本)", doc)
    }
  }

  fun renameProject(projectId: String, newName: String) {
    val clean = newName.trim().ifEmpty { return }
    viewModelScope.launch {
      val existing = repository.getProject(projectId) ?: return@launch
      val doc = repository.decodeDocument(existing.documentJson)
      repository.saveDocument(projectId, clean, doc)
      if (_uiState.value.activeProjectId == projectId) {
        _uiState.update { it.copy(projectName = clean) }
      }
    }
  }

  fun deleteProject(projectId: String) {
    viewModelScope.launch {
      repository.deleteProject(projectId)
    }
  }

  private fun loadProjectIntoStudio(
    id: String,
    name: String,
    doc: FloorPlanDocument,
    startIn2D: Boolean = false,
  ) {
    undoStack.clear()
    redoStack.clear()
    _uiState.value = StudioUiState(
      activeProjectId = id,
      projectName = name,
      document = doc,
      bom = BomCalculator.calculate(doc),
      is2DMode = startIn2D,
      activeTool = if (doc.walls.isEmpty()) StudioTool.DRAW_WALL else StudioTool.SELECT,
      canUndo = false,
      canRedo = false,
      docRevision = _uiState.value.docRevision + 1,
    )
  }

  private fun commitDocumentChange(newDoc: FloorPlanDocument, recordUndo: Boolean = true) {
    val current = _uiState.value
    if (recordUndo) {
      if (undoStack.size >= 50) undoStack.removeFirst()
      undoStack.addLast(current.document)
      redoStack.clear()
    }
    val bom = BomCalculator.calculate(newDoc)
    _uiState.update {
      it.copy(
        document = newDoc,
        bom = bom,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        docRevision = it.docRevision + 1,
      )
    }
    val projId = current.activeProjectId ?: return
    val projName = current.projectName
    viewModelScope.launch {
      repository.saveDocument(projId, projName, newDoc)
    }
  }

  fun undo() {
    if (undoStack.isEmpty()) return
    val prev = undoStack.removeLast()
    redoStack.addLast(_uiState.value.document)
    val bom = BomCalculator.calculate(prev)
    _uiState.update {
      it.copy(
        document = prev,
        bom = bom,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        selection = StudioSelection(),
        docRevision = it.docRevision + 1,
      )
    }
    persistCurrent()
  }

  fun redo() {
    if (redoStack.isEmpty()) return
    val next = redoStack.removeLast()
    undoStack.addLast(_uiState.value.document)
    val bom = BomCalculator.calculate(next)
    _uiState.update {
      it.copy(
        document = next,
        bom = bom,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        selection = StudioSelection(),
        docRevision = it.docRevision + 1,
      )
    }
    persistCurrent()
  }

  private fun persistCurrent() {
    val s = _uiState.value
    val id = s.activeProjectId ?: return
    viewModelScope.launch { repository.saveDocument(id, s.projectName, s.document) }
  }

  fun setCameraMode(is2D: Boolean) {
    _uiState.update {
      val nextTool = if (!is2D && it.activeTool == StudioTool.DRAW_WALL) StudioTool.SELECT else it.activeTool
      it.copy(is2DMode = is2D, activeTool = nextTool)
    }
  }

  fun setTool(tool: StudioTool) {
    _uiState.update {
      val force2D = if (tool == StudioTool.DRAW_WALL) true else it.is2DMode
      it.copy(activeTool = tool, is2DMode = force2D, openSheet = StudioSheet.NONE)
    }
  }

  fun setTransformMode(mode: TransformMode) {
    _uiState.update { it.copy(transformMode = mode) }
  }

  fun toggleWallSnap() {
    _uiState.update { it.copy(wallSnapEnabled = !it.wallSnapEnabled) }
  }

  fun toggleCeiling() {
    _uiState.update { it.copy(showCeiling = !it.showCeiling) }
  }

  fun setOpenSheet(sheet: StudioSheet) {
    _uiState.update { it.copy(openSheet = sheet) }
  }

  fun clearStatusMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }

  fun addCatalogFurniture(spec: CatalogFurnitureSpec) {
    val newId = "f_${UUID.randomUUID().toString().take(6)}"
    val countOffset = (_uiState.value.document.furniture.size % 5) * 0.25 - 0.5
    val item = FurnitureInstance(
      id = newId,
      modelId = spec.modelId,
      label = spec.name,
      x = countOffset,
      y = 0.0,
      z = countOffset,
      rotationY = 0.0,
      scale = 1.0,
      fabricId = spec.defaultFabric,
      price = spec.price,
    )
    val doc = _uiState.value.document
    commitDocumentChange(doc.copy(furniture = doc.furniture + item))
    _uiState.update {
      it.copy(
        selection = StudioSelection("furniture", newId),
        activeTool = StudioTool.SELECT,
        openSheet = StudioSheet.NONE,
        statusMessage = "已放置 ${spec.name}",
      )
    }
  }

  fun importLocalGlbModel(uri: Uri) {
    viewModelScope.launch {
      _uiState.update { it.copy(isImportingModel = true) }
      val result = withContext(Dispatchers.IO) {
        runCatching {
          val resolver = getApplication<Application>().contentResolver
          var displayName = "自定义GLB家具"
          resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
              val raw = cursor.getString(0)
              if (!raw.isNullOrBlank()) {
                displayName = raw.substringBeforeLast('.')
              }
            }
          }
          val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("无法读取模型文件")
          if (bytes.size > 12 * 1024 * 1024) {
            error("模型文件过大（请控制在 12MB 以内）")
          }
          val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
          displayName to b64
        }
      }

      result.onSuccess { (name, base64) ->
        val newId = "glb_${UUID.randomUUID().toString().take(6)}"
        val item = FurnitureInstance(
          id = newId,
          modelId = "custom_$newId",
          label = name,
          x = 0.0,
          y = 0.0,
          z = 0.0,
          rotationY = 0.0,
          scale = 1.0,
          fabricId = "fabric_linen_cream",
          price = 0,
          customGlbBase64 = base64,
        )
        val doc = _uiState.value.document
        commitDocumentChange(doc.copy(furniture = doc.furniture + item))
        _uiState.update {
          it.copy(
            isImportingModel = false,
            selection = StudioSelection("furniture", newId),
            activeTool = StudioTool.SELECT,
            openSheet = StudioSheet.NONE,
            statusMessage = "已导入 3D 模型：$name",
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            isImportingModel = false,
            statusMessage = err.message ?: "导入 GLB 模型失败",
          )
        }
      }
    }
  }

  fun applyMaterial(category: String, materialId: String) {
    val doc = _uiState.value.document
    val sel = _uiState.value.selection
    when (category) {
      "wall" -> {
        if (sel.entityType == "wall" && sel.id != null) {
          val updatedWalls = doc.walls.map { if (it.id == sel.id) it.copy(materialId = materialId) else it }
          commitDocumentChange(doc.copy(walls = updatedWalls))
        } else {
          val updatedWalls = doc.walls.map { it.copy(materialId = null) }
          commitDocumentChange(doc.copy(wallMaterialId = materialId, walls = updatedWalls))
        }
      }
      "floor" -> {
        commitDocumentChange(doc.copy(floorMaterialId = materialId))
      }
      "fabric" -> {
        if (sel.entityType == "furniture" && sel.id != null) {
          val updated = doc.furniture.map { if (it.id == sel.id) it.copy(fabricId = materialId) else it }
          commitDocumentChange(doc.copy(furniture = updated))
        } else {
          _uiState.update { it.copy(statusMessage = "请先点击选中一件家具后再替换软装面料") }
        }
      }
    }
  }

  fun updateLighting(
    preset: String = _uiState.value.document.lighting.preset,
    sunAzimuth: Float = _uiState.value.document.lighting.sunAzimuth,
    indoorLightsOn: Boolean = _uiState.value.document.lighting.indoorLightsOn,
    shadowsEnabled: Boolean = _uiState.value.document.lighting.shadowsEnabled,
  ) {
    val doc = _uiState.value.document
    commitDocumentChange(
      doc.copy(
        lighting = doc.lighting.copy(
          preset = preset,
          sunAzimuth = sunAzimuth,
          indoorLightsOn = indoorLightsOn,
          shadowsEnabled = shadowsEnabled,
        )
      ),
      recordUndo = false,
    )
  }

  fun deleteSelectedEntity() {
    val sel = _uiState.value.selection
    val doc = _uiState.value.document
    when (sel.entityType) {
      "furniture" -> {
        commitDocumentChange(doc.copy(furniture = doc.furniture.filterNot { it.id == sel.id }))
      }
      "wall" -> {
        commitDocumentChange(
          doc.copy(
            walls = doc.walls.filterNot { it.id == sel.id },
            openings = doc.openings.filterNot { it.wallId == sel.id },
          )
        )
      }
      "opening" -> {
        commitDocumentChange(doc.copy(openings = doc.openings.filterNot { it.id == sel.id }))
      }
    }
    _uiState.update { it.copy(selection = StudioSelection()) }
  }

  fun updateSelectedFurnitureScale(newScale: Double) {
    val sel = _uiState.value.selection
    if (sel.entityType != "furniture" || sel.id == null) return
    val doc = _uiState.value.document
    val clamped = newScale.coerceIn(0.4, 2.5)
    commitDocumentChange(
      doc.copy(furniture = doc.furniture.map { if (it.id == sel.id) it.copy(scale = clamped) else it })
    )
  }

  fun rotateSelectedFurniture90() {
    val sel = _uiState.value.selection
    if (sel.entityType != "furniture" || sel.id == null) return
    val doc = _uiState.value.document
    commitDocumentChange(
      doc.copy(
        furniture = doc.furniture.map {
          if (it.id == sel.id) it.copy(rotationY = it.rotationY + Math.PI / 2.0) else it
        }
      )
    )
  }

  fun clearMeasurements() {
    val doc = _uiState.value.document
    if (doc.measurements.isNotEmpty()) {
      commitDocumentChange(doc.copy(measurements = emptyList()))
    }
  }

  fun handleEngineEvent(rawJson: String) {
    val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return
    when (obj.optString("type")) {
      "selectionChanged" -> {
        val type = if (obj.isNull("entityType")) null else obj.optString("entityType")
        val id = if (obj.isNull("id")) null else obj.optString("id")
        _uiState.update { it.copy(selection = StudioSelection(type, id)) }
      }
      "furnitureTransformed" -> {
        val id = obj.optString("id")
        val x = obj.optDouble("x")
        val y = obj.optDouble("y")
        val z = obj.optDouble("z")
        val rotY = obj.optDouble("rotationY")
        val scale = obj.optDouble("scale", 1.0)
        val doc = _uiState.value.document
        commitDocumentChange(
          doc.copy(
            furniture = doc.furniture.map {
              if (it.id == id) it.copy(x = x, y = y, z = z, rotationY = rotY, scale = scale) else it
            }
          )
        )
      }
      "wallDrawn" -> {
        val x1 = obj.optDouble("x1")
        val z1 = obj.optDouble("z1")
        val x2 = obj.optDouble("x2")
        val z2 = obj.optDouble("z2")
        val doc = _uiState.value.document
        val newWall = WallSegment("w_${UUID.randomUUID().toString().take(6)}", x1, z1, x2, z2)
        commitDocumentChange(doc.copy(walls = doc.walls + newWall))
      }
      "openingRequested" -> {
        val wallId = obj.optString("wallId")
        val type = obj.optString("type")
        val ratio = obj.optDouble("offsetRatio", 0.5)
        val newOp = if (type == "door") {
          OpeningItem("o_${UUID.randomUUID().toString().take(6)}", wallId, "door", ratio, 0.90, 2.10, 0.0)
        } else {
          OpeningItem("o_${UUID.randomUUID().toString().take(6)}", wallId, "window", ratio, 1.60, 1.40, 0.85)
        }
        val doc = _uiState.value.document
        commitDocumentChange(doc.copy(openings = doc.openings + newOp))
        _uiState.update { it.copy(activeTool = StudioTool.SELECT, statusMessage = if (type == "door") "已添加单开门" else "已添加采光窗") }
      }
      "measurementAdded" -> {
        val m = MeasurementLine(
          id = "m_${UUID.randomUUID().toString().take(6)}",
          x1 = obj.optDouble("x1"),
          y1 = obj.optDouble("y1"),
          z1 = obj.optDouble("z1"),
          x2 = obj.optDouble("x2"),
          y2 = obj.optDouble("y2"),
          z2 = obj.optDouble("z2"),
        )
        val doc = _uiState.value.document
        commitDocumentChange(doc.copy(measurements = doc.measurements + m))
      }
    }
  }

  fun formatBomShareText(): String {
    val s = _uiState.value
    val b = s.bom
    return buildString {
      appendLine("【筑境 3D 家装 · 材料与工程清单】")
      appendLine("方案名称：${s.projectName}")
      appendLine("地面净面积：${"%.2f".format(b.floorAreaSqm)} ㎡（含5%损耗：${"%.2f".format(b.floorWithWasteSqm)} ㎡）")
      appendLine("地面材料：${b.floorMaterialName}  |  预估 ¥${b.floorEstimatedCost}")
      appendLine("墙面净涂刷：${"%.2f".format(b.netWallAreaSqm)} ㎡（约需 5L 乳胶漆 ${b.paintBuckets5L} 桶）")
      appendLine("墙面材质：${b.wallMaterialName}  |  预估 ¥${b.wallEstimatedCost}")
      appendLine("门窗配置：门 ${b.doorCount} 樘 · 窗 ${b.windowCount} 扇")
      appendLine("家具软装明细：")
      b.furnitureLines.forEach { line ->
        appendLine("- ${line.label} (${line.materialName}) ×${line.count} = ¥${line.subtotal}")
      }
      appendLine("家具小计：¥${b.furnitureTotalCost}")
      appendLine("工程及软装总预算估价：¥${b.grandTotalCost}")
    }
  }
}
