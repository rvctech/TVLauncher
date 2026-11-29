package com.leantv.apps

/** A lightweight, UI-safe description of an installed application. */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val className: String? = null,
    val isSystem: Boolean = false,
    val versionName: String? = null,
    val category: PackageCategory = PackageCategory.UNKNOWN,
)
