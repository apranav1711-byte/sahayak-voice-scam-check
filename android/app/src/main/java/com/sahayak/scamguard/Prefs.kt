package com.sahayak.scamguard

import android.content.Context


object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("sahayak", Context.MODE_PRIVATE)

    fun dark(c: Context) = sp(c).getBoolean("dark", false)
    fun setDark(c: Context, value: Boolean) = sp(c).edit().putBoolean("dark", value).apply()

    fun lang(c: Context): Pack = Messages.byCode(sp(c).getString("lang", "hi") ?: "hi")
    fun setLang(c: Context, code: String) = sp(c).edit().putString("lang", code).apply()

    fun familyName(c: Context): String = sp(c).getString("famName", "") ?: ""
    fun familyNumber(c: Context): String = sp(c).getString("famNum", "") ?: ""
    fun setFamily(c: Context, name: String, number: String) =
        sp(c).edit().putString("famName", name).putString("famNum", number).apply()
}
