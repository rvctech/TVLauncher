package com.leantv.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class PackageCategoryTest {

    @Test
    fun `essential packages win over every other rule`() {
        assertEquals(
            PackageCategory.ESSENTIAL,
            PackageInventoryRepository.categorize("com.android.systemui", isSystem = true),
        )
        assertEquals(
            PackageCategory.ESSENTIAL,
            PackageInventoryRepository.categorize("com.google.android.gms", isSystem = true),
        )
    }

    @Test
    fun `manufacturer tv prefix is not swallowed by google prefix`() {
        // Regression: com.android.tv.* was unreachable because the generic
        // com.android. Google rule ran first.
        assertEquals(
            PackageCategory.MANUFACTURER,
            PackageInventoryRepository.categorize("com.android.tv.settings", isSystem = true),
        )
        assertEquals(
            PackageCategory.MANUFACTURER,
            PackageInventoryRepository.categorize("com.samsung.android.tv", isSystem = true),
        )
    }

    @Test
    fun `platform packages are google category`() {
        assertEquals(
            PackageCategory.GOOGLE,
            PackageInventoryRepository.categorize("com.android.providers.media", isSystem = true),
        )
        assertEquals(
            PackageCategory.GOOGLE,
            PackageInventoryRepository.categorize("com.google.android.play.games", isSystem = true),
        )
    }

    @Test
    fun `non-system google-branded apps are user apps`() {
        assertEquals(
            PackageCategory.USER,
            PackageInventoryRepository.categorize("com.google.maps", isSystem = false),
        )
    }

    @Test
    fun `unknown system packages and plain user apps`() {
        assertEquals(
            PackageCategory.UNKNOWN,
            PackageInventoryRepository.categorize("com.example.vendorservice", isSystem = true),
        )
        assertEquals(
            PackageCategory.USER,
            PackageInventoryRepository.categorize("com.example.streaming", isSystem = false),
        )
    }
}
