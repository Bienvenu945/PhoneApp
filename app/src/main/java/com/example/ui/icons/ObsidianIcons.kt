package com.example.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom geometric stroke & active-fill icon pack for OBSIDIAN PHONE.
 * Every vector uses a 24x24dp grid with crisp round caps and 1.85dp precision strokes.
 */
object ObsidianIcons {

  private fun buildIcon(
    name: String,
    autoMirror: Boolean = false,
    block: ImageVector.Builder.() -> Unit,
  ): ImageVector =
    ImageVector.Builder(
      name = "Obsidian.$name",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
      autoMirror = autoMirror,
    ).apply(block).build()

  private fun ImageVector.Builder.strokePath(
    width: Float = 1.85f,
    alpha: Float = 1f,
    pathData: PathBuilder.() -> Unit,
  ) {
    path(
      fill = null,
      stroke = SolidColor(Color.Black.copy(alpha = alpha)),
      strokeLineWidth = width,
      strokeLineCap = StrokeCap.Round,
      strokeLineJoin = StrokeJoin.Round,
      pathBuilder = pathData,
    )
  }

  private fun ImageVector.Builder.fillPath(
    alpha: Float = 1f,
    pathData: PathBuilder.() -> Unit,
  ) {
    path(
      fill = SolidColor(Color.Black.copy(alpha = alpha)),
      pathFillType = PathFillType.NonZero,
      pathBuilder = pathData,
    )
  }

  // --- Navigation Tabs ---

  val DialerOutline: ImageVector by lazy {
    buildIcon("DialerOutline") {
      // 3x3 precision rounded dot matrix + bottom zero pill
      val xs = listOf(6.5f, 12f, 17.5f)
      val ys = listOf(5.5f, 10.5f, 15.5f)
      for (y in ys) {
        for (x in xs) {
          strokePath(width = 1.9f) {
            moveTo(x - 0.9f, y)
            arcToRelative(0.9f, 0.9f, 0f, true, true, 1.8f, 0f)
            arcToRelative(0.9f, 0.9f, 0f, true, true, -1.8f, 0f)
          }
        }
      }
      strokePath(width = 1.9f) {
        moveTo(10.5f, 20f)
        lineTo(13.5f, 20f)
      }
    }
  }

  val DialerFilled: ImageVector by lazy {
    buildIcon("DialerFilled") {
      val xs = listOf(6.5f, 12f, 17.5f)
      val ys = listOf(5.5f, 10.5f, 15.5f)
      for (y in ys) {
        for (x in xs) {
          fillPath {
            moveTo(x - 1.6f, y)
            arcToRelative(1.6f, 1.6f, 0f, true, true, 3.2f, 0f)
            arcToRelative(1.6f, 1.6f, 0f, true, true, -3.2f, 0f)
          }
        }
      }
      fillPath {
        moveTo(10.4f, 19.6f)
        arcToRelative(1.6f, 1.6f, 0f, true, true, 3.2f, 0f)
        arcToRelative(1.6f, 1.6f, 0f, true, true, -3.2f, 0f)
      }
    }
  }

  val ContactsOutline: ImageVector by lazy {
    buildIcon("ContactsOutline") {
      // Head circle
      strokePath {
        moveTo(9f, 8.5f)
        arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
        arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
      }
      // Sculpted shoulders arc
      strokePath {
        moveTo(5.5f, 19.2f)
        curveTo(5.5f, 15.8f, 8.3f, 14f, 12f, 14f)
        curveTo(15.7f, 14f, 18.5f, 15.8f, 18.5f, 19.2f)
      }
      // Side glass frame accent
      strokePath(width = 1.5f, alpha = 0.65f) {
        moveTo(18.5f, 5f)
        lineTo(20.5f, 5f)
        moveTo(19.5f, 8.5f)
        lineTo(21f, 8.5f)
      }
    }
  }

  val ContactsFilled: ImageVector by lazy {
    buildIcon("ContactsFilled") {
      fillPath {
        moveTo(8.8f, 8.2f)
        arcToRelative(3.2f, 3.2f, 0f, true, true, 6.4f, 0f)
        arcToRelative(3.2f, 3.2f, 0f, true, true, -6.4f, 0f)
      }
      fillPath(alpha = 0.9f) {
        moveTo(5f, 19.5f)
        curveTo(5f, 15.3f, 8.1f, 13.4f, 12f, 13.4f)
        curveTo(15.9f, 13.4f, 19f, 15.3f, 19f, 19.5f)
        close()
      }
    }
  }

  val RecentsOutline: ImageVector by lazy {
    buildIcon("RecentsOutline") {
      strokePath {
        moveTo(4.2f, 12f)
        arcToRelative(7.8f, 7.8f, 0f, true, true, 2.3f, 5.5f)
      }
      strokePath {
        moveTo(4.2f, 8.2f)
        lineTo(4.2f, 12f)
        lineTo(7.8f, 12f)
      }
      strokePath {
        moveTo(12f, 7.5f)
        lineTo(12f, 12.2f)
        lineTo(15.2f, 14f)
      }
    }
  }

  val RecentsFilled: ImageVector by lazy {
    buildIcon("RecentsFilled") {
      fillPath(alpha = 0.25f) {
        moveTo(4f, 12f)
        arcToRelative(8f, 8f, 0f, true, true, 16f, 0f)
        arcToRelative(8f, 8f, 0f, true, true, -16f, 0f)
      }
      strokePath(width = 2.0f) {
        moveTo(4.2f, 12f)
        arcToRelative(7.8f, 7.8f, 0f, true, true, 2.3f, 5.5f)
      }
      strokePath(width = 2.1f) {
        moveTo(12f, 7.4f)
        lineTo(12f, 12.2f)
        lineTo(15.4f, 14.1f)
      }
    }
  }

  val ToolsOutline: ImageVector by lazy {
    buildIcon("ToolsOutline") {
      // Geometric prism grid (3 modules + angled glass diamond)
      strokePath {
        moveTo(4.5f, 4.5f)
        lineTo(10.2f, 4.5f)
        lineTo(10.2f, 10.2f)
        lineTo(4.5f, 10.2f)
        close()
      }
      strokePath {
        moveTo(13.8f, 4.5f)
        lineTo(19.5f, 4.5f)
        lineTo(19.5f, 10.2f)
        lineTo(13.8f, 10.2f)
        close()
      }
      strokePath {
        moveTo(4.5f, 13.8f)
        lineTo(10.2f, 13.8f)
        lineTo(10.2f, 19.5f)
        lineTo(4.5f, 19.5f)
        close()
      }
      strokePath {
        moveTo(16.65f, 13.2f)
        lineTo(20.1f, 16.65f)
        lineTo(16.65f, 20.1f)
        lineTo(13.2f, 16.65f)
        close()
      }
    }
  }

  val ToolsFilled: ImageVector by lazy {
    buildIcon("ToolsFilled") {
      fillPath {
        moveTo(4.2f, 4.2f)
        lineTo(10.4f, 4.2f)
        lineTo(10.4f, 10.4f)
        lineTo(4.2f, 10.4f)
        close()
      }
      fillPath(alpha = 0.55f) {
        moveTo(13.6f, 4.2f)
        lineTo(19.8f, 4.2f)
        lineTo(19.8f, 10.4f)
        lineTo(13.6f, 10.4f)
        close()
      }
      fillPath(alpha = 0.55f) {
        moveTo(4.2f, 13.6f)
        lineTo(10.4f, 13.6f)
        lineTo(10.4f, 19.8f)
        lineTo(4.2f, 19.8f)
        close()
      }
      fillPath {
        moveTo(16.7f, 12.8f)
        lineTo(20.6f, 16.7f)
        lineTo(16.7f, 20.6f)
        lineTo(12.8f, 16.7f)
        close()
      }
    }
  }

  // --- Telephony & Actions ---

  val CallHandset: ImageVector by lazy {
    buildIcon("CallHandset") {
      fillPath {
        moveTo(6.6f, 4.2f)
        lineTo(9.4f, 4.2f)
        curveTo(10f, 4.2f, 10.4f, 4.7f, 10.5f, 5.2f)
        lineTo(11f, 7.9f)
        curveTo(11.1f, 8.4f, 10.8f, 9f, 10.4f, 9.3f)
        lineTo(8.9f, 10.5f)
        curveTo(9.9f, 12.6f, 11.4f, 14.1f, 13.5f, 15.1f)
        lineTo(14.7f, 13.6f)
        curveTo(15f, 13.2f, 15.6f, 12.9f, 16.1f, 13f)
        lineTo(18.8f, 13.5f)
        curveTo(19.3f, 13.6f, 19.8f, 14f, 19.8f, 14.6f)
        lineTo(19.8f, 17.4f)
        curveTo(19.8f, 18.8f, 18.5f, 19.9f, 17.1f, 19.7f)
        curveTo(9.8f, 18.7f, 5.3f, 14.2f, 4.3f, 6.9f)
        curveTo(4.1f, 5.5f, 5.2f, 4.2f, 6.6f, 4.2f)
        close()
      }
    }
  }

  val CallEnd: ImageVector by lazy {
    buildIcon("CallEnd") {
      fillPath {
        moveTo(3.6f, 14.8f)
        curveTo(3.1f, 14.3f, 3.1f, 13.4f, 3.6f, 12.8f)
        curveTo(7.9f, 8.6f, 16.1f, 8.6f, 20.4f, 12.8f)
        curveTo(20.9f, 13.4f, 20.9f, 14.3f, 20.4f, 14.8f)
        lineTo(18.7f, 16.4f)
        curveTo(18.2f, 16.9f, 17.4f, 16.9f, 16.9f, 16.5f)
        lineTo(15.3f, 15.1f)
        curveTo(14.9f, 14.8f, 14.7f, 14.2f, 14.8f, 13.7f)
        lineTo(15f, 12.5f)
        curveTo(13f, 12f, 11f, 12f, 9f, 12.5f)
        lineTo(9.2f, 13.7f)
        curveTo(9.3f, 14.2f, 9.1f, 14.8f, 8.7f, 15.1f)
        lineTo(7.1f, 16.5f)
        curveTo(6.6f, 16.9f, 5.8f, 16.9f, 5.3f, 16.4f)
        close()
      }
    }
  }

  val CallIncoming: ImageVector by lazy {
    buildIcon("CallIncoming") {
      strokePath {
        moveTo(17.5f, 6.5f)
        lineTo(7f, 17f)
      }
      strokePath {
        moveTo(15f, 17f)
        lineTo(7f, 17f)
        lineTo(7f, 9f)
      }
    }
  }

  val CallOutgoing: ImageVector by lazy {
    buildIcon("CallOutgoing") {
      strokePath {
        moveTo(6.5f, 17.5f)
        lineTo(17f, 7f)
      }
      strokePath {
        moveTo(9f, 7f)
        lineTo(17f, 7f)
        lineTo(17f, 15f)
      }
    }
  }

  val CallMissed: ImageVector by lazy {
    buildIcon("CallMissed") {
      strokePath {
        moveTo(5.5f, 8.5f)
        lineTo(12f, 15f)
        lineTo(18.5f, 8.5f)
      }
      strokePath {
        moveTo(14f, 8.5f)
        lineTo(18.5f, 8.5f)
        lineTo(18.5f, 13f)
      }
    }
  }

  val Backspace: ImageVector by lazy {
    buildIcon("Backspace", autoMirror = true) {
      strokePath {
        moveTo(9f, 6f)
        lineTo(19.5f, 6f)
        curveTo(20.3f, 6f, 21f, 6.7f, 21f, 7.5f)
        lineTo(21f, 16.5f)
        curveTo(21f, 17.3f, 20.3f, 18f, 19.5f, 18f)
        lineTo(9f, 18f)
        lineTo(3.5f, 12f)
        close()
      }
      strokePath {
        moveTo(12.2f, 9.6f)
        lineTo(16.8f, 14.4f)
        moveTo(16.8f, 9.6f)
        lineTo(12.2f, 14.4f)
      }
    }
  }

  val Search: ImageVector by lazy {
    buildIcon("Search") {
      strokePath {
        moveTo(5f, 10.8f)
        arcToRelative(5.8f, 5.8f, 0f, true, true, 11.6f, 0f)
        arcToRelative(5.8f, 5.8f, 0f, true, true, -11.6f, 0f)
      }
      strokePath {
        moveTo(15.2f, 15.2f)
        lineTo(19.6f, 19.6f)
      }
    }
  }

  val Add: ImageVector by lazy {
    buildIcon("Add") {
      strokePath(width = 2.0f) {
        moveTo(12f, 5f)
        lineTo(12f, 19f)
        moveTo(5f, 12f)
        lineTo(19f, 12f)
      }
    }
  }

  val Close: ImageVector by lazy {
    buildIcon("Close") {
      strokePath {
        moveTo(6.5f, 6.5f)
        lineTo(17.5f, 17.5f)
        moveTo(17.5f, 6.5f)
        lineTo(6.5f, 17.5f)
      }
    }
  }

  val Copy: ImageVector by lazy {
    buildIcon("Copy") {
      strokePath {
        moveTo(9f, 9f)
        lineTo(18.5f, 9f)
        lineTo(18.5f, 19.5f)
        lineTo(9f, 19.5f)
        close()
      }
      strokePath {
        moveTo(5.5f, 15f)
        lineTo(5.5f, 5.5f)
        lineTo(15f, 5.5f)
      }
    }
  }

  val Paste: ImageVector by lazy {
    buildIcon("Paste") {
      strokePath {
        moveTo(9f, 4.5f)
        lineTo(15f, 4.5f)
        lineTo(15f, 7f)
        lineTo(9f, 7f)
        close()
      }
      strokePath {
        moveTo(9f, 5.8f)
        lineTo(6.2f, 5.8f)
        lineTo(6.2f, 19.5f)
        lineTo(17.8f, 19.5f)
        lineTo(17.8f, 5.8f)
        lineTo(15f, 5.8f)
      }
      strokePath {
        moveTo(9.5f, 12f)
        lineTo(14.5f, 12f)
        moveTo(9.5f, 15.5f)
        lineTo(13f, 15.5f)
      }
    }
  }

  val PersonAdd: ImageVector by lazy {
    buildIcon("PersonAdd") {
      strokePath {
        moveTo(6.5f, 8.2f)
        arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
        arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
      }
      strokePath {
        moveTo(3.8f, 18.8f)
        curveTo(3.8f, 15.6f, 6.4f, 14f, 9.5f, 14f)
        curveTo(12.2f, 14f, 14.3f, 15.2f, 14.9f, 17.3f)
      }
      strokePath {
        moveTo(18f, 9.5f)
        lineTo(18f, 14.5f)
        moveTo(15.5f, 12f)
        lineTo(20.5f, 12f)
      }
    }
  }

  val SimCard: ImageVector by lazy {
    buildIcon("SimCard") {
      strokePath {
        moveTo(6f, 4f)
        lineTo(14.2f, 4f)
        lineTo(18f, 7.8f)
        lineTo(18f, 19.8f)
        lineTo(6f, 19.8f)
        close()
      }
      strokePath(width = 1.6f) {
        moveTo(9.2f, 12.2f)
        lineTo(14.8f, 12.2f)
        lineTo(14.8f, 16.5f)
        lineTo(9.2f, 16.5f)
        close()
      }
    }
  }

  val StarFilled: ImageVector by lazy {
    buildIcon("StarFilled") {
      fillPath {
        moveTo(12f, 3.2f)
        lineTo(14.7f, 8.7f)
        lineTo(20.8f, 9.6f)
        lineTo(16.4f, 13.9f)
        lineTo(17.4f, 20f)
        lineTo(12f, 17.1f)
        lineTo(6.6f, 20f)
        lineTo(7.6f, 13.9f)
        lineTo(3.2f, 9.6f)
        lineTo(9.3f, 8.7f)
        close()
      }
    }
  }

  val StarOutline: ImageVector by lazy {
    buildIcon("StarOutline") {
      strokePath {
        moveTo(12f, 3.6f)
        lineTo(14.5f, 8.8f)
        lineTo(20.2f, 9.6f)
        lineTo(16.1f, 13.6f)
        lineTo(17.1f, 19.3f)
        lineTo(12f, 16.6f)
        lineTo(6.9f, 19.3f)
        lineTo(7.9f, 13.6f)
        lineTo(3.8f, 9.6f)
        lineTo(9.5f, 8.8f)
        close()
      }
    }
  }

  val ShieldCheck: ImageVector by lazy {
    buildIcon("ShieldCheck") {
      strokePath {
        moveTo(12f, 3.5f)
        lineTo(18.8f, 6.2f)
        lineTo(18.8f, 11.8f)
        curveTo(18.8f, 16f, 15.8f, 19.2f, 12f, 20.6f)
        curveTo(8.2f, 19.2f, 5.2f, 16f, 5.2f, 11.8f)
        lineTo(5.2f, 6.2f)
        close()
      }
      strokePath {
        moveTo(9.2f, 12f)
        lineTo(11.2f, 14f)
        lineTo(15.2f, 9.8f)
      }
    }
  }

  val Block: ImageVector by lazy {
    buildIcon("Block") {
      strokePath {
        moveTo(4.5f, 12f)
        arcToRelative(7.5f, 7.5f, 0f, true, true, 15f, 0f)
        arcToRelative(7.5f, 7.5f, 0f, true, true, -15f, 0f)
      }
      strokePath {
        moveTo(6.9f, 6.9f)
        lineTo(17.1f, 17.1f)
      }
    }
  }

  val Bell: ImageVector by lazy {
    buildIcon("Bell") {
      strokePath {
        moveTo(18f, 15.5f)
        lineTo(18f, 10.5f)
        curveTo(18f, 7.2f, 15.4f, 4.6f, 12f, 4.6f)
        curveTo(8.6f, 4.6f, 6f, 7.2f, 6f, 10.5f)
        lineTo(6f, 15.5f)
        lineTo(4.2f, 17.5f)
        lineTo(19.8f, 17.5f)
        close()
      }
      strokePath {
        moveTo(10.2f, 19.8f)
        curveTo(10.8f, 20.6f, 13.2f, 20.6f, 13.8f, 19.8f)
      }
    }
  }

  val Sliders: ImageVector by lazy {
    buildIcon("Sliders") {
      strokePath {
        moveTo(4.5f, 7f)
        lineTo(19.5f, 7f)
        moveTo(4.5f, 12f)
        lineTo(19.5f, 12f)
        moveTo(4.5f, 17f)
        lineTo(19.5f, 17f)
      }
      fillPath {
        moveTo(7.5f, 7f)
        arcToRelative(1.9f, 1.9f, 0f, true, true, 3.8f, 0f)
        arcToRelative(1.9f, 1.9f, 0f, true, true, -3.8f, 0f)
      }
      fillPath {
        moveTo(13.2f, 12f)
        arcToRelative(1.9f, 1.9f, 0f, true, true, 3.8f, 0f)
        arcToRelative(1.9f, 1.9f, 0f, true, true, -3.8f, 0f)
      }
      fillPath {
        moveTo(8.5f, 17f)
        arcToRelative(1.9f, 1.9f, 0f, true, true, 3.8f, 0f)
        arcToRelative(1.9f, 1.9f, 0f, true, true, -3.8f, 0f)
      }
    }
  }

  val FolderSync: ImageVector by lazy {
    buildIcon("FolderSync") {
      strokePath {
        moveTo(4f, 6.2f)
        lineTo(10f, 6.2f)
        lineTo(11.8f, 8.2f)
        lineTo(20f, 8.2f)
        lineTo(20f, 18.2f)
        lineTo(4f, 18.2f)
        close()
      }
      strokePath(width = 1.6f) {
        moveTo(9.5f, 13.2f)
        lineTo(14.5f, 13.2f)
        moveTo(12.8f, 11.4f)
        lineTo(14.5f, 13.2f)
        lineTo(12.8f, 15f)
      }
    }
  }

  val QrCode: ImageVector by lazy {
    buildIcon("QrCode") {
      strokePath {
        moveTo(4.5f, 4.5f)
        lineTo(10f, 4.5f)
        lineTo(10f, 10f)
        lineTo(4.5f, 10f)
        close()
      }
      strokePath {
        moveTo(14f, 4.5f)
        lineTo(19.5f, 4.5f)
        lineTo(19.5f, 10f)
        lineTo(14f, 10f)
        close()
      }
      strokePath {
        moveTo(4.5f, 14f)
        lineTo(10f, 14f)
        lineTo(10f, 19.5f)
        lineTo(4.5f, 19.5f)
        close()
      }
      strokePath {
        moveTo(14f, 14f)
        lineTo(16.8f, 14f)
        moveTo(19.5f, 14f)
        lineTo(19.5f, 19.5f)
        lineTo(14f, 19.5f)
      }
    }
  }

  val Message: ImageVector by lazy {
    buildIcon("Message") {
      strokePath {
        moveTo(4.5f, 5.5f)
        lineTo(19.5f, 5.5f)
        lineTo(19.5f, 16f)
        lineTo(10.5f, 16f)
        lineTo(6.5f, 19.5f)
        lineTo(6.5f, 16f)
        lineTo(4.5f, 16f)
        close()
      }
      strokePath(width = 1.6f) {
        moveTo(8.5f, 10.8f)
        lineTo(15.5f, 10.8f)
      }
    }
  }

  val Share: ImageVector by lazy {
    buildIcon("Share") {
      strokePath {
        moveTo(16.5f, 6f)
        arcToRelative(2f, 2f, 0f, true, true, 0f, 0.1f)
        moveTo(7.5f, 12f)
        arcToRelative(2f, 2f, 0f, true, true, 0f, 0.1f)
        moveTo(16.5f, 18f)
        arcToRelative(2f, 2f, 0f, true, true, 0f, 0.1f)
      }
      strokePath {
        moveTo(9.2f, 11f)
        lineTo(14.8f, 7.2f)
        moveTo(9.2f, 13f)
        lineTo(14.8f, 16.8f)
      }
    }
  }

  val Edit: ImageVector by lazy {
    buildIcon("Edit") {
      strokePath {
        moveTo(15.2f, 4.8f)
        lineTo(19.2f, 8.8f)
        lineTo(8.8f, 19.2f)
        lineTo(4.5f, 19.5f)
        lineTo(4.8f, 15.2f)
        close()
      }
    }
  }

  val Delete: ImageVector by lazy {
    buildIcon("Delete") {
      strokePath {
        moveTo(5.5f, 7f)
        lineTo(18.5f, 7f)
        moveTo(9.5f, 4.5f)
        lineTo(14.5f, 4.5f)
        moveTo(7.5f, 7f)
        lineTo(8.3f, 19.2f)
        lineTo(15.7f, 19.2f)
        lineTo(16.5f, 7f)
      }
    }
  }

  val Lock: ImageVector by lazy {
    buildIcon("Lock") {
      strokePath {
        moveTo(6f, 10.8f)
        lineTo(18f, 10.8f)
        lineTo(18f, 19.2f)
        lineTo(6f, 19.2f)
        close()
      }
      strokePath {
        moveTo(8.8f, 10.8f)
        lineTo(8.8f, 8f)
        curveTo(8.8f, 5.8f, 10.2f, 4.5f, 12f, 4.5f)
        curveTo(13.8f, 4.5f, 15.2f, 5.8f, 15.2f, 8f)
        lineTo(15.2f, 10.8f)
      }
    }
  }

  val MicOff: ImageVector by lazy {
    buildIcon("MicOff") {
      strokePath {
        moveTo(9.5f, 6.8f)
        curveTo(9.5f, 5.2f, 10.6f, 4.2f, 12f, 4.2f)
        curveTo(13.4f, 4.2f, 14.5f, 5.2f, 14.5f, 6.8f)
        lineTo(14.5f, 11.2f)
      }
      strokePath {
        moveTo(6.5f, 11.5f)
        curveTo(6.5f, 14.6f, 8.9f, 16.8f, 12f, 16.8f)
        curveTo(13.3f, 16.8f, 14.4f, 16.4f, 15.3f, 15.7f)
        moveTo(12f, 16.8f)
        lineTo(12f, 20f)
        moveTo(4.8f, 4.8f)
        lineTo(19.2f, 19.2f)
      }
    }
  }

  val Speaker: ImageVector by lazy {
    buildIcon("Speaker") {
      strokePath {
        moveTo(4.8f, 9.5f)
        lineTo(8.5f, 9.5f)
        lineTo(13.2f, 5.5f)
        lineTo(13.2f, 18.5f)
        lineTo(8.5f, 14.5f)
        lineTo(4.8f, 14.5f)
        close()
      }
      strokePath {
        moveTo(16.2f, 9.2f)
        curveTo(17.4f, 10.6f, 17.4f, 13.4f, 16.2f, 14.8f)
        moveTo(18.6f, 7f)
        curveTo(20.6f, 9.6f, 20.6f, 14.4f, 18.6f, 17f)
      }
    }
  }

  val BackArrow: ImageVector by lazy {
    buildIcon("BackArrow", autoMirror = true) {
      strokePath {
        moveTo(19f, 12f)
        lineTo(5.5f, 12f)
        moveTo(11f, 6.5f)
        lineTo(5.5f, 12f)
        lineTo(11f, 17.5f)
      }
    }
  }

  val ChevronRight: ImageVector by lazy {
    buildIcon("ChevronRight", autoMirror = true) {
      strokePath {
        moveTo(9.5f, 6.5f)
        lineTo(15f, 12f)
        lineTo(9.5f, 17.5f)
      }
    }
  }

  val ChevronLeft: ImageVector by lazy {
    buildIcon("ChevronLeft", autoMirror = true) {
      strokePath {
        moveTo(14.5f, 6.5f)
        lineTo(9f, 12f)
        lineTo(14.5f, 17.5f)
      }
    }
  }

  val ExpandMore: ImageVector by lazy {
    buildIcon("ExpandMore") {
      strokePath {
        moveTo(6.5f, 9.5f)
        lineTo(12f, 15f)
        lineTo(17.5f, 9.5f)
      }
    }
  }

  val ExpandLess: ImageVector by lazy {
    buildIcon("ExpandLess") {
      strokePath {
        moveTo(6.5f, 14.5f)
        lineTo(12f, 9f)
        lineTo(17.5f, 14.5f)
      }
    }
  }

  val Check: ImageVector by lazy {
    buildIcon("Check") {
      strokePath(width = 2.0f) {
        moveTo(5.5f, 12.2f)
        lineTo(10f, 16.7f)
        lineTo(18.5f, 7.5f)
      }
    }
  }

  val Warning: ImageVector by lazy {
    buildIcon("Warning") {
      strokePath {
        moveTo(12f, 4.2f)
        lineTo(20.2f, 18.8f)
        lineTo(3.8f, 18.8f)
        close()
      }
      strokePath(width = 1.9f) {
        moveTo(12f, 9.5f)
        lineTo(12f, 13.6f)
        moveTo(12f, 16.3f)
        lineTo(12f, 16.5f)
      }
    }
  }

  val Info: ImageVector by lazy {
    buildIcon("Info") {
      strokePath {
        moveTo(4.2f, 12f)
        arcToRelative(7.8f, 7.8f, 0f, true, true, 15.6f, 0f)
        arcToRelative(7.8f, 7.8f, 0f, true, true, -15.6f, 0f)
      }
      strokePath(width = 1.9f) {
        moveTo(12f, 11f)
        lineTo(12f, 16f)
        moveTo(12f, 8f)
        lineTo(12f, 8.2f)
      }
    }
  }

  val Schedule: ImageVector by lazy {
    buildIcon("Schedule") {
      strokePath {
        moveTo(4.2f, 12f)
        arcToRelative(7.8f, 7.8f, 0f, true, true, 15.6f, 0f)
        arcToRelative(7.8f, 7.8f, 0f, true, true, -15.6f, 0f)
      }
      strokePath {
        moveTo(12f, 7.6f)
        lineTo(12f, 12.2f)
        lineTo(15.4f, 14.2f)
      }
    }
  }

  val Camera: ImageVector by lazy {
    buildIcon("Camera") {
      strokePath {
        moveTo(4f, 8f)
        lineTo(8.2f, 8f)
        lineTo(9.8f, 5.5f)
        lineTo(14.2f, 5.5f)
        lineTo(15.8f, 8f)
        lineTo(20f, 8f)
        lineTo(20f, 18.5f)
        lineTo(4f, 18.5f)
        close()
      }
      strokePath {
        moveTo(8.8f, 13.2f)
        arcToRelative(3.2f, 3.2f, 0f, true, true, 6.4f, 0f)
        arcToRelative(3.2f, 3.2f, 0f, true, true, -6.4f, 0f)
      }
    }
  }

  val QrScanner: ImageVector by lazy {
    buildIcon("QrScanner") {
      strokePath {
        moveTo(4.5f, 8.5f)
        lineTo(4.5f, 4.5f)
        lineTo(8.5f, 4.5f)
        moveTo(15.5f, 4.5f)
        lineTo(19.5f, 4.5f)
        lineTo(19.5f, 8.5f)
        moveTo(19.5f, 15.5f)
        lineTo(19.5f, 19.5f)
        lineTo(15.5f, 19.5f)
        moveTo(8.5f, 19.5f)
        lineTo(4.5f, 19.5f)
        lineTo(4.5f, 15.5f)
      }
      strokePath(width = 1.7f) {
        moveTo(5.5f, 12f)
        lineTo(18.5f, 12f)
      }
    }
  }

  val CompareArrows: ImageVector by lazy {
    buildIcon("CompareArrows") {
      strokePath {
        moveTo(5f, 9f)
        lineTo(18.5f, 9f)
        moveTo(15f, 5.8f)
        lineTo(18.5f, 9f)
        lineTo(15f, 12.2f)
      }
      strokePath {
        moveTo(19f, 15f)
        lineTo(5.5f, 15f)
        moveTo(9f, 11.8f)
        lineTo(5.5f, 15f)
        lineTo(9f, 18.2f)
      }
    }
  }

  val SwapHoriz: ImageVector by lazy {
    buildIcon("SwapHoriz") {
      strokePath {
        moveTo(6f, 8.5f)
        lineTo(18f, 8.5f)
        moveTo(15f, 5.8f)
        lineTo(18f, 8.5f)
        lineTo(15f, 11.2f)
        moveTo(18f, 15.5f)
        lineTo(6f, 15.5f)
        moveTo(9f, 12.8f)
        lineTo(6f, 15.5f)
        lineTo(9f, 18.2f)
      }
    }
  }

  val Upload: ImageVector by lazy {
    buildIcon("Upload") {
      strokePath {
        moveTo(12f, 15.5f)
        lineTo(12f, 5f)
        moveTo(7.8f, 9f)
        lineTo(12f, 4.8f)
        lineTo(16.2f, 9f)
      }
      strokePath {
        moveTo(5f, 16.5f)
        lineTo(5f, 19f)
        lineTo(19f, 19f)
        lineTo(19f, 16.5f)
      }
    }
  }

  val Download: ImageVector by lazy {
    buildIcon("Download") {
      strokePath {
        moveTo(12f, 4.8f)
        lineTo(12f, 15.2f)
        moveTo(7.8f, 11.2f)
        lineTo(12f, 15.4f)
        lineTo(16.2f, 11.2f)
      }
      strokePath {
        moveTo(5f, 16.5f)
        lineTo(5f, 19f)
        lineTo(19f, 19f)
        lineTo(19f, 16.5f)
      }
    }
  }

  val Email: ImageVector by lazy {
    buildIcon("Email") {
      strokePath {
        moveTo(4f, 6.2f)
        lineTo(20f, 6.2f)
        lineTo(20f, 17.8f)
        lineTo(4f, 17.8f)
        close()
      }
      strokePath {
        moveTo(4.5f, 6.8f)
        lineTo(12f, 13f)
        lineTo(19.5f, 6.8f)
      }
    }
  }

  val Business: ImageVector by lazy {
    buildIcon("Business") {
      strokePath {
        moveTo(4.5f, 19.5f)
        lineTo(4.5f, 5f)
        lineTo(13.5f, 5f)
        lineTo(13.5f, 19.5f)
        close()
      }
      strokePath {
        moveTo(13.5f, 10f)
        lineTo(19.5f, 10f)
        lineTo(19.5f, 19.5f)
        lineTo(13.5f, 19.5f)
      }
      strokePath(width = 1.6f) {
        moveTo(7.5f, 8.5f)
        lineTo(10.5f, 8.5f)
        moveTo(7.5f, 12f)
        lineTo(10.5f, 12f)
        moveTo(7.5f, 15.5f)
        lineTo(10.5f, 15.5f)
      }
    }
  }

  val LocationOn: ImageVector by lazy {
    buildIcon("LocationOn") {
      strokePath {
        moveTo(12f, 20.2f)
        curveTo(12f, 20.2f, 18f, 14.5f, 18f, 9.8f)
        arcToRelative(6f, 6f, 0f, true, false, -12f, 0f)
        curveTo(6f, 14.5f, 12f, 20.2f, 12f, 20.2f)
        close()
      }
      strokePath {
        moveTo(9.8f, 9.8f)
        arcToRelative(2.2f, 2.2f, 0f, true, true, 4.4f, 0f)
        arcToRelative(2.2f, 2.2f, 0f, true, true, -4.4f, 0f)
      }
    }
  }

  val OpenInNew: ImageVector by lazy {
    buildIcon("OpenInNew", autoMirror = true) {
      strokePath {
        moveTo(14f, 5f)
        lineTo(19f, 5f)
        lineTo(19f, 10f)
        moveTo(19f, 5f)
        lineTo(11f, 13f)
      }
      strokePath {
        moveTo(11f, 6.5f)
        lineTo(5.5f, 6.5f)
        lineTo(5.5f, 18.5f)
        lineTo(17.5f, 18.5f)
        lineTo(17.5f, 13f)
      }
    }
  }

  val PersonSearch: ImageVector by lazy {
    buildIcon("PersonSearch") {
      strokePath {
        moveTo(6.2f, 8f)
        arcToRelative(2.8f, 2.8f, 0f, true, true, 5.6f, 0f)
        arcToRelative(2.8f, 2.8f, 0f, true, true, -5.6f, 0f)
      }
      strokePath {
        moveTo(3.8f, 18.5f)
        curveTo(3.8f, 15.5f, 6.2f, 13.8f, 9f, 13.8f)
      }
      strokePath {
        moveTo(12.2f, 15.2f)
        arcToRelative(3f, 3f, 0f, true, true, 6f, 0f)
        arcToRelative(3f, 3f, 0f, true, true, -6f, 0f)
        moveTo(17.4f, 17.4f)
        lineTo(20.2f, 20.2f)
      }
    }
  }

  val Pause: ImageVector by lazy {
    buildIcon("Pause") {
      fillPath {
        moveTo(7f, 5.5f)
        lineTo(10.2f, 5.5f)
        lineTo(10.2f, 18.5f)
        lineTo(7f, 18.5f)
        close()
      }
      fillPath {
        moveTo(13.8f, 5.5f)
        lineTo(17f, 5.5f)
        lineTo(17f, 18.5f)
        lineTo(13.8f, 18.5f)
        close()
      }
    }
  }

  val Play: ImageVector by lazy {
    buildIcon("Play") {
      fillPath {
        moveTo(7.5f, 5.2f)
        lineTo(18.5f, 12f)
        lineTo(7.5f, 18.8f)
        close()
      }
    }
  }

  val SwapCalls: ImageVector by lazy {
    buildIcon("SwapCalls") {
      strokePath {
        moveTo(7f, 19f)
        lineTo(7f, 8.5f)
        curveTo(7f, 6.2f, 8.8f, 4.8f, 11f, 4.8f)
        moveTo(4.5f, 16.5f)
        lineTo(7f, 19.2f)
        lineTo(9.5f, 16.5f)
      }
      strokePath {
        moveTo(17f, 5f)
        lineTo(17f, 15.5f)
        curveTo(17f, 17.8f, 15.2f, 19.2f, 13f, 19.2f)
        moveTo(14.5f, 7.5f)
        lineTo(17f, 4.8f)
        lineTo(19.5f, 7.5f)
      }
    }
  }

  val PhoneDialing: ImageVector by lazy {
    buildIcon("PhoneDialing") {
      strokePath {
        moveTo(6.5f, 5f)
        lineTo(9.2f, 5f)
        lineTo(10.4f, 8.6f)
        lineTo(8.5f, 10.2f)
        curveTo(9.6f, 12.4f, 11.6f, 14.4f, 13.8f, 15.5f)
        lineTo(15.4f, 13.6f)
        lineTo(19f, 14.8f)
        lineTo(19f, 17.5f)
        curveTo(19f, 18.6f, 18f, 19.5f, 16.8f, 19.4f)
        curveTo(10f, 18.5f, 5.5f, 14f, 4.6f, 7.2f)
        curveTo(4.5f, 6f, 5.4f, 5f, 6.5f, 5f)
        close()
      }
      strokePath(width = 1.6f) {
        moveTo(14.2f, 6f)
        curveTo(16.2f, 6.4f, 17.6f, 7.8f, 18f, 9.8f)
        moveTo(13.6f, 8.8f)
        curveTo(14.6f, 9f, 15f, 9.4f, 15.2f, 10.4f)
      }
    }
  }
}
