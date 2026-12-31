package com.example.app_v1

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Zugang zur HausApp. Das Passwort liegt verschluesselt (Android Keystore) nur auf diesem Geraet. */
object Zugang {
    private const val NAME = "hausapp_zugang"

    private fun schluessel(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(NAME, null) as SecretKey?)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(NAME, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    private fun prefs(c: Context) = c.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun adresse(c: Context) = prefs(c).getString("adresse", "") ?: ""
    fun benutzer(c: Context) = prefs(c).getString("benutzer", "") ?: ""

    fun passwort(c: Context): String {
        val teile = prefs(c).getString("passwort", null)?.split(":") ?: return ""
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, schluessel(), GCMParameterSpec(128, Base64.decode(teile[0], Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(teile[1], Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (e: Exception) {
            ""
        }
    }

    fun speichern(c: Context, adresse: String, benutzer: String, passwort: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, schluessel())
        val geheim = cipher.doFinal(passwort.toByteArray(Charsets.UTF_8))
        prefs(c).edit()
            .putString("adresse", adresse)
            .putString("benutzer", benutzer)
            .putString("passwort", Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(geheim, Base64.NO_WRAP))
            .apply()
    }
}
