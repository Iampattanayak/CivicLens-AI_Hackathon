package com.example.ui

import android.graphics.*

object ImageAssets {
    
    private val customBitmaps = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()

    fun registerCustomBitmap(key: String, bitmap: Bitmap) {
        customBitmaps[key] = bitmap
    }

    data class SimulatedImage(
        val name: String,
        val displayName: String,
        val category: String,
        val isResolved: Boolean,
        val colorHex: String
    )

    val PRESET_IMAGES = listOf(
        SimulatedImage("pothole_before", "Pothole (Before)", "Potholes", false, "#7F1D1D"),
        SimulatedImage("pothole_after", "Pothole (Resolved)", "Potholes", true, "#14532D"),
        
        SimulatedImage("leak_before", "Water Pipeline Leak (Before)", "Water & Sewage", false, "#1E3A8A"),
        SimulatedImage("leak_after", "Water Pipeline Leak (Resolved)", "Water & Sewage", true, "#065F46"),
        
        SimulatedImage("streetlight_before", "Streetlight Out (Before)", "Electrical", false, "#581C87"),
        SimulatedImage("streetlight_after", "Streetlight Replaced (Resolved)", "Electrical", true, "#14532D"),
        
        SimulatedImage("dumping_before", "Illegal Trash Dumping (Before)", "Waste Management", false, "#78350F"),
        SimulatedImage("dumping_after", "Sidewalk Cleared (Resolved)", "Waste Management", true, "#065F46")
    )

    /**
     * Generates a high-quality Bitmap with an ambient gradient, colored indicators,
     * and readable text that Gemini Vision can interpret.
     */
    fun generateSimulatedBitmap(imageKey: String): Bitmap {
        val custom = customBitmaps[imageKey]
        if (custom != null) {
            return custom
        }
        val preset = PRESET_IMAGES.find { it.name == imageKey } ?: PRESET_IMAGES.first()
        
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // 1. Draw solid background based on status (danger vs resolved)
        val bgPaint = Paint().apply {
            color = Color.parseColor(if (preset.isResolved) "#0F172A" else "#1E1E2E")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, 512f, 512f, bgPaint)
        
        // 2. Draw modern diagonal gradient card overlay
        val gradientPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 512f, 512f,
                Color.parseColor(preset.colorHex),
                Color.parseColor(if (preset.isResolved) "#10B981" else "#EF4444"),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(32f, 32f, 480f, 480f, 24f, 24f, gradientPaint)
        
        // 3. Draw a techy dark HUD circle in center
        val hudPaint = Paint().apply {
            color = Color.argb(160, 15, 23, 42)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(256f, 256f, 160f, hudPaint)
        
        // 4. Draw decorative crosshairs
        val linePaint = Paint().apply {
            color = Color.WHITE
            strokeWidth = 3f
            style = Paint.Style.STROKE
            isAntiAlias = true
            pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
        }
        canvas.drawCircle(256f, 256f, 120f, linePaint)
        
        // 5. Add visual text symbols for Gemini Vision analysis
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 34f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        
        val subPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 24f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        val brandingPaint = Paint().apply {
            color = Color.parseColor("#94A3B8")
            textSize = 18f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText("CIVICLENS AI SENSOR", 256f, 160f, brandingPaint)
        canvas.drawText(preset.displayName.uppercase(), 256f, 230f, titlePaint)
        
        if (preset.isResolved) {
            canvas.drawText("STATUS: RESOLVED", 256f, 290f, subPaint)
            canvas.drawText("REPAIR COMPLETED & VALIDATED", 256f, 330f, subPaint)
        } else {
            canvas.drawText("STATUS: ACTIVE HAZARD", 256f, 290f, subPaint)
            canvas.drawText("PENDING TRIAGE ANALYSIS", 256f, 330f, subPaint)
        }
        
        canvas.drawText("GPS REF: 37.7749N, -122.4194W", 256f, 390f, brandingPaint)
        
        return bitmap
    }
}
