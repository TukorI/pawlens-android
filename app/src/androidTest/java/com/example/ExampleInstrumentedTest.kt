package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun scannerScreenIsDisplayed() {
        composeRule.onNodeWithTag("scanner_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_scanner").assertIsDisplayed()
    }

    @Test
    fun photoAndHistoryControlsArePresent() {
        composeRule.onNodeWithTag("history_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_photo_situation").performClick()
        composeRule.onNodeWithTag("situation_input_field").assertExists()
    }
}
