package com.vorticis.launcher.data.iconpack

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.content.res.ResourcesCompat
import com.vorticis.launcher.model.IconPackInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/**
 * Descobre e aplica Pacotes de Ícones compatíveis com Nova Launcher / ADW / Lawnchair (appfilter.xml).
 */
class IconPackManager(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    @Volatile
    private var cachedPackPackage: String = ""

    @Volatile
    private var componentToDrawableMap: Map<String, String> = emptyMap()

    @Volatile
    private var packResources: Resources? = null

    suspend fun getInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val actions = listOf(
            "com.novalauncher.THEME",
            "org.adw.launcher.THEMES",
            "com.teslacoilsw.launcher.THEME"
        )
        val discovered = linkedMapOf<String, IconPackInfo>()

        for (action in actions) {
            val resolveInfos = packageManager.queryIntentActivities(Intent(action), 0)
            for (ri in resolveInfos) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || discovered.containsKey(pkg)) continue
                val label = ri.loadLabel(packageManager)?.toString() ?: pkg
                val iconBmp = runCatching {
                    drawableToBitmap(ri.loadIcon(packageManager), 128)
                }.getOrNull()
                discovered[pkg] = IconPackInfo(
                    packageName = pkg,
                    label = label,
                    iconBitmap = iconBmp
                )
            }
        }
        discovered.values.sortedBy { it.label.lowercase() }
    }

    suspend fun loadIconPack(iconPackPackage: String) = withContext(Dispatchers.IO) {
        if (iconPackPackage.isBlank()) {
            cachedPackPackage = ""
            componentToDrawableMap = emptyMap()
            packResources = null
            return@withContext
        }
        if (cachedPackPackage == iconPackPackage && packResources != null) {
            return@withContext
        }

        runCatching {
            val res = packageManager.getResourcesForApplication(iconPackPackage)
            val mapping = parseAppFilter(res, iconPackPackage)
            packResources = res
            componentToDrawableMap = mapping
            cachedPackPackage = iconPackPackage
        }.onFailure {
            cachedPackPackage = ""
            componentToDrawableMap = emptyMap()
            packResources = null
        }
    }

    @SuppressLint("DiscouragedApi")
    fun resolveCustomIconBitmap(componentKey: String, targetSizePx: Int = 192): Bitmap? {
        val pkg = cachedPackPackage
        val res = packResources
        if (pkg.isBlank() || res == null) return null

        val drawableName = componentToDrawableMap[componentKey] ?: return null
        val resId = res.getIdentifier(drawableName, "drawable", pkg)
            .takeIf { it != 0 }
            ?: res.getIdentifier(drawableName, "mipmap", pkg).takeIf { it != 0 }
            ?: return null

        return runCatching {
            val drawable = ResourcesCompat.getDrawable(res, resId, null) ?: return null
            drawableToBitmap(drawable, targetSizePx)
        }.getOrNull()
    }

    @SuppressLint("DiscouragedApi")
    private fun parseAppFilter(res: Resources, packPackage: String): Map<String, String> {
        val result = HashMap<String, String>(2048)

        val xmlResId = res.getIdentifier("appfilter", "xml", packPackage)
        if (xmlResId != 0) {
            res.getXml(xmlResId).use { parser ->
                extractItemsFromParser(parser, result)
            }
            if (result.isNotEmpty()) return result
        }

        runCatching {
            res.assets.open("appfilter.xml").use { inputStream ->
                val factory = XmlPullParserFactory.newInstance()
                val parser = factory.newPullParser()
                parser.setInput(inputStream, "UTF-8")
                extractItemsFromParser(parser, result)
            }
        }

        return result
    }

    private fun extractItemsFromParser(parser: XmlPullParser, outMap: MutableMap<String, String>) {
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                val componentAttr = parser.getAttributeValue(null, "component")
                val drawableAttr = parser.getAttributeValue(null, "drawable")
                if (!componentAttr.isNullOrBlank() && !drawableAttr.isNullOrBlank()) {
                    // Formato padrão: ComponentInfo{com.sec.android.app.camera/com.sec.android.app.camera.Camera}
                    val start = componentAttr.indexOf('{')
                    val end = componentAttr.lastIndexOf('}')
                    if (start != -1 && end > start + 1) {
                        val key = componentAttr.substring(start + 1, end)
                        outMap[key] = drawableAttr
                    }
                }
            }
            eventType = parser.next()
        }
    }

    companion object {
        fun drawableToBitmap(drawable: Drawable, targetSizePx: Int = 192): Bitmap {
            if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                return drawable.bitmap
            }
            val width = drawable.intrinsicWidth.coerceAtLeast(1).coerceAtMost(targetSizePx)
            val height = drawable.intrinsicHeight.coerceAtLeast(1).coerceAtMost(targetSizePx)
            val size = maxOf(width, height, targetSizePx.coerceAtMost(256))
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            return bitmap
        }
    }
}
