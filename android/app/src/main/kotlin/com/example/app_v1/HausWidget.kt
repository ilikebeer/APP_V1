package com.example.app_v1

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Base64
import android.widget.RemoteViews
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.roundToInt

class HausWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = laden(context)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == NEU) laden(context) else super.onReceive(context, intent)
    }

    private fun laden(context: Context) {
        val warten = goAsync()
        thread {
            try {
                zeigen(context)
            } finally {
                warten.finish()
            }
        }
    }

    private fun zeigen(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val wer = ComponentName(context, HausWidget::class.java)
        val v = RemoteViews(context.packageName, R.layout.haus_widget)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        v.setOnClickPendingIntent(R.id.neu, PendingIntent.getBroadcast(context, 1, Intent(context, HausWidget::class.java).setAction(NEU), flags))
        v.setOnClickPendingIntent(R.id.stand, PendingIntent.getActivity(context, 2, Intent(context, ZugangActivity::class.java), flags))

        val uhr = SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date())
        val letzte = context.getSharedPreferences("hausapp_werte", Context.MODE_PRIVATE)
        var kopf: String
        try {
            val w = holen(context)
            val netz = zahl(w, "netz")
            letzte.edit()
                .putString("pv", leistung(w, "pv_ges"))
                .putString("e3", prozent(w, "soc_e3dc"))
                .putString("vic", prozent(w, "soc_vic"))
                .putString("netz", if (netz == null) "–" else (if (netz < 0) "↑ " else "↓ ") + watt(abs(netz)))
                .putString("haus", leistung(w, "haus"))
                .apply()
            kopf = "Haus · $uhr"
        } catch (e: Exception) {
            // Bei einem Fehler bleiben die letzten Werte stehen, nur die Kopfzeile aendert sich.
            kopf = "$uhr · " + (e.message?.takeIf { e is Meldung } ?: "keine Verbindung")
        }
        for ((feld, name) in listOf(R.id.pv to "pv", R.id.e3 to "e3", R.id.vic to "vic", R.id.netz to "netz", R.id.haus to "haus")) {
            v.setTextViewText(feld, letzte.getString(name, "–"))
        }
        v.setTextViewText(R.id.stand, kopf)
        manager.updateAppWidget(wer, v)
    }

    private class Meldung(text: String) : Exception(text)

    private fun holen(context: Context): JSONObject {
        val adresse = Zugang.adresse(context)
        if (adresse.isEmpty()) throw Meldung("Zugang fehlt, hier tippen")
        val c = URL("$adresse/api/live?seq=0").openConnection() as HttpsURLConnection
        try {
            c.connectTimeout = 4000
            c.readTimeout = 4000
            c.instanceFollowRedirects = false
            val login = "${Zugang.benutzer(context)}:${Zugang.passwort(context)}".toByteArray(Charsets.UTF_8)
            c.setRequestProperty("Authorization", "Basic " + Base64.encodeToString(login, Base64.NO_WRAP))
            when (c.responseCode) {
                200 -> return JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONObject("v")
                401 -> throw Meldung("Passwort falsch")
                429 -> throw Meldung("vorübergehend gesperrt")
                else -> throw Meldung("Fehler ${c.responseCode}")
            }
        } finally {
            c.disconnect()
        }
    }

    private fun zahl(w: JSONObject, k: String): Double? = w.optDouble(k).takeUnless { it.isNaN() }
    private fun watt(x: Double) = if (x >= 1000) String.format(Locale.GERMANY, "%.1f kW", x / 1000) else "${x.roundToInt()} W"
    private fun leistung(w: JSONObject, k: String) = zahl(w, k)?.let { watt(it) } ?: "–"
    private fun prozent(w: JSONObject, k: String) = zahl(w, k)?.let { "${it.roundToInt()} %" } ?: "–"

    companion object {
        const val NEU = "com.example.app_v1.WIDGET_NEU"
    }
}
