package home.cinema.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

private const val REDIRECT_APP = "io.github.toolicious.homeonfire"
private const val BY_TIME = "by-time"

private typealias Choices = List<Pair<String, () -> Unit>>

/** A centred card with a title and a list of choices. */
private fun HomeActivity.showMenu(title: String, items: Choices, focusIndex: Int = 0, aside: Boolean = false) {
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(Color.argb(242, 24, 31, 46), dp(18).toFloat())
        setPadding(dp(14), dp(18), dp(14), dp(14))
    }
    card.addView(text(title, 13f, 160).apply { setPadding(dp(18), 0, dp(18), dp(10)) })
    val rows = items.map { (label, action) -> row(label, action) }
    rows.forEach { card.addView(it, LinearLayout.LayoutParams(MATCH, WRAP)) }
    val scroll = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        addView(card)
    }
    val scrim = FrameLayout(this).apply {
        tag = HomeActivity.MENU
        setBackgroundColor(Color.argb(if (aside) 40 else 120, 3, 7, 14))
    }
    val place = if (aside) Gravity.TOP or Gravity.START else Gravity.CENTER
    scrim.addView(scroll, FrameLayout.LayoutParams(dp(if (aside) 300 else 340), WRAP, place).apply {
        topMargin = dp(24)
        bottomMargin = dp(24)
        marginStart = if (aside) dp(32) else 0
    })
    openLayer(scrim, rows.getOrNull(focusIndex))
}

fun HomeActivity.showSettings(focusIndex: Int = 0) {
    val items = ArrayList<Pair<String, () -> Unit>>()
    items.add("Wallpaper" to { closeAllLayers(); showWallpapers() })
    items.add("Appearance" to { showAppearance() })
    items.add("Clock" to { showClockSettings() })
    items.add("Apps" to { showAppSettings() })
    if (packageManager.getLeanbackLaunchIntentForPackage(REDIRECT_APP) != null) {
        items.add("Home button options" to {
            closeAllLayers()
            start(packageManager.getLeanbackLaunchIntentForPackage(REDIRECT_APP)!!, "Home on Fire")
        })
    }
    items.add("Fire TV settings" to { showSystemSettings() })
    items.add("Amazon Home" to { openAmazonHome() })
    showMenu("Settings", items, focusIndex)
}

private fun HomeActivity.showAppearance(focusIndex: Int = 0) {
    // Apply, then reopen this menu on the same row so it can be pressed again.
    fun row(index: Int, label: String, to: () -> Appearance) = label to {
        closeLayer()
        change(to())
        window.decorView.post { showAppearance(index) }
        Unit
    }
    showMenu("Appearance", listOf(
        row(0, "Dock size: ${look.size.label}") { look.copy(size = look.size.next()) },
        row(1, "Dock glass: ${look.style.label}") { look.copy(style = look.style.next()) },
        row(2, "Dock position: ${look.position.label}") { look.copy(position = look.position.next()) },
        row(3, "Dim wallpaper: ${look.dimming.label}") { look.copy(dimming = look.dimming.next()) },
    ), focusIndex, aside = true)
}

private fun HomeActivity.showClockSettings(focusIndex: Int = 0) {
    fun row(index: Int, label: String, to: () -> Appearance) = label to {
        closeLayer()
        change(to())
        window.decorView.post { showClockSettings(index) }
        Unit
    }
    showMenu("Clock", listOf(
        row(0, "Clock: ${if (look.showClock) "Shown" else "Hidden"}") { look.copy(showClock = !look.showClock) },
        row(1, "Format: ${look.clock.label}") { look.copy(clock = look.clock.next()) },
    ), focusIndex, aside = true)
}

private fun HomeActivity.showAppSettings(focusIndex: Int = 0) {
    val often = prefs.getBoolean("frequent", false)
    val state = if (!often) "Off" else if (frequentRow.childCount == 0) "On, fills as you use apps" else "On"
    showMenu("Apps", listOf(
        "Frequently used row: $state" to {
            prefs.edit().putBoolean("frequent", !often).apply()
            closeLayer()
            render(null)
            window.decorView.post { showAppSettings(0) }
            Unit
        },
        "Hidden apps (${model.hidden.size})" to { showHidden() },
    ), focusIndex)
}

/**
 * With a Home-button redirect running, anything that opens Amazon's own screens is
 * bounced straight back here. These pages are separate from them, so they stay open.
 */
private fun HomeActivity.showSystemSettings() {
    val pages = listOf(
        "Network" to Settings.ACTION_WIFI_SETTINGS,
        "Applications" to Settings.ACTION_APPLICATION_SETTINGS,
        "My Fire TV" to Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
        "Remotes and Bluetooth" to "android.settings.CONTROLLERS_SETTINGS",
        "Accessibility" to Settings.ACTION_ACCESSIBILITY_SETTINGS,
    )
    showMenu("Fire TV settings. For the rest, hold Home, then choose Settings.", pages.map { (label, action) ->
        label to {
            closeAllLayers()
            // CLEAR_TASK: otherwise a settings page left open earlier comes back instead of the one chosen.
            start(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK), label)
        }
    })
}

private fun HomeActivity.openAmazonHome() {
    val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
    if (enabled?.contains(REDIRECT_APP) == true) {
        Toast.makeText(this, "Press Home twice quickly to open Amazon Home", Toast.LENGTH_LONG).show()
    } else {
        closeAllLayers()
        start(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), "Amazon Home")
    }
}

private fun HomeActivity.showHidden() {
    val names = apps.associate { it.id to it.label }
    val items: Choices = model.hidden.filter { it in names }.sortedBy { names[it] }.map { id ->
        "Show ${names[id]}" to {
            save(model.unhide(id))
            closeAllLayers()
            render(id)
        }
    }
    showMenu(if (items.isEmpty()) "No hidden apps" else "Hidden apps", items.ifEmpty { listOf("Back" to { closeLayer() }) })
}

fun HomeActivity.showAppOptions(app: App) {
    val ids = apps.map { it.id }
    val items = ArrayList<Pair<String, () -> Unit>>()
    fun apply(change: LauncherModel) {
        save(change)
        val wasInAllApps = layerDepth > 1
        closeAllLayers()
        render(app.id)
        if (wasInAllApps) showAllApps()
    }
    items.add("Open" to { closeLayer(); open(app, currentFocus ?: window.decorView) })
    if (app.id in model.pinned) {
        val at = model.dock(ids).indexOf(app.id)
        if (at > 0) items.add("Move left" to { apply(model.move(app.id, -1, ids)) })
        if (at >= 0 && at < model.dock(ids).lastIndex) items.add("Move right" to { apply(model.move(app.id, 1, ids)) })
        items.add("Remove from dock" to { apply(model.unpin(app.id)) })
    } else {
        items.add("Add to dock" to { apply(model.pin(app.id)) })
    }
    items.add("Hide app" to { apply(model.hide(app.id)) })
    showMenu(app.label, items)
}

fun HomeActivity.showAllApps() {
    val byId = apps.associateBy { it.id }
    val visible = model.visible(apps.map { it.id }).mapNotNull { byId[it] }
    val grid = GridLayout(this).apply {
        columnCount = 5
        clipChildren = false
        clipToPadding = false
    }
    var first: View? = null
    for (app in visible) {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
        }
        val tile = tile(app, 148)
        if (first == null) first = tile
        cell.addView(tile, LinearLayout.LayoutParams(WRAP, WRAP))
        cell.addView(text(app.label, 13f, 200).apply {
            maxLines = 1
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(150), WRAP).apply { bottomMargin = dp(8) })
        grid.addView(cell)
    }
    val column = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        clipChildren = false
        setPadding(0, dp(28), 0, dp(28))
    }
    column.addView(text("All apps", 22f), LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(16) })
    column.addView(grid, LinearLayout.LayoutParams(WRAP, WRAP))
    column.addView(text("Hold OK on an app for options", 12f, 130),
        LinearLayout.LayoutParams(WRAP, WRAP).apply { topMargin = dp(14) })
    val scroll = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        clipChildren = false
        setBackgroundColor(Color.argb(232, 7, 12, 23))
        addView(column)
    }
    openLayer(scroll, first)
    hideHome()
}

/** A strip of thumbnails over the bare wallpaper; moving along it previews each one full screen. */
fun HomeActivity.showWallpapers(focusKey: String? = null) {
    val all = Backdrop.all(this)
    val current = currentBackdrop().key
    val strip = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(24), 0, dp(24), 0)
    }
    val title = text("", 18f)
    var target: View? = null
    // Decoding a full picture takes a moment, so preview only where the selection rests.
    var pending: Runnable? = null

    fun card(label: String, image: View, onClick: () -> Unit): View {
        val frame = FrameLayout(this).apply {
            isFocusable = true
            isClickable = true
            defaultFocusHighlightEnabled = false
            setPadding(dp(4), dp(4), dp(4), dp(4))
            alpha = 0.6f
            contentDescription = label
            addView(image, FrameLayout.LayoutParams(MATCH, MATCH))
            setOnClickListener { onClick() }
        }
        strip.addView(frame, LinearLayout.LayoutParams(dp(150), dp(88)).apply { marginStart = dp(6); marginEnd = dp(6) })
        return frame
    }

    fun outline(view: View, focused: Boolean) {
        view.background = GradientDrawable().apply {
            setStroke(dp(3), if (focused) Color.WHITE else Color.TRANSPARENT)
            cornerRadius = dp(6).toFloat()
        }
        // Emphasis by brightness: growing the card would get clipped inside the scrolling strip.
        view.animate().alpha(if (focused) 1f else 0.6f).setDuration(150).start()
    }

    for (backdrop in all) {
        val image = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(backdrop.thumbnail(this@showWallpapers))
        }
        val frame = card(backdrop.name, image) {
            prefs.edit().putString("wallpaper", backdrop.key).putBoolean("autoWallpaper", false).apply()
            closeLayer()
        }
        frame.setOnFocusChangeListener { view, focused ->
            outline(view, focused)
            if (focused) {
                title.text = if (backdrop.file == null) backdrop.name else "${backdrop.name}  (hold OK to remove)"
                pending?.let { view.removeCallbacks(it) }
                pending = Runnable { if (view.isFocused) applyWallpaper(backdrop) }.also { view.postDelayed(it, 180) }
            }
        }
        backdrop.file?.let { file ->
            frame.setOnLongClickListener {
                showMenu(backdrop.name, listOf(
                    "Remove this photo" to { file.delete(); closeAllLayers(); applyWallpaper(); showWallpapers() },
                    "Keep it" to { closeLayer() },
                ))
                true
            }
        }
        if (backdrop.key == (focusKey ?: current)) target = frame
    }

    fun textCard(label: String, shown: String, onClick: () -> Unit): View {
        val words = text(shown, 13f).apply {
            gravity = Gravity.CENTER
            background = rounded(Color.argb(200, 30, 40, 60), dp(5).toFloat())
        }
        val frame = card(label, words, onClick)
        frame.setOnFocusChangeListener { view, focused ->
            outline(view, focused)
            if (focused) title.text = label
        }
        return frame
    }
    val auto = prefs.getBoolean("autoWallpaper", false)
    val byTime = textCard("Change with the time of day: sunrise, blue hour, desert night", "By time\n${if (auto) "On" else "Off"}") {
        prefs.edit().putBoolean("autoWallpaper", !auto).apply()
        closeLayer()
        applyWallpaper()
        showWallpapers(BY_TIME)
    }
    if (focusKey == BY_TIME) target = byTime
    textCard("Add one of your own photos", "Import\nphoto") { closeLayer(); importPhoto() }

    val panel = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.argb(150, 4, 9, 18))
        setPadding(0, dp(14), 0, dp(20))
        addView(title, LinearLayout.LayoutParams(WRAP, WRAP).apply { bottomMargin = dp(10) })
        addView(HorizontalScrollView(this@showWallpapers).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            setPadding(0, dp(8), 0, dp(8))
            addView(strip)
        }, LinearLayout.LayoutParams(WRAP, WRAP))
    }
    val layer = FrameLayout(this).apply {
        tag = HomeActivity.PREVIEW
        addView(panel, FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM))
    }
    openLayer(layer, target)
    hideHome()
}

private fun HomeActivity.importPhoto() {
    val permission = Manifest.permission.READ_EXTERNAL_STORAGE
    if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(permission), 1)
    else showImport()
}

fun HomeActivity.showImport() {
    val found = PhotoImport.candidates()
    if (found.isEmpty()) {
        showMenu("No photos found. Put JPG or PNG files in Download or Pictures on the Fire TV.",
            listOf("Back" to { closeLayer() }))
        return
    }
    showMenu("Choose a photo", found.map { file ->
        file.name to {
            closeAllLayers()
            val added = PhotoImport.copy(this, file)
            if (added == null) {
                Toast.makeText(this, "Couldn't read ${file.name}", Toast.LENGTH_LONG).show()
            } else {
                showWallpapers("file:${added.name}")
            }
        }
    })
}
