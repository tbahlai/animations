package com.tsynytsyna.animations.st_nicholas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color

internal val WallTop = Color(0xFF2B1D1A)
internal val WallBottom = Color(0xFF1A1110)
internal val Sky = listOf(Color(0xFF0B1533), Color(0xFF2C4478))
internal val Rooftops = Color(0xFF16203A)
internal val RoofSnow = Color(0xFFE8F0FB)
internal val LitWindow = Color(0xFFFFC46B)
internal val FrameWood = Color(0xFF6B4A35)
internal val FrameWoodLight = Color(0xFF8A6448)
internal val SillTop = Color(0xFFB0835A)
internal val SillFront = Color(0xFF7A5639)
internal val BootRed = Color(0xFFD13438)
internal val BootRedDark = Color(0xFF8E1B1F)
internal val Sole = Color(0xFF3A2418)
internal val Fur = Color(0xFFFFFBF4)
internal val FurShade = Color(0xFFE6DDD0)

internal val GingerLight = Color(0xFFC68642)
internal val GingerDark = Color(0xFF9C5B2A)
internal val Icing = Color(0xFFFFF8EE)
internal val SugarRed = Color(0xFFD63B3B)
internal val MandarinLight = Color(0xFFFFA53A)
internal val MandarinDark = Color(0xFFE8761C)
internal val MandarinLeaf = Color(0xFF3E8E4A)
internal val CandyRed = Color(0xFFD7263D)
internal val Ribbon = Color(0xFFF2C14E)
internal val CoinGold = Color(0xFFE8B84A)
internal val CoinDark = Color(0xFFB0832A)
internal val CookieDough = Color(0xFFE0A55A)
internal val BellGold = Color(0xFFF2C14E)
internal val BoxColors =
    listOf(Color(0xFF2E7D5B), Color(0xFFC62839), Color(0xFF2F6FD1), Color(0xFF7B3FB8))
internal val GlintColors =
    listOf(Color(0xFFFFE08A), Color(0xFFFFF6DA), Color(0xFFFFC14D), Color.White)

/** Everything is laid out for a 1080 px wide screen and scaled by [scale]. */
internal class SillGeometry(val width: Float, val height: Float) {
    val scale = width / 1080f
    val sillY = height * 0.78f
    val windowRect = Rect(width * 0.07f, height * 0.12f, width * 0.93f, sillY)
    val crossY = height * 0.45f

    // The boot's size; its shaft stands left of centre and the toe points right.
    val b = width * 0.33f
    val bootX = width * 0.5f - b * 0.3f
    val opening = Offset(bootX, sillY - b * 1.58f)

    // The boot collides as two boxes: the shaft and the foot.
    val shaft = Rect(bootX - b * 0.42f, sillY - b * 1.62f, bootX + b * 0.42f, sillY)
    val foot = Rect(bootX, sillY - b * 0.45f, bootX + b * 1.0f, sillY)

    fun hitsBoot(point: Offset) =
        shaft.inflate(30f * scale).contains(point) || foot.contains(point)
}
