package com.avolu.oneibar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.telephony.TelephonyManager

/**
 * Canvas-rendered status glyphs following the supplied iOS 27 reference:
 * rising cellular bars, three rounded Wi-Fi arcs, and a filled capsule battery.
 *
 * All coordinates are authored against one shared dp geometry. Keep the companion
 * constants in sync with OneIBarStatusGroup and the control-panel preview.
 */
internal class OneIBarDrawable(
    private val context: Context,
    private val kind: Kind,
    private val tint: Int,
    private val showPercent: Boolean = false
) : Drawable() {

    enum class Kind { CELLULAR, WIFI, BATTERY }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var alphaValue = 255
    private var colorFilterValue: ColorFilter? = null

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        if (bounds.width() <= 0 || bounds.height() <= 0) return

        val save = canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(
            bounds.width().toFloat() / intrinsicWidth.toFloat(),
            bounds.height().toFloat() / intrinsicHeight.toFloat()
        )

        paint.isAntiAlias = true
        paint.alpha = alphaValue
        paint.colorFilter = colorFilterValue

        when (kind) {
            Kind.CELLULAR -> drawCellular(canvas)
            Kind.WIFI -> drawWifi(canvas)
            Kind.BATTERY -> drawBattery(canvas)
        }
        canvas.restoreToCount(save)
    }

    /** Four narrow, rounded columns. The active level rises from left to right. */
    private fun drawCellular(canvas: Canvas) {
        val level = readSignalLevel().coerceIn(0, 4)
        val heights = floatArrayOf(5.1f, 8.3f, 11.5f, 14.7f)
        val baseline = 16.35f
        val leftInset = 1.2f
        val pitch = 5.65f
        val barWidth = 3.6f

        for (index in heights.indices) {
            paint.style = Paint.Style.FILL
            paint.color = if (index < level) tint else inactiveColor()
            val left = leftInset + index * pitch
            val top = baseline - heights[index]
            canvas.drawRoundRect(
                RectF(left, top, left + barWidth, baseline),
                1.45f,
                1.45f,
                paint
            )
        }
    }

    /** Three open arcs plus the solid lower Wi-Fi point, all sharing one state tint. */
    private fun drawWifi(canvas: Canvas) {
        paint.color = if (isWifiConnected()) tint else inactiveColor()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.3f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND

        val outerArc = Path().apply {
            moveTo(1.25f, 4.8f)
            cubicTo(7.0f, 0.05f, 16.4f, 0.05f, 22.75f, 4.8f)
        }
        val middleArc = Path().apply {
            moveTo(4.65f, 8.55f)
            cubicTo(8.4f, 5.25f, 14.8f, 5.25f, 18.7f, 8.55f)
        }
        val innerArc = Path().apply {
            moveTo(8.15f, 12.0f)
            cubicTo(10.2f, 10.15f, 13.15f, 10.15f, 15.85f, 12.0f)
        }

        canvas.drawPath(outerArc, paint)
        canvas.drawPath(middleArc, paint)
        canvas.drawPath(innerArc, paint)

        paint.style = Paint.Style.FILL
        val lowerGlyph = Path().apply {
            moveTo(8.9f, 13.65f)
            quadTo(12.0f, 11.35f, 15.1f, 13.65f)
            lineTo(12.0f, 17.0f)
            close()
        }
        canvas.drawPath(lowerGlyph, paint)
    }

    /**
     * Filled iOS-27-style capsule: active charge fills from the left, the remaining
     * portion stays muted, and a small terminal cap sits outside the right edge.
     */
    private fun drawBattery(canvas: Canvas) {
        val level = readBatteryLevel().coerceIn(0, 100)
        val charging = isCharging()

        val body = RectF(0.8f, 1.2f, 31.1f, 16.8f)
        val terminal = RectF(32.0f, 6.25f, 33.6f, 11.75f)

        paint.style = Paint.Style.FILL
        paint.color = inactiveColor()
        canvas.drawRoundRect(body, 7.8f, 7.8f, paint)
        canvas.drawRoundRect(terminal, 1.15f, 1.15f, paint)

        val fillArea = RectF(
            body.left + 1.15f,
            body.top + 1.05f,
            body.right - 1.15f,
            body.bottom - 1.05f
        )
        val fillRight = fillArea.left + fillArea.width() * (level / 100f)

        if (fillRight > fillArea.left) {
            val clipSave = canvas.save()
            val capsuleClip = Path().apply {
                addRoundRect(fillArea, 6.3f, 6.3f, Path.Direction.CW)
            }
            canvas.clipPath(capsuleClip)
            paint.color = when {
                charging -> Color.rgb(48, 209, 88)
                level <= 20 -> Color.rgb(255, 69, 58)
                else -> tint
            }
            canvas.drawRect(
                fillArea.left,
                fillArea.top,
                fillRight,
                fillArea.bottom,
                paint
            )
            canvas.restoreToCount(clipSave)
        }

        if (charging) {
            val bolt = Path().apply {
                moveTo(17.0f, 2.7f)
                lineTo(11.9f, 9.2f)
                lineTo(14.9f, 9.2f)
                lineTo(12.7f, 14.1f)
                lineTo(19.1f, 7.55f)
                lineTo(15.9f, 7.55f)
                close()
            }
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            canvas.drawPath(bolt, paint)
        } else if (showPercent) {
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.textSize = 7.1f
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = android.graphics.Typeface.create(
                "sans-serif-medium",
                android.graphics.Typeface.NORMAL
            )
            canvas.drawText(level.toString(), body.centerX(), body.centerY() + 2.35f, paint)
        }
    }

    private fun readBatteryLevel(): Int = try {
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            .takeIf { it in 0..100 } ?: 100
    } catch (_: Throwable) {
        100
    }

    private fun isCharging(): Boolean = try {
        val intent = context.registerReceiver(
            null,
            android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)
        )
        val state = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        state == BatteryManager.BATTERY_STATUS_CHARGING ||
            state == BatteryManager.BATTERY_STATUS_FULL
    } catch (_: Throwable) {
        false
    }

    private fun readSignalLevel(): Int = try {
        val manager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        manager.signalStrength?.level ?: 3
    } catch (_: Throwable) {
        3
    }

    private fun isWifiConnected(): Boolean = try {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork)
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    } catch (_: Throwable) {
        false
    }

    /** A consistent muted grey on both light and dark status-bar surfaces. */
    private fun inactiveColor(): Int {
        val alpha = (Color.alpha(tint) * 0.28f).toInt().coerceIn(58, 96)
        return Color.argb(alpha, Color.red(tint), Color.green(tint), Color.blue(tint))
    }

    override fun setAlpha(alpha: Int) {
        alphaValue = alpha.coerceIn(0, 255)
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        colorFilterValue = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Android")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getIntrinsicWidth(): Int = when (kind) {
        Kind.CELLULAR -> CELLULAR_WIDTH_DP
        Kind.WIFI -> WIFI_WIDTH_DP
        Kind.BATTERY -> BATTERY_WIDTH_DP
    }

    override fun getIntrinsicHeight(): Int = ICON_HEIGHT_DP

    override fun onBoundsChange(bounds: android.graphics.Rect) {
        invalidateSelf()
    }

    override fun onLevelChange(level: Int): Boolean {
        invalidateSelf()
        return true
    }

    companion object {
        const val CELLULAR_WIDTH_DP = 24
        const val WIFI_WIDTH_DP = 24
        const val BATTERY_WIDTH_DP = 34
        const val ICON_HEIGHT_DP = 18
    }
}
