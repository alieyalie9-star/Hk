package ir.wordpath.app

import ir.wordpath.app.util.englishWordCandidates
import ir.wordpath.app.util.normalizeEnglishWord
import ir.wordpath.app.util.tokenizeEnglish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextUtilsTest {

    @Test
    fun `normalization trims punctuation and lowercases`() {
        assertEquals("resilient", normalizeEnglishWord("  “Resilient”, "))
        assertEquals("don't", normalizeEnglishWord("DON’T"))
        assertEquals("ice cream", normalizeEnglishWord("Ice   Cream"))
    }

    @Test
    fun `inflected forms produce base candidates`() {
        assertTrue(englishWordCandidates("studies").contains("study"))
        assertTrue(englishWordCandidates("running").contains("run"))
        assertTrue(englishWordCandidates("books").contains("book"))
        assertTrue(englishWordCandidates("walked").contains("walk"))
    }

    @Test
    fun `tokenizer keeps punctuation and marks words`() {
        val tokens = tokenizeEnglish("Hello, world!")
        assertEquals("Hello", tokens[0].text)
        assertTrue(tokens[0].isWord)
        assertEquals(", ", tokens[1].text)
        assertEquals("world", tokens[2].text)
        assertTrue(tokens[2].isWord)
    }
}
