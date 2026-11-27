package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.LocaleHelper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read localized app name from context`() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val enCtx = LocaleHelper.createLocalizedContext(base, "en")
        val bnCtx = LocaleHelper.createLocalizedContext(base, "bn")
        assertEquals("Amar Hisab", enCtx.getString(R.string.app_name))
        assertEquals("আমার হিসাব", bnCtx.getString(R.string.app_name))
    }
}
