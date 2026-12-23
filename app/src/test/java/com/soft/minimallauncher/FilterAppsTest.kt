package com.soft.minimallauncher

import org.junit.Assert.assertEquals
import org.junit.Test

class FilterAppsTest {

    private val apps = listOf("Camera", "Google Maps", "Maps Go").map { AppInfo(it, it, "Main") }

    private fun search(query: String) = filterApps(apps, query).map { it.label }

    @Test
    fun blankQueryKeepsAllApps() = assertEquals(apps, filterApps(apps, "  "))

    @Test
    fun matchesIgnoreCaseAndPutPrefixFirst() =
        assertEquals(listOf("Maps Go", "Google Maps"), search("maps"))

    @Test
    fun noMatchGivesEmptyList() = assertEquals(emptyList<String>(), search("xyz"))
}
