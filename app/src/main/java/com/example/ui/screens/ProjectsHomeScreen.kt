package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DesignProjectEntity
import com.example.model.PresetTemplate
import com.example.model.PresetTemplates
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsHomeScreen(
  savedProjects: List<DesignProjectEntity>,
  onCreateBlank: () -> Unit,
  onSelectTemplate: (PresetTemplate) -> Unit,
  onOpenProject: (DesignProjectEntity) -> Unit,
  onDuplicateProject: (DesignProjectEntity) -> Unit,
  onRenameProject: (String, String) -> Unit,
  onDeleteProject: (String) -> Unit,
) {
  var renameTarget by remember { mutableStateOf<DesignProjectEntity?>(null) }
  var renameInput by remember { mutableStateOf("") }
  var deleteTarget by remember { mutableStateOf<DesignProjectEntity?>(null) }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 920.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        // Studio Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.Architecture,
                    contentDescription = "筑境 3D 标志",
                    tint = Color.White,
                  )
                }
              }
              Spacer(Modifier.width(12.dp))
              Column {
                Text("筑境 3D 家装", style = MaterialTheme.typography.headlineMedium)
                Text(
                  "2D 平面绘制 · 3D PBR 漫游 · 工程算量",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Studio Hero Card + Blank Canvas CTA
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_studio_hero_1797226068495),
                contentDescription = "建筑室内设计预览",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.horizontalGradient(
                      colors = listOf(
                        Color(0xE8FAF8F5),
                        Color(0xB8FAF8F5),
                        Color(0x33FAF8F5),
                      )
                    )
                  ),
              )
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text(
                      "Three.js 实时引擎 · 离线保存",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                  Spacer(Modifier.height(8.dp))
                  Text(
                    "从空白画布绘制户型\n或一键套用精装模板",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                }

                Button(
                  onClick = onCreateBlank,
                  colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                  shape = MaterialTheme.shapes.small,
                  modifier = Modifier.testTag("create_blank_button"),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("新建空白 2D 画布")
                }
              }
            }
          }
        }

        // Preset Templates Carousel
        item {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("预设户型模板", style = MaterialTheme.typography.titleLarge)
              Text(
                "点击即刻生成 3D 空间",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(PresetTemplates.templates, key = { it.id }) { tpl ->
                Card(
                  modifier = Modifier
                    .width(236.dp)
                    .clickable { onSelectTemplate(tpl) }
                    .testTag("template_card_${tpl.id}"),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Column {
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    ) {
                      Image(
                        painter = painterResource(id = tpl.imageRes),
                        contentDescription = tpl.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                      Surface(
                        color = Color(0xD9FFFFFF),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                          .align(Alignment.TopEnd)
                          .padding(8.dp),
                      ) {
                        Text(
                          text = tpl.areaLabel,
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.primary,
                          fontWeight = FontWeight.SemiBold,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                      }
                    }
                    Column(modifier = Modifier.padding(12.dp)) {
                      Text(
                        tpl.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Spacer(Modifier.height(3.dp))
                      Text(
                        tpl.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Saved Projects Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("我的设计方案 (${savedProjects.size})", style = MaterialTheme.typography.titleLarge)
            Text(
              "本地离线数据库",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (savedProjects.isEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Rounded.ViewInAr,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text("暂无保存方案", style = MaterialTheme.typography.titleMedium)
                Text(
                  "请选择上方任意户型模板或新建空白画布开始创作",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(savedProjects, key = { it.id }) { proj ->
            val dateStr = remember(proj.updatedAt) {
              SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(proj.updatedAt))
            }
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenProject(proj) }
                .testTag("project_card_${proj.id}"),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ViewInAr,
                    contentDescription = proj.name,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    proj.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(Modifier.height(3.dp))
                  Text(
                    "${"%.1f".format(proj.areaSqm)} ㎡ · ${proj.furnitureCount} 件家具 · 更新于 $dateStr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(onClick = {
                  renameTarget = proj
                  renameInput = proj.name
                }) {
                  Icon(Icons.Rounded.Edit, contentDescription = "重命名", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onDuplicateProject(proj) }) {
                  Icon(Icons.Rounded.ContentCopy, contentDescription = "复制方案", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { deleteTarget = proj }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除方案", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }

  renameTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { renameTarget = null },
      title = { Text("重命名方案") },
      text = {
        OutlinedTextField(
          value = renameInput,
          onValueChange = { renameInput = it },
          singleLine = true,
          label = { Text("方案名称") },
        )
      },
      confirmButton = {
        TextButton(onClick = {
          onRenameProject(target.id, renameInput)
          renameTarget = null
        }) { Text("保存") }
      },
      dismissButton = {
        TextButton(onClick = { renameTarget = null }) { Text("取消") }
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("删除设计方案") },
      text = { Text("确定要永久删除「${target.name}」吗？此操作无法撤销。") },
      confirmButton = {
        TextButton(onClick = {
          onDeleteProject(target.id)
          deleteTarget = null
        }) {
          Text("删除", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("取消") }
      },
    )
  }
}
