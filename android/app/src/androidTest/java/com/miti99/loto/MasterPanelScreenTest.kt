package com.miti99.loto

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.miti99.loto.settings.AppMode
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Master panel critical interactions: a draw updates the hero and the
 * history, "Ván mới" asks only when there are draws to lose, and the one draw
 * button follows the auto-call setting (toggled through the repository).
 */
@RunWith(AndroidJUnit4::class)
class MasterPanelScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: LotoApplication
        get() = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as LotoApplication

    @Before
    fun switchToMasterMode() {
        // Reset first — instrumentation tests share the app's DataStore.
        runBlocking {
            app.settingsRepository.reset()
            app.settingsRepository.setMode(AppMode.MASTER)
        }
        // "Ván mới" is disabled until the saved round has been read.
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Ván mới") and isEnabled())
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Starts a round, clicking through the question a persisted round raises. */
    private fun startNewGame() {
        composeRule.onNodeWithText("Ván mới").performClick()
        composeRule.waitForIdle()
        val question = composeRule.onAllNodesWithText("Bắt đầu ván mới?").fetchSemanticsNodes()
        if (question.isNotEmpty()) {
            composeRule.onNode(hasText("Ván mới") and hasAnyAncestor(isDialog())).performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithText("Đã xổ 0/90").assertExists()
    }

    @Test
    fun drawUpdatesHeroAndHistory() {
        startNewGame()
        composeRule.onNodeWithText("Xổ số").performClick()
        composeRule.waitForIdle()
        val number = app.masterStore.state.value.called.single()
        composeRule.onNodeWithContentDescription("Số vừa xổ: $number").assertExists()
        composeRule.onNodeWithText("Đã xổ 1/90").assertExists()
        composeRule.onNodeWithContentDescription("Số $number, đã xổ thứ 1").assertExists()
    }

    @Test
    fun callOrderIsClosedUntilAskedFor() {
        startNewGame()
        composeRule.onNodeWithText("Xổ số").performClick()
        composeRule.waitForIdle()
        // Only text nodes count: the hero, the bar and the board describe
        // their numbers instead of exposing the digits.
        val number = app.masterStore.state.value.called.single().toString()
        composeRule.onAllNodesWithText(number).assertCountEquals(0)

        composeRule.onNodeWithText("Thứ tự đã xổ:").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(number).assertCountEquals(1)
    }

    @Test
    fun midRoundResetAsksForConfirmation() {
        startNewGame()
        composeRule.onNodeWithText("Xổ số").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ván mới").performClick()
        composeRule.onNodeWithText("Bắt đầu ván mới?").assertExists()
        composeRule.onNodeWithText("Đã xổ 1 số. Các số này sẽ bị xoá.").assertExists()
        composeRule.onNodeWithText("Chơi tiếp").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Đã xổ 1/90").assertExists()
    }

    @Test
    fun resetWithNothingDrawnDoesNotAsk() {
        startNewGame()
        composeRule.onNodeWithText("Ván mới").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bắt đầu ván mới?").assertDoesNotExist()
    }

    @Test
    fun autoCallSettingRelabelsTheDrawButton() {
        runBlocking { app.settingsRepository.setAutoCallEnabled(true) }
        startNewGame()
        composeRule.onNodeWithText("Bắt đầu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Dừng").assertExists()
        composeRule.onNodeWithText("Dừng").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bắt đầu").assertExists()
    }

    @Test
    fun undoAsksThenTakesBackTheLastDraw() {
        startNewGame()
        composeRule.onNodeWithText("Bỏ số vừa xổ").assertDoesNotExist()
        composeRule.onNodeWithText("Xổ số").performClick()
        composeRule.waitForIdle()
        val number = app.masterStore.state.value.called.single()

        composeRule.onNodeWithText("Bỏ số vừa xổ").performClick()
        composeRule.onNodeWithText("Bỏ số $number?").assertExists()
        composeRule.onNodeWithText("Thôi").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Đã xổ 1/90").assertExists()

        composeRule.onNodeWithText("Bỏ số vừa xổ").performClick()
        composeRule.onNodeWithText("Bỏ số").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Đã xổ 0/90").assertExists()
        composeRule.onNodeWithText("Bỏ số vừa xổ").assertDoesNotExist()
    }
}
