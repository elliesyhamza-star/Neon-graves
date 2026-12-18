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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "campaign_save")
data class CampaignSaveEntity(
    @PrimaryKey val id: Int = 1,
    val currentMissionId: String = "act1_ashes",
    val completedMissionsCsv: String = "",
    val choiceFlagsCsv: String = "",
    val endingUnlocked: String = "",
    val credits: Int = 1000,
    val vipersRep: Int = 10,
    val corpRep: Int = 0,
    val ghostRep: Int = 10,
    val equippedVehicle: String = "VIPER_INTERCEPTOR",
    val unlockedVehiclesCsv: String = "VIPER_INTERCEPTOR",
    val unlockedCyberwareCsv: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface CampaignDao {
    @Query("SELECT * FROM campaign_save WHERE id = 1")
    fun observeSave(): Flow<CampaignSaveEntity?>

    @Query("SELECT * FROM campaign_save WHERE id = 1")
    suspend fun getSaveOnce(): CampaignSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(save: CampaignSaveEntity)

    @Query("DELETE FROM campaign_save")
    suspend fun clearSave()
}

@Database(entities = [CampaignSaveEntity::class], version = 1, exportSchema = false)
abstract class NeonGravesDatabase : RoomDatabase() {
    abstract fun campaignDao(): CampaignDao

    companion object {
        @Volatile
        private var INSTANCE: NeonGravesDatabase? = null

        fun getInstance(context: Context): NeonGravesDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NeonGravesDatabase::class.java,
                    "neon_graves.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class CampaignRepository(private val dao: CampaignDao) {
    val saveFlow: Flow<CampaignSaveEntity?> = dao.observeSave()

    suspend fun ensureInitialized(): CampaignSaveEntity {
        val existing = dao.getSaveOnce()
        if (existing != null) return existing
        val fresh = CampaignSaveEntity()
        dao.upsertSave(fresh)
        return fresh
    }

    suspend fun saveProgress(entity: CampaignSaveEntity) {
        dao.upsertSave(entity.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun resetCampaign(): CampaignSaveEntity {
        val fresh = CampaignSaveEntity()
        dao.upsertSave(fresh)
        return fresh
    }
}
