package home.cinema.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

/** Installed, launchable apps and their real artwork. */
class AppCatalog(private val context: Context) {
    private val pm = context.packageManager

    /** One entry per package; the TV activity wins over the phone one. Excludes ourselves. */
    fun load(): List<App> {
        val found = LinkedHashMap<String, App>()
        for (category in arrayOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            val query = Intent(Intent.ACTION_MAIN).addCategory(category)
            for (info in pm.queryIntentActivities(query, 0)) {
                val activity = info.activityInfo
                val id = activity.packageName
                if (id == context.packageName || id in SYSTEM_ONLY || id in found) continue
                // Some system screens (Amazon Kids) only Amazon may start; don't offer them.
                val needs = activity.permission
                if (needs != null && context.checkSelfPermission(needs) != PackageManager.PERMISSION_GRANTED) continue
                found[id] = App(id, info.loadLabel(pm).toString(), activity.name)
            }
        }
        return found.values.sortedBy { it.label.lowercase() }
    }

    fun component(app: App) = ComponentName(app.id, app.activity)

    fun banner(app: App): Drawable? = runCatching {
        pm.getActivityBanner(component(app)) ?: pm.getApplicationBanner(app.id)
    }.getOrNull()

    fun icon(app: App): Drawable? = runCatching { pm.getActivityIcon(component(app)) }.getOrNull()

    companion object {
        /** Dock contents on first run, in order. */
        val PREFERRED = listOf(
            "com.amazon.firetv.youtube",
            "com.netflix.ninja",
            "in.startv.hotstar",
            "com.amazon.firebat",
            "com.onemainstream.sonyliv.android",
        )

        /** Amazon shopping and system entries, hidden until the user asks for them. */
        val CLUTTER = setOf(
            "com.amazon.shoptv.firetv.client",
            "com.amazon.minitv.android.app",
            "com.amazon.gamehub",
            "com.amazon.hedwig",
            "com.amazon.vizzini.ftvcds",
            "com.amazon.ssm",
            "com.amazon.ftv.profilepicker",
            "com.amazon.ftv.screensaver",
            "com.amazon.firetv.troubleshooting",
            "com.android.providers.downloads.ui",
        )

        // Amazon's home screen itself; reachable from Settings instead.
        private val SYSTEM_ONLY = setOf("com.amazon.tv.launcher")
    }
}
