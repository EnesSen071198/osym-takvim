package tr.osymtakvim.data

import android.content.Context
import tr.osymtakvim.core.Catalog
import tr.osymtakvim.core.CatalogParser

/** Takvim verisi uygulamanın içinde gelir (assets/osym-takvim.json). */
object ExamRepository {
    private const val ASSET = "osym-takvim.json"

    @Volatile
    private var cached: Catalog? = null

    fun catalog(context: Context): Catalog = cached ?: synchronized(this) {
        cached ?: context.applicationContext.assets.open(ASSET)
            .bufferedReader(Charsets.UTF_8)
            .use { CatalogParser.parse(it.readText()) }
            .also { cached = it }
    }
}
