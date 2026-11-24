package com.example.blossom

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.*
import java.util.concurrent.Executors
import android.content.Intent
import android.os.Build
import android.view.WindowInsets

abstract class BlossomActivity : Activity() {
    protected lateinit var body: LinearLayout
    protected val database by lazy { PeriodDatabase(this) }
    companion object { private val worker = Executors.newSingleThreadExecutor() }
    protected fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.decorView.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val bars=insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                view.setPadding(bars.left,bars.top,bars.right,bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,insets.systemWindowInsetRight,insets.systemWindowInsetBottom)
            }
            insets
        }
    }
    protected fun screen(title: String, back: Boolean = true) {
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.rgb(255,248,245)); isFillViewport = true }
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24),dp(20),dp(24),dp(32)) }
        scroll.addView(body); setContentView(scroll)
        if (back) button(getString(R.string.back)) { onBackPressed() }.apply {
            setTextColor(Color.rgb(128,55,88)); setBackgroundColor(Color.TRANSPARENT)
            gravity=android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
        }
        text(title, 32, true)
    }
    protected fun text(value: String, size: Int = 16, bold: Boolean = false): TextView = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(Color.rgb(66,39,53))
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setPadding(0,dp(8),0,dp(12)); body.addView(this)
    }
    protected fun button(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label; isAllCaps = false; textSize = 16f; minHeight = dp(52)
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply { setColor(Color.rgb(128,55,88)); cornerRadius = dp(18).toFloat() }
        body.addView(this, LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(8); bottomMargin=dp(8) })
        setOnClickListener { action() }
    }
    protected fun toast(message: Int) = Toast.makeText(this,message,Toast.LENGTH_SHORT).show()
    protected fun message(value:String) = Toast.makeText(this,value,Toast.LENGTH_SHORT).show()
    protected fun card(block: () -> Unit) {
        val parent=body
        val panel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(12),dp(16),dp(12))
            background=GradientDrawable().apply { setColor(Color.WHITE); cornerRadius=dp(20).toFloat(); setStroke(dp(1),Color.rgb(236,217,225)) }
        }
        parent.addView(panel,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(12); bottomMargin=dp(4) })
        body=panel; block(); body=parent
    }
    protected fun navigation() {
        val row=LinearLayout(this)
        listOf("Home" to MainActivity::class.java,"Calendar" to CalendarActivity::class.java,"Learn" to LearnActivity::class.java).forEach { (label,target) ->
            row.addView(Button(this).apply {
                text=label; isAllCaps=false; minHeight=dp(48); textSize=14f; setTextColor(Color.rgb(128,55,88))
                setOnClickListener {
                    if(this@BlossomActivity.javaClass!=target) startActivity(Intent(this@BlossomActivity,target).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                }
            },LinearLayout.LayoutParams(0,-2,1f))
        }
        body.addView(row,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(20) })
    }
    protected fun openEditor(date: java.time.LocalDate, logId:Long=-1) {
        startActivity(Intent(this,DailyLogActivity::class.java).putExtra("selected_date",date.toString()).putExtra("log_id",logId))
    }
    protected fun <T> io(work: () -> T, done: (Result<T>) -> Unit) {
        worker.execute {
            val result = runCatching(work)
            runOnUiThread { if (!isFinishing && !isDestroyed) done(result) }
        }
    }
    override fun onDestroy() {
        if (this::body.isInitialized) worker.execute { database.close() }
        super.onDestroy()
    }
}
