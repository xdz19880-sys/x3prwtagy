package app.x3pro.diagnostics

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

/** Professional, read-only diagnostic dashboard for the connected head unit. */
class HeadUnitInspectorActivity : Activity() {
    private val blue = Color.rgb(116, 184, 255)
    private val panel = Color.rgb(27, 33, 42)
    private var revealSensitive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
            setBackgroundColor(Color.rgb(13, 17, 23))
        }
        root.addView(label("X3Pro  /  FORENSICS", 12f, blue))
        root.addView(label("Head Unit Inspector Pro", 25f, Color.WHITE))
        root.addView(label("Read-only diagnostics • Local data only", 13f, Color.LTGRAY))

        val payload = HeadUnitInspectorStore.payload(this)
        val received = HeadUnitInspectorStore.receivedAt(this)
        val connected = payload != null
        root.addView(card("CONNECTION & EVIDENCE", buildString {
            appendLine("PXC CLIENT_INFO: ${if (connected) "CAPTURED" else "NOT CAPTURED"}")
            if (connected) appendLine("Last received: ${DateFormat.getDateTimeInstance().format(Date(received))}")
            appendLine("Evidence source: Carbit PXC payload")
            append("Access level: metadata only; shell access not verified")
        }))

        val evidenceCard = card("HEAD UNIT IDENTIFICATION", "")
        val evidenceText = evidenceCard.getChildAt(1) as TextView
        fun renderEvidence() {
            evidenceText.text = if (payload == null) {
                "Connect the phone using Carbit and keep the session active, then reopen this page."
            } else {
                val shown = if (revealSensitive) payload else HeadUnitReport.redact(payload) as JSONObject
                buildString {
                    shown.keys().asSequence().toList().sorted().forEach { key ->
                        appendLine("$key: ${shown.opt(key)}")
                    }
                }
            }
        }
        renderEvidence()
        root.addView(evidenceCard)
        root.addView(action("SHOW SENSITIVE PXC FIELDS — LOCAL ONLY") {
            if (revealSensitive) {
                revealSensitive = false
                renderEvidence()
            } else {
                AlertDialog.Builder(this)
                    .setTitle("Reveal sensitive values?")
                    .setMessage("This displays password/token-like fields captured in the raw PXC CLIENT_INFO payload on this phone only. These may be pairing credentials or session secrets. Do not photograph, share, copy, or export them. Revealing them does not enable Developer Options, ADB, root, or application installation.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Reveal on this screen") { _, _ ->
                        revealSensitive = true
                        renderEvidence()
                        Toast.makeText(this, "Sensitive values visible locally. Hide them before leaving.", Toast.LENGTH_LONG).show()
                    }
                    .show()
            }
        })
        root.addView(action("HIDE SENSITIVE FIELDS") {
            revealSensitive = false
            renderEvidence()
        })

        root.addView(card("ACCESS & INSTALLATION ASSESSMENT", "ADB shell: NOT PROVEN\nRoot access: UNKNOWN\nAndroid / APK support: NOT CONFIRMED\nLinux package support: NOT CONFIRMED\nFirmware modification: NOT ATTEMPTED\n\nThe PXC flag supportRVForAdb is a capability hint, not proof of a shell."))

        root.addView(card("PHONE INFORMATION — NOT THE HEAD UNIT", buildString {
            appendLine("${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android ${Build.VERSION.RELEASE} • API ${Build.VERSION.SDK_INT}")
            val dm = resources.displayMetrics
            append("Display ${dm.widthPixels} × ${dm.heightPixels} px • ${dm.densityDpi} dpi")
        }))

        root.addView(action("EXPORT REPORT AS TEXT") { shareReport(HeadUnitReport.text(payload, received), "text/plain", "X3Pro-head-unit-report.txt") })
        root.addView(action("EXPORT REPORT AS JSON") { shareReport(HeadUnitReport.json(payload, received), "application/json", "X3Pro-head-unit-report.json") })
        root.addView(action("COPY SAFE REPORT") {
            val clip = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clip.setPrimaryClip(ClipData.newPlainText("X3Pro report", HeadUnitReport.text(payload, received)))
            Toast.makeText(this, "Safe report copied", Toast.LENGTH_SHORT).show()
        })
        root.addView(action("OPEN ADB / USB DETECTOR") { startActivity(Intent(this, ForceAdbDetectionActivity::class.java)) })
        root.addView(action("OPEN ADVANCED DEEP DIAGNOSTICS") { startActivity(Intent(this, AdvancedHeadUnitDiagnosticsActivity::class.java)) })
        root.addView(label("Safety: this tool does not probe undocumented ports, send unknown commands, change system settings, or flash firmware.", 12f, Color.LTGRAY))

        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }


    override fun onPause() {
        revealSensitive = false
        super.onPause()
    }

    private fun card(title: String, content: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(14))
        setBackgroundColor(panel)
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.topMargin = dp(12); layoutParams = p
        addView(label(title, 12f, blue))
        addView(label(content, 14f, Color.rgb(239, 243, 248)))
    }

    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value; setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setPadding(0, dp(4), 0, dp(5)); setLineSpacing(dp(3).toFloat(), 1f)
        setTextIsSelectable(true)
    }

    private fun action(value: String, run: () -> Unit) = Button(this).apply {
        text = value; isAllCaps = false; setOnClickListener { run() }
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.topMargin = dp(9); layoutParams = p
    }

    private fun shareReport(content: String, mime: String, filename: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_SUBJECT, filename)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        startActivity(Intent.createChooser(intent, "Export X3Pro report"))
    }

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()
}
