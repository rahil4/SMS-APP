package com.example.smsapp

import android.os.Build
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.click
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeUp
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.rules.ActivityScenarioRule
import org.junit.Assert.assertEquals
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

    /**
     * Best-effort idle: on a loaded runner Espresso's wait can itself fail (AppNotIdleException, or a null
     * check inside it) though the screen is fine. The polling helpers below re-check the semantics against
     * their deadlines, so a failed wait is no reason to fail the test — sleep a little and carry on.
     */
    protected fun idle() {
        try {
            rule.waitForIdle()
        } catch (_: Throwable) {
            Thread.sleep(100)
        }
    }

    protected fun settle() {
        idle()
        Thread.sleep(150)
    }

    protected fun settleLong() {
        idle()
        Thread.sleep(700)
    }

    /**
     * Whether [text] is on screen. Fetching the semantics can itself throw the idle-sync failure on a loaded
     * runner; that is read as "not there yet", and the polling helpers simply try again.
     */
    protected fun shown(text: String): Boolean = runCatching {
        rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }.getOrDefault(false)

    /** Everything with text on the screen, for the message of a failure. */
    protected fun screenTexts(): String = runCatching { screenTextsOrThrow() }.getOrDefault("")

    private fun screenTextsOrThrow(): String = rule.onAllNodesWithText("", substring = true)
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

    /** What the world holds when a failure happens. */
    protected fun worldProbe(): String {
        val seeded = world.rows.size
        val defaultSms = runCatching { android.provider.Telephony.Sms.getDefaultSmsPackage(world.context) }.getOrNull()
        val queried = runCatching {
            world.context.contentResolver
                .query(android.provider.Telephony.Sms.CONTENT_URI, arrayOf("_id"), null, null, null)
                ?.use { it.count }
        }.getOrNull()
        return "seeded=$seeded defaultSms=$defaultSms queried=$queried"
    }

    protected fun awaitMaybe(text: String, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            if (shown(text)) return true
            if (System.currentTimeMillis() > deadline) return false
            Thread.sleep(100)
            idle()
        }
    }

    protected fun awaitShown(text: String, timeoutMs: Long = 6_000) {
        if (!awaitMaybe(text, timeoutMs)) {
            fail("«$text» never came on screen; on screen: ${screenTexts()} ;; ${worldProbe()}")
        }
    }

    protected fun awaitAnyShown(candidates: List<String>, timeoutMs: Long = 6_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            if (candidates.any { shown(it) }) return
            if (System.currentTimeMillis() > deadline) {
                fail("none of $candidates came on screen; on screen: ${screenTexts()} ;; ${worldProbe()}")
            }
            Thread.sleep(100)
            idle()
        }
    }

    protected fun assertShown(text: String) {
        if (!shown(text)) fail("«$text» is not on screen; on screen: ${screenTexts()} ;; ${worldProbe()}")
    }

    protected fun assertGone(text: String) {
        if (shown(text)) fail("«$text» should not be on screen")
    }

    protected fun awaitGone(text: String, timeoutMs: Long = 6_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (shown(text)) {
            if (System.currentTimeMillis() > deadline) {
                fail("«$text» is still on screen; on screen: ${screenTexts()}")
            }
            Thread.sleep(100)
            idle()
        }
    }

    protected fun clickOn(text: String) {
        rule.onNodeWithText(text).performClick()
        settle()
    }

    /** A tab is tapped by its words when it has words, by its icon's name when it wears a picture. */
    protected fun clickTab(name: String) {
        if (rule.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()) {
            clickOn(name)
        } else {
            clickIcon(name)
        }
    }

    /** A tap on a menu item, which may have to be scrolled into the menu first. */
    protected fun clickMenuItem(text: String) {
        // The same words can sit behind the menu as a button, so prefer the one inside a popup or dialog.
        val scoped = rule.onAllNodes((hasAnyAncestor(isPopup()) or hasAnyAncestor(isDialog())) and hasText(text))
        val item = if (scoped.fetchSemanticsNodes().isNotEmpty()) scoped.get(0) else rule.onNodeWithText(text)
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

    /** Keeps a finger down on a tab's words for [holdMs] before lifting it. */
    protected fun hold(tab: String, holdMs: Long) {
        // A swipe that goes nowhere is a finger held still for holdMs. A tab may wear words or only a picture.
        val node = if (rule.onAllNodesWithText(tab).fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithText(tab)
        } else {
            rule.onNodeWithContentDescription(tab)
        }
        node.performTouchInput { swipe(center, center, holdMs) }
        settle()
    }

    /**
     * Runs a menu-opening helper, retrying while the runner is too loaded for Espresso's idle wait inside a
     * click or touch input. Such a throw happens before the click is dispatched, so trying again is safe;
     * a probe that never appears still fails, with the last attempt's diagnostics.
     */
    protected fun retrying(block: () -> Unit) {
        var last: Throwable? = null
        repeat(3) {
            try {
                block()
                return
            } catch (t: Throwable) {
                last = t
                settleLong()
            }
        }
        throw last!!
    }

    /** Opens a group's menu like any tab's: a tap chooses it, a tap on the chosen tab opens its menu. */
    protected fun openGroupMenu(tab: String, probe: String) = retrying { openTabMenuOnce(tab, probe) }

    /** Opens the menu of a tab: the first tap may only select the tab, the second opens its menu. */
    protected fun openTabMenu(tab: String, probe: String) = retrying { openTabMenuOnce(tab, probe) }

    private fun openTabMenuOnce(tab: String, probe: String) {
        clickTab(tab)
        if (!awaitMaybe(probe, 800)) {
            clickTab(tab)
            if (!awaitMaybe(probe, 2_500)) {
                fail("the menu of «$tab» did not open («$probe» missing); on screen: ${screenTexts()} ;; ${worldProbe()}")
            }
        }
        // The words of the probe can also come from a menu left open by an earlier step, on another tab.
        if (!tabIsSelected(tab)) {
            fail("«$probe» is on screen but «$tab» is not the chosen tab; on screen: ${screenTexts()}")
        }
    }

    protected fun tabIsSelected(name: String): Boolean = runCatching {
        (rule.onAllNodes(hasText(name)).fetchSemanticsNodes() +
            rule.onAllNodesWithContentDescription(name).fetchSemanticsNodes())
            .any { node ->
                (SemanticsProperties.Selected in node.config) && node.config[SemanticsProperties.Selected] == true
            }
    }.getOrDefault(false)

    protected fun openArchiveMenu(probe: String) = retrying { openArchiveMenuOnce(probe) }

    private fun openArchiveMenuOnce(probe: String) {
        rule.onNodeWithContentDescription("بایگانی").performClick()
        settle()
        if (!awaitMaybe(probe, 800)) {
            rule.onNodeWithContentDescription("بایگانی").performClick()
            settle()
            if (!awaitMaybe(probe, 2_500)) {
                fail("the archive menu did not open («$probe» missing); on screen: ${screenTexts()} ;; ${worldProbe()}")
            }
        }
        val isSelected = rule.onAllNodesWithContentDescription("بایگانی").fetchSemanticsNodes().any { node ->
            (SemanticsProperties.Selected in node.config) && node.config[SemanticsProperties.Selected] == true
        }
        if (!isSelected) {
            fail("«$probe» is on screen but the archive is not the chosen tab; on screen: ${screenTexts()}")
        }
    }

    /**
     * Closes an open menu: first a tap on the title, which is outside the menu, then the back key. A menu that stays open would
     * hand its items to the next step, so this fails instead of walking away from it.
     */
    protected fun closeMenu(title: String = "پیامک", probe: String? = null) = retrying { closeMenuOnce(title, probe) }

    private fun closeMenuOnce(title: String = "پیامک", probe: String? = null) {
        if (probe == null || !shown(probe)) return
        // The bar wears no title to tap any more; a tap in the far corner of the main window, outside
        // the menu, dismisses it. The popup is a second semantics root, so tap the largest one.
        val roots = rule.onAllNodes(isRoot()).fetchSemanticsNodes()
        val mainIndex = roots.indices.maxByOrNull { roots[it].boundsInRoot.width * roots[it].boundsInRoot.height } ?: 0
        rule.onAllNodes(isRoot()).get(mainIndex).performTouchInput { click(Offset(24f, 24f)) }
        settle()
        if (!shown(probe)) return
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
        if (!shown(probe)) return
        // Neither a tap outside nor the back key reaches the menu here; a fresh activity has no menus at all.
        recreate()
        if (shown(probe)) {
            fail("the menu did not close («$probe» still on screen); on screen: ${screenTexts()}")
        }
    }

    /** The close button of the add-to-group screen is an icon, so it has no text. */
    /** Whether an icon is on screen, reading an idle-sync failure while fetching as "not yet". */
    protected fun shownIcon(description: String): Boolean = runCatching {
        rule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
    }.getOrDefault(false)

    protected fun awaitIconShown(description: String, timeoutMs: Long = 6_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            if (shownIcon(description)) return
            if (System.currentTimeMillis() > deadline) {
                fail("icon «$description» never came on screen; on screen: ${screenTexts()} ;; ${worldProbe()}")
            }
            Thread.sleep(100)
            idle()
        }
    }

    protected fun clickIcon(description: String) {
        rule.onNodeWithContentDescription(description).performClick()
        settle()
    }

    /** Waits until an icon leaves the screen — the main tab hides with the bar while a thread is open. */
    protected fun awaitIconGone(description: String, timeoutMs: Long = 6_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (shownIcon(description)) {
            if (System.currentTimeMillis() > deadline) {
                fail("icon «$description» never left the screen; on screen: ${screenTexts()} ;; ${worldProbe()}")
            }
            Thread.sleep(100)
            idle()
        }
    }

    /** The address of a conversation row that is on screen right now. */
    protected fun visibleAddress(): String {
        val found = Regex("0912\\d+").find(screenTexts())
        return requireNotNull(found) { "no conversation row on screen; on screen: ${screenTexts()}" }.value
    }

    /** Adds the given conversations to an existing group through the add-to-group screen. */
    protected fun fillGroup(name: String, addresses: List<String>) {
        openTabMenu(name, "افزودن گفتگو")
        clickMenuItem("افزودن گفتگو")
        awaitIconShown("بستن افزودن گفتگو")
        val wanted = addresses.toMutableList()
        // Only the rows that are on screen can be tapped, so take them from the screen as they come.
        while (wanted.isNotEmpty()) {
            val onScreen = Regex("0912\\d+").findAll(screenTexts()).map { it.value }.toSet()
            val next = wanted.firstOrNull { it in onScreen } ?: break
            rule.onNodeWithText(next).performTouchInput { click(center) }
            settle()
            wanted.remove(next)
        }
        clickOn("افزودن")
        settleLong()
        drainToasts()
    }

    protected fun swipeList(times: Int = 1) {
        repeat(times) {
            // The tab row also scrolls, so the list cannot be found by its scroll action alone; the middle of the screen is the list.
            // A confirmation toast is a root of its own, so the app's root is the first one, not the only one.
            rule.onAllNodes(isRoot()).get(0).performTouchInput { swipeUp() }
            settle()
        }
        settleLong()
    }

    /** The confirmation toast is a window of its own; wait until it is gone. */
    protected fun drainToasts() {
        val deadline = System.currentTimeMillis() + 3_000
        while (rule.onAllNodes(isRoot()).fetchSemanticsNodes().size > 1) {
            if (System.currentTimeMillis() > deadline) return
            Thread.sleep(100)
            idle()
        }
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

    /** Brings a palette swatch into view and chooses it, remembering where it ended up. */
    protected fun chooseSwatch(colorName: String) {
        val swatch = rule.onNodeWithContentDescription(colorName)
        swatch.performScrollTo()
        val node = rule.onAllNodesWithContentDescription(colorName).fetchSemanticsNodes().firstOrNull()
        swatchTrace = "bounds=${node?.boundsInRoot} dialogAfter=${shown("رنگ نوار گروه")}"
        swatch.performClick()
        settle()
        swatchTrace += " -> dialogAfterClick=${shown("رنگ نوار گروه")}"
    }

    private var swatchTrace = ""

    protected fun awaitStatusIcons(light: Boolean, timeoutMs: Long = 4_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (statusIconsAreLight() != light) {
            if (System.currentTimeMillis() > deadline) {
                fail(
                    "status icons should be ${if (light) "light" else "dark"}" +
                        " ;; flagRoundtrip=${flagRoundtrip()}" +
                        " ;; groupColors=${storedGroupColors()}" +
                        " ;; selectedTabs=${selectedTabNames()}" +
                        " ;; on screen: ${screenTexts()}"
                )
            }
            Thread.sleep(100)
            idle()
        }
    }

    /** Whether the window flag can be set and read back at all under this test environment. */
    private fun flagRoundtrip(): String = rule.runOnIdle {
        val controller = WindowCompat.getInsetsController(rule.activity.window, rule.activity.window.decorView)
        val before = controller.isAppearanceLightStatusBars
        controller.isAppearanceLightStatusBars = true
        val readsBack = controller.isAppearanceLightStatusBars
        controller.isAppearanceLightStatusBars = before
        "before=$before readsBack=$readsBack"
    }

    private fun storedGroupColors(): String = runCatching {
        ConversationGroupsRepository.load(rule.activity).colors.entries
            .joinToString(",") { (name, argb) -> "$name=0x${Integer.toHexString(argb)}" }
    }.getOrDefault("unreadable")

    protected fun awaitGroupColor(name: String, timeoutMs: Long = 4_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (name !in storedGroupColors()) {
            if (System.currentTimeMillis() > deadline) {
                fail(
                    "no colour saved for «$name»; colours=${storedGroupColors()}" +
                        " ;; swatch=$swatchTrace ;; on screen: ${screenTexts()}"
                )
            }
            Thread.sleep(100)
            idle()
        }
    }

    private fun selectedTabNames(): String = listOf("همه", "سه", "دو").filter { tabIsSelected(it) }.joinToString(",")

    protected fun createGroup(name: String) {
        openTabMenu("همه", "گروه جدید")
        clickMenuItem("گروه جدید")
        rule.onNodeWithText("نام گروه").performTextInput(name)
        settle()
        clickOn("ایجاد")
        awaitIconShown("بستن افزودن گفتگو")
        clickIcon("بستن افزودن گفتگو")
    }

    /** Opens the row's menu and picks a group (the radio list of «گروه گفتگو» or «افزودن به گروه»). */
    protected fun longPressRowPickGroup(address: String, group: String) {
        longPress(address)
        clickMenuItem("گروه گفتگو")
        chooseGroupInDialog(group)
        settleLong()
    }

    protected fun chooseGroupInDialog(group: String) {
        val entry = rule.onAllNodes(hasAnyAncestor(isDialog()) and hasText(group))
        if (entry.fetchSemanticsNodes().isEmpty()) {
            fail("«$group» not in the dialog; on screen: ${screenTexts()}")
        }
        entry.get(0).performClick()
    }

    protected fun addresses(count: Int): List<String> = (1..count).map { "09120000${"%02d".format(it)}" }

    protected fun seedAll(addresses: List<String>, unread: Boolean = false, incoming: Boolean = true) {
        addresses.forEach { world.seed(it, "پیام $it", unread = unread, incoming = incoming) }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListPositionTest : AppTest() {
    private val people = addresses(12).also { seedAll(it) }

    @Test
    fun listReturnsToWhereItWas() {
        settleLong()
        swipeList()
        val scrolled = screenTexts()
        val openOn = visibleAddress()
        clickOn(openOn)
        awaitIconGone("همه")
        goBack()
        settleLong()
        assertEquals(scrolled, screenTexts())
    }

    @Test
    fun everyTabRemembersItsOwnPlace() {
        settleLong()
        createGroup("دو")
        fillGroup("دو", people)
        clickTab("همه")
        settleLong()
        swipeList()
        val mainPlace = screenTexts()
        clickTab("دو")
        settleLong()
        swipeList()
        val groupPlace = screenTexts()
        clickTab("همه")
        settleLong()
        assertEquals(mainPlace, screenTexts())
        clickTab("دو")
        settleLong()
        assertEquals(groupPlace, screenTexts())
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MultiMoveTest : AppTest() {
    private val people = addresses(3).also { seedAll(it) }

    private fun addGroup(name: String) {
        createGroup(name)
    }

    @Test
    fun selectionMovesSeveralIntoAGroupAtOnce() {
        createGroup("یک")
        createGroup("دو")
        clickTab("همه")
        settleLong()
        assertShown(people[1])
        longPress(people[1])
        clickMenuItem("انتخاب گفتگو برای عملیات گروهی")
        // The long-pressed row is already chosen; tap the other two, not it again.
        listOf(people[0], people[2]).forEach { address ->
            rule.onNodeWithText(address).performClick()
            settle()
        }
        clickOn("انتقال به گروه")
        awaitShown("گروه ۳ گفتگو")
        chooseGroupInDialog("یک")
        settleLong()
        drainToasts()
        clickTab("یک")
        settleLong()
        people.forEach { address -> assertShown(address) }
        fillGroup("دو", people)
        people.forEach { assertShown(it) }
    }

    @Test
    fun movingOutOfAGroupAndOutOfTheArchive() {
        addGroup("یک")
        addGroup("دو")
        fillGroup("یک", people)
        longPress(people[0])
        clickMenuItem("گروه گفتگو")
        chooseGroupInDialog("دو")
        settleLong()
        drainToasts()
        assertGone(people[0])
        clickTab("دو")
        settleLong()
        assertShown(people[0])
        // It sits only in «دو» now, so it is archived from there.
        longPress(people[0])
        clickMenuItem("بایگانی گفتگو")
        settleLong()
        assertGone(people[0])
        clickIcon("بایگانی")
        settleLong()
        assertShown(people[0])
        longPress(people[0])
        clickMenuItem("گروه گفتگو")
        chooseGroupInDialog("یک")
        settleLong()
        drainToasts()
        assertGone(people[0])
        clickTab("یک")
        settleLong()
        assertShown(people[0])
        clickIcon("بایگانی")
        settleLong()
        assertGone(people[0])
    }

    @Test
    fun addToGroupScreenAddsSeveralAtOnce() {
        createGroup("یک")
        fillGroup("یک", people)
        people.forEach { assertShown(it) }
        // Placed in the group, they have left the main tab: only the unplaced live there.
        clickTab("همه")
        settleLong()
        people.forEach { assertGone(it) }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UnreadFilterTest : AppTest() {
    private val unread = "0912000001"
    private val read = "0912000002"
    private val archiveAddress = "0912000005"

    init {
        seedAll(listOf(unread), unread = true)
        seedAll(listOf(read), unread = false)
        seedAll(listOf(archiveAddress), unread = false)
    }

    @Test
    fun switchShowsOnlyUnreadAndIsKept() {
        settleLong()
        assertShown(unread)
        assertShown(read)
        openTabMenu("همه", "فقط خوانده‌نشده‌ها")
        clickMenuItem("فقط خوانده‌نشده‌ها")
        awaitShown(unread)
        assertGone(read)
        closeMenu("پیامک", "فقط خوانده‌نشده‌ها")
        // Another tab and back: the switch kept its place.
        openArchiveMenu("فقط خوانده‌نشده‌ها")
        closeMenu("بایگانی", "فقط خوانده‌نشده‌ها")
        openTabMenu("همه", "فقط خوانده‌نشده‌ها")
        awaitShown(unread)
        assertGone(read)
        clickMenuItem("فقط خوانده‌نشده‌ها")
        awaitShown(read)
        assertShown(unread)
    }

    @Test
    fun searchIsNotFiltered() {
        settleLong()
        openTabMenu("همه", "فقط خوانده‌نشده‌ها")
        clickMenuItem("فقط خوانده‌نشده‌ها")
        clickIcon("جست‌وجو")
        settle()
        rule.onNode(hasSetTextAction()).performTextInput("پیام")
        settle()
        assertShown(unread)
        assertShown(read)
    }

    @Test
    fun anEmptyUnreadListSaysSoAndHidesAdding() {
        settleLong()
        // Reading the last unread conversation empties the filtered list.
        clickOn(unread)
        awaitIconGone("همه")
        goBack()
        settleLong()
        openTabMenu("همه", "فقط خوانده‌نشده‌ها")
        clickMenuItem("فقط خوانده‌نشده‌ها")
        awaitShown("پیام خوانده‌نشده‌ای نیست.")
        assertGone("افزودن گفتگو")
        assertGone(read)
    }

    @Test
    fun archiveHasItsOwnSwitchAndKeepsItsNumber() {
        settleLong()
        longPress(archiveAddress)
        clickMenuItem("بایگانی گفتگو")
        settleLong()
        openArchiveMenu("فقط خوانده‌نشده‌ها")
        clickMenuItem("فقط خوانده‌نشده‌ها")
        awaitShown("پیام خوانده‌نشده‌ای نیست.")
        assertGone(archiveAddress)
        closeMenu("بایگانی", "فقط خوانده‌نشده‌ها")
        openArchiveMenu("فقط خوانده‌نشده‌ها")
        clickMenuItem("فقط خوانده‌نشده‌ها")
        settleLong()
        assertShown(archiveAddress)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GroupBarColourTest : AppTest() {

    init {
        seedAll(listOf("0912000001"))
    }

    @Test
    fun colourIsChosenRememberedCarriedAndPruned() {
        settleLong()
        createGroup("یک")
        openGroupMenu("یک", "رنگ نوار")
        clickMenuItem("رنگ نوار")
        awaitShown("رنگ نوار گروه")
        chooseSwatch("زرشکی")
        settleLong()
        awaitGroupColor("یک")
        awaitStatusIcons(false)
        closeMenu("پیامک", "رنگ نوار")
        recreate()
        settleLong()
        openGroupMenu("یک", "رنگ نوار")
        closeMenu("پیامک", "رنگ نوار")
        awaitStatusIcons(false)
        createGroup("دو")
        openGroupMenu("یک", "تغییر نام")
        clickMenuItem("تغییر نام")
        awaitShown("تغییر نام گروه")
        val nameField = rule.onAllNodes(hasAnyAncestor(isDialog()) and hasSetTextAction())
        if (nameField.fetchSemanticsNodes().isEmpty()) fail("no name field in the rename dialog; on screen: ${screenTexts()}")
        nameField.get(0).performTextClearance()
        nameField.get(0).performTextInput("سه")
        clickOn("ذخیره")
        settleLong()
        openGroupMenu("سه", "رنگ نوار")
        closeMenu("پیامک", "رنگ نوار")
        awaitStatusIcons(false)
        openGroupMenu("دو", "رنگ نوار")
        clickMenuItem("رنگ نوار")
        awaitShown("رنگ نوار گروه")
        chooseSwatch("نعنایی")
        settleLong()
        awaitGroupColor("دو")
        awaitStatusIcons(true)
        closeMenu("پیامک", "رنگ نوار")
        openGroupMenu("دو", "حذف گروه")
        clickMenuItem("حذف گروه")
        settle()
        clickOn("حذف گروه")
        settleLong()
        openGroupMenu("سه", "رنگ نوار")
        clickMenuItem("رنگ نوار")
        awaitShown("رنگ نوار گروه")
        chooseSwatch("نعنایی")
        settleLong()
        awaitGroupColor("سه")
        awaitStatusIcons(true)
        assertFalse(shown("زرشکی"))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GroupTapMenuTest : AppTest() {

    init {
        seedAll(listOf("0912000001"))
    }

    @Test
    fun tappingTheChosenGroupOpensItsMenuAtOnce() {
        settleLong()
        createGroup("یک")
        // Creating the group leaves it chosen; one more tap on it opens its menu, with no hold.
        clickTab("یک")
        awaitShown("رنگ نوار")
        if (!tabIsSelected("یک")) fail("the group's menu is open but the group is not chosen; on screen: ${screenTexts()}")
        closeMenu("پیامک", "رنگ نوار")
    }

    @Test
    fun theFirstTapChoosesTheGroupAndOnlyTheSecondOpensItsMenu() {
        settleLong()
        createGroup("یک")
        clickTab("همه")
        if (tabIsSelected("یک")) fail("the group is chosen after all; on screen: ${screenTexts()}")
        clickTab("یک")
        settleLong()
        if (shown("رنگ نوار")) {
            fail("a tap on an unchosen group opened its menu; on screen: ${screenTexts()}")
        }
        if (!tabIsSelected("یک")) fail("the first tap did not choose the group; on screen: ${screenTexts()}")
        clickTab("یک")
        awaitShown("رنگ نوار")
        closeMenu("پیامک", "رنگ نوار")
    }
}

/** The main tab lost its words and wears a tray now; it must still be findable and still say its name. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainTabIconTest : AppTest() {
    @Test
    fun theMainTabWearsAnIconAndKeepsItsName() {
        settle()
        if (shown("همه")) fail("the main tab still shows its words; on screen: ${screenTexts()}")
        if (rule.onAllNodesWithContentDescription("همه").fetchSemanticsNodes().isEmpty()) {
            fail("the main tab's icon is missing; on screen: ${screenTexts()}")
        }
        if (!tabIsSelected("همه")) fail("the main tab is not the chosen one; on screen: ${screenTexts()}")
    }
}
