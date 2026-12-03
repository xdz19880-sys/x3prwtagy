package app.x3pro.diagnostics

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbManager
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import app.x3pro.connection.ConnectionStateHolder
import java.text.DateFormat
import java.util.Date

/** Read-only ADB capability detector. It never sends ADB packets or changes head-unit settings. */
class ForceAdbDetectionActivity : Activity() {
    private lateinit var reportView: TextView
    private var latestReport: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(24))
            setBackgroundColor(Color.rgb(14, 17, 22))
        }
        root.addView(TextView(this).apply {
            text = "Force ADB Detection"
            setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
        })
        root.addView(TextView(this).apply {
            text = "USB inspection only • No commands sent • No firmware changes"
            setTextColor(Color.LTGRAY); setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(8), 0, dp(14))
        })
        reportView = TextView(this).apply {
            setTextColor(Color.rgb(240, 243, 246)); setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setLineSpacing(dp(4).toFloat(), 1f)
        }
        root.addView(reportView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(actionButton("Scan USB again") { scan() })
        root.addView(actionButton("Copy report") {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("X3Pro ADB detection", latestReport))
            Toast.makeText(this, "Report copied", Toast.LENGTH_SHORT).show()
        })
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
        scan()
    }

    private fun scan() {
        val usb = getSystemService(Context.USB_SERVICE) as UsbManager
        val lines = mutableListOf<String>()
        lines += "Scan time: ${DateFormat.getDateTimeInstance().format(Date())}"
        lines += "\n1) Current X3Pro connection"
        val state = ConnectionStateHolder.snapshot
        lines += "Phase: ${state.phase}"
        lines += "Link: ${state.link}"
        lines += "Accessory: ${state.accessoryManufacturer ?: "-"} / ${state.accessoryModel ?: "-"}"
        lines += "USB bytes received: ${state.bytesRead}; sent: ${state.bytesWritten}"

        lines += "\n2) USB accessories (Android Accessory mode)"
        val accessories = runCatching { usb.accessoryList?.toList().orEmpty() }.getOrDefault(emptyList())
        if (accessories.isEmpty()) lines += "No accessory currently exposed by Android USB Accessory API."
        accessories.forEachIndexed { index, a ->
            lines += "Accessory ${index + 1}: manufacturer=${a.manufacturer ?: "-"}, model=${a.model ?: "-"}, version=${a.version ?: "-"}, uri=${a.uri ?: "-"}"
            lines += "Permission: ${runCatching { usb.hasPermission(a) }.getOrDefault(false)}"
        }

        lines += "\n3) USB host devices and ADB interface signatures"
        val devices = runCatching { usb.deviceList.values.toList() }.getOrDefault(emptyList())
        if (devices.isEmpty()) lines += "No USB host devices exposed to this phone. This is expected when the phone is operating as the USB accessory."
        var adbSignatureFound = false
        devices.forEachIndexed { index, device ->
            lines += "Device ${index + 1}: ${device.deviceName} VID=${device.vendorId} PID=${device.productId}"
            lines += "Class=${device.deviceClass} Subclass=${device.deviceSubclass} Protocol=${device.deviceProtocol}; interfaces=${device.interfaceCount}"
            for (i in 0 until device.interfaceCount) {
                val intf = device.getInterface(i)
                val isAdb = intf.interfaceClass == 0xff && intf.interfaceSubclass == 0x42 && intf.interfaceProtocol == 0x01
                if (isAdb) adbSignatureFound = true
                lines += "  Interface $i: class=0x${intf.interfaceClass.toString(16)} subclass=0x${intf.interfaceSubclass.toString(16)} protocol=0x${intf.interfaceProtocol.toString(16)}${if (isAdb) " [ADB USB signature]" else ""}"
                for (e in 0 until intf.endpointCount) {
                    val ep = intf.getEndpoint(e)
                    lines += "    Endpoint $e: address=0x${ep.address.toString(16)} type=${ep.type} direction=${if (ep.direction == UsbConstants.USB_DIR_IN) "IN" else "OUT"}"
                }
            }
        }
        lines += "ADB USB interface signature: ${if (adbSignatureFound) "DETECTED on a USB host device" else "NOT DETECTED"}"

        lines += "\n4) Head-unit PXC metadata (reported values only)"
        val payload = HeadUnitInspectorStore.payload(this)
        if (payload == null) {
            lines += "No saved PXC payload. Connect through Carbit and reopen this scan."
        } else {
            listOf("HUName", "HUID", "package_name", "pxcVersion", "sdkVersion", "supportRVForAdb", "supportThirdPartyApp", "supportOTAUpdate").forEach { key ->
                lines += "$key: ${if (payload.has(key)) payload.opt(key) else "(not reported)"}"
            }
            lines += "PXC payload received: ${DateFormat.getDateTimeInstance().format(Date(HeadUnitInspectorStore.receivedAt(this)))}"
        }

        lines += "\n5) Result and next step"
        lines += if (adbSignatureFound) {
            "An ADB USB interface signature was found on a USB host device. This does not prove that it is the head unit or that ADB authentication is enabled."
        } else {
            "No direct ADB USB interface is visible to this phone. Your captured CNXN log indicates the head unit initiated an ADB-like transport toward the phone; the phone is the device-side endpoint in that session."
        }
        lines += "The flag supportRVForAdb=true is a capability hint only; it does not expose an ADB shell or authorize enabling it. This detector deliberately does not probe undocumented ports, inject packets, change properties, or write firmware."
        latestReport = lines.joinToString("\n")
        reportView.text = latestReport
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()
}
