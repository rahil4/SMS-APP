package com.example.smsapp

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A conversation row reads from the left whatever the title's script: the avatar at the left
 * edge, the title or number beside it, and the date kept at the right edge.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RowLayoutTest : AppTest() {
    init {
        world.seed("علی رضایی", "سلام")
        world.seed("BankMelli", "hello")
    }

    @Test
    fun titlesSitBesideTheAvatarWhateverTheirScript() {
        settleLong()
        val rootWidth = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
        for (title in listOf("علی رضایی", "BankMelli")) {
            val node = rule.onNodeWithText(title).fetchSemanticsNode()
            if (node == null) {
                fail("«$title» never came on screen; on screen: ${screenTexts()} ;; ${worldProbe()}")
            }
            val bounds = node!!.boundsInRoot
            assertTrue("«$title» should sit at the left, beside the avatar", bounds.left < rootWidth * 0.4f)
        }
    }
}
