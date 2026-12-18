package io.github.prateekthakur272.xenora.presentation.features.auth.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.common.Illustration
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout
import io.github.prateekthakur272.xenora.presentation.features.auth.layouts.LoginScreenLayout
import io.github.prateekthakur272.xenora.presentation.theme.QrInk
import io.github.prateekthakur272.xenora.presentation.theme.QrPaper

@Composable
internal fun QRLoginScreen(link: String, onUsePhone: () -> Unit) {
    LoginScreenLayout(
        Illustration.Qr, "Log in from another device",
        "On a device that's already signed in, open Telegram, go to Settings > Devices > Link Desktop Device, and scan this code.",
    ) {
        QrCode(link, Modifier.size(240.dp))
        TextButton(onClick = onUsePhone) { Text("Use phone number instead") }
    }
}

/** Renders [content] as a QR code. Always dark-on-white so scanners read it in dark theme too. */
@Composable
private fun QrCode(content: String, modifier: Modifier = Modifier) {
    val matrix = remember(content) {
        val hints = mapOf(
            com.google.zxing.EncodeHintType.MARGIN to 0,
            com.google.zxing.EncodeHintType.ERROR_CORRECTION to com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M,
        )
        com.google.zxing.qrcode.QRCodeWriter().encode(content, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0, hints)
    }
    Surface(shape = MaterialTheme.shapes.large, color = QrPaper, shadowElevation = 2.dp, modifier = modifier) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(16.dp)) {
            val n = matrix.width
            val cell = size.minDimension / n
            for (y in 0 until n) for (x in 0 until n) {
                if (matrix.get(x, y)) {
                    drawRect(QrInk, androidx.compose.ui.geometry.Offset(x * cell, y * cell), androidx.compose.ui.geometry.Size(cell + 0.5f, cell + 0.5f))
                }
            }
        }
    }
}
