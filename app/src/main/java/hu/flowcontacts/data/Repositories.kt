package hu.flowcontacts.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone as P
import androidx.core.content.ContextCompat

data class Contact(
    val id: Long,
    val name: String,
    val numbers: List<String>,
    val starred: Boolean = false,
    val photoThumbUri: String? = null,
    val photoUri: String? = null,
    /** Kereséshez: e-mail, cég, beosztás, cím, megjegyzés, becenév – ékezet nélkül, kisbetűvel. */
    val searchText: String = "",
)

data class CallerInfo(val name: String?, val photoUri: String?)

fun normalizeNumber(n: String): String = n.filter { it.isDigit() || it == '+' }

/** Ékezetek nélküli, kisbetűs alak a kereséshez („Kovács” → „kovacs”). */
fun foldText(s: String): String =
    java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()

/** Telefonszám-kulcs párosításhoz: az utolsó 9 számjegy (előtagtól függetlenül egyezik). */
fun numberKey(n: String): String = n.filter { it.isDigit() }.takeLast(9)

/** Kereséshez: +36… és 06… ugyanannak számítson (magyar belföldi előtag). */
fun matchKey(n: String): String {
    val d = normalizeNumber(n).removePrefix("+")
    return if (d.startsWith("06")) "36" + d.drop(2) else d
}

private fun Context.has(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

object ContactsRepository {
    private class Acc(val name: String, val thumb: String?, val photo: String?) {
        val numbers = LinkedHashSet<String>()
        var starred = false
    }

    /** [includeAll]: a telefonszám nélküli névjegyek is (pl. csak e-mail) – a Névjegyek apphoz. */
    fun load(context: Context, includeAll: Boolean = false): List<Contact> {
        if (!context.has(Manifest.permission.READ_CONTACTS)) return emptyList()
        val byId = LinkedHashMap<Long, Acc>()
        context.contentResolver.query(
            P.CONTENT_URI,
            arrayOf(P.CONTACT_ID, P.DISPLAY_NAME_PRIMARY, P.NUMBER, P.STARRED, P.PHOTO_THUMBNAIL_URI, P.PHOTO_URI),
            null, null, "${P.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC",
        )?.use { c ->
            val iId = c.getColumnIndexOrThrow(P.CONTACT_ID)
            val iName = c.getColumnIndexOrThrow(P.DISPLAY_NAME_PRIMARY)
            val iNum = c.getColumnIndexOrThrow(P.NUMBER)
            val iStar = c.getColumnIndexOrThrow(P.STARRED)
            val iThumb = c.getColumnIndexOrThrow(P.PHOTO_THUMBNAIL_URI)
            val iPhoto = c.getColumnIndexOrThrow(P.PHOTO_URI)
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                val name = c.getString(iName) ?: continue
                val num = c.getString(iNum) ?: continue
                val acc = byId.getOrPut(id) { Acc(name, c.getString(iThumb), c.getString(iPhoto)) }
                if (c.getInt(iStar) == 1) acc.starred = true
                // azonos szám különböző formázással csak egyszer jelenjen meg
                if (acc.numbers.none { normalizeNumber(it) == normalizeNumber(num) }) acc.numbers += num
            }
        }
        if (includeAll) {
            runCatching {
                context.contentResolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    arrayOf(
                        ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                        ContactsContract.Contacts.STARRED, ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
                        ContactsContract.Contacts.PHOTO_URI,
                    ),
                    null, null, null,
                )?.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        if (id in byId) continue
                        val name = c.getString(1) ?: continue
                        byId[id] = Acc(name, c.getString(3), c.getString(4)).also { it.starred = c.getInt(2) == 1 }
                    }
                }
            }
            val coll = java.text.Collator.getInstance(java.util.Locale("hu", "HU"))
            val sorted = byId.map { it.key to it.value }.sortedWith { x, y -> coll.compare(x.second.name, y.second.name) }
            byId.clear()
            sorted.forEach { (k, v) -> byId[k] = v }
        }
        // További mezők a kereséshez
        val extra = HashMap<Long, StringBuilder>()
        val mimes = arrayOf(
            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE,
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data.CONTACT_ID, ContactsContract.Data.DATA1, ContactsContract.Data.DATA4, ContactsContract.Data.MIMETYPE),
                "${ContactsContract.Data.MIMETYPE} IN (${mimes.joinToString(",") { "?" }})", mimes, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    if (id !in byId) continue
                    val sb = extra.getOrPut(id) { StringBuilder() }
                    c.getString(1)?.let { sb.append(it).append(' ') }
                    if (c.getString(3) == ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE) {
                        c.getString(2)?.let { sb.append(it).append(' ') } // beosztás (TITLE = DATA4)
                    }
                }
            }
        }
        return byId.map { (id, a) ->
            Contact(id, a.name, a.numbers.toList(), a.starred, a.thumb, a.photo,
                searchText = foldText(extra[id]?.toString().orEmpty()))
        }
    }

    /** Kedvenc (csillagozott) állapot – a Samsung Névjegyekkel közös. */
    fun setStarred(context: Context, contactId: Long, starred: Boolean) {
        if (!context.has(Manifest.permission.WRITE_CONTACTS)) return
        val values = android.content.ContentValues().apply {
            put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
        }
        runCatching {
            context.contentResolver.update(
                Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId.toString()),
                values, null, null,
            )
        }
    }

    /** Hívó neve és (nagy felbontású) képe telefonszám alapján. */
    fun lookup(context: Context, number: String): CallerInfo {
        if (number.isBlank() || !context.has(Manifest.permission.READ_CONTACTS)) return CallerInfo(null, null)
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME, ContactsContract.PhoneLookup.PHOTO_URI),
                null, null, null,
            )?.use { c -> if (c.moveToFirst()) CallerInfo(c.getString(0), c.getString(1)) else null }
        }.getOrNull() ?: CallerInfo(null, null)
    }
}
