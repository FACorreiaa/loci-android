package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.google.zxing.WriterException
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.ByteMatrix
import com.google.zxing.qrcode.encoder.Encoder

/**
 * [text] as a square QR code, made on the phone. Dark on white in both appearances, with the empty edge scanners look
 * for. [description] says what scanning it does. Nothing shows for a text that is too long for one.
 */
@Composable
public fun LociQrCode(text: String, description: String, modifier: Modifier = Modifier) {
    val squares = remember(text) { qrSquares(text) } ?: return
    Canvas(
        modifier.aspectRatio(1f).clip(MaterialTheme.shapes.medium).semantics {
            contentDescription = description
            role = Role.Image
        }
    ) {
        drawRect(Color.White)
        // Whole pixels: between squares that end inside one, a pale line shows.
        val side = (size.minDimension / (squares.width + 2 * EDGE)).toInt().toFloat()
        val start = ((size.minDimension - side * squares.width) / 2).toInt().toFloat()
        for (y in 0 until squares.height) {
            for (x in 0 until squares.width) {
                if (squares[x, y].toInt() == 1) {
                    drawRect(Color.Black, Offset(start + x * side, start + y * side), Size(side, side))
                }
            }
        }
    }
}

/** One byte for each square, 1 for a dark one. */
internal fun qrSquares(text: String): ByteMatrix? =
    try {
        Encoder.encode(text, ErrorCorrectionLevel.M).matrix
    } catch (expected: WriterException) {
        null
    }

/** The standard asks for four squares. */
private const val EDGE = 4
