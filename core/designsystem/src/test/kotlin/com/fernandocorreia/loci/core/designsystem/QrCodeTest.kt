package com.fernandocorreia.loci.core.designsystem

import com.fernandocorreia.loci.core.designsystem.component.qrSquares
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.Decoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrCodeTest {
    @Test
    fun aScannerReadsTheTextBack() {
        val setup =
            "otpauth://totp/Loci:ana@example.com?secret=JBSWY3DPEHPK3PXP&issuer=Loci&algorithm=SHA1&digits=6&period=30"
        listOf(setup, "https://lociai.fyi/invite/AB12CD").forEach { assertEquals(it, read(it)) }
    }

    @Test
    fun aTextThatDoesNotFitHasNoCode() {
        assertNull(qrSquares("x".repeat(5_000)))
    }

    private fun read(text: String): String {
        val squares = requireNotNull(qrSquares(text))
        val bits = BitMatrix(squares.width)
        for (y in 0 until squares.height) {
            for (x in 0 until squares.width) if (squares[x, y].toInt() == 1) bits.set(x, y)
        }
        return Decoder().decode(bits).text
    }
}
