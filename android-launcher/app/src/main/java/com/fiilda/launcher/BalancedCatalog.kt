package com.fiilda.launcher

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.util.AtomicFile
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.lang.ref.WeakReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// A live launcher query remains authoritative. Never restore a component from disk alone.
internal data class StaticTile(val label: String, val color: Int, val foreground: Int)
internal typealias TileMap = Map<LaunchableAppIconCacheKey, StaticTile>

internal object BalancedCatalog {
    private fun file(context: Context) = AtomicFile(File(context.cacheDir, "static-tiles-v1"))
    private fun config(context: Context) = context.resources.configuration.run {
        "${android.os.Build.FINGERPRINT}/${locales.toLanguageTags()}/$densityDpi/$uiMode/$mcc/$mnc"
    }

    @Synchronized fun read(context: Context): TileMap = try {
        DataInputStream(file(context).openRead().buffered()).use { input ->
            require(input.readUTF() == config(context))
            val count = input.readInt()
            require(count in 0..4096)
            buildMap {
                repeat(count) {
                    val key = LaunchableAppIconCacheKey(input.readUTF(), input.readLong(), input.readLong())
                    put(key, StaticTile(input.readUTF(), input.readInt(), input.readInt()))
                }
            }
        }
    } catch (_: Exception) {
        emptyMap()
    }

    @Synchronized fun save(context: Context, tiles: TileMap) {
        if (tiles.size > 4096) return
        val target = file(context)
        try {
            val stream = target.startWrite()
            try {
                val out = DataOutputStream(stream.buffered())
                out.writeUTF(config(context))
                out.writeInt(tiles.size)
                tiles.forEach { (key, tile) ->
                    out.writeUTF(key.componentKey)
                    out.writeLong(key.packageVersionCode)
                    out.writeLong(key.packageLastUpdateTime)
                    out.writeUTF(tile.label)
                    out.writeInt(tile.color)
                    out.writeInt(tile.foreground)
                }
                out.flush()
                target.finishWrite(stream)
            } catch (error: Exception) {
                target.failWrite(stream)
            }
        } catch (_: java.io.IOException) {
            // A full disk must not prevent Home from opening.
        }
    }
}

// Keep only weak references outside visible views; no service or background sweep.
internal class DeferredTileIcon(private val fetch: () -> Drawable?) : ColorDrawable() {
    private var cached = WeakReference<Drawable>(null)
    private companion object { val workers = Dispatchers.IO.limitedParallelism(2) }

    suspend fun load(): Drawable? = withContext(workers) {
        synchronized(this@DeferredTileIcon) {
            cached.get() ?: try {
                fetch()?.also { cached = WeakReference(it) }
            } catch (_: RuntimeException) {
                null // The package may have disappeared while this view was being bound.
            }
        }
    }
}
