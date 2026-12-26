package com.example.smsapp

import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The faces of the tabs. The default categories wear bold filled pictures — the ones chosen from
 * Flaticon, redrawn here as glyphs — and a category of one's own picks one of the thin outline
 * generic ones below. All are sized the same, so a tab never shouts over its neighbours.
 */

/** Two speech bubbles overlapping, the front one with its tail out: the chat tab. */
@Composable
internal fun ChatGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun bubble(left: Float, top: Float, width: Float, height: Float, radius: Float): Path = Path().apply {
            addRoundRect(
                RoundRect(
                    androidx.compose.ui.geometry.Rect(Offset(w * left, h * top), Size(w * width, h * height)),
                    CornerRadius(w * radius, w * radius),
                ),
            )
        }
        // The front bubble, with a little tail at its lower left.
        val front = bubble(0.06f, 0.34f, 0.64f, 0.48f, 0.12f).apply {
            moveTo(w * 0.15f, h * 0.76f)
            lineTo(w * 0.32f, h * 0.76f)
            lineTo(w * 0.12f, h * 0.97f)
            close()
        }
        // The back bubble peeks out above and to the right, kept apart from the front by a gap as
        // wide as a hairline: only the part outside a slightly larger front bubble is drawn.
        val frontWide = bubble(0.02f, 0.30f, 0.72f, 0.56f, 0.14f).apply {
            moveTo(w * 0.13f, h * 0.74f)
            lineTo(w * 0.35f, h * 0.74f)
            lineTo(w * 0.09f, h * 0.99f)
            close()
        }
        val back = bubble(0.30f, 0.08f, 0.64f, 0.48f, 0.12f)
        clipPath(frontWide, ClipOp.Difference) {
            drawPath(back, tint)
        }
        drawPath(front, tint)
    }
}

/** Two people, one behind the other: the generic «people» a category of one's own can wear. */
@Composable
internal fun PeopleGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.69f, h * 0.36f), style = Stroke(stroke))
        drawCircle(tint, radius = w * 0.14f, center = Offset(w * 0.40f, h * 0.40f), style = Stroke(stroke))
        drawPath(
            Path().apply {
                moveTo(w * 0.56f, h * 0.82f)
                quadraticBezierTo(w * 0.69f, h * 0.64f, w * 0.86f, h * 0.82f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.15f, h * 0.84f)
                quadraticBezierTo(w * 0.40f, h * 0.62f, w * 0.64f, h * 0.84f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** A bank building: pediment with its round window, columns and steps, all filled in. */
@Composable
internal fun BankGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // The pediment, with a round window knocked out of its middle.
        val pediment = Path().apply {
            moveTo(w * 0.08f, h * 0.40f)
            lineTo(w * 0.92f, h * 0.40f)
            lineTo(w * 0.50f, h * 0.14f)
            close()
            addOval(androidx.compose.ui.geometry.Rect(Offset(w * 0.455f, h * 0.26f), Size(w * 0.09f, h * 0.09f)))
            fillType = PathFillType.EvenOdd
        }
        drawPath(pediment, tint)
        // The beam under the pediment.
        drawRect(tint, Offset(w * 0.06f, h * 0.44f), Size(w * 0.88f, h * 0.055f))
        // The columns.
        for (x in listOf(0.185f, 0.385f, 0.585f, 0.785f)) {
            drawRect(tint, Offset(w * x, h * 0.53f), Size(w * 0.075f, h * 0.18f))
        }
        // The base and the step.
        drawRect(tint, Offset(w * 0.06f, h * 0.75f), Size(w * 0.88f, h * 0.055f))
        drawRect(tint, Offset(w * 0.18f, h * 0.84f), Size(w * 0.64f, h * 0.055f))
    }
}

/**
 * A sequence: a winding path with numbered steps on it — the systems tab, for the services and
 * notices that arrive one after another. The numbers are knocked out of the steps, so they read
 * in whatever is behind the picture.
 */
@Composable
internal fun SystemsGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val rowTop = 0.20f
        val rowMid = 0.50f
        val rowBot = 0.80f
        val xLeft = 0.22f
        val xRight = 0.78f
        // The path winds from the first step to the last, turning at each side of the picture.
        val path = Path().apply {
            moveTo(w * xLeft, h * rowTop)
            lineTo(w * xRight, h * rowTop)
            quadraticBezierTo(w * 0.94f, h * rowTop, w * 0.94f, h * (rowTop + rowMid) / 2)
            quadraticBezierTo(w * 0.94f, h * rowMid, w * xRight, h * rowMid)
            lineTo(w * xLeft, h * rowMid)
            quadraticBezierTo(w * 0.06f, h * rowMid, w * 0.06f, h * (rowMid + rowBot) / 2)
            quadraticBezierTo(w * 0.06f, h * rowBot, w * xLeft, h * rowBot)
            lineTo(w * xRight, h * rowBot)
        }
        drawPath(path, tint, style = Stroke(w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // The steps the path carries, sitting on it.
        val step = w * 0.25f
        val centers = listOf(xLeft to rowTop, xRight to rowTop, xLeft to rowMid, xRight to rowBot)
        for ((centerX, centerY) in centers) {
            drawRoundRect(
                tint,
                Offset(w * centerX - step / 2, h * centerY - step / 2),
                Size(step, step),
                CornerRadius(w * 0.06f, w * 0.06f),
            )
        }
        // One, two, three, four — knocked out of the steps.
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            textSize = step * 0.58f
        }
        centers.forEachIndexed { index, (centerX, centerY) ->
            val metrics = paint.fontMetrics
            drawContext.canvas.nativeCanvas.drawText(
                "${index + 1}",
                w * centerX,
                h * centerY - (metrics.ascent + metrics.descent) / 2,
                paint,
            )
        }
    }
}

/** A no-entry sign: the spam face, for the senders one never wants to hear from again. */
@Composable
internal fun SpamGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.14f
        drawCircle(
            tint,
            radius = size.minDimension * 0.34f,
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            style = Stroke(stroke),
        )
        drawLine(
            tint,
            Offset(size.width * 0.30f, size.height * 0.70f),
            Offset(size.width * 0.70f, size.height * 0.30f),
            stroke,
            StrokeCap.Round,
        )
    }
}

@Composable
internal fun StarGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val center = Offset(size.width * 0.5f, size.height * 0.52f)
        val outer = size.minDimension * 0.38f
        val inner = size.minDimension * 0.17f
        drawPath(
            Path().apply {
                for (i in 0 until 10) {
                    val angle = -PI / 2 + i * PI / 5
                    val radius = if (i % 2 == 0) outer else inner
                    val point = Offset(
                        center.x + (radius * cos(angle)).toFloat(),
                        center.y + (radius * sin(angle)).toFloat(),
                    )
                    if (i == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
                close()
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun HeartGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.50f, h * 0.86f)
                cubicTo(w * 0.18f, h * 0.66f, w * 0.12f, h * 0.50f, w * 0.12f, h * 0.35f)
                cubicTo(w * 0.12f, h * 0.18f, w * 0.24f, h * 0.12f, w * 0.36f, h * 0.12f)
                cubicTo(w * 0.44f, h * 0.12f, w * 0.50f, h * 0.18f, w * 0.50f, h * 0.26f)
                cubicTo(w * 0.50f, h * 0.18f, w * 0.56f, h * 0.12f, w * 0.64f, h * 0.12f)
                cubicTo(w * 0.76f, h * 0.12f, w * 0.88f, h * 0.18f, w * 0.88f, h * 0.35f)
                cubicTo(w * 0.88f, h * 0.50f, w * 0.82f, h * 0.66f, w * 0.50f, h * 0.86f)
                close()
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun HomeGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.16f, h * 0.46f)
                lineTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.84f, h * 0.46f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.29f, h * 0.38f)
                lineTo(w * 0.29f, h * 0.84f)
                lineTo(w * 0.71f, h * 0.84f)
                lineTo(w * 0.71f, h * 0.38f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(
            tint,
            Offset(w * 0.44f, h * 0.84f),
            Offset(w * 0.44f, h * 0.64f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            tint,
            Offset(w * 0.56f, h * 0.84f),
            Offset(w * 0.56f, h * 0.64f),
            stroke,
            StrokeCap.Round,
        )
    }
}

@Composable
internal fun BriefcaseGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.15f, h * 0.36f),
            size = Size(w * 0.70f, h * 0.46f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f, w * 0.08f),
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.38f, h * 0.36f)
                lineTo(w * 0.38f, h * 0.24f)
                lineTo(w * 0.62f, h * 0.24f)
                lineTo(w * 0.62f, h * 0.36f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(
            tint,
            Offset(w * 0.15f, h * 0.56f),
            Offset(w * 0.44f, h * 0.56f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            tint,
            Offset(w * 0.56f, h * 0.56f),
            Offset(w * 0.85f, h * 0.56f),
            stroke,
            StrokeCap.Round,
        )
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.44f, h * 0.50f),
            size = Size(w * 0.12f, h * 0.12f),
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun TagGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.18f, h * 0.18f)
                lineTo(w * 0.54f, h * 0.18f)
                lineTo(w * 0.86f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.86f)
                lineTo(w * 0.18f, h * 0.54f)
                close()
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.33f, h * 0.33f), style = Stroke(stroke))
    }
}

@Composable
internal fun FolderGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.15f, h * 0.27f)
                lineTo(w * 0.40f, h * 0.27f)
                lineTo(w * 0.48f, h * 0.38f)
                lineTo(w * 0.85f, h * 0.38f)
                lineTo(w * 0.85f, h * 0.80f)
                lineTo(w * 0.15f, h * 0.80f)
                close()
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun BagGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.28f, h * 0.38f)
                lineTo(w * 0.23f, h * 0.85f)
                lineTo(w * 0.77f, h * 0.85f)
                lineTo(w * 0.72f, h * 0.38f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.37f, h * 0.38f)
                cubicTo(w * 0.37f, h * 0.20f, w * 0.63f, h * 0.20f, w * 0.63f, h * 0.38f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun BellGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.30f, h * 0.80f)
                lineTo(w * 0.30f, h * 0.44f)
                cubicTo(w * 0.30f, h * 0.24f, w * 0.40f, h * 0.16f, w * 0.50f, h * 0.16f)
                cubicTo(w * 0.60f, h * 0.16f, w * 0.70f, h * 0.24f, w * 0.70f, h * 0.44f)
                lineTo(w * 0.70f, h * 0.80f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(tint, Offset(w * 0.22f, h * 0.80f), Offset(w * 0.78f, h * 0.80f), stroke, StrokeCap.Round)
        drawPath(
            Path().apply {
                moveTo(w * 0.42f, h * 0.80f)
                quadraticBezierTo(w * 0.50f, h * 0.92f, w * 0.58f, h * 0.80f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun GlobeGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawCircle(tint, radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(stroke))
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.36f, h * 0.16f),
            size = Size(w * 0.28f, h * 0.68f),
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(tint, Offset(w * 0.16f, h * 0.5f), Offset(w * 0.84f, h * 0.5f), stroke, StrokeCap.Round)
    }
}

@Composable
internal fun PhoneGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.29f, h * 0.13f),
            size = Size(w * 0.42f, h * 0.74f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.09f, w * 0.09f),
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(tint, Offset(w * 0.45f, h * 0.22f), Offset(w * 0.55f, h * 0.22f), stroke, StrokeCap.Round)
        drawCircle(tint, radius = w * 0.035f, center = Offset(w * 0.5f, h * 0.78f))
    }
}

@Composable
internal fun MailGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.15f, h * 0.26f),
            size = Size(w * 0.70f, h * 0.48f),
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.17f, h * 0.30f)
                lineTo(w * 0.50f, h * 0.56f)
                lineTo(w * 0.83f, h * 0.30f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun MusicGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        fun stem(x: Float, y1: Float, y2: Float) =
            drawLine(tint, Offset(w * x, h * y1), Offset(w * x, h * y2), stroke, StrokeCap.Round)
        stem(0.40f, 0.30f, 0.66f)
        stem(0.76f, 0.24f, 0.60f)
        drawPath(
            Path().apply {
                moveTo(w * 0.40f, h * 0.26f)
                lineTo(w * 0.76f, h * 0.20f)
                lineTo(w * 0.76f, h * 0.34f)
                lineTo(w * 0.40f, h * 0.40f)
                close()
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.31f, h * 0.70f), style = Stroke(stroke))
        drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.67f, h * 0.64f), style = Stroke(stroke))
    }
}

@Composable
internal fun CarGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.18f, h * 0.68f)
                lineTo(w * 0.24f, h * 0.50f)
                lineTo(w * 0.34f, h * 0.42f)
                lineTo(w * 0.66f, h * 0.42f)
                lineTo(w * 0.76f, h * 0.50f)
                lineTo(w * 0.82f, h * 0.68f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(tint, Offset(w * 0.5f, h * 0.42f), Offset(w * 0.5f, h * 0.54f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.14f, h * 0.78f), Offset(w * 0.23f, h * 0.78f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.42f, h * 0.78f), Offset(w * 0.58f, h * 0.78f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.77f, h * 0.78f), Offset(w * 0.86f, h * 0.78f), stroke, StrokeCap.Round)
        drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.32f, h * 0.74f), style = Stroke(stroke))
        drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.68f, h * 0.74f), style = Stroke(stroke))
    }
}

@Composable
internal fun GiftGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.23f, h * 0.46f),
            size = Size(w * 0.54f, h * 0.38f),
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(tint, Offset(w * 0.16f, h * 0.46f), Offset(w * 0.84f, h * 0.46f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.46f), Offset(w * 0.5f, h * 0.84f), stroke, StrokeCap.Round)
        drawPath(
            Path().apply {
                moveTo(w * 0.50f, h * 0.46f)
                quadraticBezierTo(w * 0.30f, h * 0.22f, w * 0.24f, h * 0.34f)
                quadraticBezierTo(w * 0.28f, h * 0.46f, w * 0.50f, h * 0.46f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.50f, h * 0.46f)
                quadraticBezierTo(w * 0.70f, h * 0.22f, w * 0.76f, h * 0.34f)
                quadraticBezierTo(w * 0.72f, h * 0.46f, w * 0.50f, h * 0.46f)
            },
            tint,
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun CameraGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.15f, h * 0.36f),
            size = Size(w * 0.70f, h * 0.44f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.07f, w * 0.07f),
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.40f, h * 0.27f),
            size = Size(w * 0.20f, h * 0.09f),
            style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.58f), style = Stroke(stroke))
        drawCircle(tint, radius = w * 0.03f, center = Offset(w * 0.5f, h * 0.58f))
    }
}

/** One of the pictures a category of one's own can wear. */
internal data class CategoryIconOption(
    val id: String,
    val label: String,
    val glyph: @Composable (Color, Modifier) -> Unit,
)

/** The category a group starts with, and the fallback for groups made before icons existed. */
internal const val DEFAULT_CATEGORY_ICON_ID = "folder"

internal val GenericCategoryIcons = listOf(
    CategoryIconOption("star", "ستاره") { tint, modifier -> StarGlyph(tint, modifier) },
    CategoryIconOption("heart", "قلب") { tint, modifier -> HeartGlyph(tint, modifier) },
    CategoryIconOption("home", "خانه") { tint, modifier -> HomeGlyph(tint, modifier) },
    CategoryIconOption("briefcase", "کیف") { tint, modifier -> BriefcaseGlyph(tint, modifier) },
    CategoryIconOption("people", "افراد") { tint, modifier -> PeopleGlyph(tint, modifier) },
    CategoryIconOption("tag", "برچسب") { tint, modifier -> TagGlyph(tint, modifier) },
    CategoryIconOption("folder", "پوشه") { tint, modifier -> FolderGlyph(tint, modifier) },
    CategoryIconOption("bag", "خرید") { tint, modifier -> BagGlyph(tint, modifier) },
    CategoryIconOption("bell", "زنگ") { tint, modifier -> BellGlyph(tint, modifier) },
    CategoryIconOption("globe", "دنیا") { tint, modifier -> GlobeGlyph(tint, modifier) },
    CategoryIconOption("phone", "تلفن") { tint, modifier -> PhoneGlyph(tint, modifier) },
    CategoryIconOption("mail", "نامه") { tint, modifier -> MailGlyph(tint, modifier) },
    CategoryIconOption("music", "موسیقی") { tint, modifier -> MusicGlyph(tint, modifier) },
    CategoryIconOption("car", "ماشین") { tint, modifier -> CarGlyph(tint, modifier) },
    CategoryIconOption("gift", "هدیه") { tint, modifier -> GiftGlyph(tint, modifier) },
    CategoryIconOption("camera", "دوربین") { tint, modifier -> CameraGlyph(tint, modifier) },
)

internal fun genericCategoryIcon(id: String?): CategoryIconOption =
    GenericCategoryIcons.firstOrNull { it.id == id } ?: GenericCategoryIcons.first { it.id == DEFAULT_CATEGORY_ICON_ID }

/** The glyph a tab wears: the default categories have their own, a group of one's own picked one. */
@Composable
internal fun tabGlyph(tab: InboxTab, groups: ConversationGroups, tint: Color, modifier: Modifier = Modifier) {
    when (tab) {
        InboxTab.Main -> InboxGlyph(tint, modifier)
        InboxTab.Chat -> ChatGlyph(tint, modifier)
        InboxTab.Bank -> BankGlyph(tint, modifier)
        InboxTab.Systems -> SystemsGlyph(tint, modifier)
        InboxTab.Archive -> ArchiveGlyph(tint, modifier)
        InboxTab.Spam -> SpamGlyph(tint, modifier)
        is InboxTab.Group -> genericCategoryIcon(groups.icons[tab.name]).glyph(tint, modifier)
    }
}
