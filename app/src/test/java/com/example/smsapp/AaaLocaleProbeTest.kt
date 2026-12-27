package com.example.smsapp

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** Temporary probe: how do string resources actually resolve under Robolectric? */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AaaLocaleProbeTest : AppTest() {

    init {
        seedAll(listOf("0912000001"))
    }

    @Test
    fun probeLocaleResolution() {
        val app: Context = ApplicationProvider.getApplicationContext()
        val plain = runCatching { app.getString(R.string.settings) }.getOrElse { "ERR $it" }
        val faCtx = LanguageSettings.localizedContext(app, LanguageSettings.Persian)
        val fa = runCatching { faCtx.getString(R.string.settings) }.getOrElse { "ERR $it" }
        val enCtx = LanguageSettings.localizedContext(app, LanguageSettings.English)
        val en = runCatching { enCtx.getString(R.string.settings) }.getOrElse { "ERR $it" }
        val devLoc = Locale.getDefault().toString()
        val appConfLoc = runCatching { app.resources.configuration.locales.toString() }.getOrElse { "ERR $it" }
        val faConfLoc = runCatching { faCtx.resources.configuration.locales.toString() }.getOrElse { "ERR $it" }
        settle()
        fail(
            "PROBE plain=[$plain] fa=[$fa] en=[$en] dev=$devLoc appConf=$appConfLoc faConf=$faConfLoc " +
                "code=${LanguageSettings.code} onScreen=${screenTexts()}",
        )
    }
}
