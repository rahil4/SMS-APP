package com.example.smsapp

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Material icons missing from the small material-icons-core artifact, plus Textra's send arrow and thin chevrons. */
internal object AppIcons {
    val NotificationsOff = icon(
        "NotificationsOff",
        "M20 18.69 7.84 6.14 5.27 3.49 4 4.76l2.8 2.8v.01c-.52.99-.8 2.16-.8 3.42v5l-2 2v1h13.73l2 2L21 19.72l-1-1.03z" +
            "M12 22c1.11 0 2-.89 2-2h-4c0 1.11.89 2 2 2z" +
            "M18 14.68V11c0-3.08-1.64-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68c-.15.03-.29.08-.42.12" +
            "-.1.03-.2.07-.3.11h-.01c-.01 0-.01 0-.02.01-.23.09-.46.2-.68.31 0 0-.01 0-.01.01L18 14.68z",
    )

    val NotificationsActive = icon(
        "NotificationsActive",
        "M7.58 4.08 6.15 2.65C3.75 4.48 2.17 7.3 2.03 10.5h2a8.445 8.445 0 0 1 3.55-6.42z" +
            "M19.97 10.5h2c-.15-3.2-1.73-6.02-4.12-7.85l-1.42 1.43a8.495 8.495 0 0 1 3.54 6.42z" +
            "M18 11c0-3.07-1.64-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.63 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2v-5z" +
            "M12 22c.14 0 .27-.01.4-.04.65-.14 1.18-.58 1.44-1.18.1-.24.15-.5.15-.78h-4c.01 1.1.9 2 2.01 2z",
    )

    val PushPin = icon(
        "PushPin",
        "M16 9V4h1c.55 0 1-.45 1-1s-.45-1-1-1H7c-.55 0-1 .45-1 1s.45 1 1 1h1v5c0 1.66-1.34 3-3 3v2h5.97v7l1 1 1-1v-7H19v-2" +
            "c-1.66 0-3-1.34-3-3z",
    )

    val PushPinOff = icon(
        "PushPinOff",
        "M16.6 3v1.5h-.75v9.85L8 6.5v-2h-.75V3z" +
            "M12 23l-.75-.75v-6.025H6v-1.5l2-1.925v-2.1L1.375 4.075l1.05-1.05L21.15 21.775l-1.05 1.05-6.6-6.6h-.75v6.025z",
    )

    val Undo = icon(
        "Undo",
        "M12.5 8c-2.65 0-5.05.99-6.9 2.6L2 7v9h9l-3.62-3.62c1.39-1.16 3.16-1.88 5.12-1.88 3.54 0 6.55 2.31 7.6 5.5l2.37-.78" +
            "C21.08 11.03 17.15 8 12.5 8z",
    )

    val Label = icon(
        "Label",
        "M17.63 5.84C17.27 5.33 16.67 5 16 5L5 5.01C3.9 5.01 3 5.9 3 7v10c0 1.1.9 1.99 2 1.99L16 19c.67 0 1.27-.33 1.63-.84L22 12z" +
            "M16 17H5V7h11l3.55 5z",
    )

    val Copy = icon(
        "Copy",
        "M16 1H4c-1.1 0-2 .9-2 2v14h2V3h12V1zm3 4H8c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h11c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm0 16H8V7h11v14z",
    )

    val Send = ImageVector.Builder("Send", 24.dp, 24.dp, 24f, 24f)
        .addPath(
            pathData = addPathNodes("M3.2 3.2 20.8 12 3.2 20.8 7.6 12z"),
            fill = SolidColor(Color.White),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.4f,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()

    val ChevronDown = chevron("ChevronDown", "M4.65 8 12 15.35 19.35 8")
    val ChevronUp = chevron("ChevronUp", "M4.65 16 12 8.65 19.35 16")

    private fun chevron(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(pathData = addPathNodes(path), stroke = SolidColor(Color.White), strokeLineWidth = 2f)
            .build()

    private fun icon(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(pathData = addPathNodes(path), fill = SolidColor(Color.White))
            .build()
}
