package com.nullos.launcher.core.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "app_customizations")
data class AppCustomizationEntity(
    @PrimaryKey val stableId: String,
    val packageName: String,
    val className: String,
    val userSerialNumber: Long = 0L,
    val customLabel: String? = null,
    val isFavorite: Boolean = false,
    val favoriteRank: Int = Int.MAX_VALUE,
    val isHidden: Boolean = false,
    val launchCount: Int = 0,
)

@Dao
interface AppCustomizationDao {
    @Query("SELECT * FROM app_customizations")
    fun observeAll(): Flow<List<AppCustomizationEntity>>

    @Query("SELECT * FROM app_customizations WHERE isFavorite = 1 ORDER BY favoriteRank ASC")
    suspend fun getFavoritesOnce(): List<AppCustomizationEntity>

    @Query("SELECT * FROM app_customizations WHERE stableId = :stableId LIMIT 1")
    suspend fun findById(stableId: String): AppCustomizationEntity?

    @Upsert
    suspend fun upsert(entity: AppCustomizationEntity)

    @Upsert
    suspend fun upsertAll(entities: List<AppCustomizationEntity>)

    @Query("UPDATE app_customizations SET isFavorite = 0, favoriteRank = 2147483647")
    suspend fun clearAllFavorites()

    @Query("UPDATE app_customizations SET launchCount = launchCount + 1 WHERE stableId = :stableId")
    suspend fun incrementLaunchCount(stableId: String)
}

@Database(
    entities = [AppCustomizationEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NullDatabase : RoomDatabase() {
    abstract fun appCustomizationDao(): AppCustomizationDao
}
