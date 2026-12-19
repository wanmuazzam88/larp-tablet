package com.larp.tablet.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.larp.tablet.data.MentalEntry

object WidgetChartRenderer {

    fun renderConsistencyArea(values: List<Int>, widthPx: Int = 520, heightPx: Int = 128): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val padL = 16f
        val padR = 16f
        val padT = 14f
        val padB = 14f
        val plotW = (widthPx - padL - padR).coerceAtLeast(1f)
        val plotH = (heightPx - padT - padB).coerceAtLeast(1f)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x16FFFFFF
            strokeWidth = 1.5f
        }
        listOf(0f, 0.5f, 1f).forEach { r ->
            val y = padT + plotH * (1f - r)
            canvas.drawLine(padL, y, widthPx - padR, y, gridPaint)
        }

        if (values.size < 2) return bmp

        val pts = values.mapIndexed { i, v ->
            val x = padL + (i / (values.size - 1).toFloat()) * plotW
            val y = padT + plotH * (1f - (v / 100f).coerceIn(0f, 1f))
            x to y
        }

        val linePath = Path().apply {
            pts.forEachIndexed { idx, (x, y) -> if (idx == 0) moveTo(x, y) else lineTo(x, y) }
        }
        val areaPath = Path(linePath).apply {
            lineTo(pts.last().first, padT + plotH)
            lineTo(pts.first().first, padT + plotH)
            close()
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f, padT, 0f, padT + plotH,
                0x4AC9A96E, 0x00C9A96E,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(areaPath, fillPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFFC9A96E.toInt()
            strokeWidth = 3.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(linePath, linePaint)

        val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0E0E11.toInt() }
        val dotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFFD6B981.toInt()
            strokeWidth = 2.6f
        }
        pts.forEach { (x, y) ->
            canvas.drawCircle(x, y, 5f, dotFill)
            canvas.drawCircle(x, y, 5f, dotStroke)
        }

        return bmp
    }

    fun renderMentalLines(entries: List<MentalEntry>, widthPx: Int = 520, heightPx: Int = 112): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val pad = 14f
        val plotW = (widthPx - pad * 2).coerceAtLeast(1f)
        val plotH = (heightPx - pad * 2).coerceAtLeast(1f)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x16FFFFFF
            strokeWidth = 1.5f
        }
        listOf(0f, 0.5f, 1f).forEach { r ->
            val y = pad + plotH * (1f - r)
            canvas.drawLine(pad, y, widthPx - pad, y, gridPaint)
        }

        if (entries.size < 2) return bmp

        val moodPts = entries.mapIndexed { i, e ->
            val x = pad + (i / (entries.size - 1).toFloat()) * plotW
            val y = pad + plotH * (1f - ((e.mood - 1) / 9f).coerceIn(0f, 1f))
            x to y
        }
        val drivePts = entries.mapIndexed { i, e ->
            val x = pad + (i / (entries.size - 1).toFloat()) * plotW
            val y = pad + plotH * (1f - ((e.drive - 1) / 9f).coerceIn(0f, 1f))
            x to y
        }

        val drivePath = Path().apply {
            drivePts.forEachIndexed { idx, (x, y) -> if (idx == 0) moveTo(x, y) else lineTo(x, y) }
        }
        val moodPath = Path().apply {
            moodPts.forEachIndexed { idx, (x, y) -> if (idx == 0) moveTo(x, y) else lineTo(x, y) }
        }

        val drivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFFA3AAB5.toInt()
            strokeWidth = 2.8f
            pathEffect = DashPathEffect(floatArrayOf(9f, 8f), 0f)
        }
        val moodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFFC9A96E.toInt()
            strokeWidth = 3.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        canvas.drawPath(drivePath, drivePaint)
        canvas.drawPath(moodPath, moodPaint)

        val goldDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD6B981.toInt() }
        val platDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFA3AAB5.toInt() }
        moodPts.forEach { (x, y) -> canvas.drawCircle(x, y, 4.5f, goldDot) }
        drivePts.forEach { (x, y) -> canvas.drawCircle(x, y, 4f, platDot) }

        return bmp
    }
}
