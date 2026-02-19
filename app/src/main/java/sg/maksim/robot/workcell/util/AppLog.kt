package sg.maksim.robot.workcell.util

import android.util.Log
import sg.maksim.robot.workcell.BuildConfig

/**
 * Small logging wrapper so we can:
 * - keep verbose/debug/info logs in debug builds
 * - restrict release builds to warn/error only
 * - enforce "no direct android.util.Log usage" via static analysis
 */
object AppLog {
    private const val DEFAULT_TAG = "RobotWorkcell"

    fun v(
        tag: String = DEFAULT_TAG,
        message: String,
        tr: Throwable? = null,
    ) {
        if (!BuildConfig.DEBUG) return
        if (tr == null) {
            Log.v(tag, message)
        } else {
            Log.v(tag, message, tr)
        }
    }

    fun d(
        tag: String = DEFAULT_TAG,
        message: String,
        tr: Throwable? = null,
    ) {
        if (!BuildConfig.DEBUG) return
        if (tr == null) {
            Log.d(tag, message)
        } else {
            Log.d(tag, message, tr)
        }
    }

    fun i(
        tag: String = DEFAULT_TAG,
        message: String,
        tr: Throwable? = null,
    ) {
        if (!BuildConfig.DEBUG) return
        if (tr == null) {
            Log.i(tag, message)
        } else {
            Log.i(tag, message, tr)
        }
    }

    fun w(
        tag: String = DEFAULT_TAG,
        message: String,
        tr: Throwable? = null,
    ) {
        if (tr == null) {
            Log.w(tag, message)
        } else {
            Log.w(tag, message, tr)
        }
    }

    fun e(
        tag: String = DEFAULT_TAG,
        message: String,
        tr: Throwable? = null,
    ) {
        if (tr == null) {
            Log.e(tag, message)
        } else {
            Log.e(tag, message, tr)
        }
    }

    fun getStackTraceString(t: Throwable): String = Log.getStackTraceString(t)
}
