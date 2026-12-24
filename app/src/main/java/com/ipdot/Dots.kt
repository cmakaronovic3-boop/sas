package com.ipdot

import android.graphics.Canvas
import android.graphics.Paint
import java.text.Normalizer

object Dots {
    // 5x7, ASCII 32..90, 5 столбцов на символ
    private const val F = "000000000000005F00000007000700147F147F14242A7F2A12231308646236495522500005030000001C2241000041221C0014083E080808083E080800503000000808080808006060000020100804023E5149453E00427F400042615149462141454B311814127F1027454545393C4A49493001710905033649494936064949291E003636000000563600000814224100141414141400412214080201510906324979413E7E1111117E7F494949363E414141227F4141221C7F494949417F090909013E4149497A7F0808087F00417F41002040413F017F081422417F404040407F020C027F7F0408107F3E4141413E7F090909063E4151215E7F09192946464949493101017F01013F4040403F1F2040201F3F4038403F631408146307087008076151494543"
    private val ru = "Б7F49494931 Г7F01010101 Д603F213F60 Ж63147F1463 З2241494936 И7F1008047F Й7C2112097C Л403E01017F П7F0101017F У274848483F Ф1C227F221C Ц3F20203F60 Ч070808087F Ш7F407F407F Щ3F203F207F Ъ017F484830 Ы7F4830007F Ь7F48484830 Э224149493E Ю7F083E413E Я462919097F Ё7C55545544"
        .split(" ").associate { it[0] to it.substring(1) }
    private val same = "АВЕКМНОРСТХ".zip("ABEKMHOPCTX").toMap()

    private fun glyph(ch: Char): String {
        ru[ch]?.let { return it }
        val l = same[ch] ?: ch
        val n = (if (l.code in 32..90) l.code else 63) - 32
        return F.substring(n * 10, n * 10 + 10)
    }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    // Й и Ё не раскладываем, иначе потеряются значки
    fun clean(s: String) = s.uppercase().map { ch ->
        if (ch in 'А'..'Я' || ch == 'Ё') ch.toString()
        else Normalizer.normalize(ch.toString(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}"), "")
    }.joinToString("")

    fun text(c: Canvas, raw: String, x: Float, y: Float, size: Float, maxW: Float, color: Int, glow: Boolean = true) {
        val s = clean(raw)
        if (s.isEmpty()) return
        val d = minOf(size, maxW / (s.length * 6))
        s.forEachIndexed { i, ch ->
            val g = glyph(ch)
            for (col in 0 until 5) {
                val bits = g.substring(col * 2, col * 2 + 2).toInt(16)
                for (row in 0 until 7) if (bits shr row and 1 == 1) {
                    val cx = x + (i * 6 + col) * d
                    val cy = y + row * d
                    p.color = color
                    if (glow) { p.alpha = 45; c.drawCircle(cx, cy, d * .9f, p); p.alpha = 255 }
                    c.drawCircle(cx, cy, d * .4f, p)
                }
            }
        }
    }
}
