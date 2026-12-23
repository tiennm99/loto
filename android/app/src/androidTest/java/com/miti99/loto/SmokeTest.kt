package com.miti99.loto

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchShowsAppName() {
        composeRule.onNodeWithText("Lô tô").assertExists()
    }

    @Test
    fun footerOpensThePrivacyPolicyAndBackClosesIt() {
        composeRule.onNodeWithText("Quyền riêng tư").performScrollTo().performClick()
        composeRule.onNodeWithText("Chính sách quyền riêng tư").assertExists()
        composeRule.onNodeWithText("Xong").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chính sách quyền riêng tư").assertDoesNotExist()

        composeRule.onNodeWithText("Quyền riêng tư").performClick()
        // Espresso looks for the focused window only once.
        composeRule.waitForIdle()
        Espresso.pressBack()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chính sách quyền riêng tư").assertDoesNotExist()
        composeRule.onNodeWithText("Thoát Lô tô?").assertDoesNotExist()
    }
}
