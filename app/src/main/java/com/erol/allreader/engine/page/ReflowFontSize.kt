package com.erol.allreader.engine.page

/** Yeniden akışlı kitaplar (EPUB/MOBI/FB2) için yazı boyutu sınırları (nokta). */
object ReflowFontSize {
    const val MIN = 8f
    const val MAX = 28f
    const val DEFAULT = 12f

    fun step(current: Float, delta: Float): Float = (current + delta).coerceIn(MIN, MAX)
}
