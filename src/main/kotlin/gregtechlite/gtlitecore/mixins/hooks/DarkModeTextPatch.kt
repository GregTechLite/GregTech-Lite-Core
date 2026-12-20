package gregtechlite.gtlitecore.mixins.hooks

import com.morphismmc.morphismlib.client.Games
import gregtechlite.gtlitecore.core.GTLiteConfigHolder
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly
import kotlin.math.abs

@SideOnly(Side.CLIENT)
@Hook
object DarkModeTextPatch
{
    private const val UI_PACK_NAME = "GTLite-Dark-UI"

    private const val DARK_THRESHOLD = 0.45f
    private const val MIN_LIGHTNESS = 0.65f
    private const val MAX_LIGHTNESS = 0.93f
    private const val BRIGHTNESS_SKIP = 140

    private var active = false
    private var previousActive = false
    private var depth = 0

    @JvmStatic
    fun beginContainerForeground() = begin()

    @JvmStatic
    fun endContainerForeground() = end()

    @JvmStatic
    fun beginModularScreen() = begin()

    @JvmStatic
    fun endModularScreen() = end()

    private fun begin()
    {
        if (depth++ == 0)
        {
            previousActive = active
            active = GTLiteConfigHolder.client.enableDarkModeUITextPatch && isDarkUIPackEnabled()
        }
    }

    private fun end()
    {
        if (--depth == 0)
            active = previousActive
    }

    @JvmStatic
    fun fixColor(color: Int): Int
    {
        if (!active || !GTLiteConfigHolder.client.enableDarkModeUITextPatch)
            return color
        return invertFix(color)
    }

    private fun isDarkUIPackEnabled(): Boolean
    {
        val packNames = Games.settings().resourcePacks ?: return false
        return packNames.any { normalizePackName(it).equals(UI_PACK_NAME, ignoreCase = true) }
    }

    private fun normalizePackName(name: String): String
    {
        val fileName = name.substringAfterLast('/').substringAfterLast('\\')
        return if (fileName.endsWith(".zip", ignoreCase = true)) fileName.dropLast(4) else fileName
    }

    private fun invertFix(color: Int): Int
    {
        val rgb = color and 0x00FFFFFF
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF

        if ((r or g or b) > BRIGHTNESS_SKIP)
            return color

        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val cmax = maxOf(rf, gf, bf)
        val cmin = minOf(rf, gf, bf)
        val l = (cmax + cmin) * 0.5f

        if (l >= DARK_THRESHOLD)
            return color

        val delta = cmax - cmin
        var h = 0f
        var s = 0f
        if (delta > 0f)
        {
            s = delta / (1f - abs(2f * l - 1f))
            h = when (cmax)
            {
                rf   -> ((gf - bf) / delta) % 6f
                gf   -> ((bf - rf) / delta) + 2f
                else -> ((rf - gf) / delta) + 4f
            }
            h /= 6f
            if (h < 0f)
                h += 1f
        }

        val newL = (1f - l).coerceIn(MIN_LIGHTNESS, MAX_LIGHTNESS)
        return withAlpha(color, hslToRgb(h, s, newL))
    }

    private fun hslToRgb(h: Float, s: Float, l: Float): Int // TODO: When change to our forked CEu, use ColorOps.
    {
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h * 6f) % 2f - 1f))
        val m = l - c * 0.5f
        val h6 = h * 6f
        var rn = 0f
        var gn = 0f
        var bn = 0f

        when
        {
            h6 < 1f ->
            {
                rn = c
                gn = x
            }
            h6 < 2f ->
            {
                rn = x
                gn = c
            }
            h6 < 3f ->
            {
                gn = c
                bn = x
            }
            h6 < 4f ->
            {
                gn = x
                bn = c
            }
            h6 < 5f ->
            {
                rn = x
                bn = c
            }
            else ->
            {
                rn = c
                bn = x
            }
        }

        return ((rn + m).coerceIn255() shl 16) or ((gn + m).coerceIn255() shl 8) or (bn + m).coerceIn255()
    }

    private fun Float.coerceIn255(): Int
    {
        val rounded = (this * 255f + 0.5f).toInt()
        return rounded.coerceIn(0, 255)
    }

    private fun withAlpha(color: Int, rgb: Int): Int
    {
        val alpha = color and 0xFF000000.toInt()
        return if (alpha == 0) rgb else alpha or rgb
    }
}