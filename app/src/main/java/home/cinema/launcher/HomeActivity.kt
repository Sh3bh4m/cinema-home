package home.cinema.launcher

import android.app.Activity
import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PorterDuff
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

internal const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
internal const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

/** The home screen: wallpaper, clock and dock. Menus and pickers are in Screens.kt. */
class HomeActivity : Activity() {
    internal lateinit var prefs: SharedPreferences
    internal lateinit var catalog: AppCatalog
    private lateinit var tileArt: TileArt
    internal lateinit var model: LauncherModel
    internal var apps: List<App> = emptyList()
    internal var look = Appearance()

    private lateinit var root: FrameLayout
    private lateinit var picture: ImageView
    private lateinit var home: FrameLayout
    private lateinit var dockGlass: Glass
    private lateinit var dockRow: LinearLayout
    private lateinit var frequentBox: LinearLayout
    internal lateinit var frequentRow: LinearLayout
    private lateinit var caption: TextView
    private lateinit var captionText: TextView
    private lateinit var clock: TextClock
    private lateinit var clockRule: View
    private lateinit var gear: View

    /** Key of the wallpaper now in [picture]; null when it has been released. */
    private var shown: String? = null

    /** Layers opened on top of home, each with the view to refocus when it closes. */
    private val layers = ArrayList<Pair<View, View?>>()
    private val at = IntArray(2)
    private val refresh = Runnable { refreshApps() }

    private val minuteTick = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            // Only repaints our own screen; never brings the launcher forward.
            if (layers.isEmpty()) applyWallpaper()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("launcher", Context.MODE_PRIVATE)
        catalog = AppCatalog(this)
        tileArt = TileArt(this, catalog)
        model = prefs.getString("model", null)?.let(LauncherModel::decode)
            ?: LauncherModel.firstRun(AppCatalog.PREFERRED, AppCatalog.CLUTTER)
        look = Appearance.load { prefs.all[it] as? String }
        buildHome()
        applyWallpaper()
        apps = AppList.decode(prefs.getString("apps", "").orEmpty()).ifEmpty { catalog.load() }
        render(focus = null)
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(minuteTick, IntentFilter(Intent.ACTION_TIME_TICK))
        applyWallpaper()
        applyClock()
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        // After the first frame, so the check doesn't compete with drawing it.
        root.removeCallbacks(refresh)
        root.postDelayed(refresh, 2500)
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(minuteTick)
        root.removeCallbacks(refresh)
        // Coming back should show the plain home screen. Only the frequent row can change
        // while we're away, so don't redraw every tile unless it is shown.
        closeAllLayers()
        if (prefs.getBoolean("frequent", false)) render(focusedId())
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Give the full-screen picture back while something else is on screen.
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            picture.setImageDrawable(null)
            shown = null
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        closeAllLayers()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Back closes a layer. On the home screen itself it does nothing.
        if (layers.isNotEmpty()) closeLayer()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            val app = appFor(currentFocus)
            if (app != null) showAppOptions(app) else if (layers.isEmpty()) showSettings()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        if (results.firstOrNull() == PackageManager.PERMISSION_GRANTED) showImport()
        else Toast.makeText(this, "Photo import needs access to storage", Toast.LENGTH_LONG).show()
    }

    // region home screen

    private fun buildHome() {
        root = FrameLayout(this)
        picture = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        root.addView(picture, FrameLayout.LayoutParams(MATCH, MATCH))
        home = FrameLayout(this).apply { clipChildren = false }
        root.addView(home, FrameLayout.LayoutParams(MATCH, MATCH))

        val status = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        clock = TextClock(this).apply {
            textSize = 17f
            setTextColor(Color.WHITE)
            setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), Color.argb(120, 0, 0, 0))
        }
        status.addView(clock)
        clockRule = View(this).apply { setBackgroundColor(Color.argb(70, 255, 255, 255)) }
        status.addView(clockRule, LinearLayout.LayoutParams(dp(1), dp(20)).apply { marginStart = dp(14); marginEnd = dp(8) })
        gear = roundButton(R.drawable.ic_settings, 32, "Settings") { showSettings() }
        status.addView(gear)
        home.addView(status, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply {
            topMargin = dp(18)
            marginEnd = dp(24)
        })

        frequentBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
        }
        frequentBox.addView(text("Frequently used", 13f, 170))
        frequentRow = LinearLayout(this).apply { clipChildren = false }
        frequentBox.addView(frequentRow, LinearLayout.LayoutParams(WRAP, WRAP))
        home.addView(frequentBox, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))

        dockGlass = Glass(this)
        dockRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            setPadding(dp(6), 0, dp(6), 0)
        }
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(dockRow, FrameLayout.LayoutParams(WRAP, MATCH))
        }
        // Inset, so that a long dock scrolls out of view inside the rounded ends.
        dockGlass.setPadding(dp(12), 0, dp(12), 0)
        dockGlass.addView(scroll, FrameLayout.LayoutParams(WRAP, MATCH))
        home.addView(dockGlass, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            marginStart = dp(36)
            marginEnd = dp(36)
        })

        captionText = text("", 15f, 235).apply {
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            letterSpacing = 0.02f
        }
        caption = captionText
        home.addView(caption, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM or Gravity.START))

        root.viewTreeObserver.addOnGlobalFocusChangeListener { _, focused ->
            val label = if (layers.isEmpty()) appFor(focused)?.label ?: allAppsLabel(focused) else ""
            if (label.toString() != caption.text.toString()) {
                caption.text = label
                caption.alpha = 0f
                caption.animate().alpha(1f).setDuration(220).start()
            }
        }
        root.viewTreeObserver.addOnPreDrawListener { placeCaption(); true }
        setContentView(root)
        window.setBackgroundDrawable(null)
    }

    /** Sizes and places the dock and its neighbours for the chosen appearance. */
    private fun applyLayout() {
        val panel = look.size.tileDp * 9 / 16 + 34
        val bottom = look.position.bottomDp
        dockGlass.style = look.style
        dockGlass.layoutParams = (dockGlass.layoutParams as FrameLayout.LayoutParams).apply {
            height = dp(panel)
            bottomMargin = dp(bottom)
        }
        caption.layoutParams = (caption.layoutParams as FrameLayout.LayoutParams).apply { bottomMargin = dp(bottom - 30) }
        frequentBox.layoutParams = (frequentBox.layoutParams as FrameLayout.LayoutParams).apply { bottomMargin = dp(bottom + panel + 10) }
    }

    internal fun applyClock() {
        val format = when (look.clock) {
            ClockFormat.H12 -> "h:mm a"
            ClockFormat.H24 -> "HH:mm"
            ClockFormat.SYSTEM -> null
        }
        clock.format12Hour = format ?: "h:mm a"
        clock.format24Hour = format ?: "HH:mm"
        val visibility = if (look.showClock) View.VISIBLE else View.GONE
        clock.visibility = visibility
        clockRule.visibility = visibility
    }

    private fun hourNow() = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    /** The wallpaper that should be on screen now. */
    internal fun currentBackdrop(): Backdrop {
        val stored = prefs.getString("wallpaper", null)
        val auto = prefs.getBoolean("autoWallpaper", false)
        // Built-ins are found without touching the photo folder, to keep startup short.
        val quick = Scenes.choose(stored, listOf(Scenes.BLUE_HOUR, Scenes.SUNRISE, Scenes.DESERT), auto, hourNow())
        if (auto || stored?.startsWith("file:") != true) return Backdrop.builtIn(quick)!!
        val all = Backdrop.all(this)
        val key = Scenes.choose(stored, all.map { it.key }, false, hourNow())
        return all.first { it.key == key }
    }

    /** Shows [backdrop] (or the current choice) with matching glass and dimming, if not already shown. */
    internal fun applyWallpaper(backdrop: Backdrop = currentBackdrop()) {
        val dim = look.dimming.applies(hourNow())
        val state = "${backdrop.key}|$dim"
        if (state == shown) return
        val full = backdrop.full(this)
        val chosen = if (full != null) backdrop else Backdrop.builtIn(Scenes.BLUE_HOUR)!!
        picture.setImageBitmap(full ?: chosen.full(this))
        if (dim) picture.setColorFilter(Color.argb(Backdrop.DIM, 0, 0, 0), PorterDuff.Mode.SRC_ATOP) else picture.clearColorFilter()
        dockGlass.backdrop = chosen.blurred(this)
        dockGlass.dimmed = dim
        shown = state
    }

    internal fun render(focus: String?) {
        applyLayout()
        dockRow.removeAllViews()
        frequentRow.removeAllViews()
        val byId = apps.associateBy { it.id }
        val ids = apps.map { it.id }

        for (id in model.dock(ids)) {
            byId[id]?.let { dockRow.addView(tile(it, look.size.tileDp), tileParams()) }
        }
        if (dockRow.childCount > 0) {
            dockRow.addView(View(this).apply { setBackgroundColor(Color.argb(55, 255, 255, 255)) },
                LinearLayout.LayoutParams(dp(1), dp(look.size.tileDp / 2 - 4)).apply { marginStart = dp(8); marginEnd = dp(12) })
        }
        dockRow.addView(roundButton(R.drawable.ic_apps, 44, "All apps") { showAllApps() })

        val often = if (prefs.getBoolean("frequent", false)) model.frequent(ids, 5) else emptyList()
        for (id in often) byId[id]?.let { frequentRow.addView(tile(it, 92), tileParams()) }
        frequentBox.visibility = if (often.isEmpty()) View.GONE else View.VISIBLE

        val target = findTile(dockRow, focus) ?: findTile(frequentRow, focus) ?: dockRow.getChildAt(0)
        dockRow.post { if (layers.isEmpty()) target?.requestFocus() }
    }

    private fun tileParams() = LinearLayout.LayoutParams(WRAP, WRAP).apply {
        marginStart = dp(-2)
        marginEnd = dp(-2)
    }

    internal fun tile(app: App, widthDp: Int): TileView = TileView(this, widthDp).apply {
        setArt(tileArt.of(app, widthDp), app.label)
        tag = app.id
        setOnClickListener { open(app, it) }
        setOnLongClickListener { showAppOptions(app); true }
    }

    private fun roundButton(icon: Int, sizeDp: Int, label: String, onClick: () -> Unit) = ImageView(this).apply {
        setImageResource(icon)
        contentDescription = label
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        val inset = dp(sizeDp) / 4
        setPadding(inset, inset, inset, inset)
        isFocusable = true
        isClickable = true
        defaultFocusHighlightEnabled = false
        val idle = if (sizeDp > 36) Color.argb(40, 255, 255, 255) else Color.TRANSPARENT
        background = rounded(idle, dp(sizeDp).toFloat())
        setOnFocusChangeListener { view, focused ->
            view.background = rounded(if (focused) Color.argb(120, 255, 255, 255) else idle, dp(sizeDp).toFloat())
            val scale = if (focused) 1.15f else 1f
            view.animate().scaleX(scale).scaleY(scale).setDuration(170).start()
        }
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
    }

    private fun allAppsLabel(view: View?) =
        if (view != null && view.parent === dockRow) view.contentDescription ?: "" else ""

    /**
     * Keeps the name centred under the focused dock item. Runs before every frame, so it
     * stays right through layout passes, scrolling and the focus animation.
     */
    private fun placeCaption() {
        val focused = currentFocus
        if (layers.isNotEmpty() || focused == null || focused.parent !== dockRow) {
            caption.visibility = View.INVISIBLE
            return
        }
        caption.visibility = View.VISIBLE
        focused.getLocationInWindow(at)
        // The location is that of the scaled view's left edge.
        val centre = at[0] + focused.width * focused.scaleX / 2
        val x = centre - caption.width / 2f
        if (caption.translationX != x) caption.translationX = x
    }

    private fun findTile(row: ViewGroup, id: String?): View? =
        (0 until row.childCount).map { row.getChildAt(it) }.firstOrNull { id != null && it.tag == id }

    internal fun focusedId(): String? = currentFocus?.tag as? String

    private fun appFor(view: View?): App? = (view?.tag as? String)?.let { id -> apps.firstOrNull { it.id == id } }

    // endregion
    // region actions

    /** Looks for installed or removed apps without holding up the screen. */
    private fun refreshApps() {
        Thread {
            val now = catalog.load()
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                prefs.edit().putString("apps", AppList.encode(now)).apply()
                if (now != apps) {
                    apps = now
                    closeAllLayers()
                    render(focusedId())
                }
            }
        }.start()
    }

    internal fun open(app: App, from: View) {
        save(model.launched(app.id))
        val intent = Intent(Intent.ACTION_MAIN)
            .setComponent(catalog.component(app))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val zoom = ActivityOptions.makeScaleUpAnimation(from, 0, 0, from.width, from.height)
        start(intent, app.label, zoom.toBundle())
    }

    internal fun start(intent: Intent, name: String, options: Bundle? = null) {
        try {
            startActivity(intent, options)
        } catch (e: Exception) {
            Log.w("CinemaHome", "Couldn't open $name", e)
            Toast.makeText(this, "Couldn't open $name", Toast.LENGTH_SHORT).show()
        }
    }

    internal fun save(changed: LauncherModel) {
        model = changed
        prefs.edit().putString("model", model.encode()).apply()
    }

    /** Stores a new appearance and redraws with it. */
    internal fun change(to: Appearance) {
        look = to
        val edit = prefs.edit()
        to.save().forEach { (key, value) -> edit.putString(key, value) }
        edit.apply()
        applyClock()
        applyWallpaper()
        render(null)
    }

    // endregion
    // region layers

    internal val layerDepth get() = layers.size

    internal fun openLayer(view: View, initialFocus: View?) {
        val below = if (layers.isEmpty()) home else layers.last().first
        layers.add(view to currentFocus)
        (below as ViewGroup).descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        if (below.tag == MENU && view.tag == MENU) below.visibility = View.INVISIBLE
        view.alpha = 0f
        root.addView(view, FrameLayout.LayoutParams(MATCH, MATCH))
        view.animate().alpha(1f).setDuration(140).start()
        view.post { initialFocus?.requestFocus() }
    }

    internal fun closeLayer() {
        val (view, previous) = layers.removeAt(layers.lastIndex)
        root.removeView(view)
        val below = (if (layers.isEmpty()) home else layers.last().first) as ViewGroup
        below.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        below.visibility = View.VISIBLE
        // Closing the wallpaper picker without choosing puts the chosen one back.
        if (view.tag == PREVIEW) applyWallpaper()
        previous?.requestFocus()
    }

    internal fun closeAllLayers() {
        while (layers.isNotEmpty()) closeLayer()
    }

    /** Hides the dock and clock so that a layer can show over the bare wallpaper. */
    internal fun hideHome() {
        home.visibility = View.INVISIBLE
    }

    // endregion

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    internal companion object {
        const val PREVIEW = "preview"
        const val MENU = "menu"
    }
}
