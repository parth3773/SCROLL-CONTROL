package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryUsageDao {
    @Query("SELECT * FROM category_usage WHERE dateKey = :dateKey")
    fun observeByDate(dateKey: String): Flow<List<CategoryUsageEntity>>

    @Query("SELECT * FROM category_usage WHERE dateKey IN (:dateKeys)")
    fun observeByDates(dateKeys: List<String>): Flow<List<CategoryUsageEntity>>

    @Query("SELECT * FROM category_usage WHERE dateKey = :dateKey AND categoryName = :categoryName LIMIT 1")
    suspend fun getOne(dateKey: String, categoryName: String): CategoryUsageEntity?

    @Query("SELECT * FROM category_usage WHERE dateKey = :dateKey")
    suspend fun getByDateOnce(dateKey: String): List<CategoryUsageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CategoryUsageEntity)

    @Transaction
    suspend fun incrementCategoryStats(
        dateKey: String,
        categoryName: String,
        addDetected: Int,
        addEstimated: Int,
        addSeconds: Long,
        addSessions: Int
    ) {
        val current = getOne(dateKey, categoryName)
        val updated = if (current == null) {
            CategoryUsageEntity(
                dateKey = dateKey,
                categoryName = categoryName,
                detectedCount = addDetected,
                estimatedCount = addEstimated,
                usageSeconds = addSeconds,
                sessionsCount = addSessions,
                lastUpdatedAt = System.currentTimeMillis()
            )
        } else {
            current.copy(
                detectedCount = current.detectedCount + addDetected,
                estimatedCount = current.estimatedCount + addEstimated,
                usageSeconds = current.usageSeconds + addSeconds,
                sessionsCount = current.sessionsCount + addSessions,
                lastUpdatedAt = System.currentTimeMillis()
            )
        }
        upsert(updated)
    }
}

@Dao
interface CategoryLimitDao {
    @Query("SELECT * FROM category_limits")
    fun observeAll(): Flow<List<CategoryLimitEntity>>

    @Query("SELECT * FROM category_limits")
    suspend fun getAllOnce(): List<CategoryLimitEntity>

    @Query("SELECT * FROM category_limits WHERE categoryName = :categoryName LIMIT 1")
    suspend fun getOne(categoryName: String): CategoryLimitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(limit: CategoryLimitEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(limits: List<CategoryLimitEntity>)
}

@Dao
interface AppDailyUsageDao {
    @Query("SELECT * FROM app_daily_usage WHERE dateKey = :dateKey ORDER BY usageMillis DESC")
    fun observeByDate(dateKey: String): Flow<List<AppDailyUsageEntity>>

    @Query("SELECT * FROM app_daily_usage WHERE dateKey IN (:dateKeys)")
    fun observeByDates(dateKeys: List<String>): Flow<List<AppDailyUsageEntity>>

    @Query("SELECT * FROM app_daily_usage WHERE dateKey = :dateKey AND packageName = :packageName LIMIT 1")
    suspend fun getOne(dateKey: String, packageName: String): AppDailyUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AppDailyUsageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AppDailyUsageEntity)
}

@Dao
interface DailyDeviceStatsDao {
    @Query("SELECT * FROM daily_device_stats WHERE dateKey = :dateKey LIMIT 1")
    fun observeByDate(dateKey: String): Flow<DailyDeviceStatsEntity?>

    @Query("SELECT * FROM daily_device_stats WHERE dateKey IN (:dateKeys) ORDER BY dateKey DESC")
    fun observeByDates(dateKeys: List<String>): Flow<List<DailyDeviceStatsEntity>>

    @Query("SELECT * FROM daily_device_stats WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getOne(dateKey: String): DailyDeviceStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stats: DailyDeviceStatsEntity)

    @Transaction
    suspend fun updateStats(dateKey: String, transform: (DailyDeviceStatsEntity) -> DailyDeviceStatsEntity) {
        val current = getOne(dateKey) ?: DailyDeviceStatsEntity(dateKey = dateKey)
        upsert(transform(current).copy(lastUpdatedAt = System.currentTimeMillis()))
    }
}

@Dao
interface PhoneTimelineDao {
    @Query("SELECT * FROM phone_timeline_events WHERE dateKey = :dateKey ORDER BY startTimeMs DESC LIMIT 100")
    fun observeByDate(dateKey: String): Flow<List<PhoneTimelineEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: PhoneTimelineEventEntity)
}

@Dao
interface AppLockRuleDao {
    @Query("SELECT * FROM app_lock_rules ORDER BY appName ASC")
    fun observeAll(): Flow<List<AppLockRuleEntity>>

    @Query("SELECT * FROM app_lock_rules WHERE isEnabled = 1")
    suspend fun getEnabledOnce(): List<AppLockRuleEntity>

    @Query("SELECT * FROM app_lock_rules WHERE packageName = :packageName LIMIT 1")
    suspend fun getOne(packageName: String): AppLockRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: AppLockRuleEntity)

    @Query("DELETE FROM app_lock_rules WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface FocusModeDao {
    @Query("SELECT * FROM focus_modes")
    fun observeModes(): Flow<List<FocusModeConfigEntity>>

    @Query("SELECT * FROM focus_modes")
    suspend fun getModesOnce(): List<FocusModeConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMode(mode: FocusModeConfigEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertModesIgnore(modes: List<FocusModeConfigEntity>)

    @Query("DELETE FROM focus_modes WHERE id = :id")
    suspend fun deleteMode(id: String)

    @Query("SELECT * FROM focus_sessions WHERE dateKey = :dateKey ORDER BY startedAt DESC")
    fun observeSessionsByDate(dateKey: String): Flow<List<FocusSessionRecordEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC LIMIT 50")
    fun observeRecentSessions(): Flow<List<FocusSessionRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionRecordEntity)
}
