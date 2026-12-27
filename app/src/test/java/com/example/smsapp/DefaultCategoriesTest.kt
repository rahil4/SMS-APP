package com.example.smsapp

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The default categories stand in the bar as pictures only, right to left after the main tab:
 * chat, bank, systems, one's own groups, then the archive. Their names live in the settings,
 * where each can be switched off.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DefaultCategoriesTest : AppTest() {

    init {
        world.seed("09120001111", "سلام، خوبی؟")
        world.seed("09120002222", "پیام ارسالی من", incoming = false)
        world.seed("09120002222", "جواب سلام")
        world.seed("1000456", "تراکنش: خرید از فروشگاه. موجودی شما اعلام شد.", unread = true)
        world.seed("ShopInfo", "تخفیف ویژهٔ امروز فروشگاه", unread = true)
    }

    private fun centreXOf(description: String): Float {
        val nodes = rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes()
        if (nodes.isEmpty()) fail("no tab answers to «$description»; on screen: ${screenTexts()}")
        return nodes.first().boundsInRoot.center.x
    }

    @Test
    fun theDefaultTabsWearNoWordsAndStandInTheirOrder() {
        settleLong()
        for (name in listOf("چت", "بانک", "سامانه‌ها")) {
            if (rule.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()) {
                fail("the bar says «$name» in words; on screen: ${screenTexts()}")
            }
        }
        val positions = listOf("همه", "چت", "بانک", "سامانه‌ها", "بایگانی").map { centreXOf(it) }
        assertEquals(positions.sortedDescending(), positions)
    }

    @Test
    fun theTabsShareTheWholeBarWhenTheyFit() {
        settleLong()
        // Five tabs on this screen: they take an equal share of the bar, so the last one (the archive,
        // at the far end in RTL) stands near the edge instead of leaving the end of the bar empty.
        val barWidth = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
        val archiveLeft = rule.onNodeWithContentDescription("بایگانی").fetchSemanticsNode().boundsInRoot.left
        if (archiveLeft > barWidth * 0.25f) {
            fail("the last tab leaves the bar's end empty (left edge at $archiveLeft of $barWidth); on screen: ${screenTexts()}")
        }
    }

    @Test
    fun nothingLandsInTheDefaultTabsByItself() {
        settleLong()
        // However bank-like, two-way or system-like their messages are, the seeded threads are
        // nobody's to sort: no automatic category any more, so they all sit in the main tab
        // until the user puts them somewhere.
        for (tab in listOf("بانک", "چت", "سامانه‌ها")) {
            clickTab(tab)
            assertGone("09120001111")
            assertGone("09120002222")
            assertGone("1000456")
            assertGone("ShopInfo")
        }
        clickTab("همه")
        assertShown("09120001111")
        assertShown("09120002222")
        assertShown("1000456")
        assertShown("ShopInfo")
    }

    @Test
    fun hidingTheBankInTheSettingsHidesItsTab() {
        settleLong()
        clickIcon("گزینه‌های بیشتر")
        clickOn("تنظیمات")
        settleLong()
        assertShown("چت")
        assertShown("بانک")
        assertShown("سامانه‌ها")
        rule.onNodeWithContentDescription("بانک را نشان بده").performScrollTo().performTouchInput { click(center) }
        settle()
        clickIcon("بازگشت")
        settleLong()
        if (rule.onAllNodesWithContentDescription("بانک").fetchSemanticsNodes().isNotEmpty()) {
            fail("the bank's tab is still in the bar while its picture is switched off; on screen: ${screenTexts()}")
        }
        if (rule.onAllNodesWithContentDescription("همه").fetchSemanticsNodes().isEmpty()) {
            fail("the main tab vanished with the bank's; on screen: ${screenTexts()}")
        }
        assertTrue(InboxTab.id(InboxTab.Bank) in ConversationGroupsRepository.load(rule.activity).hiddenTabs)
    }

    @Test
    fun assigningByHandPutsAConversationInTheChosenDefaultCategory() {
        settleLong()
        // The shop's notices belong nowhere until the user says where.
        longPress("ShopInfo")
        clickMenuItem("گروه گفتگو")
        chooseGroupInDialog("بانک")
        settleLong()
        clickTab("بانک")
        assertShown("ShopInfo")
        clickTab("سامانه‌ها")
        assertGone("ShopInfo")
        // And it has left the main tab: only the unplaced live there now.
        clickTab("همه")
        assertGone("ShopInfo")
    }

    @Test
    fun handingItBackToNoGroupReturnsItToTheMainTab() {
        settleLong()
        longPress("ShopInfo")
        clickMenuItem("گروه گفتگو")
        chooseGroupInDialog("بانک")
        settleLong()
        // Placed in the bank, it has left the main tab; take it back from the bank's tab.
        clickTab("همه")
        assertGone("ShopInfo")
        clickTab("بانک")
        assertShown("ShopInfo")
        longPress("ShopInfo")
        clickMenuItem("گروه گفتگو")
        chooseGroupInDialog("بدون گروه")
        settleLong()
        clickTab("بانک")
        assertGone("ShopInfo")
        clickTab("همه")
        assertShown("ShopInfo")
    }

    @Test
    fun colouringChosenConversationsRepaintsTheirCategory() {
        settleLong()
        // Colour follows where the user put them: both by hand into the bank, which they then leave.
        longPressRowPickGroup("1000456", "بانک")
        longPressRowPickGroup("09120002222", "بانک")
        clickTab("بانک")
        settleLong()
        longPress("1000456")
        clickMenuItem("انتخاب گفتگو برای عملیات گروهی")
        rule.onNodeWithText("09120002222").performClick()
        settle()
        clickOn("رنگ نوار")
        awaitShown("رنگ نوار گروه")
        chooseSwatch("زرشکی")
        settleLong()
        val expected = GroupBarPalette.first { it.name == "زرشکی" }.color.toArgb()
        val colors = ConversationGroupsRepository.load(rule.activity).colors
        assertEquals(expected, colors[InboxTab.id(InboxTab.Bank)])
    }

    @Test
    fun aNewGroupCanWearAPickedIcon() {
        settleLong()
        openTabMenu("همه", "گروه جدید")
        clickMenuItem("گروه جدید")
        rule.onNodeWithText("نام گروه").performTextInput("خریدها")
        settle()
        clickIcon("ستاره")
        clickOn("ایجاد")
        awaitIconShown("بستن افزودن گفتگو")
        clickIcon("بستن افزودن گفتگو")
        settleLong()
        assertEquals("star", ConversationGroupsRepository.load(rule.activity).icons["خریدها"])
        if (rule.onAllNodesWithContentDescription("خریدها").fetchSemanticsNodes().isEmpty()) {
            fail("the new group's tab answers to no name; on screen: ${screenTexts()}")
        }
    }
}
