package com.example.blossom

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

class FlowerView @JvmOverloads constructor(context: Context, private val completed: Int = 0) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx=width/2f; val cy=height*.43f; val r=height*.16f
        paint.color=Color.rgb(84,111,85); paint.strokeWidth=height*.025f
        canvas.drawLine(cx,cy,cx,height*.94f,paint)
        canvas.drawOval(cx, height*.68f, cx+r, height*.83f,paint)
        paint.color=Color.rgb(227,165,188)
        repeat(8) { i ->
            paint.color=if(i<completed) Color.rgb(194,108,149) else Color.rgb(243,226,234)
            val angle=Math.PI*i/4
            canvas.drawCircle(cx+cos(angle).toFloat()*r,cy+sin(angle).toFloat()*r,r*.84f,paint)
        }
        paint.color=Color.rgb(248,211,133); canvas.drawCircle(cx,cy,r*.65f,paint)
    }
}
