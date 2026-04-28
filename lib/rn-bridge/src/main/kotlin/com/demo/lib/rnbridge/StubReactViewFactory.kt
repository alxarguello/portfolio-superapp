package com.demo.lib.rnbridge

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

/**
 * Demo [ReactViewFactory] that does not load a real React Native runtime,
 * but reads the resolved bundle file and renders an informative
 * version-aware placeholder.
 *
 * What you see at runtime:
 *   - Bundle id + screen name as a header
 *   - Resolved bundle path (asset:// vs filesDir/) so OTA staging is observable
 *   - Bundle metadata (version) parsed from the bundle file's first lines
 *   - Any props that the native side passed to the screen
 *   - A "v1 / v2" badge that flips after a successful OTA stage + cold start
 *
 * Bundle metadata format (added at the top of every demo bundle):
 *   `// SUPERAPP-BUNDLE-META v{N}`
 *   `// bundleId={id}`
 *
 * Production replaces this class with a `ReactRootView`-backed factory and
 * never reads the bundle bytes natively — this stub exists so the demo
 * communicates that bundles are real on-disk artifacts and that OTA staging
 * actually moves them around. ADR-009 / Section 8 → "Bundle Workspace
 * Conventions" describes the production seam.
 */
class StubReactViewFactory : ReactViewFactory {

    override fun createView(
        context: Context,
        bundlePath: String,
        screenName: String,
        props: Map<String, Any>,
    ): View {
        val meta = readBundleMeta(context, bundlePath)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(if (meta.version >= 2) BG_V2 else BG_V1)
            setPadding(48, 96, 48, 48)

            addView(textView(context, screenName, sizeSp = 22f, bold = true, color = COLOR_TEXT_PRIMARY))
            addView(spacer(context, 8))

            // Version + source badge row
            val sourceLabel = if (bundlePath.startsWith("assets://")) "APK asset" else "OTA staged"
            val versionLabel = "v${meta.version}".uppercase()
            addView(
                textView(
                    context,
                    "$versionLabel · $sourceLabel",
                    sizeSp = 12f,
                    bold = true,
                    color = if (meta.version >= 2) COLOR_BADGE_V2 else COLOR_BADGE_V1,
                ),
            )
            addView(spacer(context, 24))

            addView(label(context, "Bundle ID"))
            addView(value(context, meta.bundleId.ifBlank { "—" }))
            addView(spacer(context, 12))

            addView(label(context, "Resolved path"))
            addView(value(context, bundlePath, monospace = true))
            addView(spacer(context, 12))

            if (props.isNotEmpty()) {
                addView(label(context, "Props from native"))
                addView(
                    value(
                        context,
                        props.entries.joinToString("\n") { (k, v) -> "$k = $v" },
                        monospace = true,
                    ),
                )
                addView(spacer(context, 12))
            }

            addView(spacer(context, 24))
            addView(
                textView(
                    context,
                    "Demo placeholder — production hosts ReactRootView here.\n" +
                        "Tap Settings → Bundle Updates → Check for updates,\n" +
                        "then re-open this screen to see the v2 OTA path.",
                    sizeSp = 11f,
                    color = COLOR_TEXT_MUTED,
                ),
            )
        }
    }

    override fun destroyView(view: View) {
        // No-op for stub — real impl calls unmountReactApplication()
    }

    // ---- helpers ----

    private data class BundleMeta(val version: Int = 1, val bundleId: String = "")

    private fun readBundleMeta(context: Context, bundlePath: String): BundleMeta {
        val bytes = readBundleBytes(context, bundlePath) ?: return BundleMeta()
        // Read the first ~512 bytes only — header is always near the top.
        val header = String(bytes.copyOfRange(0, minOf(bytes.size, 512)), Charsets.UTF_8)
        val versionMatch = Regex("""SUPERAPP-BUNDLE-META v(\d+)""").find(header)
        val bundleIdMatch = Regex("""bundleId=(\S+)""").find(header)
        return BundleMeta(
            version = versionMatch?.groupValues?.get(1)?.toIntOrNull() ?: 1,
            bundleId = bundleIdMatch?.groupValues?.get(1).orEmpty(),
        )
    }

    private fun readBundleBytes(context: Context, bundlePath: String): ByteArray? = try {
        if (bundlePath.startsWith(ASSET_PREFIX)) {
            context.assets.open(bundlePath.removePrefix(ASSET_PREFIX)).use { it.readBytes() }
        } else {
            File(bundlePath).readBytes()
        }
    } catch (_: Exception) {
        null
    }

    private fun textView(
        context: Context,
        text: String,
        sizeSp: Float = 14f,
        bold: Boolean = false,
        color: Int = COLOR_TEXT_PRIMARY,
        monospace: Boolean = false,
    ): TextView = TextView(context).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        gravity = Gravity.START
        if (bold) setTypeface(typeface, Typeface.BOLD)
        if (monospace) typeface = Typeface.MONOSPACE
    }

    private fun label(context: Context, text: String): TextView =
        textView(context, text.uppercase(), sizeSp = 10f, bold = true, color = COLOR_TEXT_MUTED)

    private fun value(
        context: Context,
        text: String,
        monospace: Boolean = false,
    ): TextView = textView(context, text, sizeSp = 14f, color = COLOR_TEXT_PRIMARY, monospace = monospace)

    private fun spacer(context: Context, heightDp: Int): View {
        val px = (heightDp * context.resources.displayMetrics.density).toInt()
        return View(context).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px) }
    }

    private companion object {
        const val ASSET_PREFIX = "assets://"
        // Raw 0xAARRGGBB ints — keeping these as constants both (a) avoids
        // android.graphics.Color in companion-object init (which throws
        // under host JVM unit tests; framework stub), and (b) avoids
        // Color.parseColor with shorthand hex like "#444" which throws
        // "Unknown color" at runtime — parseColor only accepts #RRGGBB
        // or #AARRGGBB.
        const val BG_V1: Int = 0xFFF5F5F7.toInt()
        const val BG_V2: Int = 0xFFE6F4EA.toInt()
        const val COLOR_TEXT_PRIMARY: Int = 0xFF1A1A2B.toInt()
        const val COLOR_TEXT_MUTED: Int = 0xFF888888.toInt()
        const val COLOR_BADGE_V1: Int = 0xFF444444.toInt()
        const val COLOR_BADGE_V2: Int = 0xFF0F5132.toInt()
    }
}
