package com.nedab.quizbit.ui.components

import com.nedab.quizbit.R
import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.tooling.preview.Preview
import android.content.res.Configuration
import com.nedab.quizbit.ui.theme.Androidapptestv1Theme
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Zeigt einen einzelnen QR-code als Bitmap (zxing QRCodeWriter, Apache-2.0).
 * Black/white is functional (QR contrast) – no theme color needed.
 */
@Composable
fun QrCodeView(content: String, modifier: Modifier = Modifier, sizePx: Int = 512) {
    val bitmap = remember(content, sizePx) {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    setPixel(x, y, if (matrix[x, y]) Color.Black.hashCode() else Color.White.hashCode())
                }
            }
        }
    }
    Image(bitmap = bitmap.asImageBitmap(), contentDescription = stringResource(R.string.qr_code_cd), modifier = modifier)
}

@Preview(name = "QrCodeView hell")
@Preview(name = "QrCodeView dunkel", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QrCodeViewPreview() {
    Androidapptestv1Theme {
        QrCodeView("LZQ1:SGVsbG8gV2VsdA==")
    }
}
