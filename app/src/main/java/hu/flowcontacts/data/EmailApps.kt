package hu.flowcontacts.data

import android.content.Context
import android.content.Intent
import android.net.Uri

data class EmailApp(val pkg: String, val label: String)

/** Levelezőalkalmazások kezelése: választható app, vagy minden alkalommal rákérdez. */
object EmailApps {

    /** A telefonon telepített, mailto: címet kezelő alkalmazások. */
    fun list(context: Context): List<EmailApp> {
        val pm = context.packageManager
        val uri = Uri.parse("mailto:")
        val infos = listOf(Intent.ACTION_SENDTO, Intent.ACTION_VIEW).flatMap { action ->
            runCatching { pm.queryIntentActivities(Intent(action, uri), 0) }.getOrDefault(emptyList())
        }
        return infos
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { EmailApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Levél írása a megadott címre. Ha [pkg] meg van adva, azzal az alkalmazással nyitja meg,
     * különben (vagy ha az nem sikerül) választót mutat a rendszer alapértelmezése helyett.
     */
    fun compose(context: Context, address: String, pkg: String?) {
        val uri = Uri.parse("mailto:${Uri.encode(address, "@.+-_")}")
        if (!pkg.isNullOrBlank()) {
            for (action in listOf(Intent.ACTION_SENDTO, Intent.ACTION_VIEW)) {
                val ok = runCatching {
                    context.startActivity(Intent(action, uri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.isSuccess
                if (ok) return
            }
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(Intent(Intent.ACTION_SENDTO, uri), "E-mail küldése")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
