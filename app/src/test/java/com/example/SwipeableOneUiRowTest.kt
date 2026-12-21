package com.example

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.example.core.domain.SwipeAction
import com.example.core.ui.SwipeableOneUiRow
import com.example.ui.theme.OneDialTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SwipeableOneUiRowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun swipeableRow_exposesAccessiblePrimaryDeepAndLeftActions() {
        var rightCount = 0
        var deepRightCount = 0
        var leftCount = 0
        var noteCount = 0

        composeTestRule.setContent {
            OneDialTheme {
                SwipeableOneUiRow(
                    rightAction = SwipeAction.CALL,
                    leftAction = SwipeAction.MESSAGE,
                    hapticsEnabled = false,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                    onRightAction = { rightCount++ },
                    onLeftAction = { leftCount++ },
                    onDeepRightAction = { deepRightCount++ },
                    deepRightLabel = "Call SIM 2",
                    onAddNoteAccessibilityAction = { noteCount++ },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("swipe_row")
                ) {
                    Text(
                        text = "Alex Mercer",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Alex Mercer").assertIsDisplayed()

        val actions = composeTestRule.onNodeWithTag("swipe_row")
            .fetchSemanticsNode()
            .config[SemanticsActions.CustomActions]
        composeTestRule.runOnIdle {
            actions.first { it.label == "Call" }.action()
            actions.first { it.label == "Call SIM 2" }.action()
            actions.first { it.label == "Message" }.action()
            actions.first { it.label == "Add note" }.action()
        }
        composeTestRule.waitForIdle()

        assertEquals(1, rightCount)
        assertEquals(1, deepRightCount)
        assertEquals(1, leftCount)
        assertEquals(1, noteCount)
    }
}
