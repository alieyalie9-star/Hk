package ir.wordpath.app.data.dictionary

data class DictionaryEntry(
    val id: Long,
    val word: String,
    val pos: String,
    val ipaUs: String?,
    val ipaUk: String?,
    val cefr: String?,
    val frequencyRank: Int?,
)

data class DictionarySense(
    val id: Long,
    val entryId: Long,
    val order: Int,
    val definitionEn: String,
)

data class DictionaryTranslation(
    val entryId: Long,
    val senseId: Long?,
    val fa: String,
)

data class DictionaryExample(
    val entryId: Long,
    val senseId: Long?,
    val en: String,
    val fa: String?,
    val source: String,
)

data class DictionaryRelation(
    val entryId: Long,
    val kind: String,
    val value: String,
)

data class WordDetails(
    val term: String,
    val entries: List<DictionaryEntry>,
    val senses: List<DictionarySense>,
    val translations: List<DictionaryTranslation>,
    val examples: List<DictionaryExample>,
    val relations: List<DictionaryRelation>,
    val forms: List<String>,
    val matchedForm: String? = null,
) {
    val ipaUs: String? get() = entries.firstNotNullOfOrNull { it.ipaUs }
    val ipaUk: String? get() = entries.firstNotNullOfOrNull { it.ipaUk }
    val cefr: String? get() = entries.firstNotNullOfOrNull { it.cefr }
    val persianMeanings: List<String> get() = translations.map { it.fa }.distinct()
    val synonyms: List<String>
        get() = relations.filter { it.kind == "synonym" }.map { it.value }.distinct()
    val antonyms: List<String>
        get() = relations.filter { it.kind == "antonym" }.map { it.value }.distinct()
    val derivatives: List<String>
        get() = relations.filter { it.kind == "derivative" }.map { it.value }.distinct()
    val related: List<String>
        get() = relations.filter { it.kind == "related" }.map { it.value }.distinct()
    val hasData: Boolean get() = entries.isNotEmpty() && persianMeanings.isNotEmpty()

    fun sensesFor(entryId: Long): List<DictionarySense> =
        senses.filter { it.entryId == entryId }.sortedBy { it.order }

    fun translationsFor(entryId: Long): List<String> =
        translations.filter { it.entryId == entryId }.map { it.fa }.distinct()

    fun translationsForSense(senseId: Long): List<String> =
        translations.filter { it.senseId == senseId }.map { it.fa }.distinct()

    fun examplesFor(entryId: Long, senseId: Long? = null): List<DictionaryExample> =
        examples.filter { it.entryId == entryId && (senseId == null || it.senseId == senseId) }
}

data class WordSuggestion(
    val word: String,
    val posSummary: String,
    val ipaUs: String?,
    val firstMeaning: String?,
    val frequencyRank: Int?,
)
