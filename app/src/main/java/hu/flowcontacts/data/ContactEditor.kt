package hu.flowcontacts.data

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Photo
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts
import java.io.ByteArrayOutputStream

/** Típusos érték (telefonszám, e-mail) – a type a ContactsContract TYPE_* konstansa. */
data class Labeled(val value: String, val type: Int)

/** Hová kerüljön egy új névjegy. null típus/név = a telefon helyi tárolója. */
data class ContactAccount(val type: String?, val name: String?) {
    val label: String
        get() = when {
            type == null -> "Telefon"
            type == "com.google" -> "Google · $name"
            type.contains("sec.contact.phone") -> "Telefon"
            type.contains("sim", ignoreCase = true) -> "SIM-kártya"
            else -> name ?: type
        }
}

data class ContactDetails(
    val contactId: Long? = null,
    val rawContactId: Long? = null,
    val familyName: String = "",
    val givenName: String = "",
    val displayName: String = "",
    val phones: List<Labeled> = emptyList(),
    val emails: List<Labeled> = emptyList(),
    val company: String = "",
    val jobTitle: String = "",
    val address: String = "",
    val birthday: String = "",
    val note: String = "",
    val photoUri: String? = null,
    val starred: Boolean = false,
    val account: ContactAccount? = null,
) {
    val title: String
        get() = displayName.ifBlank { listOf(familyName, givenName).filter { it.isNotBlank() }.joinToString(" ") }
            .ifBlank { phones.firstOrNull()?.value ?: "Névtelen" }
}

object PhoneTypes {
    val options = listOf(
        Phone.TYPE_MOBILE to "Mobil",
        Phone.TYPE_HOME to "Otthoni",
        Phone.TYPE_WORK to "Munkahelyi",
        Phone.TYPE_MAIN to "Fő",
        Phone.TYPE_OTHER to "Egyéb",
    )
    fun label(type: Int) = options.firstOrNull { it.first == type }?.second ?: "Egyéb"
}

object EmailTypes {
    val options = listOf(
        Email.TYPE_HOME to "Otthoni",
        Email.TYPE_WORK to "Munkahelyi",
        Email.TYPE_MOBILE to "Mobil",
        Email.TYPE_OTHER to "Egyéb",
    )
    fun label(type: Int) = options.firstOrNull { it.first == type }?.second ?: "Egyéb"
}

/** Teljes névjegykezelés a ContactsContract-on keresztül (külső app nélkül). */
object ContactEditor {

    private val MANAGED_MIMES = listOf(
        StructuredName.CONTENT_ITEM_TYPE, Phone.CONTENT_ITEM_TYPE, Email.CONTENT_ITEM_TYPE,
        Organization.CONTENT_ITEM_TYPE, StructuredPostal.CONTENT_ITEM_TYPE,
        Note.CONTENT_ITEM_TYPE, Event.CONTENT_ITEM_TYPE,
    )

    /**
     * Névjegy betöltése. [rawOnly] = true esetén csak egyetlen (szerkeszthető) nyers névjegy
     * adatait adja vissza – így összevont névjegyeknél sem keletkezik duplikáció mentéskor.
     */
    fun load(context: Context, contactId: Long, rawOnly: Boolean = false): ContactDetails? {
        val cr = context.contentResolver
        var displayName = ""
        var starred = false
        var photo: String? = null
        cr.query(
            ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId),
            arrayOf(
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.STARRED,
                ContactsContract.Contacts.PHOTO_URI,
            ), null, null, null,
        )?.use { c ->
            if (!c.moveToFirst()) return null
            displayName = c.getString(0).orEmpty()
            starred = c.getInt(1) == 1
            photo = c.getString(2)
        } ?: return null

        // Az első nyers névjegy – ezt szerkesztjük
        var rawId: Long? = null
        var account: ContactAccount? = null
        cr.query(
            RawContacts.CONTENT_URI,
            arrayOf(RawContacts._ID, RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME),
            "${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0", arrayOf(contactId.toString()),
            "${RawContacts._ID} ASC",
        )?.use { c ->
            if (c.moveToFirst()) {
                rawId = c.getLong(0)
                account = ContactAccount(c.getString(1), c.getString(2))
            }
        }

        var family = ""; var given = ""; var company = ""; var title = ""
        var address = ""; var birthday = ""; var note = ""
        val phones = ArrayList<Labeled>(); val emails = ArrayList<Labeled>()

        val selection = if (rawOnly && rawId != null) "${Data.RAW_CONTACT_ID}=?" else "${Data.CONTACT_ID}=?"
        val arg = if (rawOnly && rawId != null) rawId.toString() else contactId.toString()
        cr.query(
            Data.CONTENT_URI,
            arrayOf(Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3, Data.DATA4),
            selection, arrayOf(arg), null,
        )?.use { c ->
            while (c.moveToNext()) {
                val d1 = c.getString(1).orEmpty()
                when (c.getString(0)) {
                    StructuredName.CONTENT_ITEM_TYPE -> {
                        if (given.isBlank()) given = c.getString(2).orEmpty()   // GIVEN_NAME = DATA2
                        if (family.isBlank()) family = c.getString(3).orEmpty() // FAMILY_NAME = DATA3
                    }
                    Phone.CONTENT_ITEM_TYPE -> if (d1.isNotBlank() &&
                        phones.none { normalizeNumber(it.value) == normalizeNumber(d1) }
                    ) phones += Labeled(d1, c.getInt(2))
                    Email.CONTENT_ITEM_TYPE -> if (d1.isNotBlank() && emails.none { it.value.equals(d1, true) })
                        emails += Labeled(d1, c.getInt(2))
                    Organization.CONTENT_ITEM_TYPE -> {
                        if (company.isBlank()) company = d1
                        if (title.isBlank()) title = c.getString(4).orEmpty() // TITLE = DATA4
                    }
                    StructuredPostal.CONTENT_ITEM_TYPE -> if (address.isBlank()) address = d1
                    Note.CONTENT_ITEM_TYPE -> if (note.isBlank()) note = d1
                    Event.CONTENT_ITEM_TYPE -> if (c.getInt(2) == Event.TYPE_BIRTHDAY) birthday = d1
                }
            }
        }
        return ContactDetails(
            contactId = contactId, rawContactId = rawId,
            familyName = family, givenName = given, displayName = displayName,
            phones = phones, emails = emails, company = company, jobTitle = title,
            address = address, birthday = birthday, note = note,
            photoUri = photo, starred = starred, account = account,
        )
    }

    /** Elérhető fiókok (ahol már vannak névjegyek) + a telefon helyi tárolója. */
    fun accounts(context: Context): List<ContactAccount> {
        val set = LinkedHashMap<String, Pair<ContactAccount, Int>>()
        context.contentResolver.query(
            RawContacts.CONTENT_URI,
            arrayOf(RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME),
            "${RawContacts.DELETED}=0", null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val a = ContactAccount(c.getString(0), c.getString(1))
                if (a.type?.contains("sim", true) == true) continue
                val key = "${a.type}|${a.name}"
                val prev = set[key]
                set[key] = a to ((prev?.second ?: 0) + 1)
            }
        }
        val list = set.values.sortedByDescending { it.second }.map { it.first }.toMutableList()
        if (list.none { it.label == "Telefon" }) list += ContactAccount(null, null)
        return list
    }

    /**
     * Mentés (új vagy meglévő). [newPhoto] JPEG bájtok, [removePhoto] a régi kép törlése.
     * Visszaadja a névjegy (contact) azonosítóját.
     */
    fun save(
        context: Context,
        d: ContactDetails,
        newPhoto: ByteArray? = null,
        removePhoto: Boolean = false,
        account: ContactAccount? = null,
    ): Long? {
        val ops = ArrayList<ContentProviderOperation>()
        val isNew = d.rawContactId == null

        fun insertData(): ContentProviderOperation.Builder {
            val b = ContentProviderOperation.newInsert(Data.CONTENT_URI)
            return if (isNew) b.withValueBackReference(Data.RAW_CONTACT_ID, 0)
            else b.withValue(Data.RAW_CONTACT_ID, d.rawContactId)
        }

        if (isNew) {
            ops += ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                .withValue(RawContacts.ACCOUNT_TYPE, account?.type)
                .withValue(RawContacts.ACCOUNT_NAME, account?.name)
                .build()
        } else {
            // a kezelt adattípusokat töröljük, majd újra beírjuk
            val placeholders = MANAGED_MIMES.joinToString(",") { "?" }
            ops += ContentProviderOperation.newDelete(Data.CONTENT_URI)
                .withSelection(
                    "${Data.RAW_CONTACT_ID}=? AND ${Data.MIMETYPE} IN ($placeholders)",
                    arrayOf(d.rawContactId.toString()) + MANAGED_MIMES,
                ).build()
            if (newPhoto != null || removePhoto) {
                ops += ContentProviderOperation.newDelete(Data.CONTENT_URI)
                    .withSelection(
                        "${Data.RAW_CONTACT_ID}=? AND ${Data.MIMETYPE}=?",
                        arrayOf(d.rawContactId.toString(), Photo.CONTENT_ITEM_TYPE),
                    ).build()
            }
        }

        if (d.givenName.isNotBlank() || d.familyName.isNotBlank()) {
            ops += insertData()
                .withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                .withValue(StructuredName.GIVEN_NAME, d.givenName.trim())
                .withValue(StructuredName.FAMILY_NAME, d.familyName.trim())
                .build()
        }
        d.phones.filter { it.value.isNotBlank() }.forEach { p ->
            ops += insertData()
                .withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                .withValue(Phone.NUMBER, p.value.trim())
                .withValue(Phone.TYPE, p.type)
                .build()
        }
        d.emails.filter { it.value.isNotBlank() }.forEach { e ->
            ops += insertData()
                .withValue(Data.MIMETYPE, Email.CONTENT_ITEM_TYPE)
                .withValue(Email.ADDRESS, e.value.trim())
                .withValue(Email.TYPE, e.type)
                .build()
        }
        if (d.company.isNotBlank() || d.jobTitle.isNotBlank()) {
            ops += insertData()
                .withValue(Data.MIMETYPE, Organization.CONTENT_ITEM_TYPE)
                .withValue(Organization.COMPANY, d.company.trim())
                .withValue(Organization.TITLE, d.jobTitle.trim())
                .withValue(Organization.TYPE, Organization.TYPE_WORK)
                .build()
        }
        if (d.address.isNotBlank()) {
            ops += insertData()
                .withValue(Data.MIMETYPE, StructuredPostal.CONTENT_ITEM_TYPE)
                .withValue(StructuredPostal.FORMATTED_ADDRESS, d.address.trim())
                .withValue(StructuredPostal.TYPE, StructuredPostal.TYPE_HOME)
                .build()
        }
        if (d.birthday.isNotBlank()) {
            ops += insertData()
                .withValue(Data.MIMETYPE, Event.CONTENT_ITEM_TYPE)
                .withValue(Event.START_DATE, d.birthday.trim())
                .withValue(Event.TYPE, Event.TYPE_BIRTHDAY)
                .build()
        }
        if (d.note.isNotBlank()) {
            ops += insertData()
                .withValue(Data.MIMETYPE, Note.CONTENT_ITEM_TYPE)
                .withValue(Note.NOTE, d.note.trim())
                .build()
        }
        if (newPhoto != null) {
            ops += insertData()
                .withValue(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE)
                .withValue(Photo.PHOTO, newPhoto)
                .withValue(Data.IS_SUPER_PRIMARY, 1)
                .build()
        }

        val results = context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
        val rawId = if (isNew) results.firstOrNull()?.uri?.let { ContentUris.parseId(it) } else d.rawContactId
        if (rawId == null) return d.contactId

        var contactId = d.contactId
        context.contentResolver.query(
            ContentUris.withAppendedId(RawContacts.CONTENT_URI, rawId),
            arrayOf(RawContacts.CONTACT_ID), null, null, null,
        )?.use { c -> if (c.moveToFirst()) contactId = c.getLong(0) }

        if (contactId != null && isNew && d.starred) ContactsRepository.setStarred(context, contactId!!, true)
        return contactId
    }

    fun delete(context: Context, contactId: Long) {
        context.contentResolver.delete(
            ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), null, null,
        )
    }

    fun findContactId(context: Context, number: String): Long? {
        if (number.isBlank()) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        return runCatching {
            context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }
        }.getOrNull()
    }

    /** Kiválasztott kép betöltése, kicsinyítése (max. 720 px) és JPEG-be tömörítése. */
    fun readPhoto(context: Context, uri: Uri): ByteArray? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 720 && bounds.outHeight / (sample * 2) >= 720) sample *= 2
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        // négyzetre vágás középről
        val side = minOf(bmp.width, bmp.height)
        val square = Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
        val scaled = if (side > 720) Bitmap.createScaledBitmap(square, 720, 720, true) else square
        ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.toByteArray()
        }
    }.getOrNull()
}
