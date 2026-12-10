package hu.flowcontacts.telecom

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.core.content.ContextCompat

object CallActions {

    fun isDefaultDialer(context: Context): Boolean =
        context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_DIALER)

    fun placeCall(context: Context, number: String) {
        if (number.isBlank()) return
        val uri = Uri.fromParts("tel", number, null)
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            // engedély nélkül a tárcsázó nyílik meg a számmal
            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { Toast.makeText(context, "Nincs engedély a híváshoz", Toast.LENGTH_SHORT).show() }
            return
        }
        try {
            context.getSystemService(TelecomManager::class.java).placeCall(uri, Bundle())
        } catch (e: SecurityException) {
            context.startActivity(Intent(Intent.ACTION_CALL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Telefonszám megosztása (rendszer megosztó menü: üzenet, e-mail, chat…). */
    fun shareNumber(context: Context, number: String, name: String? = null) {
        if (number.isBlank()) return
        val text = if (name.isNullOrBlank()) number else "$name: $number"
        runCatching {
            context.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                    "Telefonszám megosztása",
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** Telefonszám a vágólapra. */
    fun copyNumber(context: Context, number: String) {
        if (number.isBlank()) return
        val cm = context.getSystemService(android.content.ClipboardManager::class.java)
        cm?.setPrimaryClip(android.content.ClipData.newPlainText("Telefonszám", number))
        // Android 13+ a rendszer maga jelzi a másolást
        if (android.os.Build.VERSION.SDK_INT < 33) android.widget.Toast.makeText(context, "Szám másolva", android.widget.Toast.LENGTH_SHORT).show()
    }

    fun sendSms(context: Context, number: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}")))
        }
    }

    fun addContact(context: Context, number: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
                    .putExtra(ContactsContract.Intents.Insert.PHONE, number)
            )
        }
    }

    fun openContact(context: Context, contactId: Long) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId.toString()))
            )
        }
    }
}
