package br.ufc.vistoria.data

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("config", Context.MODE_PRIVATE)

    var urlScript: String
        get() = sp.getString("url", "") ?: ""
        set(v) = sp.edit().putString("url", v.trim()).apply()

    var token: String
        get() = sp.getString("token", "") ?: ""
        set(v) = sp.edit().putString("token", v.trim()).apply()

    var tecnico: String
        get() = sp.getString("tecnico", "") ?: ""
        set(v) = sp.edit().putString("tecnico", v).apply()

    var vistoriadorId: String
        get() = sp.getString("vistoriadorId", "") ?: ""
        set(v) = sp.edit().putString("vistoriadorId", v).apply()

    var soWifi: Boolean
        get() = sp.getBoolean("soWifi", false)
        set(v) = sp.edit().putBoolean("soWifi", v).apply()

    /** "sistema", "claro" ou "escuro" */
    var tema: String
        get() = sp.getString("tema", "sistema") ?: "sistema"
        set(v) = sp.edit().putString("tema", v).apply()

    val configurado: Boolean get() = urlScript.startsWith("https://") && token.isNotBlank()
}
