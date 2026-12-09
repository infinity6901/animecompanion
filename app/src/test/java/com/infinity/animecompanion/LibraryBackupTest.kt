package com.infinity.animecompanion

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LibraryBackupTest {
    private fun entry(
        id: Int,
        title: String = "Title $id",
        status: String = "WATCHING",
        progress: Int = 0,
        notes: String = ""
    ) = ListEntry(animeId = id, title = title, status = status, progress = progress, notes = notes)

    @Before
    fun fastKeyDerivation() {
        BackupCodec.iterations = 1000
    }

    @After
    fun restoreKeyDerivation() {
        BackupCodec.iterations = 210_000
    }

    // ---- JSON ------------------------------------------------------------------------------------------------

    @Test
    fun jsonRoundTripKeepsEveryField() {
        val full = ListEntry(
            animeId = 7, title = "Full", coverImage = "c", bannerImage = "b", totalEpisodes = 12,
            status = "COMPLETED", progress = 12, score = 9, notes = "n", startedAt = "2024-01-02",
            finishedAt = "2024-03-04", rewatchCount = 2, priority = 1, hidden = true, seasonYear = 2024, season = "WINTER"
        )
        val back = BackupCodec.fromJson(BackupCodec.toJson(BackupPayload(entries = listOf(full, entry(8)))))
        assertEquals(listOf(full, entry(8)), back.entries)
    }

    @Test
    fun fromJsonDropsUnusableRowsAndToleratesMissingList() {
        val json = """{"version":1,"entries":[
            {"animeId":1,"title":"Keep"},
            {"animeId":2,"title":""},
            {"animeId":0,"title":"No id"},
            null
        ]}"""
        assertEquals(listOf(1), BackupCodec.fromJson(json).entries.map { it.animeId })
        assertTrue(BackupCodec.fromJson("""{"version":1}""").entries.isEmpty())
    }

    @Test
    fun fromJsonRejectsNewerVersionsAndGarbage() {
        assertThrows(BackupException::class.java) { BackupCodec.fromJson("""{"version":99,"entries":[]}""") }
        assertThrows(BackupException::class.java) { BackupCodec.fromJson("this is not json") }
        assertThrows(BackupException::class.java) { BackupCodec.fromJson("") }
    }

    // ---- encryption ------------------------------------------------------------------------------------------

    private val password = "correct horse".toCharArray()

    @Test
    fun encryptedBackupRoundTrips() {
        val payload = BackupPayload(entries = listOf(entry(1), entry(2, notes = "secret note")))
        val bytes = BackupCodec.encrypt(payload, password)
        assertTrue(BackupCodec.isEncrypted(bytes))
        assertEquals(payload.entries, BackupCodec.decrypt(bytes, password).entries)
    }

    @Test
    fun encryptedBytesDoNotContainThePlaintext() {
        val bytes = BackupCodec.encrypt(BackupPayload(entries = listOf(entry(1, notes = "secret note"))), password)
        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("secret note"))
    }

    @Test
    fun everyEncryptionUsesFreshSaltAndNonce() {
        val payload = BackupPayload(entries = listOf(entry(1)))
        val a = BackupCodec.encrypt(payload, password)
        val b = BackupCodec.encrypt(payload, password)
        assertFalse(a.contentEquals(b))
    }

    @Test
    fun wrongPasswordIsRejected() {
        val bytes = BackupCodec.encrypt(BackupPayload(entries = listOf(entry(1))), password)
        val e = assertThrows(BackupException::class.java) { BackupCodec.decrypt(bytes, "wrong password".toCharArray()) }
        assertTrue(e.message!!.contains("Incorrect password"))
    }

    @Test
    fun tamperedCiphertextIsRejected() {
        val bytes = BackupCodec.encrypt(BackupPayload(entries = listOf(entry(1))), password)
        val damaged = bytes.copyOf()
        damaged[damaged.size - 1] = (damaged[damaged.size - 1].toInt() xor 0x01).toByte()
        assertThrows(BackupException::class.java) { BackupCodec.decrypt(damaged, password) }
    }

    @Test
    fun truncatedAndForeignFilesAreRejected() {
        val bytes = BackupCodec.encrypt(BackupPayload(entries = listOf(entry(1))), password)
        assertThrows(BackupException::class.java) { BackupCodec.decrypt(bytes.copyOf(20), password) }
        val json = BackupCodec.toJson(BackupPayload(entries = listOf(entry(1)))).toByteArray(Charsets.UTF_8)
        assertFalse(BackupCodec.isEncrypted(json))
        assertThrows(BackupException::class.java) { BackupCodec.decrypt(json, password) }
    }

    @Test
    fun shortPasswordsAreRefused() {
        assertThrows(BackupException::class.java) {
            BackupCodec.encrypt(BackupPayload(entries = listOf(entry(1))), "short".toCharArray())
        }
    }

    // ---- planner ---------------------------------------------------------------------------------------------

    private val local = listOf(entry(1), entry(2, progress = 5), entry(3, progress = 1))
    private val backup = BackupPayload(entries = listOf(entry(2, progress = 5), entry(3, progress = 9), entry(4)))

    @Test
    fun previewCountsNewConflictingIdenticalAndLocalOnly() {
        val p = BackupPlanner.preview(backup, local)
        assertEquals(3, p.inBackup)
        assertEquals(1, p.isNew)
        assertEquals(1, p.conflicts)
        assertEquals(1, p.identical)
        assertEquals(1, p.onlyHere)
    }

    @Test
    fun mergeKeepsLocalCopiesAndAppendsNewOnes() {
        val merged = BackupPlanner.apply(backup, local, RestoreMode.MERGE)
        assertEquals(listOf(1, 2, 3, 4), merged.map { it.animeId })
        assertEquals(1, merged.first { it.animeId == 3 }.progress) // local copy wins on conflict
    }

    @Test
    fun replaceMakesTheListExactlyTheBackup() {
        assertEquals(backup.entries, BackupPlanner.apply(backup, local, RestoreMode.REPLACE))
    }

    @Test
    fun onlyNewSkipsKnownIdsAndCollapsesDuplicates() {
        val incoming = listOf(entry(2), entry(10), entry(10, title = "second copy"), entry(11))
        val fresh = BackupPlanner.onlyNew(local, incoming)
        assertEquals(listOf(10, 11), fresh.map { it.animeId })
        assertEquals("Title 10", fresh.first().title)
    }

    // ---- CSV -------------------------------------------------------------------------------------------------

    @Test
    fun csvHasHeaderAndQuotesSpecialCharacters() {
        val e = ListEntry(
            animeId = 5, title = "A, B", status = "COMPLETED", progress = 12, totalEpisodes = 12, score = 9,
            startedAt = "2024-01-02", finishedAt = "2024-03-04", rewatchCount = 1, priority = 0, notes = "=cmd"
        )
        val lines = ListCsv.export(listOf(e)).split("\r\n")
        assertEquals("id,title,status,progress,total_episodes,score,started,finished,rewatch_count,priority,notes", lines[0])
        assertEquals("5,\"A, B\",COMPLETED,12,12,9,2024-01-02,2024-03-04,1,0,'=cmd", lines[1])
    }

    @Test
    fun csvEscapesQuotesAndNeutralisesFormulas() {
        val rows = ListCsv.export(
            listOf(entry(1, title = "Say \"hi\""), entry(2, title = "-dash"), entry(3, title = "@at"), entry(4, title = "+plus"))
        ).split("\r\n")
        assertTrue(rows[1].startsWith("1,\"Say \"\"hi\"\"\","))
        assertTrue(rows[2].startsWith("2,'-dash,"))
        assertTrue(rows[3].startsWith("3,'@at,"))
        assertTrue(rows[4].startsWith("4,'+plus,"))
    }

    @Test
    fun csvLeavesUnknownEpisodeTotalBlank() {
        val row = ListCsv.export(listOf(entry(1))).split("\r\n")[1]
        assertEquals("1,Title 1,WATCHING,0,,0,,,0,0,", row)
    }

    @Test
    fun csvQuotesMultilineNotes() {
        val row = ListCsv.export(listOf(entry(1, notes = "line one\nline two")))
        assertTrue(row.contains("\"line one\nline two\""))
    }
}
