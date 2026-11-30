package io.owlforge.strata.data

import android.content.Context
import android.os.Build
import java.util.UUID

/** Stable identity of this install. The sync engine will use [id] as the author of every change. */
class DeviceIdentity(context: Context) {
    private val prefs = context.getSharedPreferences("device", Context.MODE_PRIVATE)

    val id: String = prefs.getString("id", null) ?: UUID.randomUUID().toString().also {
        prefs.edit().putString("id", it).apply()
    }

    val name: String = Build.MODEL?.takeIf { it.isNotBlank() } ?: "This device"

    val shortId: String = id.take(6).uppercase()
}
