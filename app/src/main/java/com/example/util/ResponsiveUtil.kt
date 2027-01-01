package com.example.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class WindowWidthClass {
    COMPACT, // Phones in portrait (< 600dp)
    MEDIUM,  // Foldables / Small tablets (600dp..839dp)
    EXPANDED // Large tablets / Landscape tablets (>= 840dp)
}

/**
 * Modular scaling utilities for a highly responsive Android Jetpack Compose UI across all devices.
 * Uses shortest-side width reference for proportional UI scaling so landscape phones do not inflate
 * typography or paddings, while supporting smooth adaptive layouts on tablets.
 */
object ResponsiveUtil {
    // Guideline sizes based on standard mobile device (approx 360 x 640 in DP)
    private const val GUIDELINE_BASE_WIDTH = 360f
    private const val GUIDELINE_BASE_HEIGHT = 640f

    @Composable
    fun windowWidthClass(): WindowWidthClass {
        val width = LocalConfiguration.current.screenWidthDp
        return when {
            width >= 840 -> WindowWidthClass.EXPANDED
            width >= 600 -> WindowWidthClass.MEDIUM
            else -> WindowWidthClass.COMPACT
        }
    }

    @Composable
    fun isTablet(): Boolean {
        return LocalConfiguration.current.smallestScreenWidthDp >= 600
    }

    @Composable
    private fun referenceWidthDp(): Float {
        val config = LocalConfiguration.current
        // Using minOf(width, height) keeps landscape phones at phone proportions
        // while allowing tablets (where both dimensions >= 600dp) to scale cleanly.
        return minOf(config.screenWidthDp, config.screenHeightDp).toFloat()
    }

    /**
     * Scale proportionally based on shortest screen dimension.
     */
    @Composable
    fun scale(size: Float): Dp {
        val scaleFactor = referenceWidthDp() / GUIDELINE_BASE_WIDTH
        val boundedFactor = scaleFactor.coerceIn(0.85f, 1.35f)
        return (size * boundedFactor).dp
    }

    @Composable
    fun scale(size: Int): Dp = scale(size.toFloat())

    /**
     * Scale vertically based on screen height, safely bounded for both short landscape screens and tall tablets.
     */
    @Composable
    fun verticalScale(size: Float): Dp {
        val screenHeight = LocalConfiguration.current.screenHeightDp
        val scaleFactor = screenHeight / GUIDELINE_BASE_HEIGHT
        val boundedFactor = scaleFactor.coerceIn(0.80f, 1.30f)
        return (size * boundedFactor).dp
    }

    @Composable
    fun verticalScale(size: Int): Dp = verticalScale(size.toFloat())

    /**
     * Moderate scale which dampens scaling for sizes like padding and icons to keep visual stability across phones and tablets.
     */
    @Composable
    fun moderateScale(size: Float, factor: Float = 0.5f): Dp {
        val scaleFactor = referenceWidthDp() / GUIDELINE_BASE_WIDTH
        val boundedFactor = scaleFactor.coerceIn(0.85f, 1.30f)
        val scaledVal = size * boundedFactor
        return (size + (scaledVal - size) * factor).dp
    }

    @Composable
    fun moderateScale(size: Int, factor: Float = 0.5f): Dp = moderateScale(size.toFloat(), factor)

    /**
     * Font-size normalization utility.
     * Prevents oversized text on tablets while retaining crisp legibility on compact phones.
     */
    @Composable
    fun normalize(size: Float): TextUnit {
        val scaleFactor = referenceWidthDp() / GUIDELINE_BASE_WIDTH
        val boundedFactor = scaleFactor.coerceIn(0.85f, 1.25f)
        return (size * boundedFactor).sp
    }

    @Composable
    fun normalize(size: Int): TextUnit = normalize(size.toFloat())
}
