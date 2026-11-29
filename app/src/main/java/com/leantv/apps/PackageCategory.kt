package com.leantv.apps

/**
 * Informational classification only. A category is never a safety verdict:
 * LeanTV does not recommend removing a package based on its name or group.
 */
enum class PackageCategory(val label: String, val description: String) {
    USER(
        label = "User installed",
        description = "Installed by the user or by an app store.",
    ),
    MANUFACTURER(
        label = "Manufacturer",
        description = "Bundled by the TV manufacturer. Purpose varies by model.",
    ),
    GOOGLE(
        label = "Google / Android",
        description = "Part of the Android or Google platform.",
    ),
    ESSENTIAL(
        label = "Essential",
        description = "Core component required for basic TV operation. Do not modify.",
    ),
    UNKNOWN(
        label = "Unknown",
        description = "System package whose purpose has not been verified on this device.",
    ),
}
