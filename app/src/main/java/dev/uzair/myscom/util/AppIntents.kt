package dev.uzair.myscom.util

import android.content.Context
import android.content.Intent
import dev.uzair.myscom.MainActivity

/** Brings the app up on Home, optionally starting one check. */
fun openHome(context: Context, check: Boolean = false) {
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra("destination", "home")
        .putExtra("check_balance", check)
    context.startActivity(intent)
}
