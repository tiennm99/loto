package com.miti99.loto

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.miti99.loto.settings.AppMode
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Cross-cutting settings: display mode switches the root layout live. */
@RunWith(AndroidJUnit4::class)
class SettingsSheetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: LotoApplication
        get() = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as LotoApplication

    @Before
    fun resetSettings() {
        runBlocking { app.settingsRepository.reset() }
        composeRule.waitForIdle()
    }

    private fun openSheet() {
        composeRule.onNodeWithContentDescription("Cài đặt").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun switchingToMasterModeSwapsThePanels() {
        composeRule.onNodeWithText("Tạo bảng mới").assertExists()
        openSheet()
        composeRule.onNodeWithText("Quản trò").performClick()
        // The write goes through DataStore; wait for the mode to land.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            app.settingsState.value.mode == AppMode.MASTER
        }
        composeRule.waitForIdle()
        // Back closes the sheet (also a device-QA item); the mode change
        // already applied live.
        Espresso.pressBack()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ván mới").assertExists()
    }

    @Test
    fun sheetExposesEverydaySections() {
        openSheet()
        composeRule.onNodeWithText("Giao diện").assertExists()
        composeRule.onNodeWithText("Cỡ chữ bảng").assertExists()
        composeRule.onNodeWithText("Chế độ hiển thị").assertExists()
        composeRule.onNodeWithText("Âm thanh").assertExists()
        composeRule.onNodeWithText("Màu ô trống").assertExists()
    }

    @Test
    fun choicesReportWhichOneIsSelected() {
        openSheet()
        composeRule.onNodeWithText("Người chơi").assertIsSelected()
        composeRule.onNodeWithText("Cả hai").assertIsNotSelected()
        composeRule.onNodeWithContentDescription("Đặt màu Tím").assertIsSelected()
    }

    @Test
    fun resetAsksFirst() {
        openSheet()
        composeRule.onNodeWithText("Đặt lại").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chế độ sẽ trở về Người chơi.").assertExists()
        composeRule.onNodeWithText("Thôi").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chế độ sẽ trở về Người chơi.").assertDoesNotExist()
    }

    @Test
    fun playerVoiceSwitchHidesWhileTheHostAnnounces() {
        runBlocking { app.settingsRepository.setMode(AppMode.BOTH) }
        openSheet()
        composeRule.onNodeWithText("Báo Chờ / Kinh").assertDoesNotExist()
        composeRule.onNodeWithText("Quản trò đọc số").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { !app.settingsState.value.voiceEnabledMaster }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Báo Chờ / Kinh").assertExists()
    }
}
