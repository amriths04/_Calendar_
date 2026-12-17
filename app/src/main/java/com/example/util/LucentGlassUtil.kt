package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.min
import kotlin.math.roundToInt

object LucentGlassUtil {
    private const val MAX_BITMAP_SIDE = 384
    private const val MIN_BITMAP_SIDE = 128

    private val bitmapCache = object : LinkedHashMap<String, Bitmap>(6, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean {
            return size > 4
        }
    }

    fun resolveLucentBaseColor(context: Context, isDark: Boolean): Color {
        return if (isDark) Color(0xFF1C1E22) else Color.White
    }

    /**
     * Renders Smoky Translucent Glass sized proportionally to the widget's current rendered dimensions:
     * - Glaze: ~28% neutral smoky grey in Dark Mode / crisp white frost in Light Mode.
     * - Rim: subtle 1px top-left specular catchlight fading out before bottom/right.
     */
    @Synchronized
    fun getOrCreateOpticalGlassBitmap(
        context: Context,
        isDark: Boolean,
        opacityPercent: Int,
        widthDp: Float = 320f,
        heightDp: Float = 253f
    ): Bitmap {
        val clampedOpacity = opacityPercent.coerceIn(5, 100)
        val safeWdp = if (widthDp.isFinite() && widthDp > 20f) widthDp else 320f
        val safeHdp = if (heightDp.isFinite() && heightDp > 20f) heightDp else 253f
        val aspect = (safeWdp / safeHdp).coerceIn(0.35f, 3.0f)

        val rawW: Int
        val rawH: Int
        if (aspect >= 1f) {
            rawW = MAX_BITMAP_SIDE
            rawH = (MAX_BITMAP_SIDE / aspect).roundToInt().coerceIn(MIN_BITMAP_SIDE, MAX_BITMAP_SIDE)
        } else {
            rawH = MAX_BITMAP_SIDE
            rawW = (MAX_BITMAP_SIDE * aspect).roundToInt().coerceIn(MIN_BITMAP_SIDE, MAX_BITMAP_SIDE)
        }
        // Quantize to 8px buckets to maximize cache hits across minor layout jitters
        val bmpW = ((rawW + 4) / 8) * 8
        val bmpH = ((rawH + 4) / 8) * 8

        val baseColor = resolveLucentBaseColor(context, isDark)
        val key = "smoky_tint_v6_${bmpW}x${bmpH}_${baseColor.toArgb()}_${isDark}_$clampedOpacity"

        val existing = bitmapCache[key]
        if (existing != null && !existing.isRecycled) {
            return existing
        }

        val w = bmpW.toFloat()
        val h = bmpH.toFloat()
        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val sliderFraction = clampedOpacity / 100f

        val pxPerDp = min(w / safeWdp, h / safeHdp)
        val cornerPx = (24f * pxPerDp).coerceIn(14f, min(w, h) * 0.25f)
        val rect = RectF(0f, 0f, w, h)
        val clipPath = Path().apply {
            addRoundRect(rect, cornerPx, cornerPx, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Smoky neutral grey glaze (~28% at default) in Dark Mode / clean white frost in Light Mode
        val glazeAlpha = if (isDark) {
            sliderFraction.coerceIn(0.05f, 0.98f)
        } else {
            (sliderFraction * 1.15f).coerceIn(0.06f, 0.98f)
        }

        val topLeftBase = if (isDark) {
            ColorUtils.setAlphaComponent(Color(0xFF24262B).toArgb(), (glazeAlpha * 255f).toInt().coerceIn(0, 255))
        } else {
            ColorUtils.setAlphaComponent(Color.White.toArgb(), (glazeAlpha * 255f).toInt().coerceIn(0, 255))
        }
        val midBase = if (isDark) {
            ColorUtils.setAlphaComponent(Color(0xFF1C1E22).toArgb(), (glazeAlpha * 255f).toInt().coerceIn(0, 255))
        } else {
            ColorUtils.setAlphaComponent(Color(0xFFFCFDFF).toArgb(), (glazeAlpha * 255f).toInt().coerceIn(0, 255))
        }
        val bottomRightBase = if (isDark) {
            ColorUtils.setAlphaComponent(Color(0xFF141619).toArgb(), (glazeAlpha * 255f).toInt().coerceIn(0, 255))
        } else {
            ColorUtils.setAlphaComponent(Color(0xFFF3F6FF).toArgb(), (glazeAlpha * 255f).toInt().coerceIn(0, 255))
        }

        val baseWashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(topLeftBase, midBase, bottomRightBase),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, baseWashPaint)

        // 3. Light-mode milky white frost boost
        if (!isDark) {
            val whiteFrostAlpha = (0.10f + sliderFraction * 0.14f).coerceAtMost(0.26f)
            val whiteFrostPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w * 0.90f, h * 0.90f,
                    intArrayOf(
                        Color.White.copy(alpha = whiteFrostAlpha).toArgb(),
                        Color.White.copy(alpha = whiteFrostAlpha * 0.50f).toArgb(),
                        Color.Transparent.toArgb()
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, whiteFrostPaint)
        }

        // 4. Subtle 1px top-left specular rim (strictly fades to transparent before bottom/right)
        val rimAlpha = if (isDark) 0.24f else 0.55f
        val specularRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            shader = LinearGradient(
                0f, 0f, w * 0.62f, h * 0.62f,
                intArrayOf(
                    Color.White.copy(alpha = rimAlpha).toArgb(),
                    Color.White.copy(alpha = rimAlpha * 0.35f).toArgb(),
                    Color.Transparent.toArgb()
                ),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(
            RectF(0.75f, 0.75f, w - 0.75f, h - 0.75f),
            cornerPx, cornerPx,
            specularRimPaint
        )

        canvas.restore()

        bitmapCache[key] = bitmap
        return bitmap
    }
}


