package com.example.airkast

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DownloadedEpisodesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun file(name: String, lastModified: Long): File =
        tempFolder.newFile(name).apply { setLastModified(lastModified) }

    @Test
    fun nextIsTheFileDownloadedRightAfterCurrent() {
        val a = file("a.m4a", 1_000_000)
        val b = file("b.m4a", 2_000_000)
        val c = file("c.m4a", 3_000_000)

        assertEquals(b, nextDownloadedFile(listOf(a, b, c), a))
    }

    @Test
    fun returnsNullForTheNewestDownload() {
        val a = file("a.m4a", 1_000_000)
        val b = file("b.m4a", 2_000_000)
        val c = file("c.m4a", 3_000_000)

        assertNull(nextDownloadedFile(listOf(a, b, c), c))
    }

    @Test
    fun orderIgnoresListOrder() {
        val a = file("a.m4a", 1_000_000)
        val b = file("b.m4a", 2_000_000)
        val c = file("c.m4a", 3_000_000)

        assertEquals(b, nextDownloadedFile(listOf(c, b, a), a))
    }

    @Test
    fun sameLastModifiedFallsBackToNameOrder() {
        val x = file("x.m4a", 1_000_000)
        val y = file("y.m4a", 1_000_000)
        val z = file("z.m4a", 2_000_000)
        val files = listOf(z, y, x)

        assertEquals(y, nextDownloadedFile(files, x))
        assertEquals(z, nextDownloadedFile(files, y))
    }

    @Test
    fun returnsNullWhenCurrentFileNoLongerExists() {
        val a = file("a.m4a", 1_000_000)
        val b = file("b.m4a", 2_000_000)
        a.delete()

        assertNull(nextDownloadedFile(listOf(b), a))
    }

    @Test
    fun programForDownloadedFile_parsesNewFormat() {
        val name = "TBS_アフター6_20260124220000_20260124230000.m4a"

        val program = programForDownloadedFile(File(name))

        assertEquals(name, program.id)
        assertEquals("TBS", program.stationId)
        assertEquals("アフター6", program.title)
        assertEquals("20260124220000", program.startTime)
        assertEquals("20260124230000", program.endTime)
        assertEquals("TBS | 01/24 | 22:00 - 23:00", program.performer)
    }
}
