package com.example.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.model.CompanionMood

private const val TAG = "AndroidOverlayBridge"

/**
 * Native Android bridge for the system-level floating companion overlay (`SYSTEM_ALERT_WINDOW`).
 * Mirrors `setOverlayEnabled`, `openKotobiApp`, and `returnToAppAndHide`.
 */
object AndroidOverlayBridge {

    const val EXTRA_OPEN_CHAT = "kotobi_extra_open_chat"
    const val EXTRA_RETURNED_FROM_OVERLAY = "kotobi_extra_returned_from_overlay"

    const val EXTRA_COSTUME_ID = "extra_costume_id"
    const val EXTRA_MOOD_CODE = "extra_mood_code"
    const val EXTRA_STREAK_DAYS = "extra_streak_days"
    const val EXTRA_POUT_DAYS = "extra_pout_days"
    const val EXTRA_ROAMING_ENABLED = "extra_roaming_enabled"

    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun openOverlayPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to open overlay permission settings", e)
        }
    }

    fun setOverlayEnabled(
        context: Context,
        enabled: Boolean,
        costumeId: String = "uniform",
        mood: CompanionMood = CompanionMood.NEUTRAL,
        streakDays: Int = 0,
        poutDaysLeft: Int = 0,
        roamingEnabled: Boolean = true
    ) {
        val appCtx = context.applicationContext
        val serviceIntent = Intent(appCtx, CompanionOverlayService::class.java).apply {
            putExtra(EXTRA_COSTUME_ID, costumeId)
            putExtra(EXTRA_MOOD_CODE, mood.code)
            putExtra(EXTRA_STREAK_DAYS, streakDays)
            putExtra(EXTRA_POUT_DAYS, poutDaysLeft)
            putExtra(EXTRA_ROAMING_ENABLED, roamingEnabled)
        }
        if (!enabled) {
            try {
                appCtx.stopService(serviceIntent)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to stop overlay service", e)
            }
            return
        }
        if (!canDrawOverlays(appCtx)) {
            Log.w(TAG, "Cannot start overlay service: SYSTEM_ALERT_WINDOW permission not granted")
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(appCtx, serviceIntent)
            } else {
                appCtx.startService(serviceIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start CompanionOverlayService", e)
        }
    }

    fun openKotobiApp(context: Context) {
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_OPEN_CHAT, true)
        }
        try {
            appCtx.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open KotoBi app from overlay", e)
        }
    }

    fun returnToAppAndHide(context: Context) {
        setOverlayEnabled(context, enabled = false)
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_RETURNED_FROM_OVERLAY, true)
        }
        try {
            appCtx.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to return to KotoBi app from overlay", e)
        }
    }
}
