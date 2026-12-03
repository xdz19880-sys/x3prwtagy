package app.x3pro.diagnostics

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import app.x3pro.BuildConfig
import app.x3pro.connection.ConnectionStateHolder
import org.json.JSONArray
import org.json.JSONObject
import java.net.NetworkInterface
import java.text.DateFormat
import java.util.Date

/** Evidence-focused diagnostics. Reads Android APIs and the existing PXC cache only. */
class AdvancedHeadUnitDiagnosticsActivity : Activity() {
    private lateinit var reportView: TextView
    private var latestText = ""
    private var latestJson = "{}"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
            setBackgroundColor(Color.rgb(13, 17, 23))
        }
        root.addView(label("X3PRO / ADVANCED FORENSICS", 12f, Color.rgb(116, 184, 255)))
        root.addView(label("Deep Head Unit Diagnostics", 24f, Color.WHITE))
        root.addView(label("Evidence collection • read-only • no undocumented commands", 13f, Color.LTGRAY))
        reportView = label("Preparing diagnostics…", 14f, Color.rgb(239, 243, 248))
        root.addView(reportView)
        root.addView(button("REFRESH ALL EVIDENCE") { collect() })
        root.addView(button("COPY SAFE REPORT") {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText("X3Pro deep diagnostics", latestText))
            Toast.makeText(this, "Safe report copied", Toast.LENGTH_SHORT).show()
        })
        root.addView(button("EXPORT TEXT REPORT") { share(latestText, "text/plain", "X3Pro-deep-diagnostics.txt") })
        root.addView(button("EXPORT JSON EVIDENCE") { share(latestJson, "application/json", "X3Pro-deep-diagnostics.json") })
        root.addView(label("Important: this tool does not bypass factory protections, guess service codes, unlock bootloaders, inject commands, or flash firmware. It identifies documented capabilities and evidence only.", 12f, Color.LTGRAY))
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
        collect()
    }

    private fun collect() {
        val now = System.currentTimeMillis()
        val pxc = HeadUnitInspectorStore.payload(this)
        val state = ConnectionStateHolder.snapshot
        val usb = getSystemService(Context.USB_SERVICE) as UsbManager
        val accessories = runCatching { usb.accessoryList?.toList().orEmpty() }.getOrDefault(emptyList())
        val devices = runCatching { usb.deviceList.values.toList() }.getOrDefault(emptyList())
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces()?.toList().orEmpty() }.getOrDefault(emptyList())

        val featureKeys = listOf(
            "supportScreenMirroring", "supportScreenTouch", "supportMirrorOverlayTouch", "supportHID",
            "supportThirdPartyApp", "supportRVForAdb", "supportOTAUpdate", "supportBTCall",
            "supportBTSetting", "supportBackDesktop", "supportBackDesktopNew", "supportMic",
            "supportPhoneSignal", "supportSyncCorrectTime", "supportMirrorReconnect", "supportDownloadScreenEvt"
        )
        val featureLines = featureKeys.map { key ->
            val value = pxc?.opt(key)
            "$key: ${if (pxc?.has(key) == true) value else "NOT REPORTED"}"
        }
        val controlAssessment = buildList {
            add("Screen mirroring: ${reported(pxc, "supportScreenMirroring")}")
            add("Touch events: ${reported(pxc, "supportScreenTouch")}")
            add("Overlay touch: ${reported(pxc, "supportMirrorOverlayTouch")}")
            add("HID input: ${reported(pxc, "supportHID")}")
            add("Third-party app capability: ${reported(pxc, "supportThirdPartyApp")}")
            add("ADB-related capability hint: ${reported(pxc, "supportRVForAdb")}")
            add("Actual shell/root/install access: NOT VERIFIED")
        }

        val json = JSONObject()
            .put("schema", "x3pro.deep-diagnostics.v1")
            .put("generatedAtEpochMs", now)
            .put("generatedAt", DateFormat.getDateTimeInstance().format(Date(now)))
            .put("app", JSONObject().put("versionName", BuildConfig.VERSION_NAME).put("versionCode", BuildConfig.VERSION_CODE).put("gitSha", BuildConfig.GIT_SHA))
            .put("phone", JSONObject().put("manufacturer", Build.MANUFACTURER).put("brand", Build.BRAND).put("model", Build.MODEL).put("device", Build.DEVICE).put("androidRelease", Build.VERSION.RELEASE).put("api", Build.VERSION.SDK_INT))
            .put("connection", JSONObject().put("phase", state.phase.toString()).put("link", state.link.toString()).put("accessoryManufacturer", state.accessoryManufacturer ?: JSONObject.NULL).put("accessoryModel", state.accessoryModel ?: JSONObject.NULL).put("bytesRead", state.bytesRead).put("bytesWritten", state.bytesWritten))
            .put("usb", JSONObject().put("accessoryCount", accessories.size).put("hostDeviceCount", devices.size).put("adbUsbSignatureDetected", devices.any { d -> (0 until d.interfaceCount).any { i -> d.getInterface(i).let { it.interfaceClass == 0xff && it.interfaceSubclass == 0x42 && it.interfaceProtocol == 0x01 } } }))
            .put("networkInterfaces", JSONArray().apply { interfaces.forEach { ni -> put(JSONObject().put("name", ni.name).put("up", runCatching { ni.isUp }.getOrDefault(false)).put("loopback", ni.isLoopback).put("virtual", ni.isVirtual)) } })
            .put("pxc", pxc?.let { HeadUnitReport.redact(it) } ?: JSONObject.NULL)
            .put("featureAssessment", JSONObject().apply { featureKeys.forEach { put(it, if (pxc?.has(it) == true) pxc.opt(it) else JSONObject.NULL) } })
            .put("limitations", JSONArray(listOf("PXC metadata is not a shell", "supportRVForAdb is not proof of ADB authentication or shell access", "supportThirdPartyApp does not prove APK sideloading", "Phone USB/network inventory does not enumerate the head-unit filesystem", "No undocumented commands or network port probes were sent")))

        val lines = buildList {
            add("X3Pro Deep Head Unit Diagnostics")
            add("Generated: ${DateFormat.getDateTimeInstance().format(Date(now))}")
            add("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${BuildConfig.GIT_SHA}")
            add("")
            add("1) SESSION / TRANSPORT")
            add("Phase: ${state.phase}; link: ${state.link}")
            add("Accessory: ${state.accessoryManufacturer ?: "-"} / ${state.accessoryModel ?: "-"}")
            add("USB bytes read=${state.bytesRead}, written=${state.bytesWritten}")
            add("Android USB accessories visible: ${accessories.size}; USB host devices visible: ${devices.size}")
            add("")
            add("2) PHONE ENVIRONMENT (NOT HEAD UNIT)")
            add("${Build.MANUFACTURER} / ${Build.BRAND} / ${Build.MODEL} (${Build.DEVICE})")
            add("Android ${Build.VERSION.RELEASE}; API ${Build.VERSION.SDK_INT}")
            add("Network interfaces: ${interfaces.size} (names/state only; no addresses or MACs exported)")
            interfaces.forEach { ni -> add("  ${ni.name}: up=${runCatching { ni.isUp }.getOrDefault(false)}, loopback=${ni.isLoopback}, virtual=${ni.isVirtual}") }
            add("")
            add("3) HEAD UNIT PXC PAYLOAD — REDACTED")
            if (pxc == null) add("No PXC CLIENT_INFO payload cached. Connect via Carbit and refresh.")
            else pxc.keys().asSequence().toList().sorted().forEach { key ->
                val safe = HeadUnitReport.redact(JSONObject().put(key, pxc.opt(key))) as JSONObject
                add("$key: ${safe.opt(key)}")
            }
            add("")
            add("4) REPORTED CONTROL / INSTALLATION CAPABILITIES")
            addAll(controlAssessment)
            add("")
            add("5) FEATURE MATRIX")
            addAll(featureLines)
            add("")
            add("6) EVIDENCE CONCLUSION")
            add("The currently captured evidence proves a Carbit/PXC metadata session only.")
            add("Touch/mirroring/HID flags describe advertised integration features; they do not grant privileged control of the head-unit OS.")
            add("ADB shell, root, package manager, developer menu, and firmware write access remain unverified.")
            add("No port scanning, credential guessing, undocumented PXC commands, shell injection, or firmware writes were performed.")
        }
        latestText = lines.joinToString("\n")
        latestJson = json.toString(2)
        reportView.text = latestText
    }

    private fun reported(json: JSONObject?, key: String): String = when {
        json == null || !json.has(key) -> "NOT REPORTED"
        else -> json.opt(key).toString()
    }

    private fun share(text: String, mime: String, name: String) {
        val send = Intent(Intent.ACTION_SEND).apply { type = mime; putExtra(Intent.EXTRA_SUBJECT, name); putExtra(Intent.EXTRA_TEXT, text) }
        startActivity(Intent.createChooser(send, "Export diagnostics"))
    }

    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value; setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setPadding(0, dp(5), 0, dp(7)); setLineSpacing(dp(3).toFloat(), 1f); setTextIsSelectable(true)
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value; isAllCaps = false; setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
    }

    private fun dp(value: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()
}
