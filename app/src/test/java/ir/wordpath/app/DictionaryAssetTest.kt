package ir.wordpath.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.sql.DriverManager

/**
 * Validates the bundled dictionary at build time. These tests are JVM-only and
 * use the same SQLite file that ships in the APK; they do not need an emulator.
 */
class DictionaryAssetTest {

    private val file = File("src/main/assets/dictionary.db")

    private fun <T> query(sql: String, block: (java.sql.ResultSet) -> T): T {
        DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").use { connection ->
            connection.createStatement().use { statement ->
                statement.executeQuery(sql).use { result ->
                    return block(result)
                }
            }
        }
    }

    @Test
    fun `dictionary exists and is a valid sqlite database`() {
        assertTrue("dictionary.db is missing", file.isFile)
        assertTrue("dictionary.db is suspiciously small", file.length() > 1_000_000)
        val integrity = query("PRAGMA integrity_check") { result ->
            if (result.next()) result.getString(1) else "no result"
        }
        assertEquals("ok", integrity)
    }

    @Test
    fun `at least ten thousand entries and every entry has a Persian meaning`() {
        val entries = query("SELECT COUNT(*) FROM entries") { if (it.next()) it.getInt(1) else 0 }
        assertTrue("entries=$entries", entries >= 10_000)
        val missing = query(
            "SELECT COUNT(*) FROM entries e WHERE NOT EXISTS " +
                "(SELECT 1 FROM translations t WHERE t.entry_id = e.id)",
        ) { if (it.next()) it.getInt(1) else -1 }
        assertEquals(0, missing)
        val empty = query("SELECT COUNT(*) FROM translations WHERE length(trim(fa)) < 1") {
            if (it.next()) it.getInt(1) else -1
        }
        assertEquals(0, empty)
    }

    @Test
    fun `common words have translations, senses and IPA`() {
        val good = query(
            "SELECT COUNT(*) FROM entries e JOIN translations t ON t.entry_id = e.id " +
                "WHERE e.word = 'good'",
        ) { if (it.next()) it.getInt(1) else 0 }
        assertTrue(good > 0)

        val senses = query("SELECT COUNT(*) FROM senses") { if (it.next()) it.getInt(1) else 0 }
        assertTrue(senses > 10_000)

        val ipa = query(
            "SELECT COUNT(*) FROM entries WHERE ipa_us IS NOT NULL AND length(ipa_us) > 2",
        ) { if (it.next()) it.getInt(1) else 0 }
        assertTrue("ipa rows=$ipa", ipa > 5_000)
    }

    @Test
    fun `licensed Tatoeba examples are present with Persian translations`() {
        val pairs = query(
            "SELECT COUNT(*) FROM examples WHERE source = 'tatoeba' AND fa IS NOT NULL",
        ) { if (it.next()) it.getInt(1) else 0 }
        assertTrue("translated examples=$pairs", pairs > 1_000)
        val sample = query(
            "SELECT en, fa FROM examples WHERE source = 'tatoeba' AND fa IS NOT NULL LIMIT 1",
        ) { result ->
            if (result.next()) result.getString(1) to result.getString(2) else "" to ""
        }
        assertTrue(sample.first.isNotBlank())
        assertTrue(sample.second.isNotBlank())
    }

    @Test
    fun `search index and foreign keys are intact`() {
        val fts = query("SELECT COUNT(*) FROM entries_fts") { if (it.next()) it.getInt(1) else 0 }
        assertTrue(fts >= 10_000)
        val orphanSenses = query(
            "SELECT COUNT(*) FROM senses s WHERE NOT EXISTS " +
                "(SELECT 1 FROM entries e WHERE e.id = s.entry_id)",
        ) { if (it.next()) it.getInt(1) else -1 }
        assertEquals(0, orphanSenses)
    }
}
