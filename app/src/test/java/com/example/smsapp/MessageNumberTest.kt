package com.example.smsapp

import android.content.Intent
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowToast

/** What the detector finds in a message, without a screen. */
class NumberDetectionTest {
    @Test
    fun aPersianDigitPhoneIsFoundAndDialable() {
        val hits = detectNumbers("با شمارهٔ۰۹۱۲۱۲۳۴۵۶۷ تماس بگیرید")
        assertEquals(1, hits.size)
        val phone = hits[0].number
        assertEquals(DetectedNumber.Kind.Phone, phone.kind)
        assertEquals("۰۹۱۲۱۲۳۴۵۶۷", phone.raw)
        assertEquals("09121234567", phone.digits)
    }

    @Test
    fun anInternationalPhoneIsFound() {
        val hits = detectNumbers("زنگ بزن به +989121234567 لطفاً")
        assertEquals(1, hits.size)
        assertEquals(DetectedNumber.Kind.Phone, hits[0].number.kind)
        assertEquals("989121234567", hits[0].number.digits)
    }

    @Test
    fun aSpacedCardIsFoundWithItsDigitsTogether() {
        val hits = detectNumbers("کارت 6037 9912 3456 7893 را واریز کنید")
        assertEquals(1, hits.size)
        val card = hits[0].number
        assertEquals(DetectedNumber.Kind.Card, card.kind)
        assertEquals("6037 9912 3456 7893", card.raw)
        assertEquals("6037991234567893", card.digits)
    }

    @Test
    fun sixteenDigitsThatFailLuhnAreNoCardAndNoPhone() {
        // 6037991234567891 has the wrong check digit; the phone patterns stay outside the run.
        val hits = detectNumbers("شماره 6037991234567891 نادرست است")
        if (hits.isNotEmpty()) fail("expected nothing, got ${hits.map { it.number }}")
    }

    @Test
    fun aCardDoesNotAlsoReadAsPhones() {
        val hits = detectNumbers("6037991234567893")
        assertEquals(1, hits.size)
        assertEquals(DetectedNumber.Kind.Card, hits[0].number.kind)
    }

    @Test
    fun ordinaryTextHasNoNumbers() {
        if (detectNumbers("سلام دنیا، فردا می‌بینمت.").isNotEmpty()) fail("ordinary text should yield nothing")
    }
}

/** The two actions on screen: a card copies at once, a phone offers the call and the copy. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MessageNumberUiTest : AppTest() {
    private val cardAddress = addresses(1).first().also { world.seed(it, "6037 9912 3456 7893") }
    private val phoneAddress = addresses(2).last().also { world.seed(it, "09121234567") }

    @Test
    fun tappingACardNumberCopiesIt() {
        settle()
        clickOn(cardAddress)
        rule.onNodeWithText("6037 9912 3456 7893").performClick()
        settle()
        val toast = ShadowToast.getTextOfLatestToast()
        if (toast != "شماره کارت کپی شد.") {
            fail("card copy toast was «$toast»; on screen: ${screenTexts()}")
        }
        goBack()
    }

    @Test
    fun tappingAPhoneNumberOffersCallingAndCopying() {
        settle()
        clickOn(phoneAddress)
        rule.onNodeWithText("09121234567").performClick()
        settle()
        assertShown("تماس")
        assertShown("کپی")
        // The copy lands on the clipboard, announced by its toast.
        rule.onNodeWithText("کپی").performClick()
        settle()
        val copied = ShadowToast.getTextOfLatestToast()
        if (copied != "شماره تلفن کپی شد.") {
            fail("phone copy toast was «$copied»; on screen: ${screenTexts()}")
        }
        // And the call reaches the dialler with the number in place.
        rule.onNodeWithText("09121234567").performClick()
        settle()
        rule.onNodeWithText("تماس").performClick()
        settle()
        val started = shadowOf(rule.activity).nextStartedActivity
        if (started?.action != Intent.ACTION_DIAL || started.data?.toString() != "tel:09121234567") {
            fail("dial intent was $started; on screen: ${screenTexts()}")
        }
        goBack()
    }
}
