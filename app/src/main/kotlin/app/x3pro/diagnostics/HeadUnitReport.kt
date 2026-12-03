package app.x3pro.diagnostics

import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

/** Builds privacy-safe reports from facts observed by X3Pro. Missing values stay missing. */
object HeadUnitReport {
    private val secretKey = Regex("(?i)(password|passwd|token|secret|private.?key|authorization|auth.?code|pin)")

    fun redact(value: Any?): Any? = when (value) {
        is JSONObject -> JSONObject().also { out ->
            value.keys().forEach { key -> out.put(key, if (secretKey.containsMatchIn(key)) "[REDACTED]" else redact(value.opt(key))) }
        }
        is JSONArray -> JSONArray().also { out -> for (i in 0 until value.length()) out.put(redact(value.opt(i))) }
        else -> value
    }

    fun text(payload: JSONObject?, receivedAt: Long): String = buildString {
        appendLine("X3Pro Head Unit Forensics Report")
        appendLine("Generated: ${DateFormat.getDateTimeInstance().format(Date())}")
        appendLine("Report mode: read-only; no undocumented commands sent")
        appendLine()
        appendLine("HEAD UNIT — PXC-REPORTED DATA")
        if (payload == null) appendLine("No CLIENT_INFO payload captured.") else {
            appendLine("Received: ${DateFormat.getDateTimeInstance().format(Date(receivedAt))}")
            val safe = redact(payload) as JSONObject
            safe.keys().asSequence().toList().sorted().forEach { appendLine("$it: ${safe.opt(it)}") }
        }
        appendLine()
        appendLine("PHONE RUNNING X3PRO — NOT THE HEAD UNIT")
        appendLine("Manufacturer: ${Build.MANUFACTURER}")
        appendLine("Model: ${Build.MODEL}")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine()
        appendLine("ASSESSMENT")
        appendLine("PXC metadata confirms a Carbit/PXC connection only. It does not prove an interactive shell, root access, Android OS, or APK installation support on the head unit.")
        appendLine("Unknown values are intentionally not inferred.")
    }

    fun json(payload: JSONObject?, receivedAt: Long): String = JSONObject().apply {
        put("report", "X3Pro Head Unit Forensics")
        put("generatedAt", System.currentTimeMillis())
        put("readOnly", true)
        put("headUnitPayloadReceivedAt", receivedAt)
        put("headUnitPxc", payload?.let { redact(it) } ?: JSONObject.NULL)
        put("phoneNotHeadUnit", JSONObject().put("manufacturer", Build.MANUFACTURER)
            .put("model", Build.MODEL).put("android", Build.VERSION.RELEASE)
            .put("api", Build.VERSION.SDK_INT))
        put("assessment", "PXC metadata does not prove shell/root access or APK installation support.")
    }.toString(2)
}
