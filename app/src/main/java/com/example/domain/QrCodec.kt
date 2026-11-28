package com.example.domain

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.EncodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter

object QrCodec {

  fun generateQrBitmap(content: String, sizePx: Int = 720): Bitmap {
    val hints =
      mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.MARGIN to 2,
      )
    val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    for (x in 0 until sizePx) {
      for (y in 0 until sizePx) {
        bitmap.setPixel(
          x,
          y,
          if (bitMatrix[x, y]) Color.parseColor("#050607") else Color.parseColor("#F0F3F6"),
        )
      }
    }
    return bitmap
  }

  fun decodeYuvFrame(
    yPlaneBytes: ByteArray,
    width: Int,
    height: Int,
  ): String? = runCatching {
    val source =
      PlanarYUVLuminanceSource(
        yPlaneBytes,
        width,
        height,
        0,
        0,
        width,
        height,
        false,
      )
    val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
    QRCodeReader().decode(binaryBitmap)?.text
  }.getOrNull()
}
