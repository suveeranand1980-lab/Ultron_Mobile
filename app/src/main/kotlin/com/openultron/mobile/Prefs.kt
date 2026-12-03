package com.openultron.mobile

import android.content.Context

/** Keys are stored privately on this phone only. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("ultron", Context.MODE_PRIVATE)

    private fun get(k: String, d: String = "") = sp.getString(k, d) ?: d
    private fun set(k: String, v: String) = sp.edit().putString(k, v.trim()).apply()

    var nvidiaKey: String
        get() = get("nvidiaKey"); set(v) = set("nvidiaKey", v)
    var nvidiaModel: String
        get() = get("nvidiaModel", "nvidia/llama-3.1-nemotron-70b-instruct"); set(v) = set("nvidiaModel", v)
    var openrouterKey: String
        get() = get("openrouterKey"); set(v) = set("openrouterKey", v)
    var openrouterModel: String
        get() = get("openrouterModel", "meta-llama/llama-3.3-70b-instruct:free"); set(v) = set("openrouterModel", v)
    var userName: String
        get() = get("userName"); set(v) = set("userName", v)
}
