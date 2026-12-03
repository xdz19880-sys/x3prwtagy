package app.x3pro.diagnostics

import android.content.Context
import org.json.JSONObject

/** Stores only the latest PXC-reported head-unit payload locally on this device. */
object HeadUnitInspectorStore {
    private const val PREFS = "head_unit_inspector"
    private const val KEY_PAYLOAD = "last_client_info"
    private const val KEY_TIME = "received_at"

    fun update(context: Context, payload: JSONObject) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PAYLOAD, payload.toString())
            .putLong(KEY_TIME, System.currentTimeMillis()).apply()
    }

    fun payload(context: Context): JSONObject? = runCatching {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PAYLOAD, null)?.let(::JSONObject)
    }.getOrNull()

    fun receivedAt(context: Context): Long = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_TIME, 0L)
}
