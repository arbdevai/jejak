package com.arbdevai.jejak

import com.arbdevai.jejak.data.JejakRepository
import com.arbdevai.jejak.listener.NotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationParserTest {

    @Test
    fun deletionTextIndonesianAndEnglish() {
        assertTrue(NotificationParser.isDeletionText("Pesan ini dihapus"))
        assertTrue(NotificationParser.isDeletionText("This message was deleted"))
        assertFalse(NotificationParser.isDeletionText("halo, apa kabar"))
    }

    @Test
    fun mediaKindFromLabel() {
        assertEquals("photo", NotificationParser.mediaKindOf("Foto"))
        assertEquals("voice", NotificationParser.mediaKindOf("Pesan suara (0:42)"))
        assertEquals("text", NotificationParser.mediaKindOf("sampai jumpa"))
    }

    @Test
    fun dedupeKeyStableAndDistinct() {
        val a = JejakRepository.dedupeKey("Rina", "Rina", 1_700_000_000_000, "halo")
        val b = JejakRepository.dedupeKey("Rina", "Rina", 1_700_000_000_400, "halo")
        val c = JejakRepository.dedupeKey("Rina", "Rina", 1_700_000_000_000, "halo!")
        assertEquals(a, b)
        assertFalse(a == c)
    }
}
