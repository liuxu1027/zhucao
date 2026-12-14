package com.example.model

import androidx.annotation.DrawableRes
import com.example.R
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

@Serializable
data class Point2D(
  val x: Double,
  val z: Double,
)

@Serializable
data class WallSegment(
  val id: String,
  val x1: Double,
  val z1: Double,
  val x2: Double,
  val z2: Double,
  val thickness: Double = 0.18,
  val materialId: String? = null,
)

@Serializable
data class OpeningItem(
  val id: String,
  val wallId: String,
  val type: String, // "door" | "window" | "floor_window"
  val offsetRatio: Double = 0.5,
  val width: Double = 0.9,
  val height: Double = 2.1,
  val sillHeight: Double = 0.0,
)

@Serializable
data class FurnitureInstance(
  val id: String,
  val modelId: String,
  val label: String,
  val x: Double = 0.0,
  val y: Double = 0.0,
  val z: Double = 0.0,
  val rotationY: Double = 0.0,
  val scale: Double = 1.0,
  val fabricId: String = "fabric_linen_cream",
  val price: Int = 0,
  val customGlbBase64: String? = null,
)

@Serializable
data class MeasurementLine(
  val id: String,
  val x1: Double,
  val y1: Double = 0.05,
  val z1: Double,
  val x2: Double,
  val y2: Double = 0.05,
  val z2: Double,
)

@Serializable
data class LightingConfig(
  val preset: String = "day", // "day" | "dusk" | "night"
  val sunAzimuth: Float = 42f,
  val indoorLightsOn: Boolean = true,
  val shadowsEnabled: Boolean = true,
)

@Serializable
data class FloorPlanDocument(
  val wallHeight: Double = 2.8,
  val wallMaterialId: String = "paint_warm_ivory",
  val floorMaterialId: String = "floor_oak_herringbone",
  val floorPolygon: List<Point2D> = emptyList(),
  val walls: List<WallSegment> = emptyList(),
  val openings: List<OpeningItem> = emptyList(),
  val furniture: List<FurnitureInstance> = emptyList(),
  val measurements: List<MeasurementLine> = emptyList(),
  val lighting: LightingConfig = LightingConfig(),
)

data class CatalogFurnitureSpec(
  val modelId: String,
  val name: String,
  val category: String,
  val dimensionsLabel: String,
  val defaultFabric: String,
  val price: Int,
)

data class MaterialSpec(
  val id: String,
  val name: String,
  val category: String, // "wall" | "floor" | "fabric"
  val previewHex: Long,
  val unitLabel: String,
  val pricePerUnit: Int,
)

data class PresetTemplate(
  val id: String,
  val title: String,
  val subtitle: String,
  val areaLabel: String,
  @DrawableRes val imageRes: Int,
  val document: FloorPlanDocument,
)

data class BomFurnitureLine(
  val label: String,
  val materialName: String,
  val count: Int,
  val unitPrice: Int,
  val subtotal: Int,
)

data class BillOfMaterials(
  val floorAreaSqm: Double,
  val floorWithWasteSqm: Double,
  val floorMaterialName: String,
  val floorEstimatedCost: Int,
  val netWallAreaSqm: Double,
  val wallMaterialName: String,
  val paintBuckets5L: Int,
  val wallEstimatedCost: Int,
  val ceilingAreaSqm: Double,
  val doorCount: Int,
  val windowCount: Int,
  val furnitureLines: List<BomFurnitureLine>,
  val furnitureTotalCost: Int,
  val grandTotalCost: Int,
)

object CatalogRegistry {
  val furniture = listOf(
    CatalogFurnitureSpec("sofa_3seat", "现代三人沙发", "客厅", "2.2×0.92×0.78m", "fabric_linen_cream", 3800),
    CatalogFurnitureSpec("sofa_l_shape", "L型转角沙发", "客厅", "2.7×1.60×0.78m", "fabric_tech_gray", 5600),
    CatalogFurnitureSpec("coffee_table", "原木圆角茶几", "客厅", "1.2×0.65×0.42m", "fabric_linen_cream", 1280),
    CatalogFurnitureSpec("tv_console", "实木电视柜组合", "客厅", "1.9×0.44×1.25m", "fabric_tech_gray", 4200),
    CatalogFurnitureSpec("rug_woven", "手工编织地毯", "客厅", "2.6×1.80×0.02m", "fabric_linen_cream", 860),
    CatalogFurnitureSpec("bed_double", "软包双人床", "卧室", "1.9×2.15×1.05m", "fabric_boucle_ivory", 4900),
    CatalogFurnitureSpec("wardrobe", "通顶双门衣柜", "卧室", "1.6×0.60×2.35m", "fabric_linen_cream", 5200),
    CatalogFurnitureSpec("dining_set", "北欧四人餐桌椅", "餐厨", "1.5×1.20×0.75m", "fabric_linen_cream", 3400),
    CatalogFurnitureSpec("kitchen_island", "开放式岛台橱柜", "餐厨", "1.8×0.85×0.90m", "fabric_linen_cream", 6400),
    CatalogFurnitureSpec("desk_work", "建筑师书桌椅", "书房", "1.4×0.78×0.76m", "fabric_leather_caramel", 2150),
    CatalogFurnitureSpec("floor_lamp", "黄铜钓鱼落地灯", "照明软装", "0.55×0.55×1.85m", "fabric_linen_cream", 980),
    CatalogFurnitureSpec("plant_monstera", "陶瓷盆琴叶榕", "照明软装", "0.52×0.52×1.40m", "fabric_linen_cream", 360),
  )

  val wallMaterials = listOf(
    MaterialSpec("paint_warm_ivory", "暖白乳胶漆", "wall", 0xFFF4F1EA, "㎡", 38),
    MaterialSpec("paint_oat_beige", "燕麦米白", "wall", 0xFFE5DDD0, "㎡", 42),
    MaterialSpec("paint_sage_gray", "莫兰迪灰绿", "wall", 0xFFB7C4B8, "㎡", 46),
    MaterialSpec("paint_mist_blue", "静谧雾蓝", "wall", 0xFFB6C7D4, "㎡", 46),
    MaterialSpec("paint_terracotta", "暖陶艺术漆", "wall", 0xFFC98A6E, "㎡", 68),
    MaterialSpec("paint_slate_gray", "浅岩灰漆", "wall", 0xFF8F969E, "㎡", 48),
  )

  val floorMaterials = listOf(
    MaterialSpec("floor_oak_herringbone", "橡木鱼骨拼", "floor", 0xFFC79B6B, "㎡", 268),
    MaterialSpec("floor_ash_plank", "北欧白蜡木", "floor", 0xFFDFCAA8, "㎡", 228),
    MaterialSpec("floor_walnut_plank", "黑胡桃实木", "floor", 0xFF6F4E37, "㎡", 320),
    MaterialSpec("floor_terrazzo", "哑光水磨石", "floor", 0xFFEAE5DC, "㎡", 185),
    MaterialSpec("floor_marble_tile", "爵士白大理石", "floor", 0xFFF2F1EE, "㎡", 295),
    MaterialSpec("floor_cement_tile", "素色水泥砖", "floor", 0xFFC8C4BC, "㎡", 145),
  )

  val fabricMaterials = listOf(
    MaterialSpec("fabric_linen_cream", "米白棉麻", "fabric", 0xFFE8E1D5, "件", 0),
    MaterialSpec("fabric_tech_gray", "浅灰科技布", "fabric", 0xFF9BA2A8, "件", 0),
    MaterialSpec("fabric_velvet_emerald", "墨绿丝绒", "fabric", 0xFF395A4F, "件", 200),
    MaterialSpec("fabric_leather_caramel", "焦糖真皮", "fabric", 0xFFA55E37, "件", 600),
    MaterialSpec("fabric_boucle_ivory", "奶白羊羔绒", "fabric", 0xFFF3EEE6, "件", 150),
  )

  fun materialName(id: String): String =
    (wallMaterials + floorMaterials + fabricMaterials).firstOrNull { it.id == id }?.name ?: "定制材质"

  fun materialPrice(id: String): Int =
    (wallMaterials + floorMaterials + fabricMaterials).firstOrNull { it.id == id }?.pricePerUnit ?: 0
}

object PresetTemplates {
  val templates: List<PresetTemplate> by lazy {
    listOf(
      PresetTemplate(
        id = "tpl_minimal_1br",
        title = "一室一厅现代极简",
        subtitle = "客厅 · 餐厅 · 主卧 · 采光落地窗",
        areaLabel = "56.0 ㎡",
        imageRes = R.drawable.img_tpl_minimal_1797226069211,
        document = FloorPlanDocument(
          wallHeight = 2.8,
          wallMaterialId = "paint_warm_ivory",
          floorMaterialId = "floor_oak_herringbone",
          floorPolygon = listOf(
            Point2D(-4.0, -3.5),
            Point2D(4.0, -3.5),
            Point2D(4.0, 3.5),
            Point2D(-4.0, 3.5),
          ),
          walls = listOf(
            WallSegment("w1", -4.0, -3.5, 4.0, -3.5, 0.20),
            WallSegment("w2", 4.0, -3.5, 4.0, 3.5, 0.20),
            WallSegment("w3", 4.0, 3.5, -4.0, 3.5, 0.20),
            WallSegment("w4", -4.0, 3.5, -4.0, -3.5, 0.20),
            // Bedroom partition wall
            WallSegment("w5", 0.6, -3.5, 0.6, 3.5, 0.16, "paint_oat_beige"),
          ),
          openings = listOf(
            OpeningItem("o1", "w1", "window", 0.28, 2.2, 1.5, 0.85),
            OpeningItem("o2", "w1", "window", 0.78, 1.8, 1.5, 0.85),
            OpeningItem("o3", "w3", "door", 0.22, 0.95, 2.1, 0.0),
            OpeningItem("o4", "w5", "door", 0.65, 0.90, 2.1, 0.0),
          ),
          furniture = listOf(
            FurnitureInstance("f1", "rug_woven", "手工编织地毯", -1.8, 0.0, -0.3, 0.0, 1.0, "fabric_linen_cream", 860),
            FurnitureInstance("f2", "sofa_3seat", "现代三人沙发", -1.8, 0.0, -1.65, 0.0, 1.0, "fabric_linen_cream", 3800),
            FurnitureInstance("f3", "coffee_table", "原木圆角茶几", -1.8, 0.0, -0.35, 0.0, 1.0, "fabric_linen_cream", 1280),
            FurnitureInstance("f4", "tv_console", "实木电视柜组合", -3.58, 0.0, -0.35, 1.5708, 1.0, "fabric_tech_gray", 4200),
            FurnitureInstance("f5", "floor_lamp", "黄铜钓鱼落地灯", -0.35, 0.0, -1.9, -0.6, 1.0, "fabric_linen_cream", 980),
            FurnitureInstance("f6", "plant_monstera", "陶瓷盆琴叶榕", -3.45, 0.0, -2.8, 0.0, 1.0, "fabric_linen_cream", 360),
            FurnitureInstance("f7", "dining_set", "北欧四人餐桌椅", -1.2, 0.0, 2.1, 0.0, 1.0, "fabric_linen_cream", 3400),
            FurnitureInstance("f8", "bed_double", "软包双人床", 2.4, 0.0, -1.5, 0.0, 1.0, "fabric_boucle_ivory", 4900),
            FurnitureInstance("f9", "wardrobe", "通顶双门衣柜", 2.4, 0.0, 2.9, 3.1416, 1.0, "fabric_linen_cream", 5200),
          ),
        ),
      ),
      PresetTemplate(
        id = "tpl_nordic_2br",
        title = "北欧两居阳光宅",
        subtitle = "双卧室 · 开放餐厨 · 南向大面宽",
        areaLabel = "80.0 ㎡",
        imageRes = R.drawable.img_tpl_nordic_1797226069699,
        document = FloorPlanDocument(
          wallHeight = 2.85,
          wallMaterialId = "paint_warm_ivory",
          floorMaterialId = "floor_ash_plank",
          floorPolygon = listOf(
            Point2D(-5.0, -4.0),
            Point2D(5.0, -4.0),
            Point2D(5.0, 4.0),
            Point2D(-5.0, 4.0),
          ),
          walls = listOf(
            WallSegment("w1", -5.0, -4.0, 5.0, -4.0, 0.20),
            WallSegment("w2", 5.0, -4.0, 5.0, 4.0, 0.20),
            WallSegment("w3", 5.0, 4.0, -5.0, 4.0, 0.20),
            WallSegment("w4", -5.0, 4.0, -5.0, -4.0, 0.20),
            WallSegment("w5", 1.2, -4.0, 1.2, 4.0, 0.16, "paint_sage_gray"),
            WallSegment("w6", 1.2, 0.2, 5.0, 0.2, 0.16),
          ),
          openings = listOf(
            OpeningItem("o1", "w1", "floor_window", 0.30, 3.0, 2.2, 0.15),
            OpeningItem("o2", "w1", "window", 0.80, 1.8, 1.5, 0.85),
            OpeningItem("o3", "w3", "window", 0.80, 1.6, 1.4, 0.90),
            OpeningItem("o4", "w3", "door", 0.18, 1.0, 2.15, 0.0),
            OpeningItem("o5", "w5", "door", 0.28, 0.90, 2.1, 0.0),
            OpeningItem("o6", "w5", "door", 0.72, 0.90, 2.1, 0.0),
          ),
          furniture = listOf(
            FurnitureInstance("f1", "sofa_l_shape", "L型转角沙发", -2.6, 0.0, -1.6, 0.0, 1.0, "fabric_tech_gray", 5600),
            FurnitureInstance("f2", "coffee_table", "原木圆角茶几", -2.6, 0.0, -0.2, 0.0, 1.0, "fabric_linen_cream", 1280),
            FurnitureInstance("f3", "tv_console", "实木电视柜组合", -4.55, 0.0, -0.6, 1.5708, 1.0, "fabric_tech_gray", 4200),
            FurnitureInstance("f4", "kitchen_island", "开放式岛台橱柜", -0.6, 0.0, 2.3, 0.0, 1.0, "fabric_linen_cream", 6400),
            FurnitureInstance("f5", "dining_set", "北欧四人餐桌椅", -2.8, 0.0, 2.2, 0.0, 1.0, "fabric_linen_cream", 3400),
            FurnitureInstance("f6", "bed_double", "软包双人床", 3.2, 0.0, -2.0, 0.0, 1.0, "fabric_velvet_emerald", 4900),
            FurnitureInstance("f7", "wardrobe", "通顶双门衣柜", 4.4, 0.0, -0.8, -1.5708, 0.9, "fabric_linen_cream", 5200),
            FurnitureInstance("f8", "desk_work", "建筑师书桌椅", 3.1, 0.0, 2.5, 3.1416, 1.0, "fabric_leather_caramel", 2150),
            FurnitureInstance("f9", "plant_monstera", "陶瓷盆琴叶榕", -0.5, 0.0, -3.4, 0.0, 1.0, "fabric_linen_cream", 360),
          ),
        ),
      ),
      PresetTemplate(
        id = "tpl_loft_studio",
        title = "开放式工作室 LOFT",
        subtitle = "水磨石地面 · 自由分区 · 设计师居家办公",
        areaLabel = "42.0 ㎡",
        imageRes = R.drawable.img_tpl_loft_1797226069788,
        document = FloorPlanDocument(
          wallHeight = 3.1,
          wallMaterialId = "paint_mist_blue",
          floorMaterialId = "floor_terrazzo",
          floorPolygon = listOf(
            Point2D(-3.5, -3.0),
            Point2D(3.5, -3.0),
            Point2D(3.5, 3.0),
            Point2D(-3.5, 3.0),
          ),
          walls = listOf(
            WallSegment("w1", -3.5, -3.0, 3.5, -3.0, 0.20, "paint_terracotta"),
            WallSegment("w2", 3.5, -3.0, 3.5, 3.0, 0.20),
            WallSegment("w3", 3.5, 3.0, -3.5, 3.0, 0.20),
            WallSegment("w4", -3.5, 3.0, -3.5, -3.0, 0.20),
          ),
          openings = listOf(
            OpeningItem("o1", "w1", "floor_window", 0.50, 3.4, 2.4, 0.15),
            OpeningItem("o2", "w3", "door", 0.18, 0.95, 2.2, 0.0),
          ),
          furniture = listOf(
            FurnitureInstance("f1", "sofa_3seat", "现代三人沙发", -1.4, 0.0, -0.2, 1.5708, 1.0, "fabric_leather_caramel", 3800),
            FurnitureInstance("f2", "coffee_table", "原木圆角茶几", -0.2, 0.0, -0.2, 0.0, 1.0, "fabric_linen_cream", 1280),
            FurnitureInstance("f3", "desk_work", "建筑师书桌椅", -1.8, 0.0, -2.2, 0.0, 1.0, "fabric_leather_caramel", 2150),
            FurnitureInstance("f4", "bed_double", "软包双人床", 2.0, 0.0, -1.6, 0.0, 0.95, "fabric_boucle_ivory", 4900),
            FurnitureInstance("f5", "kitchen_island", "开放式岛台橱柜", 1.8, 0.0, 1.8, 3.1416, 1.0, "fabric_linen_cream", 6400),
            FurnitureInstance("f6", "floor_lamp", "黄铜钓鱼落地灯", -2.6, 0.0, 1.4, 0.8, 1.0, "fabric_linen_cream", 980),
            FurnitureInstance("f7", "plant_monstera", "陶瓷盆琴叶榕", 2.9, 0.0, 2.3, 0.0, 1.0, "fabric_linen_cream", 360),
          ),
        ),
      ),
    )
  }

  fun blankDocument(): FloorPlanDocument = FloorPlanDocument(
    wallHeight = 2.8,
    wallMaterialId = "paint_warm_ivory",
    floorMaterialId = "floor_oak_herringbone",
    walls = emptyList(),
    openings = emptyList(),
    furniture = emptyList(),
  )
}

object BomCalculator {
  fun calculate(doc: FloorPlanDocument): BillOfMaterials {
    val floorArea = computeFloorArea(doc)
    val floorWithWaste = floorArea * 1.05
    val floorMatPrice = CatalogRegistry.materialPrice(doc.floorMaterialId)
    val floorCost = (floorWithWaste * floorMatPrice).roundToInt()

    var grossWallArea = 0.0
    for (w in doc.walls) {
      val len = hypot(w.x2 - w.x1, w.z2 - w.z1)
      grossWallArea += len * doc.wallHeight
    }
    var openingArea = 0.0
    var doorCount = 0
    var windowCount = 0
    for (op in doc.openings) {
      openingArea += op.width * op.height
      if (op.type == "door") doorCount++ else windowCount++
    }
    val netWallArea = max(0.0, grossWallArea - openingArea)
    val wallMatPrice = CatalogRegistry.materialPrice(doc.wallMaterialId)
    val paintBuckets = if (netWallArea > 0.1) ceil(netWallArea / 35.0).toInt() else 0
    val wallCost = (netWallArea * wallMatPrice).roundToInt()

    val grouped = doc.furniture.groupBy { "${it.label}__${it.fabricId}__${it.price}" }
    val furnitureLines = grouped.values.map { list ->
      val first = list.first()
      val fabricExtra = if (first.customGlbBase64 == null) CatalogRegistry.materialPrice(first.fabricId) else 0
      val unit = first.price + fabricExtra
      BomFurnitureLine(
        label = first.label,
        materialName = if (first.customGlbBase64 != null) "导入 GLB" else CatalogRegistry.materialName(first.fabricId),
        count = list.size,
        unitPrice = unit,
        subtotal = unit * list.size,
      )
    }
    val furnitureCost = furnitureLines.sumOf { it.subtotal }

    return BillOfMaterials(
      floorAreaSqm = floorArea,
      floorWithWasteSqm = floorWithWaste,
      floorMaterialName = CatalogRegistry.materialName(doc.floorMaterialId),
      floorEstimatedCost = floorCost,
      netWallAreaSqm = netWallArea,
      wallMaterialName = CatalogRegistry.materialName(doc.wallMaterialId),
      paintBuckets5L = paintBuckets,
      wallEstimatedCost = wallCost,
      ceilingAreaSqm = floorArea,
      doorCount = doorCount,
      windowCount = windowCount,
      furnitureLines = furnitureLines,
      furnitureTotalCost = furnitureCost,
      grandTotalCost = floorCost + wallCost + furnitureCost,
    )
  }

  fun computeFloorArea(doc: FloorPlanDocument): Double {
    val poly = doc.floorPolygon
    if (poly.size >= 3) {
      var sum = 0.0
      for (i in poly.indices) {
        val p1 = poly[i]
        val p2 = poly[(i + 1) % poly.size]
        sum += (p1.x * p2.z) - (p2.x * p1.z)
      }
      return abs(sum) * 0.5
    }
    if (doc.walls.isEmpty()) return 0.0
    var minX = Double.POSITIVE_INFINITY
    var maxX = Double.NEGATIVE_INFINITY
    var minZ = Double.POSITIVE_INFINITY
    var maxZ = Double.NEGATIVE_INFINITY
    for (w in doc.walls) {
      minX = minOf(minX, w.x1, w.x2)
      maxX = maxOf(maxX, w.x1, w.x2)
      minZ = minOf(minZ, w.z1, w.z2)
      maxZ = maxOf(maxZ, w.z1, w.z2)
    }
    val dx = max(0.0, maxX - minX)
    val dz = max(0.0, maxZ - minZ)
    return if (dx > 0.4 && dz > 0.4) dx * dz else 0.0
  }
}
