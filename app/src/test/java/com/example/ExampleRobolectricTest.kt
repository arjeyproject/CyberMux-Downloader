package com.example

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ExampleRobolectricTest {

    @Test
    fun `english and persian localization resources resolve accurately`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val enConfig = Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale.ENGLISH)
        }
        val enContext = baseContext.createConfigurationContext(enConfig)
        assertEquals("CyberMux", enContext.getString(R.string.app_name))
        assertEquals("Subscribe & Unlock", enContext.getString(R.string.onboarding_cta_subscribe))

        val faConfig = Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("fa"))
        }
        val faContext = baseContext.createConfigurationContext(faConfig)
        assertEquals("CyberMux", faContext.getString(R.string.app_name))
        assertEquals("سابسکرایب و باز کردن قفل", faContext.getString(R.string.onboarding_cta_subscribe))
    }
}
