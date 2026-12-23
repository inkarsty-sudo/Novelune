package com.novelune.data.ai

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class AiSettingsStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test fun providerIsRemembered() {
        assertEquals(AiSettingsStore.DEFAULT_ENDPOINT, AiSettingsStore(context).endpoint)
        AiSettingsStore(context).saveProvider(" https://example.org/v1 ", "m1")
        assertEquals("https://example.org/v1", AiSettingsStore(context).endpoint)
        assertEquals("m1", AiSettingsStore(context).model)
    }

    /** The test JVM has no Android Keystore, which is exactly the "can't encrypt" case. */
    @Test fun keyIsNeverStoredWhenItCannotBeEncrypted() {
        val store = AiSettingsStore(context)
        assertFalse(store.saveKey("sk-secret"))
        assertNull(store.loadKey())
        val stored = context.getSharedPreferences("ai_settings", Context.MODE_PRIVATE).all
        assertFalse(stored.toString().contains("sk-secret"))
    }
}
