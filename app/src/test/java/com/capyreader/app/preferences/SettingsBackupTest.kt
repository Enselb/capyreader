package com.capyreader.app.preferences

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SettingsBackupTest {
    private val context = RuntimeEnvironment.getApplication()

    private fun preferences(name: String) = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `round trips every preference type`() {
        val source = preferences("source").apply {
            edit()
                .putBoolean("article_display_image_on_start", true)
                .putInt("an_int", 3)
                .putLong("a_long", 1_700_000_000_000L)
                .putFloat("a_float", 1.5f)
                .putString("theme_mode", "DARK")
                .putStringSet("a_set", setOf("b", "a"))
                .commit()
        }
        val target = preferences("target")

        val restored = SettingsBackup.restore(SettingsBackup.export(source), target)

        assertEquals(6, restored)
        assertEquals(source.all, target.all)
    }

    @Test
    fun `leaves out the account`() {
        val source = preferences("account_source").apply {
            edit()
                .putString("account_id", "abc")
                .putString("article_filter", "{}")
                .putString("theme_mode", "DARK")
                .commit()
        }
        val target = preferences("account_target").apply {
            edit().putString("account_id", "current").commit()
        }

        SettingsBackup.restore(SettingsBackup.export(source), target)

        assertEquals("current", target.getString("account_id", null))
        assertFalse(target.contains("article_filter"))
        assertEquals("DARK", target.getString("theme_mode", null))
    }

    @Test
    fun `leaves out API keys`() {
        val source = preferences("keys_source").apply {
            edit()
                .apply { SummaryProvider.entries.forEach { putString(it.apiKeyPreference, "secret") } }
                .putString("ai_summary_length", "LONG")
                .commit()
        }

        val backup = SettingsBackup.export(source)

        assertFalse(backup.contains("secret"))
        assertEquals(1, SettingsBackup.restore(backup, preferences("keys_target")))
    }

    @Test
    fun `rejects files that are not a settings backup`() {
        assertThrows(SettingsBackup.InvalidBackupError::class.java) {
            SettingsBackup.decode("""{"preferences": {}}""")
        }
        assertThrows(SettingsBackup.InvalidBackupError::class.java) {
            SettingsBackup.decode("<opml/>")
        }
    }
}
