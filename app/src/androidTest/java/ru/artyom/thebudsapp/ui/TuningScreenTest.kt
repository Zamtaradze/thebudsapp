package ru.artyom.thebudsapp.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import ru.artyom.thebudsapp.MainActivity
import ru.artyom.thebudsapp.R

class TuningScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun tuningScreenCanBeOpenedAgainAfterReturningHome() {
        val tuning = composeRule.activity.getString(R.string.label_Tuning)
        val home = composeRule.activity.getString(R.string.label_Home)
        val blur = composeRule.activity.getString(R.string.blurred_glass_effect)

        repeat(2) {
            composeRule.onNodeWithText(tuning).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText(blur).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText(blur).assertIsDisplayed()
            composeRule.onNodeWithText(home).performClick()
        }
    }
}
