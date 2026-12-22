package com.miti99.loto

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Critical player interactions: generate a card, tap-cross a cell, drive a
 * row to chờ and then to Kinh. Number cells are checkboxes described as
 * "Số N" whose state is "đã đánh dấu" or "chưa đánh dấu", plus ", đang chờ";
 * composition order is row-major, so the first five belong to row 0.
 */
@RunWith(AndroidJUnit4::class)
class PlayerBoardScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetSettings() {
        // Instrumentation tests share the app's DataStore across classes;
        // make sure the player board is visible regardless of run order.
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as LotoApplication
        runBlocking { app.settingsRepository.reset() }
        // The button is disabled until the saved card has been read.
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Tạo bảng mới") and isEnabled())
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun numberCells() = composeRule.onAllNodes(
        SemanticsMatcher("is a number cell") {
            it.config.getOrNull(SemanticsProperties.Role) == Role.Checkbox &&
                it.config.getOrNull(SemanticsProperties.ContentDescription)
                    ?.any { text -> text.startsWith("Số ") } == true
        },
    )

    private fun cellsInState(state: String) = composeRule.onAllNodes(
        SemanticsMatcher("cell state contains $state") {
            it.config.getOrNull(SemanticsProperties.StateDescription)?.contains(state) == true
        },
    )

    private fun generateCard() {
        composeRule.onNodeWithText("Tạo bảng mới").performClick()
        composeRule.waitForIdle()
        // A card marked by an earlier test raises the question.
        val question = composeRule.onAllNodesWithText("Đổi bảng khác?").fetchSemanticsNodes()
        if (question.isNotEmpty()) composeRule.onNodeWithText("Đổi bảng").performClick()
        // The card is generated off the main thread.
        composeRule.waitUntil(timeoutMillis = 10_000) {
            cellsInState("chưa đánh dấu").fetchSemanticsNodes().size == 45
        }
    }

    @Test
    fun generateShowsA45NumberCard() {
        generateCard()
        numberCells().assertCountEquals(45)
    }

    @Test
    fun tappingACellMarksIt() {
        generateCard()
        numberCells()[0].performClick()
        composeRule.waitForIdle()
        cellsInState("đã đánh dấu").assertCountEquals(1)
    }

    @Test
    fun clearingAsksOnlyWhenThereAreMarks() {
        generateCard()
        composeRule.onNodeWithText("Xoá đánh dấu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Xoá tất cả đánh dấu?").assertDoesNotExist()

        numberCells()[0].performClick()
        composeRule.onNodeWithText("Xoá đánh dấu").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Xoá tất cả đánh dấu?").assertExists()
        composeRule.onNodeWithText("Xoá").performClick()
        composeRule.waitForIdle()
        cellsInState("đã đánh dấu").assertCountEquals(0)
    }

    @Test
    fun completingARowShowsChoThenKinh() {
        generateCard()
        val rowNumbers = (0 until 5).map { i ->
            numberCells()[i].fetchSemanticsNode()
                .config[SemanticsProperties.ContentDescription].first().removePrefix("Số ")
        }
        repeat(4) { i -> numberCells()[i].performClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Chờ ${rowNumbers[4]}").assertExists()
        cellsInState(", đang chờ").assertCountEquals(1)

        numberCells()[4].performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kinh!").assertExists()
        composeRule.onNodeWithText("Hàng 1").assertExists()
        // The numbers to read out: the only ones exposed as text, since the
        // card describes its cells instead.
        for (number in rowNumbers) composeRule.onNodeWithText(number).assertExists()

        composeRule.onNodeWithText("Tuyệt vời! 🥳").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Kinh!").assertDoesNotExist()
    }
}
