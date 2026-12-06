package dev.retro.xperiashade

import android.content.Context

/** Shizuku creates this Binder in its shell/root user-service process, never in the app. */
class ShizukuStatusBarService(context: Context) : AdbStatusBarDaemon(context.applicationInfo.uid)
