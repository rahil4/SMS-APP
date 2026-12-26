package com.example.smsapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Which default category a conversation belongs to by what it is: the bank by its words and its sender,
 * the systems by a sender that is no person, a chat when the two sides have both sent. That still says
 * what a sender is, but it no longer sorts anything: only the user's own word — a group of one's own,
 * a default category by hand, or nowhere — puts a conversation anywhere, and the rest stay alone in
 * the main tab, while the placed sit only where they were placed.
 */
class CategoryRulesTest {

    private fun conversation(
        address: String = "09121112222",
        lastMessage: String = "سلام",
        displayName: String? = null,
        hasOutgoing: Boolean = false,
        hasIncoming: Boolean = true,
        hasBankText: Boolean = false,
        hasSystemText: Boolean = false,
        isArchived: Boolean = false,
    ) = Conversation(
        address = address,
        displayName = displayName,
        lastMessage = lastMessage,
        date = 0,
        messageId = 1,
        isArchived = isArchived,
        hasOutgoing = hasOutgoing,
        hasIncoming = hasIncoming,
        hasBankText = hasBankText,
        hasSystemText = hasSystemText,
    )

    private fun groups(
        names: List<String> = emptyList(),
        groupOf: Map<String, String> = emptyMap(),
        spamKeys: Set<String> = emptySet(),
    ) = ConversationGroups(
        names = names,
        groupOf = groupOf,
        mutedNames = emptySet(),
        colors = emptyMap(),
        unreadOnlyTabs = emptySet(),
        spamKeys = spamKeys,
    )

    @Test
    fun aQuietPersonalThreadIsInNoCategory() {
        assertNull(autoTabOf(conversation()))
        assertEquals(setOf(InboxTab.Main), groups().tabsOf(conversation()))
    }

    @Test
    fun aThreadBothSidesWroteInIsAChatByWhatItIsButLandsOnlyInTheMainTab() {
        val chat = conversation(hasOutgoing = true)
        // By what it is, it is still a chat...
        assertEquals(InboxTab.Chat, autoTabOf(chat))
        // ...but nothing is sorted by that any more: unplaced, it sits in the main tab alone.
        assertEquals(setOf(InboxTab.Main), groups().tabsOf(chat))
        assertNull(groups().placeOf(chat))
    }

    @Test
    fun nothingIsSortedBySuggestionAnymore() {
        assertEquals(setOf(InboxTab.Main), groups().tabsOf(conversation(hasBankText = true)))
        assertEquals(setOf(InboxTab.Main), groups().tabsOf(conversation(address = "ShopInfo")))
        assertNull(groups().placeOf(conversation(hasBankText = true)))
    }

    @Test
    fun aContactWrittenToIsAChatEvenWithoutAnAnswerYet() {
        assertEquals(InboxTab.Chat, autoTabOf(conversation(displayName = "علی", hasOutgoing = true, hasIncoming = false)))
        // A stranger written to once, who never wrote back, is not a chat yet.
        assertNull(autoTabOf(conversation(hasOutgoing = true, hasIncoming = false)))
    }

    @Test
    fun bankWordsAndBankSendersAreTheBank() {
        assertEquals(InboxTab.Bank, autoTabOf(conversation(lastMessage = "تراکنش خرید انجام شد. موجودی: ۵۰۰")))
        assertEquals(InboxTab.Bank, autoTabOf(conversation(address = "BankMelli", lastMessage = "اطلاعیه")))
        assertEquals(InboxTab.Bank, autoTabOf(conversation(hasBankText = true, lastMessage = "با تشکر")))
        // A bank stays the bank even when the two sides have both written.
        assertEquals(InboxTab.Bank, autoTabOf(conversation(address = "BankMelli", hasOutgoing = true)))
    }

    @Test
    fun namedSendersAndServiceCodesAreSystems() {
        assertEquals(InboxTab.Systems, autoTabOf(conversation(address = "ShopInfo", lastMessage = "سلام")))
        assertEquals(InboxTab.Systems, autoTabOf(conversation(address = "3000505", lastMessage = "سلام")))
        assertEquals(InboxTab.Systems, autoTabOf(conversation(address = "02122334455", lastMessage = "سلام")))
        // A service the two sides have both written with is still a system, not a chat.
        assertEquals(InboxTab.Systems, autoTabOf(conversation(address = "SupportIR", hasOutgoing = true)))
    }

    @Test
    fun aCodeFromSomewhereElseIsASystemNotTheBank() {
        assertEquals(InboxTab.Systems, autoTabOf(conversation(lastMessage = "کد تأیید شما: ۴۵۶۷")))
        assertEquals(InboxTab.Systems, autoTabOf(conversation(hasSystemText = true, lastMessage = "سلام")))
    }

    @Test
    fun onesOwnGroupWinsOverTheCategory() {
        val bankThread = conversation(address = "1000456", lastMessage = "تراکنش انجام شد")
        val groups = groups(
            names = listOf("خانواده"),
            groupOf = mapOf(conversationKey(bankThread.address) to "خانواده"),
        )
        assertEquals(setOf(InboxTab.Group("خانواده")), groups.tabsOf(bankThread))
        assertEquals("خانواده", groups.placeOf(bankThread))
    }

    @Test
    fun anArchivedThreadIsOnlyInTheArchive() {
        val archived = conversation(hasOutgoing = true, isArchived = true)
        assertEquals(setOf(InboxTab.Archive), groups().tabsOf(archived))
        assertEquals("بایگانی", groups().placeOf(archived))
    }

    @Test
    fun anUnplacedThreadStaysInTheMainTab() {
        // Even a bank by its words sits in the main tab until the user puts it somewhere.
        assertTrue(setOf(InboxTab.Main) == groups().tabsOf(conversation()))
        assertTrue(setOf(InboxTab.Main) == groups().tabsOf(conversation(hasBankText = true)))
    }

    @Test
    fun aSpammedThreadLeavesEveryTabForTheSpamScreen() {
        val thread = conversation(address = "1000456")
        val spammed = groups(spamKeys = setOf(thread.key))
        // In no tab of the bar — only the spam screen itself, like the trash.
        assertEquals(setOf(InboxTab.Spam), spammed.tabsOf(thread))
        assertTrue(spammed.isSpam(thread))
        assertEquals("اسپم", spammed.placeOf(thread))
    }

    @Test
    fun spamWinsOverTheArchiveAndAGroup() {
        val thread = conversation(address = "1000456", isArchived = true)
        val key = conversationKey(thread.address)
        val spammed = groups(
            names = listOf("دو"),
            groupOf = mapOf(key to "دو"),
            spamKeys = setOf(thread.key),
        )
        assertEquals(setOf(InboxTab.Spam), spammed.tabsOf(thread))
    }

    @Test
    fun anAssignedDefaultWinsOverTheSuggestedOne() {
        val bankThread = conversation(address = "1000456", hasBankText = true)
        val key = conversationKey(bankThread.address)
        val asChat = groups(groupOf = mapOf(key to InboxTab.id(InboxTab.Chat)))
        // Placed by hand, it sits only in the chat tab — the main tab is for the unplaced.
        assertEquals(setOf(InboxTab.Chat), asChat.tabsOf(bankThread))
        assertEquals("چت", asChat.placeOf(bankThread))
        // And the user's word can keep it out of every category, whatever its messages suggest.
        val nowhere = groups(groupOf = mapOf(key to InboxTab.NONE_ID))
        assertEquals(setOf(InboxTab.Main), nowhere.tabsOf(bankThread))
        assertNull(nowhere.placeOf(bankThread))
    }
}
