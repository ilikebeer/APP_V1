package com.example.app_v1

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class ZugangActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val ergebnis = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(RESULT_CANCELED, ergebnis)

        val rand = (20 * resources.displayMetrics.density).toInt()
        val seite = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(rand, rand, rand, rand)
        }
        fun feld(titel: String, wert: String, art: Int): EditText {
            seite.addView(TextView(this).apply { text = titel })
            return EditText(this).apply {
                setText(wert)
                inputType = art
                seite.addView(this)
            }
        }
        val adresse = feld("MyFritz-Adresse, z. B. https://name.myfritz.net:8111", Zugang.adresse(this), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
        val benutzer = feld("Benutzername", Zugang.benutzer(this), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)
        val passwort = feld("Passwort (leer lassen = unverändert)", "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)

        seite.addView(Button(this).apply {
            text = "Speichern"
            setOnClickListener {
                val a = adresse.text.toString().trim().trimEnd('/')
                val b = benutzer.text.toString().trim()
                val p = passwort.text.toString().ifEmpty { Zugang.passwort(this@ZugangActivity) }
                if (!a.startsWith("https://") || b.isEmpty() || p.isEmpty()) {
                    Toast.makeText(this@ZugangActivity, "Bitte Adresse mit https://, Benutzer und Passwort eingeben", Toast.LENGTH_LONG).show()
                } else {
                    Zugang.speichern(this@ZugangActivity, a, b, p)
                    sendBroadcast(Intent(this@ZugangActivity, HausWidget::class.java).setAction(HausWidget.NEU))
                    setResult(RESULT_OK, ergebnis)
                    finish()
                }
            }
        })
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(seite)
        })
    }
}
