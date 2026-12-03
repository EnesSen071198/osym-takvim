package tr.sinavtakip.data

import android.content.Context
import tr.sinavtakip.core.Catalog
import tr.sinavtakip.core.CatalogParser

/** Takvim verisi uygulamanın içinde gelir (assets/sinav-takvimi.json). */
object ExamRepository {
    private const val ASSET = "sinav-takvimi.json"

    @Volatile
    private var cached: Catalog? = null

    fun catalog(context: Context): Catalog = cached ?: synchronized(this) {
        cached ?: context.applicationContext.assets.open(ASSET)
            .bufferedReader(Charsets.UTF_8)
            .use { CatalogParser.parse(it.readText()) }
            .also { cached = it }
    }
}
