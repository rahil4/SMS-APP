package com.example.smsapp

import android.os.Build
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.rules.ActivityScenarioRule
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The app on screen, with the world it starts from, and the small moves every test needs. */
abstract class AppTest {
    protected val world = TestWorld()

    @get:Rule
    val rule: AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity> = world.newRule()

    protected fun settle() {
        rule.waitForIdle()
        Thread.sleep(150)
    }

    protected fun settleLong() {
        rule.waitForIdle()
        Thread.sleep(700)
    }

    protected fun shown(text: String): Boolean = rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    /** Everything with text on the screen, for the message of a failure. */
    protected fun screenTexts(): String = rule.onAllNodesWithText("", substring = true)
        .fetchSemanticsNodes()
        .mapNotNull { node ->
            if (SemanticsProperties.Text in node.config) {
                node.config[SemanticsProperties.Text].joinToString(" | ") { it.text }
            } else {
                null
            }
        }
        .distinct()
        .joinToString(" ;; ")

    protected fun awaitMaybe(text: String, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            if (shown(text)) return true
            if (System.currentTimeMillis() > deadline) return false
            Thread.sleep(100)
            rule.waitForIdle()
        }
    }

    protected fun awaitShown(text: String, timeoutMs: Long = 6_000) {
        if (!awaitMaybe(text, timeoutMs)) fail("«$text» never came on screen; on screen: ${screenTexts()}")
    }

    protected fun awaitAnyShown(candidates: List<String>, timeoutMs: Long = 6_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            if (candidates.any { shown(it) }) return
            if (System.currentTimeMillis() > deadline) {
                fail("none of $candidates came on screen; on screen: ${screenTexts()}")
            }
            Thread.sleep(100)
            rule.waitForIdle()
        }
    }

    protected fun assertShown(text: String) {
        if (!shown(text)) fail("«$text» is not on screen; on screen: ${screenTexts()}")
    }

    protected fun assertGone(text: String) {
        if (shown(text)) fail("«$text» should not be on screen")
    }

    protected fun clickOn(text: String) {
        rule.onNodeWithText(text).performClick()
        settle()
    }

    /** A tap on a menu item, which may have to be scrolled into the menu first. */
    protected fun clickMenuItem(text: String) {
        val item = rule.onNodeWithText(text)
        try {
            item.performScrollTo()
        } catch (_: Throwable) {
            // The menu fits without scrolling.
        }
        item.performClick()
        settle()
    }

    protected fun longPress(text: String) {
        rule.onNodeWithText(text).performTouchInput { longClick() }
        settle()
    }

    /** Opens the menu of a tab: the first tap may only select the tab, the second opens its menu. */
    protected fun openTabMenu(tab: String, probe: String) {
        clickOn(tab)
        if (!awaitMaybe(probe, 800)) {
            clickOn(tab)
            if (!awaitMaybe(probe, 2_500)) {
                fail("the menu of «$tab» did not open («$probe» missing); on screen: ${screenTexts()}")
            }
        }
    }

    protected fun openArchiveMenu(probe: String) {
        rule.onNodeWithContentDescription("بایگانی").performClick()
        settle()
        if (!awaitMaybe(probe, 800)) {
            rule.onNodeWithContentDescription("بایگانی").performClick()
            settle()
            if (!awaitMaybe(probe, 2_500)) {
                fail("the archive menu did not open («$probe» missing); on screen: ${screenTexts()}")
            }
        }
    }

    /** A tap on the title is outside the menu, so only the menu closes. */
    protected fun closeMenu(title: String = "پیام‌ها") {
        rule.onAllNodesWithText(title).get(0).performTouchInput { click(center) }
        settle()
    }

    protected fun swipeList(times: Int = 1) {
        repeat(times) {
            // The tab row also scrolls, so the list cannot be found by its scroll action alone; the middle of the screen is the list.
            rule.onRoot().performTouchInput { swipeUp() }
            settle()
        }
        settleLong()
    }

    protected fun goBack() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        settleLong()
    }

    protected fun recreate() {
        rule.activityRule.scenario.recreate()
        settleLong()
    }

    /** True when the icons of the status bar are dark, which the app turns on for light bar colours. */
    protected fun statusIconsAreLight(): Boolean = rule.runOnIdle {
        WindowCompat.getInsetsController(rule.activity.window, rule.activity.window.decorView).isAppearanceLightStatusBars
    }

    protected fun createGroup(name: String) {
        openTabMenu("همه", "گروه جدید")
        clickMenuItem("گروه جدید")
        rule.onNode(hasSetTextAction()).performTextInput(name)
        settle()
        clickOn("ایجاد")
        settleLong()
        // A new group opens its filling page at once; most tests close it again.
        if (shown("بستن افزودن گفتگو")) {
            rule.onNodeWithContentDescription("بستن افزودن گفتگو").performClick()
            settle()
        }
    }

    protected fun renameGroup(oldName: String, newName: String) {
        openTabMenu(oldName, "تغییر نام")
        clickMenuItem("تغییر نام")
        rule.onNode(hasSetTextAction()).performTextClearance()
        rule.onNode(hasSetTextAction()).performTextInput(newName)
        settle()
        clickOn("ذخیره")
        settle()
    }

    protected fun deleteGroup(name: String) {
        openTabMenu(name, "حذف گروه")
        clickMenuItem("حذف گروه")
        clickOn("حذف گروه")
    }

    /** Picks a group in the dialog of «انتقال به گروه». The dialog comes after the tab bar, so its row is the last one with the name. */
    protected fun chooseGroupInDialog(name: String) {
        val matches = rule.onAllNodesWithText(name)
        matches.get(matches.fetchSemanticsNodes().size - 1).performClick()
        settle()
    }

    protected fun addresses(count: Int): List<String> = List(count) { index -> "0912%05d".format(index + 1) }

    protected fun firstShown(candidates: List<String>): String =
        candidates.firstOrNull { shown(it) } ?: fail("none of $candidates is on screen").let { "" }
}

/** The list keeps its place: after a conversation, a rotation, and its own place for every tab. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListPositionTest : AppTest() {
    @Test
    fun listReturnsToWhereItWas() {
        val people = addresses(12)
        people.forEach { world.seed(it) }
        awaitAnyShown(people)
        swipeList(2)
        assertGone(people.first())
        val place = firstShown(people)

        // Inside a conversation and back.
        clickOn(place)
        settleLong()
        assertGone(people.first())
        goBack()
        assertShown(place)
        assertGone(people.first())

        // Rotation.
        recreate()
        assertShown(place)
        assertGone(people.first())
    }

    @Test
    fun everyTabRemembersItsOwnPlace() {
        val people = addresses(12)
        people.forEach { world.seed(it) }
        val group = "جایگاه"
        awaitAnyShown(people)
        swipeList(2)
        val allPlace = firstShown(people)
        assertGone(people.first())

        // Fill a group with eight conversations on its own filling page.
        openTabMenu("همه", "گروه جدید")
        clickMenuItem("گروه جدید")
        rule.onNode(hasSetTextAction()).performTextInput(group)
        settle()
        clickOn("ایجاد")
        settleLong()
        people.take(8).forEach { clickOn(it) }
        assertShown("8 گفتگو انتخاب شد")
        clickMenuItem("افزودن")
        settleLong()

        // The group scrolls to its own place.
        swipeList(1)
        val groupTop = people.take(8).last()
        assertGone(groupTop)

        // «همه» still has its deeper place, and the group still has its own.
        clickOn("همه")
        awaitAnyShown(people)
        assertShown(allPlace)
        assertGone(people.first())
        clickOn(group)
        awaitAnyShown(people.take(8))
        assertGone(groupTop)
        assertShown(firstShown(people.take(8)))
    }
}

/** Several conversations move at once, between groups, and out of the archive. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MultiMoveTest : AppTest() {
    @Test
    fun selectionMovesSeveralIntoAGroupAtOnce() {
        // Three fit on the screen at once, so every row can be touched without scrolling.
        val people = addresses(3)
        people.forEach { world.seed(it) }
        awaitAnyShown(people)
        createGroup("یک")
        clickOn("همه")
        awaitAnyShown(people)

        longPress(people[2])
        clickMenuItem("انتخاب گفتگو برای عملیات گروهی")
        clickOn(people[1])
        clickOn(people[0])
        clickOn("انتقال به گروه")
        assertShown("گروه 3 گفتگو")
        chooseGroupInDialog("یک")

        clickOn("یک")
        awaitAnyShown(people)
        people.forEach { assertShown(it) }
        clickOn("همه")
        awaitAnyShown(people)
        people.forEach { assertShown(it) }
    }

    @Test
    fun movingOutOfAGroupAndOutOfTheArchive() {
        val people = addresses(3)
        people.forEach { world.seed(it) }
        awaitAnyShown(people)
        createGroup("یک")
        clickOn("همه")
        awaitAnyShown(people)

        // Into the group: the newest conversation sits at the top of the list.
        longPress(people[2])
        clickMenuItem("انتخاب گفتگو برای عملیات گروهی")
        clickOn("انتقال به گروه")
        chooseGroupInDialog("یک")
        clickOn("یک")
        awaitAnyShown(people)
        assertShown(people[2])

        // From «یک» to a second group: it leaves the first one.
        createGroup("دوم")
        longPress(people[2])
        clickMenuItem("انتخاب گفتگو برای عملیات گروهی")
        clickOn("انتقال به گروه")
        chooseGroupInDialog("دوم")
        clickOn("یک")
        awaitAnyShown(people)
        assertGone(people[2])
        clickOn("دوم")
        awaitAnyShown(people)
        assertShown(people[2])

        // Into the archive, then out of it into a group.
        clickOn("همه")
        awaitAnyShown(people)
        longPress(people[1])
        clickMenuItem("انتخاب گفتگو برای عملیات گروهی")
        clickOn("بایگانی")
        rule.onNodeWithContentDescription("بایگانی").performClick()
        settle()
        assertShown("بایگانی")
        awaitShown(people[1])
        longPress(people[1])
        clickMenuItem("انتخاب گفتگو برای عملیات گروهی")
        clickOn("انتقال به گروه")
        chooseGroupInDialog("یک")
        awaitMaybe("گفتگوی بایگانی‌شده‌ای ندارید.", 3_000)
        assertGone(people[1])
        assertShown("گفتگوی بایگانی‌شده‌ای ندارید.")
        clickOn("یک")
        awaitAnyShown(people)
        assertShown(people[1])
    }

    @Test
    fun addToGroupScreenAddsSeveralAtOnce() {
        val people = addresses(3)
        people.forEach { world.seed(it) }
        awaitAnyShown(people)
        openTabMenu("همه", "گروه جدید")
        clickMenuItem("گروه جدید")
        rule.onNode(hasSetTextAction()).performTextInput("پرکننده")
        settle()
        clickOn("ایجاد")
        settleLong()
        // The filling page opens by itself and shows all three.
        assertShown(people[0])
        clickOn(people[0])
        clickOn(people[1])
        assertShown("2 گفتگو انتخاب شد")
        clickMenuItem("افزودن")
        settleLong()
        assertShown(people[0])
        assertShown(people[1])
        assertGone(people[2])
        clickOn("همه")
        settle()
        people.forEach { assertShown(it) }
    }
}

/** The switch for unread conversations, in every tab, kept like mute. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UnreadFilterTest : AppTest() {
    @Test
    fun switchShowsOnlyUnreadAndIsKept() {
        val unread = "0912000001"
        val read = "0912000002"
        world.seed(unread, unread = true)
        world.seed(read)
        awaitShown(unread)
        awaitShown(read)

        openTabMenu("همه", "گروه جدید")
        clickMenuItem("فقط خوانده‌نشده‌ها")
        closeMenu()
        assertShown(unread)
        assertGone(read)
        // The count of the tab does not change.
        assertShown("1")

        // Kept after the app is opened again.
        recreate()
        assertShown(unread)
        assertGone(read)

        // And it works the other way too.
        openTabMenu("همه", "گروه جدید")
        clickMenuItem("فقط خوانده‌نشده‌ها")
        closeMenu()
        assertShown(unread)
        assertShown(read)
    }

    @Test
    fun searchIsNotFiltered() {
        val unread = "0912000001"
        val read = "0912000002"
        world.seed(unread, unread = true)
        world.seed(read)
        awaitAnyShown(listOf(unread, read))

        openTabMenu("همه", "گروه جدید")
        clickMenuItem("فقط خوانده‌نشده‌ها")
        closeMenu()
        assertGone(read)

        rule.onNodeWithContentDescription("جست‌وجو").performClick()
        settle()
        rule.onNode(hasSetTextAction()).performTextInput(read)
        settleLong()
        assertShown(read)
    }

    @Test
    fun anEmptyUnreadListSaysSoAndHidesAdding() {
        val read = "0912000001"
        world.seed(read)
        awaitShown(read)
        openTabMenu("همه", "گروه جدید")
        clickMenuItem("گروه جدید")
        rule.onNode(hasSetTextAction()).performTextInput("خالی")
        settle()
        clickOn("ایجاد")
        settleLong()
        // The filling page of the new group: add its one conversation, which is read.
        clickOn(read)
        clickMenuItem("افزودن")
        settleLong()
        assertShown(read)

        openTabMenu("خالی", "تغییر نام")
        clickMenuItem("فقط خوانده‌نشده‌ها")
        closeMenu()
        assertShown("پیام خوانده‌نشده‌ای نیست.")
        assertGone(read)
        assertGone("افزودن گفتگو")
    }

    @Test
    fun theArchiveTabHasTheSwitchAlone() {
        world.seed("0912000001")
        awaitShown("0912000001")
        openArchiveMenu("فقط خوانده‌نشده‌ها")
        assertGone("رنگ نوار")
        assertGone("بی‌صدا")
        closeMenu("بایگانی")
    }
}

/** Every group colours the whole top bar, light colours get dark icons, and the choice is kept. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.VANILLA_ICE_CREAM])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GroupBarColourTest : AppTest() {
    @Test
    fun colourIsChosenRememberedCarriedAndPruned() {
        world.seed("0912000001")
        awaitShown("0912000001")
        createGroup("رنگی")
        assertFalse(statusIconsAreLight())

        openTabMenu("رنگی", "تغییر نام")
        clickMenuItem("رنگ نوار")
        assertShown("رنگ نوار گروه")
        rule.onNodeWithContentDescription("نعنایی").performClick()
        settle()
        assertTrue(statusIconsAreLight())

        // Kept after the app is opened again.
        recreate()
        assertTrue(statusIconsAreLight())

        // «همه» and the archive stay blue.
        clickOn("همه")
        settle()
        assertFalse(statusIconsAreLight())
        clickOn("رنگی")
        settle()
        assertTrue(statusIconsAreLight())

        // The main menu has no colour item.
        openTabMenu("همه", "گروه جدید")
        assertGone("رنگ نوار")
        closeMenu()

        // Renaming the group carries the colour.
        renameGroup("رنگی", "تازه")
        assertTrue(statusIconsAreLight())

        // Deleting the group takes the colour away: the name again is blue.
        deleteGroup("تازه")
        createGroup("تازه")
        assertFalse(statusIconsAreLight())
    }
}
