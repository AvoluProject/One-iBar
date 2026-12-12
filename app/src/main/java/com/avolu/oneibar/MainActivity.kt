package com.avolu.oneibar

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Space
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** Native control center for the One iBar SystemUI module. */
class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var statusText: TextView
    private var config = OneIBarConfig()
    private val prefs by lazy { getSharedPreferences("oneibar_ui", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureSystemBars()
        config = loadConfig()
        buildUi()
        persistConfig()
    }

    private fun configureSystemBars() {
        window.statusBarColor = PAGE
        window.navigationBarColor = PAGE
        var flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        window.decorView.systemUiVisibility = flags
    }

    private fun loadConfig(): OneIBarConfig {
        val local = prefs.getString("config", null)
        val secure = try {
            Settings.Secure.getString(contentResolver, OneIBarConfig.SECURE_KEY)
        } catch (_: Throwable) { null }
        return OneIBarConfig.fromJson(local ?: secure)
    }

    private fun buildUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(32))
            setBackgroundColor(PAGE)
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(root, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        setContentView(scroll)

        addHeader()
        addPreviewCard()
        addPermissionCard()

        addSection("STATUS BAR", "Choose which indicators appear in the SystemUI cluster.")
        addToggle("One iBar", "Enable the custom in-memory indicator group.", config.enabled) {
            config = config.copy(enabled = it); persistConfig()
        }
        addToggle("Cellular signal", "Four stepped bars with the current signal level.", config.showSignal) {
            config = config.copy(showSignal = it); persistConfig()
        }
        addToggle("Wi-Fi", "Three rounded arcs and the filled lower glyph.", config.showWifi) {
            config = config.copy(showWifi = it); persistConfig()
        }
        addToggle("Battery capsule", "Filled battery body with a separate terminal cap.", config.showBattery) {
            config = config.copy(showBattery = it); persistConfig()
        }
        addToggle("Network technology", "Optional 4G, LTE, 5G or 5G+ label before signal.", config.showNetworkLabel) {
            config = config.copy(showNetworkLabel = it); persistConfig()
        }
        addToggle("Battery percentage", "Show the charge percentage inside the capsule.", config.showBatteryPercent) {
            config = config.copy(showBatteryPercent = it); persistConfig()
        }
        addToggle("iOS clock styling", "Keep Samsung's clock source and adjust typography only.", config.styleClock) {
            config = config.copy(styleClock = it); persistConfig()
        }

        addSection("NETWORK & APPEARANCE", "Set the radio label and indicator contrast.")
        addDropdown("Network label mode", "AUTO follows the active mobile network type.",
            listOf("AUTO", "4G", "LTE", "5G", "5G+", "OFF"), config.networkMode) {
            config = config.copy(networkMode = it); persistConfig()
        }
        addDropdown("Icon appearance", "Choose automatic tint or force a light/dark glyph.",
            listOf("AUTO", "LIGHT", "DARK"), config.themeMode) {
            config = config.copy(themeMode = it); persistConfig()
        }

        addSection("GEOMETRY", "Calibrate proportions and alignment for Samsung's status bar.")
        addPresetRow()
        addSeek("Icon scale", config.scalePercent, 85, 115, "%") {
            config = config.copy(scalePercent = it); persistConfig()
        }
        addSeek("Icon spacing", config.gapDp, 2, 10, " dp") {
            config = config.copy(gapDp = it); persistConfig()
        }
        addSeek("Vertical offset", config.verticalOffsetDp, -3, 3, " dp") {
            config = config.copy(verticalOffsetDp = it); persistConfig()
        }
        addSeek("Cluster horizontal offset", config.horizontalOffsetDp, -6, 6, " dp") {
            config = config.copy(horizontalOffsetDp = it); persistConfig()
        }
        addSeek("Battery position", config.batteryOffsetDp, -4, 4, " dp") {
            config = config.copy(batteryOffsetDp = it); persistConfig()
        }
        addSeek("Clock scale", config.clockScalePercent, 90, 110, "%") {
            config = config.copy(clockScalePercent = it); persistConfig()
        }

        addSection("MOTION", "Tune small indicator refresh and visibility transitions.")
        addToggle("Enable animations", "Animate indicator refresh and status bar transitions.", config.animate) {
            config = config.copy(animate = it); persistConfig()
        }
        addSeek("Animation duration", config.animationMs, 80, 360, " ms") {
            config = config.copy(animationMs = it); persistConfig()
        }

        addSection("PROFILES", "Export a profile or restore one from JSON.")
        val profiles = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        profiles.addView(actionButton("Copy JSON", false) { exportProfile() },
            LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(5) })
        profiles.addView(actionButton("Import JSON", false) { importProfile() },
            LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginStart = dp(5) })
        root.addView(profiles, topMargin(8))
        root.addView(actionButton("Reset all settings", false) {
            config = OneIBarConfig()
            persistConfig()
            Toast.makeText(this, "Settings reset to defaults.", Toast.LENGTH_SHORT).show()
            recreate()
        }, topMargin(12))
        addFooter()
        updatePermissionStatus()
    }

    private fun addHeader() {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(22))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(PURPLE_DARK, PURPLE, Color.rgb(117, 92, 224))
            ).apply { cornerRadius = dp(24).toFloat() }
            elevation = dp(3).toFloat()
        }
        card.addView(label("AVOLU PROJECT  /  SYSTEMUI MODULE", 10f, true, Color.rgb(235, 224, 255)))
        card.addView(label("One iBar", 31f, true, Color.WHITE), topMargin(7))
        card.addView(label("iOS 27 status indicators for Samsung One UI", 13f, false,
            Color.rgb(245, 239, 255)), topMargin(3))
        val version = TextView(this).apply {
            text = "0.3.0  •  ALPHA 02"
            textSize = 10f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(11), dp(7), dp(11), dp(7))
            background = GradientDrawable().apply {
                setColor(Color.argb(42, 255, 255, 255))
                cornerRadius = dp(30).toFloat()
                setStroke(dp(1), Color.argb(70, 255, 255, 255))
            }
        }
        card.addView(version, topMargin(15))
        root.addView(card)
    }

    private fun addPreviewCard() {
        val card = surfaceCard()
        card.addView(label("DESIGN PREVIEW", 10f, true, MUTED))
        card.addView(label("iOS 27 icon geometry", 18f, true, INK), topMargin(4))
        card.addView(label("The same Canvas glyph renderer used by SystemUI.", 12f, false, MUTED),
            topMargin(3))
        card.addView(label("DARK STATUS BAR", 9f, true, MUTED), topMargin(15))
        card.addView(statusBarPreview(true), topMargin(6))
        card.addView(label("LIGHT STATUS BAR", 9f, true, MUTED), topMargin(12))
        card.addView(statusBarPreview(false), topMargin(6))
        card.addView(label("Cellular  •  Wi-Fi  •  Filled battery capsule", 11f, false, MUTED)
            .apply { gravity = Gravity.CENTER }, topMargin(12))
        root.addView(card, topMargin(16))
    }

    private fun statusBarPreview(dark: Boolean): View {
        val tint = if (dark) Color.WHITE else Color.BLACK
        val backgroundColor = if (dark) Color.rgb(31, 31, 35) else Color.WHITE
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(17), 0, dp(15), 0)
            minimumHeight = dp(58)
            background = rounded(backgroundColor, 15)
        }
        bar.addView(label("5:13", 16f, true, tint).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        bar.addView(Space(this), LinearLayout.LayoutParams(0, dp(1), 1f))
        val icons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addPreviewGlyph(icons, OneIBarDrawable.Kind.CELLULAR,
            OneIBarDrawable.CELLULAR_WIDTH_DP, tint, 0)
        addPreviewGlyph(icons, OneIBarDrawable.Kind.WIFI,
            OneIBarDrawable.WIFI_WIDTH_DP, tint, 5)
        addPreviewGlyph(icons, OneIBarDrawable.Kind.BATTERY,
            OneIBarDrawable.BATTERY_WIDTH_DP, tint, 5)
        bar.addView(icons)
        return bar
    }

    private fun addPreviewGlyph(parent: LinearLayout, kind: OneIBarDrawable.Kind,
        widthDp: Int, tint: Int, gapDp: Int) {
        val image = android.widget.ImageView(this).apply {
            setImageDrawable(OneIBarDrawable(this@MainActivity, kind, tint, false))
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        }
        parent.addView(image, LinearLayout.LayoutParams(
            dp(widthDp), dp(OneIBarDrawable.ICON_HEIGHT_DP)
        ).apply { marginStart = dp(gapDp) })
    }

    private fun addPermissionCard() {
        val card = surfaceCard()
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleGroup = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleGroup.addView(label("SYSTEMUI CONNECTION", 10f, true, MUTED))
        titleGroup.addView(label("Live configuration", 17f, true, INK), topMargin(3))
        titleRow.addView(titleGroup, LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        titleRow.addView(TextView(this).apply {
            text = "ROOT PERMISSION"
            textSize = 9f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(PURPLE_DARK)
            setPadding(dp(9), dp(7), dp(9), dp(7))
            background = rounded(PURPLE_PALE, 30)
        })
        card.addView(titleRow)
        statusText = label("Checking permission…", 12f, false, MUTED)
        card.addView(statusText, topMargin(10))
        card.addView(label(
            "Grant WRITE_SECURE_SETTINGS once so the companion app can send your profile to the injected SystemUI process.",
            12f, false, MUTED
        ), topMargin(5))
        card.addView(actionButton("Copy root command", true) {
            val command = "su -c 'pm grant com.avolu.oneibar android.permission.WRITE_SECURE_SETTINGS'"
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("One iBar permission", command))
            Toast.makeText(this, "Root command copied.", Toast.LENGTH_SHORT).show()
        }, topMargin(13))
        card.addView(actionButton("Apply settings again", false) { persistConfig() }, topMargin(7))
        root.addView(card, topMargin(12))
    }

    private fun addSection(title: String, subtitle: String) {
        val block = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        block.addView(label(title, 11f, true, PURPLE_DARK))
        block.addView(label(subtitle, 12f, false, MUTED), topMargin(3))
        root.addView(block, topMargin(23))
    }

    private fun addToggle(title: String, description: String, checked: Boolean,
        onChanged: (Boolean) -> Unit) {
        val row = surfaceCard().apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(12), dp(12))
        }
        val textGroup = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        textGroup.addView(label(title, 14f, true, INK))
        textGroup.addView(label(description, 11f, false, MUTED), topMargin(3))
        row.addView(textGroup, LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
        val toggle = Switch(this).apply {
            isChecked = checked
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.WHITE, Color.rgb(245, 245, 249)))
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(PURPLE, Color.rgb(207, 208, 218)))
        }
        toggle.setOnCheckedChangeListener { _, value -> onChanged(value) }
        row.addView(toggle)
        root.addView(row, topMargin(7))
    }

    private fun addDropdown(title: String, description: String, options: List<String>,
        selected: String, onChanged: (String) -> Unit) {
        val card = surfaceCard()
        card.addView(label(title, 14f, true, INK))
        card.addView(label(description, 11f, false, MUTED), topMargin(3))
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item, options)
            setSelection(options.indexOf(selected).coerceAtLeast(0))
            backgroundTintList = ColorStateList.valueOf(PURPLE)
        }
        var first = true
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?,
                position: Int, id: Long) {
                if (first) { first = false; return }
                onChanged(options[position])
            }
        }
        card.addView(spinner, topMargin(5))
        root.addView(card, topMargin(7))
    }

    private fun addPresetRow() {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val presets = listOf(Triple("Natural", 100, 6),
            Triple("Compact", 92, 3), Triple("Bold", 110, 7))
        presets.forEachIndexed { index, item ->
            row.addView(actionButton(item.first, index == 0) {
                config = config.copy(
                    scalePercent = item.second,
                    gapDp = item.third,
                    clockScalePercent = when (item.first) {
                        "Compact" -> 96
                        "Bold" -> 105
                        else -> 100
                    }
                )
                persistConfig()
                recreate()
            }, LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                if (index > 0) marginStart = dp(6)
            })
        }
        root.addView(row, topMargin(8))
    }

    private fun addSeek(title: String, value: Int, minValue: Int, maxValue: Int,
        suffix: String, onChanged: (Int) -> Unit) {
        val card = surfaceCard()
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(label(title, 13f, true, INK),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val valueView = TextView(this).apply {
            text = "$value$suffix"
            textSize = 11f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(PURPLE_DARK)
            gravity = Gravity.CENTER
            setPadding(dp(9), dp(5), dp(9), dp(5))
            background = rounded(PURPLE_PALE, 20)
        }
        top.addView(valueView)
        card.addView(top)
        val seek = SeekBar(this).apply {
            max = maxValue - minValue
            progress = (value - minValue).coerceIn(0, max)
            progressTintList = ColorStateList.valueOf(PURPLE)
            thumbTintList = ColorStateList.valueOf(PURPLE)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val current = minValue + progress
                valueView.text = "$current$suffix"
                if (fromUser) onChanged(current)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
        card.addView(seek, topMargin(5))
        card.addView(label("$minValue$suffix                              $maxValue$suffix",
            9f, false, MUTED), topMargin(1))
        root.addView(card, topMargin(7))
    }

    private fun addFooter() {
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(20), dp(8), 0)
        }
        footer.addView(label("ONE iBAR  •  AVOLU PROJECT", 10f, true, MUTED))
        footer.addView(label(
            "SystemUI edits are in-memory. Disable the module in your Xposed manager to restore stock indicators.",
            10f, false, MUTED
        ).apply { gravity = Gravity.CENTER }, topMargin(6))
        root.addView(footer)
    }

    private fun persistConfig() {
        prefs.edit().putString("config", config.toJson()).apply()
        val result = try {
            Settings.Secure.putString(contentResolver, OneIBarConfig.SECURE_KEY, config.toJson())
        } catch (_: SecurityException) { false } catch (_: Throwable) { false }
        updatePermissionStatus(result)
    }

    private fun updatePermissionStatus(writeSucceeded: Boolean? = null) {
        val granted = try {
            checkCallingOrSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) { false }
        statusText.text = when {
            writeSucceeded == true -> "● Connected. Configuration was written to Settings.Secure."
            granted -> "Permission granted. Tap Apply settings again to sync your profile."
            else -> "Permission required. Copy the root command, run it in Termux, then apply again."
        }
        statusText.setTextColor(when {
            writeSucceeded == true -> GREEN
            granted -> PURPLE_DARK
            else -> WARNING
        })
    }

    private fun exportProfile() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("One iBar profile", config.toJson()))
        Toast.makeText(this, "Profile JSON copied.", Toast.LENGTH_SHORT).show()
    }

    private fun importProfile() {
        val editor = EditText(this).apply {
            setText(config.toJson())
            minLines = 5
            maxLines = 9
            gravity = Gravity.TOP or Gravity.START
            setTextIsSelectable(true)
        }
        AlertDialog.Builder(this)
            .setTitle("Import One iBar profile")
            .setMessage("Paste a previously exported JSON profile.")
            .setView(editor)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply") { _, _ ->
                try {
                    config = OneIBarConfig.fromJson(org.json.JSONObject(
                        editor.text.toString()).toString())
                    persistConfig()
                    Toast.makeText(this, "Profile imported.", Toast.LENGTH_SHORT).show()
                    recreate()
                } catch (_: Throwable) {
                    Toast.makeText(this, "Invalid profile JSON.", Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }

    private fun surfaceCard() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(15), dp(14), dp(15), dp(14))
        background = rounded(Color.WHITE, 17)
        elevation = dp(1).toFloat()
    }

    private fun actionButton(title: String, primary: Boolean, click: () -> Unit) =
        Button(this).apply {
            text = title
            isAllCaps = false
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(if (primary) Color.WHITE else PURPLE_DARK)
            background = GradientDrawable().apply {
                setColor(if (primary) PURPLE else PURPLE_PALE)
                cornerRadius = dp(14).toFloat()
                if (!primary) setStroke(dp(1), Color.rgb(226, 219, 250))
            }
            elevation = if (primary) dp(2).toFloat() else 0f
            setPadding(dp(12), dp(5), dp(12), dp(5))
            minHeight = dp(44)
            setOnClickListener { click() }
        }

    private fun label(value: String, size: Float, bold: Boolean, color: Int) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            includeFontPadding = false
        }

    private fun rounded(color: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun topMargin(top: Int) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(top) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private val PAGE = Color.rgb(246, 245, 250)
        private val INK = Color.rgb(27, 27, 34)
        private val MUTED = Color.rgb(119, 118, 132)
        private val PURPLE = Color.rgb(126, 65, 194)
        private val PURPLE_DARK = Color.rgb(96, 45, 158)
        private val PURPLE_PALE = Color.rgb(243, 235, 252)
        private val GREEN = Color.rgb(35, 137, 86)
        private val WARNING = Color.rgb(183, 103, 48)
    }
}
