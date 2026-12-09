package com.infinity.animecompanion

import com.google.gson.Gson
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Raised for any backup problem the user can act on; the message is safe to show as-is. */
class BackupException(message: String) : Exception(message)

/** Everything a backup holds: the My List entries plus a little metadata. */
data class BackupPayload(
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val entries: List<ListEntry> = emptyList()
)

/**
 * Backup file formats.
 *
 * Plain backup: UTF-8 JSON of [BackupPayload].
 * Encrypted backup: MAGIC | salt(16) | nonce(12) | AES-256-GCM(JSON), key = PBKDF2-HMAC-SHA256(password, salt).
 * The magic bytes are authenticated as AAD, so a tampered header fails to decrypt.
 *
 * No Android classes are used here, so everything is unit-testable on the JVM.
 * The encrypted format follows the one used by AniVault.
 */
object BackupCodec {
    const val FORMAT_VERSION = 1
    const val MIN_PASSWORD = 8

    private val gson = Gson()
    private val magic = "ANIMECOMPANION-ENC-1".toByteArray(Charsets.UTF_8)
    private const val SALT = 16
    private const val NONCE = 12

    /** PBKDF2 work factor. Fixed for the format; only tests lower it. */
    internal var iterations = 210_000

    fun toJson(payload: BackupPayload): String = gson.toJson(payload)

    fun fromJson(json: String): BackupPayload {
        val payload = try {
            gson.fromJson(json, BackupPayload::class.java)
        } catch (e: Exception) {
            throw BackupException("This file is not a readable backup.")
        } ?: throw BackupException("The backup is empty.")
        if (payload.version > FORMAT_VERSION) {
            throw BackupException("This backup was made by a newer version of the app. Update the app first.")
        }
        // Gson bypasses Kotlin null-safety, so a hand-edited file may lack the list or contain nulls.
        val rows: List<ListEntry?>? = payload.entries
        val clean = (rows ?: emptyList()).filterNotNull().filter { isUsable(it) }
        return payload.copy(entries = clean)
    }

    fun isEncrypted(bytes: ByteArray): Boolean =
        bytes.size >= magic.size && magic.indices.all { bytes[it] == magic[it] }

    fun encrypt(payload: BackupPayload, password: CharArray, random: SecureRandom = SecureRandom()): ByteArray {
        if (password.size < MIN_PASSWORD) {
            throw BackupException("Use a backup password with at least $MIN_PASSWORD characters.")
        }
        val salt = ByteArray(SALT).also { random.nextBytes(it) }
        val nonce = ByteArray(NONCE).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, nonce))
        cipher.updateAAD(magic)
        val body = cipher.doFinal(toJson(payload).toByteArray(Charsets.UTF_8))
        return magic + salt + nonce + body
    }

    fun decrypt(bytes: ByteArray, password: CharArray): BackupPayload {
        if (!isEncrypted(bytes)) throw BackupException("This is not an encrypted backup from this app.")
        val header = magic.size + SALT + NONCE
        if (bytes.size <= header) throw BackupException("This backup file is incomplete.")
        val salt = bytes.copyOfRange(magic.size, magic.size + SALT)
        val nonce = bytes.copyOfRange(magic.size + SALT, header)
        val clear = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, nonce))
            cipher.updateAAD(magic)
            cipher.doFinal(bytes.copyOfRange(header, bytes.size))
        } catch (e: AEADBadTagException) {
            throw BackupException("Incorrect password or damaged backup file.")
        }
        return fromJson(String(clear, Charsets.UTF_8))
    }

    private fun isUsable(e: ListEntry): Boolean = try {
        e.title.isNotBlank() && e.animeId != 0
    } catch (ex: Exception) {
        false // a null title from a hand-edited file
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, 256)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}

/** What restoring a backup would do, shown to the user before anything changes. */
data class BackupPreview(
    val inBackup: Int,
    /** Ids that are not in the current list yet. */
    val isNew: Int,
    /** Same id on both sides but different content. */
    val conflicts: Int,
    val identical: Int,
    /** Entries that exist only on this device; Replace deletes them, Merge keeps them. */
    val onlyHere: Int
)

enum class RestoreMode { MERGE, REPLACE }

object BackupPlanner {
    fun preview(payload: BackupPayload, local: List<ListEntry>): BackupPreview {
        val localById = local.associateBy { it.animeId }
        var isNew = 0
        var conflicts = 0
        var identical = 0
        for (b in payload.entries) {
            val l = localById[b.animeId]
            when {
                l == null -> isNew++
                l == b -> identical++
                else -> conflicts++
            }
        }
        val backupIds = payload.entries.map { it.animeId }.toSet()
        return BackupPreview(
            inBackup = payload.entries.size,
            isNew = isNew,
            conflicts = conflicts,
            identical = identical,
            onlyHere = local.count { it.animeId !in backupIds }
        )
    }

    /**
     * The list to save after restoring.
     * MERGE keeps every local entry untouched and appends the backup entries that are new here.
     * REPLACE makes the list exactly the backup.
     */
    fun apply(payload: BackupPayload, local: List<ListEntry>, mode: RestoreMode): List<ListEntry> = when (mode) {
        RestoreMode.REPLACE -> payload.entries
        RestoreMode.MERGE -> local + onlyNew(local, payload.entries)
    }

    /** Entries from [incoming] whose id is not already in [local]; duplicates inside [incoming] collapse to the first. */
    fun onlyNew(local: List<ListEntry>, incoming: List<ListEntry>): List<ListEntry> {
        val seen = local.map { it.animeId }.toHashSet()
        val out = ArrayList<ListEntry>()
        for (e in incoming) {
            if (seen.add(e.animeId)) out.add(e)
        }
        return out
    }
}

/** CSV export of the list, readable by spreadsheet apps. */
object ListCsv {
    private val HEADER = listOf(
        "id", "title", "status", "progress", "total_episodes", "score",
        "started", "finished", "rewatch_count", "priority", "notes"
    )

    fun export(entries: List<ListEntry>): String {
        val sb = StringBuilder()
        sb.append(HEADER.joinToString(",")).append("\r\n")
        for (e in entries) {
            val row = listOf(
                e.animeId.toString(),
                text(e.title),
                e.status,
                e.progress.toString(),
                e.totalEpisodes?.toString() ?: "",
                e.score.toString(),
                e.startedAt,
                e.finishedAt,
                e.rewatchCount.toString(),
                e.priority.toString(),
                text(e.notes)
            )
            sb.append(row.joinToString(",") { quote(it) }).append("\r\n")
        }
        return sb.toString()
    }

    /**
     * Free text (titles, notes) can come from other services. A cell that starts with = + - @ is treated as a
     * formula by Excel and friends, so it gets a leading apostrophe.
     */
    private fun text(s: String): String =
        if (s.isNotEmpty() && s[0] in "=+-@\t\r") "'$s" else s

    private fun quote(s: String): String =
        if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
