package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.AppLockRuleEntity
import com.example.domain.model.ContentCategory
import com.example.system.TimeUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Ignore("Requires Robolectric android-all-instrumented artifact download; run in Android Studio with network access")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches Scroll Control`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Scroll Control", appName)
    }

    @Test
    fun `room database persists category usage and app lock rules`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val dateKey = TimeUtils.todayKey()
        db.categoryUsageDao().incrementCategoryStats(
            dateKey = dateKey,
            categoryName = ContentCategory.INSTAGRAM_REELS.name,
            addDetected = 3,
            addEstimated = 1,
            addSeconds = 120L,
            addSessions = 1
        )
        val usage = db.categoryUsageDao().getOne(dateKey, ContentCategory.INSTAGRAM_REELS.name)
        assertNotNull(usage)
        assertEquals(3, usage?.detectedCount)
        assertEquals(1, usage?.estimatedCount)
        assertEquals(120L, usage?.usageSeconds)

        db.appLockRuleDao().upsert(
            AppLockRuleEntity(
                packageName = "com.instagram.android",
                appName = "Instagram",
                intendedMinutesPerDay = 30,
                dailyLimitMinutes = 30,
                lockOnLimitReached = true
            )
        )
        val rules = db.appLockRuleDao().observeAll().first()
        assertEquals(1, rules.size)
        assertEquals("Instagram", rules.first().appName)
        db.close()
    }

    @Test
    fun `bottom navigation switches across core tabs`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Scroll Control").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tracker").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Scroll Tracker").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Wellbeing Reports").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("100% Free • Zero Ads • Offline First").assertIsDisplayed()
    }
}
