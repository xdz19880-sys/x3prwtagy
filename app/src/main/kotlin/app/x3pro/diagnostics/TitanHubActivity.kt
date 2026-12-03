package app.x3pro.diagnostics

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.hardware.usb.UsbManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import app.x3pro.aa.AaPreviewActivity
import app.x3pro.connection.ConnectionStateHolder
import org.json.JSONObject
import java.net.NetworkInterface
import java.text.DateFormat
import java.util.Date

/** TITAN workspace hub. Discovery is read-only; privileged capabilities are never assumed. */
class TitanHubActivity : Activity() {
    private val bg = Color.rgb(12, 17, 25)
    private val panel = Color.rgb(24, 33, 46)
    private val blue = Color.rgb(99, 183, 255)
    private val white = Color.rgb(239, 244, 250)
    private val muted = Color.rgb(165, 180, 198)
    companion object { private const val REQ_APK = 7104 }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(28))
            setBackgroundColor(bg)
        }
        root.addView(label("X3PRO  /  TITAN SUITE", 12f, blue))
        root.addView(label("TITAN Intelligence Center", 27f, white))
        root.addView(label("Nine forensic workspaces • evidence-first • safe by design", 13f, muted))
        root.addView(card("CURRENT SESSION", sessionSummary()))
        root.addView(section("FORENSICS & DISCOVERY"))
        module(root, "TITAN Deep Scanner", "جمع بيانات الهاتف والجهاز والجلسة وإنشاء تقرير شامل") { open(AdvancedHeadUnitDiagnosticsActivity::class.java) }
        module(root, "TITAN USB Forensics", "فحص USB Host وAccessory والواجهات ومؤشرات ADB") { open(ForceAdbDetectionActivity::class.java) }
        module(root, "TITAN PXC Protocol Analyzer", "تحليل بيانات CLIENT_INFO المحفوظة وحقول PXC دون إرسال أوامر") { openPxcAnalyzer() }
        module(root, "TITAN ADB Discovery", "اكتشاف مؤشرات ADB فقط؛ لا تخمين كلمات مرور ولا تجاوز المصادقة") { open(ForceAdbDetectionActivity::class.java) }
        module(root, "TITAN Capability Discovery", "عرض القدرات المعلنة ومقارنتها بما تم إثباته فعلياً") { open(HeadUnitInspectorActivity::class.java) }
        root.addView(section("CONTROL & DEPLOYMENT"))
        module(root, "TITAN Control Center", "فتح أدوات الاتصال والمعاينة المتاحة دون ادعاء تحكم غير مثبت") { showControlCenter() }
        module(root, "TITAN APK Deployment", "اختيار APK وطلب تثبيته عبر مثبت Android الرسمي بموافقة المستخدم") { chooseApk() }
        root.addView(section("INTELLIGENCE & REPORTS"))
        module(root, "TITAN AI Intelligence", "تحليل محلي للأدلة والفجوات والخطوات التالية دون ادعاء اتصال بخدمة AI") { showIntelligence() }
        module(root, "استخراج جميع البيانات دفعة واحدة", "جمع معلومات الشاشة والاتصال وPXC وUSB والهاتف والسجلات في ملف واحد") { exportAllData() }
        root.addView(label("حدود تقنية: ظهور USB أو PXC لا يثبت وجود ADB shell أو root أو صلاحية التحكم. تطبيق Android عادي لا يستطيع التقاط كل حزم USB دون دعم نظامي أو عتاد إضافي.", 12f, muted))
        setContentView(ScrollView(this).apply { isFillViewport = true; addView(root) })
    }

    private fun sessionSummary(): String {
        val s = ConnectionStateHolder.snapshot
        val pxc = HeadUnitInspectorStore.payload(this)
        return "Connection: ${s.phase} / ${s.link}\nAccessory: ${s.accessoryManufacturer ?: "—"} / ${s.accessoryModel ?: "—"}\nUSB bytes RX/TX: ${s.bytesRead} / ${s.bytesWritten}\nPXC CLIENT_INFO: ${if (pxc != null) "CAPTURED" else "NOT CAPTURED"}"
    }

    private fun openPxcAnalyzer() {
        val pxc = HeadUnitInspectorStore.payload(this)
        if (pxc == null) {
            info("PXC Protocol Analyzer", "لا توجد بيانات CLIENT_INFO محفوظة. اتصل بالشاشة عبر Carbit/PXC ثم افتح المحلل مجدداً.")
            return
        }
        val lines = buildString {
            appendLine("TITAN PXC PROTOCOL ANALYZER")
            appendLine("Captured: ${DateFormat.getDateTimeInstance().format(Date(HeadUnitInspectorStore.receivedAt(this@TitanHubActivity)))}")
            appendLine("Source: cached CLIENT_INFO payload (read-only)\n")
            pxc.keys().asSequence().toList().sorted().forEach { key ->
                val safe = HeadUnitReport.redact(JSONObject().put(key, pxc.opt(key))) as JSONObject
                appendLine("$key = ${safe.opt(key)}")
            }
            appendLine("\nInterpretation:")
            appendLine("• Parsed metadata, not raw USB/PXC packet capture.")
            appendLine("• Advertised capability flags do not prove OS-level permissions.")
            appendLine("• No unknown messages were transmitted.")
        }
        showText("TITAN PXC Protocol Analyzer", lines)
    }

    private fun showControlCenter() {
        AlertDialog.Builder(this).setTitle("TITAN Control Center")
            .setMessage("الوظائف المتاحة حالياً:\n\n• الاتصال اللاسلكي من خلال X3Pro\n• معاينة Android Auto على الهاتف\n• أدوات المطور وتصدير السجلات\n\nالتحكم عن بعد بلمس شاشة ARK1668E أو تغيير إعداداتها غير مثبت بعد؛ لن نعرض أزراراً وهمية أو نرسل أوامر غير موثقة.")
            .setNegativeButton("إغلاق", null)
            .setNeutralButton("أدوات المطور") { _, _ -> open(DeveloperToolsActivity::class.java) }
            .setPositiveButton("معاينة Android Auto") { _, _ -> open(AaPreviewActivity::class.java) }.show()
    }

    private fun chooseApk() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/vnd.android.package-archive"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivityForResult(i, REQ_APK) }
            .onFailure { info("APK Deployment", "تعذر فتح منتقي الملفات: ${it.message}") }
    }

    @Deprecated("Uses Android document picker for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_APK || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            AlertDialog.Builder(this).setTitle("السماح بتثبيت APK")
                .setMessage("اسمح لهذا التطبيق بطلب التثبيت من هذا المصدر. سيعرض Android شاشة التأكيد النهائية.")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("فتح الإعدادات") { _, _ -> startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))) }.show()
            return
        }
        runCatching {
            val install = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(install)
        }.onFailure { info("APK Deployment", "تعذر بدء مثبت Android: ${it.message}") }
    }

    private fun showIntelligence() {
        val pxc = HeadUnitInspectorStore.payload(this)
        val s = ConnectionStateHolder.snapshot
        val result = buildList {
            add("Session status: ${s.phase}")
            add("PXC metadata: ${if (pxc != null) "available" else "missing"}")
            add("ADB hint: ${pxc?.opt("supportRVForAdb") ?: "not reported"}")
            add("ADB authentication: NOT VERIFIED")
            add("Root / shell: NOT VERIFIED")
            add("APK installation on head unit: NOT VERIFIED")
            add("Remote touch/control: NOT VERIFIED")
            add("")
            add("Recommended next steps:")
            add(if (pxc == null) "1. Connect through Carbit/PXC and capture CLIENT_INFO." else "1. Compare PXC capability flags with observed session behavior.")
            add("2. Run USB Forensics using the intended USB connection role.")
            add("3. Use documented, user-authorized ADB pairing only if the head unit exposes it.")
            add("4. Export evidence before changing connection settings.")
        }
        showText("TITAN AI Intelligence — Local Analysis", result.joinToString("\n"))
    }

    /** Collects all currently available, read-only evidence into one report and saves it to Downloads. */
    private fun exportAllData() {
        val generatedAt = System.currentTimeMillis()
        val state = ConnectionStateHolder.snapshot
        val pxc = HeadUnitInspectorStore.payload(this)
        val usb = getSystemService(Context.USB_SERVICE) as UsbManager
        val accessories = runCatching { usb.accessoryList?.toList().orEmpty() }.getOrDefault(emptyList())
        val devices = runCatching { usb.deviceList.values.toList() }.getOrDefault(emptyList())
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces()?.toList().orEmpty() }.getOrDefault(emptyList())
        val display = resources.displayMetrics
        val safePxc = pxc?.let { HeadUnitReport.redact(it) as JSONObject }
        val logText = runCatching {
            DiagnosticLogger(this, "ONE_CLICK_EXPORT").latestLogFile()
                .takeIf { it.exists() && it.isFile }?.readText()?.takeLast(1_000_000)
        }.getOrNull()

        val report = buildString {
            appendLine("X3Pro — ONE-CLICK COMPLETE DATA EXPORT")
            appendLine("Generated: ${DateFormat.getDateTimeInstance().format(Date(generatedAt))}")
            appendLine("Mode: read-only; sensitive PXC fields redacted")
            appendLine()
            appendLine("=== 1. X3PRO APP ===")
            appendLine("Version: ${app.x3pro.BuildConfig.VERSION_NAME} (${app.x3pro.BuildConfig.VERSION_CODE})")
            appendLine()
            appendLine("=== 2. PHONE RUNNING X3PRO (NOT THE HEAD UNIT) ===")
            appendLine("Manufacturer: ${Build.MANUFACTURER}")
            appendLine("Brand: ${Build.BRAND}")
            appendLine("Model: ${Build.MODEL}")
            appendLine("Device: ${Build.DEVICE}")
            appendLine("Android: ${Build.VERSION.RELEASE}; API ${Build.VERSION.SDK_INT}")
            appendLine("Display: ${display.widthPixels} x ${display.heightPixels} px; density=${display.densityDpi} dpi")
            appendLine()
            appendLine("=== 3. CARBIT / USB CONNECTION SESSION ===")
            appendLine("Phase: ${state.phase}")
            appendLine("Link: ${state.link}")
            appendLine("Accessory manufacturer: ${state.accessoryManufacturer ?: "NOT REPORTED"}")
            appendLine("Accessory model: ${state.accessoryModel ?: "NOT REPORTED"}")
            appendLine("Bytes received: ${state.bytesRead}")
            appendLine("Bytes sent: ${state.bytesWritten}")
            appendLine("USB accessories visible to Android: ${accessories.size}")
            appendLine("USB host devices visible to phone: ${devices.size}")
            val adbSignature = devices.any { d -> (0 until d.interfaceCount).any { i ->
                d.getInterface(i).let { it.interfaceClass == 0xff && it.interfaceSubclass == 0x42 && it.interfaceProtocol == 0x01 }
            } }
            appendLine("ADB-like USB interface signature detected: $adbSignature")
            appendLine()
            appendLine("=== 4. HEAD UNIT PXC CLIENT_INFO (REDACTED) ===")
            appendLine("Captured: ${if (safePxc != null) "YES" else "NO"}")
            appendLine("Received at: ${if (pxc != null) DateFormat.getDateTimeInstance().format(Date(HeadUnitInspectorStore.receivedAt(this@TitanHubActivity))) else "—"}")
            if (safePxc == null) appendLine("No cached CLIENT_INFO payload. Connect through Carbit/PXC and run export again.")
            else appendLine(safePxc.toString(2))
            appendLine()
            appendLine("=== 5. NETWORK INTERFACE INVENTORY (PHONE ONLY) ===")
            appendLine("Interface count: ${interfaces.size}")
            interfaces.forEach { ni ->
                appendLine("${ni.name}: up=${runCatching { ni.isUp }.getOrDefault(false)}, loopback=${ni.isLoopback}, virtual=${ni.isVirtual}")
            }
            appendLine("No IP addresses or MAC addresses are included.")
            appendLine()
            appendLine("=== 6. ACCESS / CAPABILITY ASSESSMENT ===")
            appendLine("ADB authentication: NOT VERIFIED")
            appendLine("Root / shell access: NOT VERIFIED")
            appendLine("Head-unit APK installation: NOT VERIFIED")
            appendLine("Remote touch/control of head-unit OS: NOT VERIFIED")
            appendLine("PXC capability flags are reported metadata, not proof of privileged access.")
            appendLine()
            appendLine("=== 7. X3PRO DIAGNOSTIC LOG (LATEST FILE, MAX 1 MB) ===")
            appendLine(logText ?: "No diagnostic log available.")
            appendLine()
            appendLine("=== 8. LIMITATIONS ===")
            appendLine("This report contains only data currently exposed to the Android app and cached PXC metadata.")
            appendLine("It does not dump the head-unit filesystem, arbitrary USB packets, private system data, or hidden settings.")
            appendLine("No undocumented commands, port scans, credential guessing, shell injection, or firmware writes were performed.")
        }

        runCatching {
            val dir = getExternalFilesDir(null) ?: cacheDir
            val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(Date(generatedAt))
            val file = java.io.File(dir, "X3Pro-All-Data-$stamp.txt")
            file.writeText(report)
            val savedName = DiagnosticLogger(this, "ONE_CLICK_EXPORT").saveToDownloads(file)
            file.delete()
            if (savedName != null) {
                Toast.makeText(this, "تم استخراج البيانات وحفظها في Downloads: $savedName", Toast.LENGTH_LONG).show()
            } else {
                share(report, "text/plain", "X3Pro-All-Data-$stamp.txt")
            }
        }.onFailure {
            share(report, "text/plain", "X3Pro-All-Data.txt")
            Toast.makeText(this, "تعذر الحفظ المباشر؛ تم فتح المشاركة كبديل", Toast.LENGTH_LONG).show()
        }
    }

    private fun exportReport() {
        val s = ConnectionStateHolder.snapshot
        val pxc = HeadUnitInspectorStore.payload(this)
        val report = buildString {
            appendLine("TITAN REPORT")
            appendLine("Generated: ${DateFormat.getDateTimeInstance().format(Date())}")
            appendLine("App: ${app.x3pro.BuildConfig.VERSION_NAME} (${app.x3pro.BuildConfig.VERSION_CODE})")
            appendLine("Phone: ${Build.MANUFACTURER} ${Build.MODEL}; Android ${Build.VERSION.RELEASE}; API ${Build.VERSION.SDK_INT}")
            appendLine("Connection: ${s.phase}; link=${s.link}; accessory=${s.accessoryManufacturer ?: "-"}/${s.accessoryModel ?: "-"}")
            appendLine("USB RX/TX: ${s.bytesRead}/${s.bytesWritten}")
            appendLine("PXC: ${if (pxc != null) "captured" else "not captured"}")
            appendLine("ADB/root/shell/head-unit APK install: not verified\n")
            appendLine("PXC payload (redacted):")
            appendLine(pxc?.let { payload ->
                HeadUnitReport.redact(payload)?.let { redacted ->
                    if (redacted is JSONObject) redacted.toString(2) else redacted.toString()
                }
            } ?: "null")
            appendLine("\nLimitations: Android app-level USB APIs do not provide arbitrary bus sniffing; PXC metadata is not shell access; no undocumented commands or firmware writes were performed.")
        }
        val json = JSONObject().put("schema", "titan.report.v1")
            .put("generatedAtEpochMs", System.currentTimeMillis())
            .put("appVersion", app.x3pro.BuildConfig.VERSION_NAME)
            .put("connection", JSONObject().put("phase", s.phase.toString()).put("link", s.link.toString()).put("bytesRead", s.bytesRead).put("bytesWritten", s.bytesWritten))
            .put("pxc", pxc?.let { HeadUnitReport.redact(it) } ?: JSONObject.NULL)
            .put("assessment", JSONObject().put("adb", "NOT_VERIFIED").put("root", "NOT_VERIFIED").put("headUnitApkInstall", "NOT_VERIFIED").put("remoteControl", "NOT_VERIFIED"))
            .put("limitations", org.json.JSONArray(listOf("No arbitrary USB bus capture", "PXC metadata is not shell access", "No undocumented commands sent"))).toString(2)
        val choices = arrayOf("مشاركة التقرير النصي", "مشاركة تقرير JSON", "نسخ التقرير النصي")
        AlertDialog.Builder(this).setTitle("TITAN Reports & Export").setItems(choices) { _, which ->
            when (which) {
                0 -> share(report, "text/plain", "TITAN-report.txt")
                1 -> share(json, "application/json", "TITAN-report.json")
                2 -> {
                    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("TITAN report", report))
                    Toast.makeText(this, "تم نسخ التقرير", Toast.LENGTH_SHORT).show()
                }
            }
        }.show()
    }

    private fun module(root: LinearLayout, title: String, subtitle: String, action: () -> Unit) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(13), dp(15), dp(13))
            // One accessible click target for the entire card. A native ripple
            // gives immediate touch feedback while passive child labels leave
            // click and accessibility focus on the parent.
            val shape = GradientDrawable().apply {
                setColor(panel)
                cornerRadius = dp(12).toFloat()
            }
            background = RippleDrawable(
                ColorStateList.valueOf(Color.argb(52, 99, 183, 255)),
                shape,
                null,
            )
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = false
            minimumHeight = dp(68)
            contentDescription = "$title. $subtitle"
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(9) }
        }
        item.addView(label(title, 16f, white))
        item.addView(label(subtitle, 12f, muted))
        root.addView(item)
    }

    private fun card(title: String, content: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(14)); setBackgroundColor(panel)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) }
        addView(label(title, 12f, blue)); addView(label(content, 13f, white))
    }
    private fun section(value: String) = label(value, 12f, blue).apply { setPadding(0, dp(20), 0, dp(4)) }
    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value; setTextColor(color); setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        setPadding(0, dp(3), 0, dp(4)); setLineSpacing(dp(3).toFloat(), 1f)
        // Keep labels passive so taps and accessibility focus stay on the card.
        setTextIsSelectable(false)
        isClickable = false
        isFocusable = false
        importantForAccessibility = ViewGroup.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private fun showText(title: String, content: String) {
        val v = TextView(this).apply { text = content; setTextColor(white); setTextSize(14f); setPadding(dp(18), dp(12), dp(18), dp(12)); setTextIsSelectable(true) }
        AlertDialog.Builder(this).setTitle(title).setView(ScrollView(this).apply { addView(v) }).setPositiveButton("إغلاق", null).show()
    }
    private fun info(title: String, message: String) = AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("حسناً", null).show()
    private fun share(content: String, mime: String, name: String) {
        val i = Intent(Intent.ACTION_SEND).apply { type = mime; putExtra(Intent.EXTRA_SUBJECT, name); putExtra(Intent.EXTRA_TEXT, content) }
        startActivity(Intent.createChooser(i, "Export $name"))
    }
    private fun open(clazz: Class<*>) = startActivity(Intent(this, clazz))
    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()
}
