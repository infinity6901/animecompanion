package com.infinity.animecompanion

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Library tools: statistics for My List, backup / restore (plain JSON, encrypted, CSV) and import from AniList or a
 * MyAnimeList export. Everything works on the local list; nothing is uploaded anywhere except the AniList lookups
 * the importers need.
 */
class ToolsFragment : Fragment() {
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private lateinit var statsSummary: TextView
    private lateinit var statsHistogram: TextView

    /** Bytes waiting for the user to pick where to save them. */
    private var pendingWrite: ByteArray? = null

    private val createJson =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> writePending(uri) }
    private val createEncrypted =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri -> writePending(uri) }
    private val createCsv =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> writePending(uri) }
    private val openBackup =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) readBackup(uri) }
    private val openMal =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) importMal(uri) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val scroll = ScrollView(ctx).apply { setBackgroundColor(color(R.color.bg)) }
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }

        root.addView(title("Library tools"))
        root.addView(body("Stats, backup and import for your My List. Your list stays on this device."))

        root.addView(section("Stats"))
        statsSummary = TextView(ctx).apply { setTextColor(color(R.color.text_dim)); textSize = 13f }
        statsHistogram = TextView(ctx).apply {
            setTextColor(color(R.color.text_dim)); textSize = 12f; typeface = Typeface.MONOSPACE
            setPadding(0, dp(8), 0, 0)
        }
        root.addView(infoCard("Your list", statsSummary, statsHistogram))

        root.addView(section("Import"))
        root.addView(card(
            "Import from AniList",
            "Reads a public AniList anime list by username. Adds titles you do not track yet; nothing already in your list is changed."
        ) { promptAniList() })
        root.addView(card(
            "Import MyAnimeList export",
            "Pick the .xml or .xml.gz file from MAL's export page. Titles are matched to AniList so covers and ids line up."
        ) { openMal.launch(arrayOf("*/*")) })

        root.addView(section("Backup"))
        root.addView(card("Export backup (JSON)", "A readable copy of your whole list.") { exportJson() })
        root.addView(card("Export encrypted backup", "Password-protected (AES-256). Keep the password: it cannot be recovered.") { exportEncrypted() })
        root.addView(card("Export as CSV", "For spreadsheets. Titles and notes that start with = + - or @ get a leading apostrophe.") { exportCsv() })
        root.addView(card("Restore from backup", "Open a JSON or encrypted backup. You choose Merge or Replace after a preview.") {
            openBackup.launch(arrayOf("*/*"))
        })

        scroll.addView(root)
        return scroll
    }

    override fun onResume() {
        super.onResume()
        renderStats()
    }

    override fun onDestroy() {
        super.onDestroy()
        exec.shutdown()
    }

    // ---- stats -------------------------------------------------------------------------------------------------

    private fun renderStats() {
        val s = StatsCalculator.compute(ListStore.load(requireContext()))
        if (s.total == 0) {
            statsSummary.text = "Your list is empty. Add titles from Discover, or import a list below."
            statsHistogram.text = ""
            return
        }
        val labels = mapOf(
            "WATCHING" to "Watching", "PLANNING" to "Planning", "COMPLETED" to "Completed",
            "ON_HOLD" to "On hold", "DROPPED" to "Dropped"
        )
        val sb = StringBuilder()
        sb.append("${s.total} titles\n")
        for (key in StatsCalculator.STATUS_ORDER) {
            sb.append("• ${labels[key]}: ${s.byStatus[key] ?: 0}\n")
        }
        sb.append("\n${s.episodesWatched} episodes logged (about ${StatsCalculator.formatDuration(s.watchMinutes)})\n")
        if (s.remainingEpisodes > 0) {
            sb.append("${s.remainingEpisodes} episodes left in Watching and Planning (about ${StatsCalculator.formatDuration(s.remainingMinutes)})\n")
        }
        val avg = s.averageScore
        if (avg != null) sb.append("Average score: ${String.format(Locale.US, "%.1f", avg)}\n")
        sb.append("\nTime figures assume ${StatsCalculator.MINUTES_PER_EPISODE} minutes per episode.")
        statsSummary.text = sb.toString()

        val peak = s.scoreHistogram.drop(1).maxOrNull() ?: 0
        statsHistogram.text = if (peak == 0) "" else {
            val h = StringBuilder("Scores\n")
            for (score in 10 downTo 1) {
                val count = s.scoreHistogram[score]
                val bar = "█".repeat(if (count == 0) 0 else maxOf(1, count * 16 / peak))
                h.append(String.format(Locale.US, "%2d %s %d\n", score, bar, count))
            }
            h.toString().trimEnd()
        }
    }

    // ---- export ------------------------------------------------------------------------------------------------

    private fun exportJson() {
        val entries = ListStore.load(requireContext())
        if (entries.isEmpty()) { toast("Your list is empty."); return }
        pendingWrite = BackupCodec.toJson(BackupPayload(entries = entries)).toByteArray(Charsets.UTF_8)
        createJson.launch("animecompanion-backup-${today()}.json")
    }

    private fun exportCsv() {
        val entries = ListStore.load(requireContext())
        if (entries.isEmpty()) { toast("Your list is empty."); return }
        pendingWrite = ListCsv.export(entries).toByteArray(Charsets.UTF_8)
        createCsv.launch("animecompanion-list-${today()}.csv")
    }

    private fun exportEncrypted() {
        val entries = ListStore.load(requireContext())
        if (entries.isEmpty()) { toast("Your list is empty."); return }
        askPassword("Encrypt backup", confirm = true) { password ->
            background {
                try {
                    val bytes = BackupCodec.encrypt(BackupPayload(entries = entries), password)
                    main.post {
                        if (isAdded) {
                            pendingWrite = bytes
                            createEncrypted.launch("animecompanion-backup-${today()}.acbackup")
                        }
                    }
                } catch (e: BackupException) {
                    fail(e.message)
                } catch (e: Exception) {
                    fail("Could not encrypt the backup.")
                }
            }
        }
    }

    private fun writePending(uri: Uri?) {
        val bytes = pendingWrite
        pendingWrite = null
        if (uri == null || bytes == null) return
        val ctx = requireContext()
        background {
            val ok = runCatching {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("no output stream")
            }.isSuccess
            main.post { if (isAdded) toast(if (ok) "Saved." else "Could not save the file.") }
        }
    }

    // ---- restore -----------------------------------------------------------------------------------------------

    private fun readBackup(uri: Uri) {
        val ctx = requireContext()
        background {
            try {
                val bytes = readLimited(ctx, uri)
                if (BackupCodec.isEncrypted(bytes)) {
                    main.post {
                        if (isAdded) askPassword("Backup password", confirm = false) { pw -> decryptAndPreview(bytes, pw) }
                    }
                } else {
                    val payload = BackupCodec.fromJson(String(bytes, Charsets.UTF_8))
                    main.post { if (isAdded) previewRestore(payload) }
                }
            } catch (e: BackupException) {
                fail(e.message)
            } catch (e: Exception) {
                fail("Could not read that file.")
            }
        }
    }

    private fun decryptAndPreview(bytes: ByteArray, password: CharArray) {
        background {
            try {
                val payload = BackupCodec.decrypt(bytes, password)
                main.post { if (isAdded) previewRestore(payload) }
            } catch (e: BackupException) {
                fail(e.message)
            } catch (e: Exception) {
                fail("Could not read that backup.")
            }
        }
    }

    private fun previewRestore(payload: BackupPayload) {
        val ctx = requireContext()
        val p = BackupPlanner.preview(payload, ListStore.load(ctx))
        if (p.inBackup == 0) { toast("That backup has no titles."); return }
        val replaceNote =
            if (p.onlyHere > 0) " and removes the ${p.onlyHere} titles that exist only on this device." else "."
        val msg = "The backup has ${p.inBackup} titles:\n" +
            "• ${p.isNew} new to this device\n" +
            "• ${p.conflicts} differ from your copy\n" +
            "• ${p.identical} identical\n" +
            "• ${p.onlyHere} only on this device\n\n" +
            "Merge adds the ${p.isNew} new titles and keeps everything you have. " +
            "Replace makes your list exactly the backup$replaceNote"
        AlertDialog.Builder(ctx)
            .setTitle("Restore backup")
            .setMessage(msg)
            .setPositiveButton("Merge") { _, _ -> applyRestore(payload, RestoreMode.MERGE) }
            .setNeutralButton("Replace") { _, _ -> confirmReplace(payload, p.onlyHere) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmReplace(payload: BackupPayload, onlyHere: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle("Replace your list?")
            .setMessage(
                if (onlyHere > 0) "$onlyHere titles that are only on this device will be deleted. This cannot be undone."
                else "Your list will be replaced by the backup. This cannot be undone."
            )
            .setPositiveButton("Replace") { _, _ -> applyRestore(payload, RestoreMode.REPLACE) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun applyRestore(payload: BackupPayload, mode: RestoreMode) {
        val ctx = requireContext()
        val result = BackupPlanner.apply(payload, ListStore.load(ctx), mode)
        ListStore.save(ctx, result)
        toast("Restored. Your list now has ${result.size} titles.")
        renderStats()
    }

    // ---- import ------------------------------------------------------------------------------------------------

    private fun promptAniList() {
        val ctx = requireContext()
        val input = EditText(ctx).apply {
            hint = "AniList username"
            setHintTextColor(Color.parseColor("#88FFFFFF"))
            setTextColor(Color.WHITE)
            setBackgroundColor(color(R.color.surface))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine()
        }
        AlertDialog.Builder(ctx)
            .setTitle("Import from AniList")
            .setView(input)
            .setPositiveButton("Import") { _, _ ->
                val name = input.text.toString()
                runImport("AniList") { AniListImporter.fetch(name) }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun importMal(uri: Uri) {
        val ctx = requireContext()
        runImport("MyAnimeList") {
            val stream = ctx.contentResolver.openInputStream(uri) ?: throw ImportException("Could not open that file.")
            stream.use { MalXmlImporter.import(it) }
        }
    }

    private fun runImport(source: String, work: () -> ImportOutcome) {
        toast("Importing from $source…")
        background {
            try {
                val outcome = work()
                main.post { if (isAdded) finishImport(source, outcome) }
            } catch (e: ImportException) {
                fail(e.message)
            } catch (e: Exception) {
                fail("Import failed.")
            }
        }
    }

    private fun finishImport(source: String, outcome: ImportOutcome) {
        val ctx = requireContext()
        val local = ListStore.load(ctx)
        val fresh = BackupPlanner.onlyNew(local, outcome.entries)
        if (fresh.isNotEmpty()) ListStore.save(ctx, local + fresh)
        val kept = outcome.entries.size - fresh.size
        val sb = StringBuilder("Added ${fresh.size} new titles from $source.")
        if (kept > 0) sb.append("\n$kept were already in your list and were left unchanged.")
        if (outcome.skippedAdult > 0) sb.append("\n${outcome.skippedAdult} adult-rated titles were skipped.")
        if (outcome.unmatched > 0) sb.append("\n${outcome.unmatched} titles could not be matched on AniList and were added without a cover.")
        AlertDialog.Builder(ctx).setTitle("Import finished").setMessage(sb.toString()).setPositiveButton("OK", null).show()
        renderStats()
    }

    // ---- helpers -----------------------------------------------------------------------------------------------

    private fun askPassword(titleText: String, confirm: Boolean, onPassword: (CharArray) -> Unit) {
        val ctx = requireContext()
        fun field(hintText: String) = EditText(ctx).apply {
            hint = hintText
            setHintTextColor(Color.parseColor("#88FFFFFF"))
            setTextColor(Color.WHITE)
            setBackgroundColor(color(R.color.surface))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine()
        }
        val first = field("Password")
        val second = field("Repeat password")
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), 0)
            addView(first)
            if (confirm) addView(second)
        }
        AlertDialog.Builder(ctx)
            .setTitle(titleText)
            .setView(box)
            .setPositiveButton("OK") { _, _ ->
                val a = first.text.toString()
                if (confirm && a != second.text.toString()) {
                    toast("The passwords do not match.")
                } else {
                    onPassword(a.toCharArray())
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun readLimited(ctx: Context, uri: Uri): ByteArray {
        val stream = ctx.contentResolver.openInputStream(uri) ?: throw BackupException("Could not open that file.")
        return stream.use { s ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0
            while (true) {
                val n = s.read(buf)
                if (n < 0) break
                total += n
                if (total > MAX_FILE_BYTES) throw BackupException("That file is too large to be a backup.")
                out.write(buf, 0, n)
            }
            out.toByteArray()
        }
    }

    /** Runs [task] on the worker thread; does nothing if the screen is already gone. */
    private fun background(task: () -> Unit) {
        try {
            exec.execute { task() }
        } catch (e: java.util.concurrent.RejectedExecutionException) {
            // fragment destroyed; nothing left to update
        }
    }

    private fun fail(message: String?) {
        main.post { if (isAdded) toast(message ?: "Something went wrong.") }
    }

    private fun toast(message: String) {
        context?.let { Toast.makeText(it, message, Toast.LENGTH_LONG).show() }
    }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun title(t: String) = TextView(requireContext()).apply {
        text = t; setTextColor(Color.WHITE); textSize = 28f; typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(4), 0, dp(8))
    }

    private fun body(t: String) = TextView(requireContext()).apply {
        text = t; setTextColor(color(R.color.text_dim)); textSize = 14f; setPadding(0, 0, 0, dp(12))
    }

    private fun section(t: String) = TextView(requireContext()).apply {
        text = t; setTextColor(Color.WHITE); textSize = 18f; typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(10), 0, dp(10))
    }

    private fun card(title: String, body: String, onClick: () -> Unit) = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(color(R.color.surface))
        setPadding(dp(16), dp(14), dp(16), dp(14))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(10)
        layoutParams = lp
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
        addView(TextView(context).apply { text = title; setTextColor(color(R.color.accent)); textSize = 16f; typeface = Typeface.DEFAULT_BOLD })
        addView(TextView(context).apply { text = body; setTextColor(color(R.color.text_dim)); textSize = 13f; setPadding(0, dp(4), 0, 0) })
    }

    private fun infoCard(title: String, vararg content: View) = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(color(R.color.surface2))
        setPadding(dp(16), dp(14), dp(16), dp(14))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(10)
        layoutParams = lp
        addView(TextView(context).apply { text = title; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD })
        for (v in content) addView(v)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun color(id: Int): Int = ContextCompat.getColor(requireContext(), id)

    private companion object {
        const val MAX_FILE_BYTES = 25 * 1024 * 1024
    }
}
