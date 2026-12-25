package com.nullos.launcher.core.system.apps

import com.nullos.launcher.core.data.db.AppCustomizationDao
import com.nullos.launcher.core.data.db.AppCustomizationEntity
import com.nullos.launcher.core.domain.model.AppEntry
import com.nullos.launcher.core.domain.model.ComponentKey
import com.nullos.launcher.core.domain.model.NullPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppCatalogRepository @Inject constructor(
    private val launcherAppsBridge: LauncherAppsBridge,
    private val dao: AppCustomizationDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val allApps: StateFlow<List<AppEntry>> = combine(
        launcherAppsBridge.installedApps,
        dao.observeAll(),
    ) { installed, customizations ->
        val map = customizations.associateBy { it.stableId }
        installed.map { raw ->
            val custom = map[raw.key.stableId]
            AppEntry(
                key = raw.key,
                label = raw.label,
                customLabel = custom?.customLabel,
                isFavorite = custom?.isFavorite ?: false,
                favoriteRank = custom?.favoriteRank ?: Int.MAX_VALUE,
                isHidden = custom?.isHidden ?: false,
                launchCount = custom?.launchCount ?: 0,
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    suspend fun setFavorites(selectedKeys: List<ComponentKey>) {
        val capped = selectedKeys.distinctBy { it.stableId }.take(NullPreferences.MAX_FAVORITES)
        dao.clearAllFavorites()
        val entities = capped.mapIndexed { idx, key ->
            val existing = dao.findById(key.stableId)
            AppCustomizationEntity(
                stableId = key.stableId,
                packageName = key.packageName,
                className = key.className,
                userSerialNumber = key.userSerialNumber,
                customLabel = existing?.customLabel,
                isFavorite = true,
                favoriteRank = idx,
                isHidden = existing?.isHidden ?: false,
                launchCount = existing?.launchCount ?: 0,
            )
        }
        dao.upsertAll(entities)
    }

    suspend fun toggleFavorite(key: ComponentKey): Boolean {
        val existing = dao.findById(key.stableId)
        val currentlyFav = existing?.isFavorite ?: false
        if (currentlyFav) {
            dao.upsert(
                existing!!.copy(isFavorite = false, favoriteRank = Int.MAX_VALUE)
            )
            return false
        }
        val currentFavs = dao.getFavoritesOnce()
        if (currentFavs.size >= NullPreferences.MAX_FAVORITES) {
            return false
        }
        val nextRank = (currentFavs.maxOfOrNull { it.favoriteRank } ?: -1) + 1
        dao.upsert(
            AppCustomizationEntity(
                stableId = key.stableId,
                packageName = key.packageName,
                className = key.className,
                userSerialNumber = key.userSerialNumber,
                customLabel = existing?.customLabel,
                isFavorite = true,
                favoriteRank = nextRank,
                isHidden = false,
                launchCount = existing?.launchCount ?: 0,
            )
        )
        return true
    }

    suspend fun moveFavorite(key: ComponentKey, delta: Int) {
        val favs = dao.getFavoritesOnce().toMutableList()
        val index = favs.indexOfFirst { it.stableId == key.stableId }
        if (index < 0) return
        val target = (index + delta).coerceIn(0, favs.lastIndex)
        if (target == index) return
        val item = favs.removeAt(index)
        favs.add(target, item)
        val reindexed = favs.mapIndexed { i, entity -> entity.copy(favoriteRank = i) }
        dao.upsertAll(reindexed)
    }

    suspend fun reorderFavorites(orderedKeys: List<ComponentKey>) {
        val favs = dao.getFavoritesOnce().associateBy { it.stableId }
        val updated = orderedKeys.mapIndexedNotNull { idx, key ->
            favs[key.stableId]?.copy(favoriteRank = idx)
        }
        if (updated.isNotEmpty()) {
            dao.upsertAll(updated)
        }
    }

    suspend fun toggleHidden(key: ComponentKey) {
        val existing = dao.findById(key.stableId)
        val nextHidden = !(existing?.isHidden ?: false)
        dao.upsert(
            AppCustomizationEntity(
                stableId = key.stableId,
                packageName = key.packageName,
                className = key.className,
                userSerialNumber = key.userSerialNumber,
                customLabel = existing?.customLabel,
                isFavorite = if (nextHidden) false else (existing?.isFavorite ?: false),
                favoriteRank = if (nextHidden) Int.MAX_VALUE else (existing?.favoriteRank ?: Int.MAX_VALUE),
                isHidden = nextHidden,
                launchCount = existing?.launchCount ?: 0,
            )
        )
    }

    suspend fun recordLaunch(key: ComponentKey) {
        val existing = dao.findById(key.stableId)
        if (existing == null) {
            dao.upsert(
                AppCustomizationEntity(
                    stableId = key.stableId,
                    packageName = key.packageName,
                    className = key.className,
                    userSerialNumber = key.userSerialNumber,
                    launchCount = 1,
                )
            )
        } else {
            dao.incrementLaunchCount(key.stableId)
        }
    }
}
