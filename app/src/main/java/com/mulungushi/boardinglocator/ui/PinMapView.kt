package com.mulungushi.boardinglocator.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import com.mulungushi.boardinglocator.model.PropertyListing
import kotlin.math.abs
import kotlin.math.hypot

class PinMapView(context: Context) : View(context) {
    var listings: List<PropertyListing> = emptyList()
        set(value) {
            field = value
            invalidate()
        }

    var onListingSelected: ((PropertyListing) -> Unit)? = null

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(232, 242, 237) }
    private val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(179, 199, 190)
        strokeWidth = 4f
    }
    private val campusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 108, 92) }
    private val availablePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 122, 89) }
    private val unavailablePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(142, 150, 157) }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(33, 38, 45)
        textSize = 28f
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight = (width * 0.72f).toInt().coerceAtLeast(420)
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(bounds, 18f, 18f, backgroundPaint)

        drawRoutes(canvas)
        drawCampus(canvas)
        listings.forEach { drawListing(canvas, it) }
        canvas.drawText("Campus map preview - tap a pin", 28f, height - 30f, textPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        val selected = listings.minByOrNull {
            val point = pointFor(it)
            hypot((point.first - event.x).toDouble(), (point.second - event.y).toDouble())
        }
        selected?.let {
            val point = pointFor(it)
            if (abs(point.first - event.x) < 80 && abs(point.second - event.y) < 80) {
                onListingSelected?.invoke(it)
            }
        }
        return true
    }

    private fun drawRoutes(canvas: Canvas) {
        val yOne = height * 0.32f
        val yTwo = height * 0.62f
        canvas.drawLine(30f, yOne, width - 30f, yOne + 45f, routePaint)
        canvas.drawLine(width * 0.18f, 30f, width * 0.68f, height - 70f, routePaint)
        canvas.drawLine(20f, yTwo, width - 30f, yTwo - 20f, routePaint)
    }

    private fun drawCampus(canvas: Canvas) {
        val x = width * 0.54f
        val y = height * 0.46f
        canvas.drawCircle(x, y, 38f, campusPaint)
        canvas.drawText("UNI", x - 24f, y + 8f, labelPaint)
        canvas.drawText("University areas", x - 96f, y + 72f, textPaint)
    }

    private fun drawListing(canvas: Canvas, listing: PropertyListing) {
        val (x, y) = pointFor(listing)
        val paint = if (listing.available) availablePaint else unavailablePaint
        canvas.drawCircle(x, y, 28f, paint)
        canvas.drawCircle(x, y, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawText("K${listing.pricePerMonth}", x + 34f, y + 8f, textPaint)
    }

    private fun pointFor(listing: PropertyListing): Pair<Float, Float> {
        val latitudes = listings.map { it.latitude }
        val longitudes = listings.map { it.longitude }
        val minLat = latitudes.minOrNull()?.let { it - 0.01 } ?: -15.45
        val maxLat = latitudes.maxOrNull()?.let { it + 0.01 } ?: -12.78
        val minLng = longitudes.minOrNull()?.let { it - 0.01 } ?: 28.20
        val maxLng = longitudes.maxOrNull()?.let { it + 0.01 } ?: 28.48
        val normalizedLng = ((listing.longitude - minLng) / (maxLng - minLng)).coerceIn(0.05, 0.95)
        val normalizedLat = ((listing.latitude - minLat) / (maxLat - minLat)).coerceIn(0.05, 0.95)
        val x = (normalizedLng * width).toFloat()
        val y = ((1.0 - normalizedLat) * height).toFloat()
        return x to y
    }
}
