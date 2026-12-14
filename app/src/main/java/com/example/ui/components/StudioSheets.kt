package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BillOfMaterials
import com.example.model.CatalogFurnitureSpec
import com.example.model.CatalogRegistry
import com.example.model.LightingConfig
import com.example.model.MaterialSpec
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FurnitureCatalogSheet(
  isImportingModel: Boolean,
  onDismiss: () -> Unit,
  onSelectCatalogItem: (CatalogFurnitureSpec) -> Unit,
  onImportGlbClicked: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val categories = remember { listOf("全部", "客厅", "卧室", "餐厨", "书房", "照明软装") }
  var selectedCat by remember { mutableStateOf("全部") }

  val filtered = remember(selectedCat) {
    if (selectedCat == "全部") CatalogRegistry.furniture
    else CatalogRegistry.furniture.filter { it.category == selectedCat }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("家具与模型库", style = MaterialTheme.typography.titleLarge)
          Text(
            "点击即可放置到画布中，支持 3D 贴墙吸附",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(12.dp))

      // Local GLB / GLTF import banner
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.medium)
          .clickable(enabled = !isImportingModel, onClick = onImportGlbClicked)
          .testTag("import_glb_button"),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.medium,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (isImportingModel) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.Rounded.FileUpload,
              contentDescription = "导入本地 GLB 模型",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "导入本地 .GLB / .GLTF 3D 模型",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              "支持 Draco 压缩模型，自动适配尺度与地面贴合",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        categories.forEach { cat ->
          FilterChip(
            selected = selectedCat == cat,
            onClick = { selectedCat = cat },
            label = { Text(cat) },
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
          .fillMaxWidth()
          .height(340.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(filtered, key = { it.modelId }) { spec ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectCatalogItem(spec) }
              .testTag("furniture_item_${spec.modelId}"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = spec.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = "添加${spec.name}",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(Modifier.height(8.dp))
              Text(
                text = spec.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = spec.dimensionsLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = "¥${spec.price}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialsPaletteSheet(
  activeWallMaterialId: String,
  activeFloorMaterialId: String,
  activeFabricMaterialId: String?,
  hasSelectedWall: Boolean,
  hasSelectedFurniture: Boolean,
  onDismiss: () -> Unit,
  onApplyMaterial: (category: String, materialId: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var tabIndex by remember { mutableIntStateOf(if (hasSelectedFurniture) 2 else 0) }
  val tabs = listOf("墙漆色板", "地板瓷砖", "家具布艺")

  val currentList: List<MaterialSpec> = when (tabIndex) {
    0 -> CatalogRegistry.wallMaterials
    1 -> CatalogRegistry.floorMaterials
    else -> CatalogRegistry.fabricMaterials
  }
  val activeId = when (tabIndex) {
    0 -> activeWallMaterialId
    1 -> activeFloorMaterialId
    else -> activeFabricMaterialId ?: ""
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp),
    ) {
      Text("PBR 材质与软装替换", style = MaterialTheme.typography.titleLarge)
      Text(
        when (tabIndex) {
          0 -> if (hasSelectedWall) "当前作用于：已选墙体（取消选中可应用至全屋墙面）" else "当前作用于：全屋墙面乳胶漆"
          1 -> "实时更换全屋地面木地板、水磨石或大理石 PBR 贴图"
          else -> if (hasSelectedFurniture) "实时更换已选家具的布艺/皮革软装材质" else "请先在 3D 场景中点击选中一件家具"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(Modifier.height(12.dp))

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        tabs.forEachIndexed { index, title ->
          SegmentedButton(
            selected = tabIndex == index,
            onClick = { tabIndex = index },
            shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
          ) {
            Text(title, style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
          .fillMaxWidth()
          .height(290.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(currentList, key = { it.id }) { mat ->
          val isSelected = mat.id == activeId
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onApplyMaterial(mat.category, mat.id) }
              .testTag("material_${mat.id}"),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              else MaterialTheme.colorScheme.surface,
            ),
            border = BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            ),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(Color(mat.previewHex))
                  .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "当前材质",
                    tint = if (mat.previewHex == 0xFF6F4E37 || mat.previewHex == 0xFF395A4F || mat.previewHex == 0xFFA55E37) Color.White else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(mat.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                  if (mat.pricePerUnit > 0) "¥${mat.pricePerUnit}/${mat.unitLabel}" else "标配包含",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LightingAtmosphereSheet(
  lighting: LightingConfig,
  onDismiss: () -> Unit,
  onUpdateLighting: (preset: String, azimuth: Float, indoorOn: Boolean, shadows: Boolean) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
      Text("灯光与昼夜氛围模拟", style = MaterialTheme.typography.titleLarge)
      Text(
        "结合自然平行日光、室内点光源与实时阴影，对比昼夜照明效果",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        val presets = listOf(
          Triple("day", "白天自然光", Icons.Rounded.WbSunny),
          Triple("dusk", "黄昏暮色", Icons.Rounded.WbTwilight),
          Triple("night", "夜晚暖光", Icons.Rounded.NightsStay),
        )
        presets.forEach { (key, label, icon) ->
          val active = lighting.preset == key
          Card(
            modifier = Modifier
              .weight(1f)
              .clickable {
                onUpdateLighting(key, lighting.sunAzimuth, lighting.indoorLightsOn, lighting.shadowsEnabled)
              }
              .testTag("lighting_preset_$key"),
            colors = CardDefaults.cardColors(
              containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            ),
            border = BorderStroke(
              if (active) 1.5.dp else 1.dp,
              if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            ),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(6.dp))
              Text(label, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      Spacer(Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("太阳采光方位角", style = MaterialTheme.typography.titleMedium)
        Text("${lighting.sunAzimuth.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
      }
      Slider(
        value = lighting.sunAzimuth,
        onValueChange = { az ->
          onUpdateLighting(lighting.preset, az, lighting.indoorLightsOn, lighting.shadowsEnabled)
        },
        valueRange = 0f..360f,
      )

      Spacer(Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("室内照明灯具（射灯 / 落地灯）", style = MaterialTheme.typography.titleMedium)
          Text("夜晚模式下提供暖色温 3000K 补光", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
          checked = lighting.indoorLightsOn,
          onCheckedChange = {
            onUpdateLighting(lighting.preset, lighting.sunAzimuth, it, lighting.shadowsEnabled)
          },
        )
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("实时软阴影（PCFSoftShadowMap）", style = MaterialTheme.typography.titleMedium)
          Text("提升空间纵深与家具落地真实感", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
          checked = lighting.shadowsEnabled,
          onCheckedChange = {
            onUpdateLighting(lighting.preset, lighting.sunAzimuth, lighting.indoorLightsOn, it)
          },
        )
      }

      Spacer(Modifier.height(24.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BomSummarySheet(
  projectName: String,
  bom: BillOfMaterials,
  onDismiss: () -> Unit,
  onShareBom: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("材料与工程清单统计", style = MaterialTheme.typography.titleLarge)
          Text(
            "$projectName · 已自动扣除门窗洞口面积",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = onShareBom,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.testTag("share_bom_button"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = "导出分享清单", modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("导出")
        }
      }

      Spacer(Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        BomKpiCard("地面净面积", "${"%.1f".format(bom.floorAreaSqm)} ㎡", Modifier.weight(1f))
        BomKpiCard("墙面净涂刷", "${"%.1f".format(bom.netWallAreaSqm)} ㎡", Modifier.weight(1f))
        BomKpiCard("预估总预算", "¥${bom.grandTotalCost}", Modifier.weight(1f), highlight = true)
      }

      Spacer(Modifier.height(14.dp))

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .height(310.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          BomSectionRow(
            title = "地面铺装 · ${bom.floorMaterialName}",
            detail = "净面积 ${"%.2f".format(bom.floorAreaSqm)} ㎡ · 含5%损耗 ${"%.2f".format(bom.floorWithWasteSqm)} ㎡",
            cost = "¥${bom.floorEstimatedCost}",
          )
        }
        item {
          BomSectionRow(
            title = "墙面涂刷 · ${bom.wallMaterialName}",
            detail = "净涂刷 ${"%.2f".format(bom.netWallAreaSqm)} ㎡ · 约需 5L 乳胶漆 ${bom.paintBuckets5L} 桶",
            cost = "¥${bom.wallEstimatedCost}",
          )
        }
        item {
          BomSectionRow(
            title = "门窗与吊顶统计",
            detail = "房门 ${bom.doorCount} 樘 · 采光窗 ${bom.windowCount} 扇 · 吊顶 ${"%.1f".format(bom.ceilingAreaSqm)} ㎡",
            cost = "计入土建",
          )
        }
        item {
          HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline)
          Text(
            "家具与软装清单 (${bom.furnitureLines.sumOf { it.count }} 件)",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(vertical = 4.dp),
          )
        }
        if (bom.furnitureLines.isEmpty()) {
          item {
            Text(
              "暂未摆放家具，请在「家具库」中添加或导入本地 GLB 模型。",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          items(bom.furnitureLines) { line ->
            BomSectionRow(
              title = "${line.label} × ${line.count}",
              detail = "材质：${line.materialName} · 单价 ¥${line.unitPrice}",
              cost = if (line.subtotal > 0) "¥${line.subtotal}" else "自定义模型",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BomKpiCard(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  highlight: Boolean = false,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(
      containerColor = if (highlight) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(Modifier.height(4.dp))
      Text(
        value,
        style = MaterialTheme.typography.titleMedium,
        color = if (highlight) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun BomSectionRow(
  title: String,
  detail: String,
  cost: String,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(2.dp))
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Spacer(Modifier.width(10.dp))
      Text(
        cost,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}
