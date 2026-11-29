package app.traced_it.robot

import androidx.compose.ui.test.assertAll
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isNotSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import app.traced_it.data.database.ClothingSizeUnit
import app.traced_it.data.database.ColorUnit
import app.traced_it.data.database.DoubleUnit
import app.traced_it.data.database.EmoticonUnit
import app.traced_it.data.database.FractionUnit
import app.traced_it.data.database.StarUnit
import app.traced_it.ui.components.TestTags
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Test

@HiltAndroidTest
class EntryDetailAmountRobotTest : BaseRobotTest() {

    @Test
    fun `when unit and amount are set in the database, then the correct unit is selected and the amount field is set`() {
        runBlocking {
            entryRepository.insert(entryWithColorUnit)
            entryRepository.insert(entryWithClothingSizeUnit)
            entryRepository.insert(entryWithDoubleUnit)
            entryRepository.insert(entryWithEmoticonUnit)
            entryRepository.insert(entryWithFractionUnit)
            entryRepository.insert(entryWithStarUnit)
        }
        launch()

        // Color

        // Click update
        waitForListItem("Coconut yellow")
        onListItem("Coconut yellow").swipeListItemRight()
        onListItemUpdateButton("Coconut yellow").performClick()
        // Check unit
        waitForDetail()
        onDetailUnitChoice(ColorUnit, "yellow").assertIsSelected()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Clothing size

        // Click update
        onListItem("Clementine (S)").swipeListItemRight()
        onListItemUpdateButton("Clementine (S)").performClick()
        // Check unit
        waitForDetail()
        onDetailUnitChoice(ClothingSizeUnit, "S").assertIsSelected()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Double

        // Click update
        onListItem("Dewberry (3.14)").swipeListItemRight()
        onListItemUpdateButton("Dewberry (3.14)").performClick()
        // Check unit
        waitForDetail()
        onDetailAmount(DoubleUnit, 3.14).assertExists()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Emoticon

        // Click update
        onListItem("Emblic \uD83D\uDE01").swipeListItemRight()
        onListItemUpdateButton("Emblic \uD83D\uDE01").performClick()
        // Check unit
        waitForDetail()
        onDetailUnitChoice(EmoticonUnit, "\uD83D\uDE01").assertIsSelected()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Fraction

        // Click update
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_COLUMN).performScrollToKey(entryWithFractionUnit.uid)
        onListItem("Fig (½)").swipeListItemRight()
        onListItemUpdateButton("Fig (½)").performClick()
        // Check unit
        waitForDetail()
        onDetailUnitChoice(FractionUnit, "½").assertIsSelected()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Star

        // Click update
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_COLUMN).performScrollToKey(entryWithStarUnit.uid)
        onListItem("Strawberry ★★★★★").swipeListItemRight()
        onListItemUpdateButton("Strawberry ★★★★★").performClick()
        // Check unit
        waitForDetail()
        println(composeRule.onRoot().printToString())
        onDetailUnitChoice(StarUnit, "5 stars out of 5").assertIsSelected()
    }

    @Test
    fun `when unit and amount are not set in the database, then the last selected unit is the default unit`() {
        launch()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Check unit
        onDetailUnitChoices(ClothingSizeUnit).assertCountEquals(5).assertAll(isNotSelected())
        // Change unit to double
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()
        // Check list
        onListTitle(totalCount = 0).assertExists()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Check unit
        onDetailAmount(DoubleUnit, null).assertExists()
        // Change unit to fraction
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(FractionUnit)).performClick()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()
        // Check list
        onListTitle(totalCount = 0).assertExists()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Check unit
        onDetailUnitChoices(FractionUnit).assertCountEquals(5).assertAll(isNotSelected())
        // Change unit to clothing size
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(ClothingSizeUnit)).performClick()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()
        // Check list
        onListTitle(totalCount = 0).assertExists()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Check unit
        onDetailUnitChoices(ClothingSizeUnit).assertCountEquals(5).assertAll(isNotSelected())
    }

    @Test
    fun `when unit and amount are not set in the database and default unit is not set, then the default unit is selected and the amount field is empty`() {
        runBlocking {
            entryRepository.insert(entryWithNoneUnit)
        }
        launch()
        // Click update
        waitForListItem("Nectarine")
        onListItem("Nectarine").swipeListItemRight()
        onListItemUpdateButton("Nectarine").performClick()
        // Check unit
        waitForDetail()
        onDetailUnitChoices(ClothingSizeUnit).assertCountEquals(5).assertAll(isNotSelected())
        // Check amount
        composeRule.onNodeWithTag(TestTags.entryDetailAmount(DoubleUnit)).assertDoesNotExist()
    }

    @Test
    fun `when unit and amount are set in the database and the selected unit is changed, then the amount field is cleared and the choice is deselected`() {
        runBlocking {
            entryRepository.insert(entryWithClothingSizeUnit)
            entryRepository.insert(entryWithDoubleUnit)
        }
        launch()

        // Change choice unit to another choice unit

        // Click update
        waitForListItem("Clementine (S)")
        onListItem("Clementine (S)").swipeListItemRight()
        onListItemUpdateButton("Clementine (S)").performClick()
        // Change unit
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(FractionUnit)).performClick()
        // Check unit
        onDetailUnitChoices(FractionUnit).assertCountEquals(5).assertAll(isNotSelected())
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Change choice unit to double unit

        // Click update
        onListItem("Clementine (S)").swipeListItemRight()
        onListItemUpdateButton("Clementine (S)").performClick()
        // Change unit
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        // Check unit
        onDetailAmount(DoubleUnit, null).assertExists()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Change double unit to choice unit

        // Click update
        onListItem("Dewberry (3.14)").swipeListItemRight()
        onListItemUpdateButton("Dewberry (3.14)").performClick()
        // Change unit
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(ClothingSizeUnit)).performClick()
        // Check unit
        onDetailUnitChoices(ClothingSizeUnit).assertCountEquals(5).assertAll(isNotSelected())
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()
    }

    @Test
    fun `when unit and amount are not set in the database and the selected unit is changed and the amount is not changed and the form is saved, then the database unit and amount are not updated`() {
        launch()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change content
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_CONTENT).performTextInput("Clementine")
        // Change unit to clothing size (first to double, because clothing size is the default)
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(ClothingSizeUnit)).performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_INSERT).performClick()
        // Check list
        waitForListItem("Clementine")
        onListItem("Clementine").assertExists()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change content
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_CONTENT).performTextInput("Dewberry")
        // Change unit to double
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_INSERT).performClick()
        // Check list
        waitForListItem("Dewberry")
        onListItem("Dewberry").assertExists()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change content
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_CONTENT).performTextInput("Fig")
        // Change unit to fraction
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(FractionUnit)).performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_INSERT).performClick()
        // Check list
        waitForListItem("Fig")
        onListItem("Fig").assertExists()
    }

    @Test
    fun `when unit and amount are not set in the database and the selected unit is changed and the amount is changed and the form is saved, then the database unit and amount are updated`() {
        launch()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change content
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_CONTENT).performTextInput("Clementine")
        // Change unit to clothing size (first to double, because clothing size is the default)
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(ClothingSizeUnit)).performClick()
        // Change amount
        onDetailUnitChoice(ClothingSizeUnit, "XL").performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_INSERT).performClick()
        // Check list
        waitForListItem("Clementine (XL)")
        onListItem("Clementine (XL)").assertExists()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change content
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_CONTENT).performTextInput("Dewberry")
        // Change unit to double
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        // Change amount
        onDetailAmount(DoubleUnit, null).performTextInput("7.89")
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_INSERT).performClick()
        // Check list
        waitForListItem("Dewberry (7.89)")
        onListItem("Dewberry (7.89)").assertExists()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change content
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_CONTENT).performTextInput("Fig")
        // Change unit to fraction
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(FractionUnit)).performClick()
        // Change amount
        onDetailUnitChoice(FractionUnit, "¼").performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_INSERT).performClick()
        // Check list
        waitForListItem("Fig (¼)")
        onListItem("Fig (¼)").assertExists()
    }

    @Test
    fun `when unit and amount are set in the database and the selected unit is changed and the amount is not changed and the form is saved, then the database unit and amount are set to none`() {
        runBlocking {
            entryRepository.insert(entryWithClothingSizeUnit)
            entryRepository.insert(entryWithDoubleUnit)
            entryRepository.insert(entryWithFractionUnit)
        }
        launch()

        // Change choice unit to another choice unit

        // Click update
        waitForListItem("Clementine (S)")
        onListItem("Clementine (S)").swipeListItemRight()
        onListItemUpdateButton("Clementine (S)").performClick()
        // Change unit
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(FractionUnit)).performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_UPDATE).performClick()
        // Check list
        waitForListItem("Clementine")
        onListItem("Clementine").assertExists()

        // Change choice unit to double unit

        // Click update
        onListItem("Fig (½)").swipeListItemRight()
        onListItemUpdateButton("Fig (½)").performClick()
        // Change unit
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_UPDATE).performClick()
        // Check list
        waitForListItem("Fig")
        onListItem("Fig").assertExists()

        // Change double unit to choice unit

        // Click update
        onListItem("Dewberry (3.14)").swipeListItemRight()
        onListItemUpdateButton("Dewberry (3.14)").performClick()
        // Change unit
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(FractionUnit)).performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_UPDATE).performClick()
        // Check list
        waitForListItem("Dewberry")
        onListItem("Dewberry").assertExists()
    }

    @Test
    fun `when unit and amount are set in the database and the selected unit is changed and the amount is changed and the form is saved, then the database unit and amount are updated`() {
        runBlocking {
            entryRepository.insert(entryWithColorUnit)
        }
        launch()

        // Change from choice unit to another choice unit

        // Click update
        waitForListItem("Coconut yellow")
        onListItem("Coconut yellow").swipeListItemRight()
        onListItemUpdateButton("Coconut yellow").performClick()
        // Change unit
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(EmoticonUnit)).performClick()
        // Change amount
        onDetailUnitChoice(EmoticonUnit, "\uD83D\uDE10").performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_UPDATE).performClick()
        // Check list
        waitForListItem("Coconut \uD83D\uDE10")
        onListItem("Coconut \uD83D\uDE10").assertExists()

        // Change from choice unit to double unit

        // Click update
        onListItem("Coconut \uD83D\uDE10").swipeListItemRight()
        onListItemUpdateButton("Coconut \uD83D\uDE10").performClick()
        // Change unit
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        // Change amount
        onDetailAmount(DoubleUnit, null).performTextInput("7.89")
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_UPDATE).performClick()
        // Check list
        waitForListItem("Coconut (7.89)")
        onListItem("Coconut (7.89)").assertExists()

        // Change from double unit to choice unit

        // Click update
        onListItem("Coconut (7.89)").swipeListItemRight()
        onListItemUpdateButton("Coconut (7.89)").performClick()
        // Change unit
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(StarUnit)).performClick()
        // Change amount
        onDetailUnitChoice(StarUnit, "1 star out of 5").performClick()
        // Save detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_SAVE_UPDATE).performClick()
        // Check list
        waitForListItem("Coconut ★☆☆☆☆")
        onListItem("Coconut ★☆☆☆☆").assertExists()
    }

    @Test
    fun `when unit and amount are not set in the database and a selected unit is changed and the amount is changed and configuration changes, then the selected unit and amount field do not change`() {
        launch()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change content
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_CONTENT).performTextInput("Clementine")
        // Change unit to clothing size (first to double, because clothing size is the default)
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(ClothingSizeUnit)).performClick()
        // Change amount
        onDetailUnitChoice(ClothingSizeUnit, "XL").performClick()
        // Change configuration
        rotateDevice()
        // Check unit
        onDetailUnitChoice(ClothingSizeUnit, "XL").assertIsSelected()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change content
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_CONTENT).performTextInput("Dewberry")
        // Change unit to double
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(DoubleUnit)).performClick()
        // Change amount
        onDetailAmount(DoubleUnit, null).performTextInput("7.89")
        // Change configuration
        rotateDevice()
        // Check unit
        onDetailAmount(DoubleUnit, 7.89).assertExists()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change content
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_CONTENT).performTextInput("Fig")
        // Change unit to fraction
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(FractionUnit)).performClick()
        // Change amount
        onDetailUnitChoice(FractionUnit, "¼").performClick()
        // Change configuration
        rotateDevice()
        // Check unit
        onDetailUnitChoice(FractionUnit, "¼").assertIsSelected()
    }

    @Test
    fun `when the selected unit is changed and the insert button is clicked, then the default unit is the previously selected unit`() {
        launch()

        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change unit
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(ColorUnit)).performClick()
        // Dismiss detail
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Click insert
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Check unit
        onDetailUnitChoices(ColorUnit).assertCountEquals(5).assertAll(isNotSelected())
    }

    @Test
    fun `when the repeat button is clicked and the insert button is clicked, then the default unit is the previously selected unit`() {
        runBlocking {
            entryRepository.insert(entryWithEmoticonUnit)
        }
        launch()

        // Click repeat
        waitForListItem("Emblic \uD83D\uDE01")
        onListItemRepeatButton("Emblic \uD83D\uDE01").performClick()
        // Dismiss detail
        waitForDetail()
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_DISMISS).performClick()

        // Click insert
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Check unit
        onDetailUnitChoices(EmoticonUnit).assertCountEquals(5).assertAll(isNotSelected())
    }

    @Test
    fun `when star unit choice is clicked, then choices with lower number of stars have black star as text`() {
        launch()
        // Click insert
        waitForList()
        composeRule.onNodeWithTag(TestTags.ENTRY_LIST_INSERT).performClick()
        // Change unit to star
        composeRule.onNodeWithTag(TestTags.ENTRY_DETAIL_UNIT_MENU).performClick()
        composeRule.onNodeWithTag(TestTags.entryDetailUnitMenuItem(StarUnit)).performClick()
        // Check choices
        onDetailUnitChoice(StarUnit, "1 star out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "2 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "3 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "4 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "5 stars out of 5").assertTextEquals("☆")
        // Change amount
        onDetailUnitChoice(StarUnit, "1 star out of 5").performClick()
        // Check choices
        onDetailUnitChoice(StarUnit, "1 star out of 5").assertTextEquals("★")
        onDetailUnitChoice(StarUnit, "2 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "3 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "4 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "5 stars out of 5").assertTextEquals("☆")
        // Change amount
        onDetailUnitChoice(StarUnit, "3 stars out of 5").performClick()
        // Check choices
        onDetailUnitChoice(StarUnit, "1 star out of 5").assertTextEquals("★")
        onDetailUnitChoice(StarUnit, "2 stars out of 5").assertTextEquals("★")
        onDetailUnitChoice(StarUnit, "3 stars out of 5").assertTextEquals("★")
        onDetailUnitChoice(StarUnit, "4 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "5 stars out of 5").assertTextEquals("☆")
        // Change amount
        onDetailUnitChoice(StarUnit, "5 stars out of 5").performClick()
        // Check choices
        onDetailUnitChoice(StarUnit, "1 star out of 5").assertTextEquals("★")
        onDetailUnitChoice(StarUnit, "2 stars out of 5").assertTextEquals("★")
        onDetailUnitChoice(StarUnit, "3 stars out of 5").assertTextEquals("★")
        onDetailUnitChoice(StarUnit, "4 stars out of 5").assertTextEquals("★")
        onDetailUnitChoice(StarUnit, "5 stars out of 5").assertTextEquals("★")
        // Change amount
        onDetailUnitChoice(StarUnit, "5 stars out of 5").performClick()
        // Check choices
        onDetailUnitChoice(StarUnit, "1 star out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "2 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "3 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "4 stars out of 5").assertTextEquals("☆")
        onDetailUnitChoice(StarUnit, "5 stars out of 5").assertTextEquals("☆")
    }
}
