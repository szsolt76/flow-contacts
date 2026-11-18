package hu.flowcontacts.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.min

/** Mit csináljon a gyorsfunkció, ha a felhasználó a launcher-menüből kiválasztja. */
enum class ShortcutAction(val label: String) {
    CALL("Hívás"),
    MESSAGE("Üzenet"),
    CONTACT("Névjegy megnyitása"),
}

data class QuickShortcut(
    val id: String,
    val contactId: Long,
    val name: String,
    val number: String,
    val photoUri: String?,
    val action: ShortcutAction,
)

/**
 * Az app ikonján hosszú nyomásra megjelenő menü névjegy-gyorsfunkciói (dinamikus parancsikonok).
 * A lista SharedPreferences-ben él, minden módosítás után újra közzétesszük a launchernek.
 */
object QuickShortcuts {
    const val ACTION = "hu.flowcontacts.QUICK_SHORTCUT"
    const val EXTRA_ACTION = "qs_action"
    const val EXTRA_NUMBER = "qs_number"
    const val EXTRA_CONTACT_ID = "qs_contact_id"

    /** A legtöbb launcher 4 dinamikus elemet mutat a menüben. */
    const val MAX = 4

    private const val PREFS = "quick_shortcuts"
    private const val KEY = "items"

    private val _state = MutableStateFlow<List<QuickShortcut>>(emptyList())
    val state: StateFlow<List<QuickShortcut>> = _state

    private var target: Class<*>? = null

    /** Az [activity] kapja meg a gyorsfunkció-intenteket. Indításkor egyszer hívandó. */
    fun init(context: Context, activity: Class<*>) {
        target = activity
        _state.value = load(context)
    }

    fun add(context: Context, s: QuickShortcut) = save(context, (_state.value + s).take(MAX))

    fun remove(context: Context, id: String) = save(context, _state.value.filterNot { it.id == id })

    fun setAction(context: Context, id: String, action: ShortcutAction) =
        save(context, _state.value.map { if (it.id == id) it.copy(action = action) else it })

    fun move(context: Context, id: String, delta: Int) {
        val list = _state.value.toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j !in list.indices) return
        list.add(j, list.removeAt(i))
        save(context, list)
    }

    /** A rendszer telefonszám-választójából visszakapott sorból névjegyadatok (név, szám, kép). */
    fun fromPickedPhone(context: Context, uri: Uri, action: ShortcutAction): QuickShortcut? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ),
            null, null, null,
        )?.use { c ->
            if (!c.moveToFirst()) return@use null
            val number = c.getString(2).orEmpty()
            QuickShortcut(
                id = "qs_" + System.currentTimeMillis(),
                contactId = c.getLong(0),
                name = c.getString(1) ?: number,
                number = number,
                photoUri = c.getString(3),
                action = action,
            )
        }
    }.getOrNull()

    /** Egy kiválasztott névjegyből (azonosító alapján) gyorsfunkció – az app saját névjegylistájához. */
    fun of(contactId: Long, name: String, number: String, photoUri: String?, action: ShortcutAction) =
        QuickShortcut("qs_" + System.currentTimeMillis(), contactId, name, number, photoUri, action)

    // ---------------------------------------------------------------------------------------

    private fun save(context: Context, list: List<QuickShortcut>) {
        _state.value = list
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id).put("cid", it.contactId).put("name", it.name)
                    .put("num", it.number).put("photo", it.photoUri ?: "").put("act", it.action.name)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
        Thread { publish(context.applicationContext) }.start()
    }

    private fun load(context: Context): List<QuickShortcut> = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            QuickShortcut(
                id = o.getString("id"),
                contactId = o.optLong("cid"),
                name = o.optString("name"),
                number = o.optString("num"),
                photoUri = o.optString("photo").ifBlank { null },
                action = runCatching { ShortcutAction.valueOf(o.optString("act")) }.getOrDefault(ShortcutAction.CALL),
            )
        }
    }.getOrDefault(emptyList())

    /** A launchernek átadott dinamikus parancsikonok frissítése (háttérszálon hívandó). */
    fun publish(context: Context) {
        val cls = target ?: return
        val infos = _state.value.mapIndexed { rank, s ->
            val intent = Intent(context, cls)
                .setAction(ACTION)
                .putExtra(EXTRA_ACTION, s.action.name)
                .putExtra(EXTRA_NUMBER, s.number)
                .putExtra(EXTRA_CONTACT_ID, s.contactId)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val verb = when (s.action) {
                ShortcutAction.CALL -> "Hívás"
                ShortcutAction.MESSAGE -> "Üzenet"
                ShortcutAction.CONTACT -> "Névjegy"
            }
            ShortcutInfoCompat.Builder(context, s.id)
                .setShortLabel(s.name.take(24))
                .setLongLabel("$verb: ${s.name}".take(40))
                .setIcon(icon(context, s))
                .setIntent(intent)
                .setRank(rank)
                .build()
        }
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(context, infos) }
    }

    private fun icon(context: Context, s: QuickShortcut): IconCompat {
        val size = 216 // adaptív ikon: 108dp, a launcher maszkolja
        val photo = s.photoUri?.let { u ->
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(u))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (photo != null) {
            val side = min(photo.width, photo.height)
            val src = android.graphics.Rect((photo.width - side) / 2, (photo.height - side) / 2,
                (photo.width + side) / 2, (photo.height + side) / 2)
            canvas.drawBitmap(photo, src, android.graphics.Rect(0, 0, size, size), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            val hues = intArrayOf(0xFF5C8DF6.toInt(), 0xFF4CAF7A.toInt(), 0xFFE5884E.toInt(),
                0xFFB06AD9.toInt(), 0xFFE0647A.toInt(), 0xFF3FA9B5.toInt())
            canvas.drawColor(hues[abs(s.name.hashCode()) % hues.size])
            val initial = s.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#"
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = size * 0.34f
                textAlign = Paint.Align.CENTER
                typeface = android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL)
            }
            canvas.drawText(initial, size / 2f, size / 2f - (p.descent() + p.ascent()) / 2, p)
        }
        // kis jelvény a művelettel (a biztonsági zónán belül, jobb alul)
        val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when (s.action) {
                ShortcutAction.CALL -> 0xFF21B45B.toInt()
                ShortcutAction.MESSAGE -> 0xFF3E91FF.toInt()
                ShortcutAction.CONTACT -> 0xFF8E8E93.toInt()
            }
        }
        val cx = size * 0.66f; val cy = size * 0.66f; val r = size * 0.09f
        canvas.drawCircle(cx, cy, r + 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawCircle(cx, cy, r, badge)
        return IconCompat.createWithAdaptiveBitmap(out)
    }
}
