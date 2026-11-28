package com.nedab.quizbit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parsing of the community index (sets/index.json) – pure function, incl. path-safety. */
class RemoteSetsTest {

    private val sample = """
        {"app":"QuizBit","rawBase":"https://x/","sets":[
          {"file":"sets/chemie/de-stoechiometrie.csv","category":"chemie","name":"Chemie: Stöchiometrie","lang":"de","questions":10,"qr":1},
          {"file":"sets/daz/uk-daz-essen.csv","category":"daz","name":"DaZ A1 – Їжа","lang":"uk","questions":10,"qr":2}
        ]}
    """.trimIndent()

    @Test
    fun `index wird geparst mit allen Feldern`() {
        val sets = RemoteSets.parseIndex(sample)
        assertEquals(2, sets.size)
        assertEquals("chemie", sets[0].category)
        assertEquals(10, sets[0].questions)
        assertEquals(1, sets[0].qr)
        assertEquals("uk", sets[1].lang)
    }

    @Test
    fun `pfad-traversal und kaputte einträge werden abgelehnt`() {
        val evil = """{"sets":[{"file":"sets/../../etc/passwd","name":"x"},{"file":"ok.csv"},{"broken":1},{"file":"sets/mathe/de-mathe.csv","name":"Mathe","lang":"de","questions":10,"qr":1}]}"""
        val sets = RemoteSets.parseIndex(evil)
        assertTrue(sets.none { it.file.contains("..") })       // Traversal abgelehnt
        assertTrue(sets.none { !it.file.startsWith("sets/") }) // nur sets/-Pfade
        assertEquals(1, sets.size)                              // nur der gültige Eintrag bleibt
        assertEquals("Mathe", sets[0].name)
    }

    @Test
    fun `kaputtes json ergibt leere liste`() {
        assertTrue(RemoteSets.parseIndex("kein json").isEmpty())
        assertTrue(RemoteSets.parseIndex("{\"sets\": 42}").isEmpty())
    }
}
