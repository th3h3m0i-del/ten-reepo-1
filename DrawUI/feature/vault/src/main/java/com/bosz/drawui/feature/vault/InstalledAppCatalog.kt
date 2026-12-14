package com.bosz.drawui.feature.vault

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.bosz.drawui.core.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun queryLaunchableApps(context: Context): List<InstalledAppInfo> =
    withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(
            launcherIntent,
            PackageManager.ResolveInfoFlags.of(0L)
        )
        val seen = LinkedHashSet<String>()
        val items = mutableListOf<InstalledAppInfo>()
        for (info in resolved) {
            val pkg = info.activityInfo?.packageName?.trim().orEmpty()
            if (pkg.isEmpty() || pkg == selfPackage || !seen.add(pkg)) continue
            val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
            items.add(InstalledAppInfo(packageName = pkg, label = label))
        }
        items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }
