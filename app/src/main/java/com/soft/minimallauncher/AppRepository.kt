package com.soft.minimallauncher

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import androidx.core.content.edit
import java.text.Collator

/** Reads and opens installed apps, and stores which ones are on the home screen. */
class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val prefs = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)
    private val user = Process.myUserHandle()

    fun loadApps(): List<AppInfo> {
        val collator = Collator.getInstance()
        return launcherApps.getActivityList(null, user)
            .filter { it.componentName.packageName != context.packageName }
            .map {
                AppInfo(
                    label = it.label.toString(),
                    packageName = it.componentName.packageName,
                    activityName = it.componentName.className,
                )
            }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    /** Returns false if the app could not be opened, e.g. it was just removed. */
    fun open(app: AppInfo): Boolean = runCatching {
        launcherApps.startMainActivity(app.component(), user, null, null)
    }.isSuccess

    fun openAppInfo(app: AppInfo): Boolean = runCatching {
        launcherApps.startAppDetailsActivity(app.component(), user, null, null)
    }.isSuccess

    fun loadHomeKeys(): List<String> =
        prefs.getString(KEY_HOME, "").orEmpty().split('\n').filter { it.isNotEmpty() }

    fun saveHomeKeys(keys: List<String>) =
        prefs.edit { putString(KEY_HOME, keys.joinToString("\n")) }

    /** Calls [onChange] when apps change. Returns a function that stops listening. */
    fun observeChanges(onChange: () -> Unit): () -> Unit {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) = onChange()
            override fun onPackageRemoved(packageName: String, user: UserHandle) = onChange()
            override fun onPackageChanged(packageName: String, user: UserHandle) = onChange()
            override fun onPackagesAvailable(
                packageNames: Array<out String>, user: UserHandle, replacing: Boolean,
            ) = onChange()
            override fun onPackagesUnavailable(
                packageNames: Array<out String>, user: UserHandle, replacing: Boolean,
            ) = onChange()
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        return { launcherApps.unregisterCallback(callback) }
    }

    private fun AppInfo.component() = ComponentName(packageName, activityName)

    private companion object {
        const val KEY_HOME = "home_apps"
    }
}
