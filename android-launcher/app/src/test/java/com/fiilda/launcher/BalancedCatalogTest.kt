package com.fiilda.launcher

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.ResolveInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BalancedCatalogTest {
    @Test fun secondCatalogDefersStaticIconsAndStillChecksInstalledComponents() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val pm = shadowOf(context.packageManager)
        val pkg = "test.balanced"
        val info = ApplicationInfo().apply { packageName = pkg }
        pm.installPackage(PackageInfo().apply { packageName = pkg; applicationInfo = info })
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.addResolveInfoForIntent(intent, ResolveInfo().apply {
            nonLocalizedLabel = "Mail"
            activityInfo = ActivityInfo().apply {
                applicationInfo = info; packageName = pkg; name = "test.balanced.Mail"
            }
        })
        val id = "$pkg/$pkg.Mail"
        var early = emptyList<LaunchableApp>()
        val all = queryLaunchableApps(context, setOf(id)) { early = it }
        val first = all.first { it.packageName == pkg }
        assertEquals(listOf(id), early.map(::favoriteId))
        assertSame(first, early.single())
        queryLaunchableApps(context, setOf(id, "missing/Missing")) { fail("partial Home") }
        queryLaunchableApps(context, setOf(id, "$pkg@42/$pkg.Mail")) { fail("profile missing") }
        val restored = queryLaunchableApps(context).first { it.packageName == pkg }
        assertEquals(first.label, restored.label)
        assertEquals(first.tileColorArgb, restored.tileColorArgb)
        assertTrue("cached catalog should not eagerly decode Mail", restored.icon is DeferredTileIcon)
        assertNotNull((restored.icon as DeferredTileIcon).load())
        launchableAppIconColorCache.invalidatePackage(pkg)
        val changed = queryLaunchableApps(context).first { it.packageName == pkg }
        assertFalse(changed.icon is DeferredTileIcon)
        pm.removePackage(pkg)
        pm.removeResolveInfosForIntent(intent, pkg)
        assertFalse(queryLaunchableApps(context).any { it.packageName == pkg })
    }
}
