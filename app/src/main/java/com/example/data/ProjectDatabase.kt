package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.BomCalculator
import com.example.model.FloorPlanDocument
import com.example.model.PresetTemplates
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json

@Entity(tableName = "design_projects")
data class DesignProjectEntity(
  @PrimaryKey val id: String,
  val name: String,
  val documentJson: String,
  val areaSqm: Double,
  val furnitureCount: Int,
  val updatedAt: Long,
)

@Dao
interface DesignProjectDao {
  @Query("SELECT * FROM design_projects ORDER BY updatedAt DESC")
  fun observeAllProjects(): Flow<List<DesignProjectEntity>>

  @Query("SELECT * FROM design_projects WHERE id = :id LIMIT 1")
  suspend fun getProjectById(id: String): DesignProjectEntity?

  @Query("SELECT COUNT(*) FROM design_projects")
  suspend fun countProjects(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProject(project: DesignProjectEntity)

  @Query("DELETE FROM design_projects WHERE id = :id")
  suspend fun deleteProjectById(id: String)
}

@Database(entities = [DesignProjectEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
  abstract fun designProjectDao(): DesignProjectDao

  companion object {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "archistudio_3d.db"
        ).build().also { INSTANCE = it }
      }
    }
  }
}

class FloorPlanRepository(private val dao: DesignProjectDao) {
  val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  val allProjects: Flow<List<DesignProjectEntity>> = dao.observeAllProjects()

  suspend fun seedInitialProjectIfEmpty() {
    if (dao.countProjects() == 0) {
      val starter = PresetTemplates.templates.first()
      saveDocument(
        id = "proj_starter_minimal",
        name = "我的现代极简样板间",
        doc = starter.document,
      )
    }
  }

  suspend fun getProject(id: String): DesignProjectEntity? = dao.getProjectById(id)

  fun decodeDocument(documentJson: String): FloorPlanDocument =
    runCatching { json.decodeFromString(FloorPlanDocument.serializer(), documentJson) }
      .getOrDefault(PresetTemplates.blankDocument())

  fun encodeDocument(doc: FloorPlanDocument): String =
    json.encodeToString(FloorPlanDocument.serializer(), doc)

  suspend fun saveDocument(id: String, name: String, doc: FloorPlanDocument) {
    val area = BomCalculator.computeFloorArea(doc)
    val entity = DesignProjectEntity(
      id = id,
      name = name,
      documentJson = encodeDocument(doc),
      areaSqm = area,
      furnitureCount = doc.furniture.size,
      updatedAt = System.currentTimeMillis(),
    )
    dao.upsertProject(entity)
  }

  suspend fun deleteProject(id: String) = dao.deleteProjectById(id)
}
