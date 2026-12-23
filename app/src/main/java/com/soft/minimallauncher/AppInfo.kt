package com.soft.minimallauncher

data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
) {
    /** Stable id, used as the list key and to store home apps. */
    val key: String get() = "$packageName/$activityName"
}

/** Apps whose name contains [query]; names that start with it come first. */
fun filterApps(apps: List<AppInfo>, query: String): List<AppInfo> {
    val text = query.trim()
    if (text.isEmpty()) return apps
    return apps
        .filter { it.label.contains(text, ignoreCase = true) }
        .sortedByDescending { it.label.startsWith(text, ignoreCase = true) }
}
