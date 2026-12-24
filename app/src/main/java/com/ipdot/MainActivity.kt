package com.ipdot

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import kotlin.concurrent.thread
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {
    private lateinit var view: Screen

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        view = Screen(this)
        setContentView(view)
        IpWidget.watch(this)
    }

    override fun onResume() { super.onResume(); view.scan() }

    inner class Screen(c: Context) : View(c) {
        private var info = Ip.cached(c)
        private var busy = false
        private var start = 0L
        private var tapX = 0f
        private var tapY = 0f
        private var tapT = -9999L
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rain = List(70) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), .05f + Random.nextFloat() * .15f) }

        fun scan() {
            if (busy) return
            busy = true; start = SystemClock.uptimeMillis()
            thread {
                val ok = Ip.refresh(context)
                post {
                    busy = false; info = Ip.cached(context); start = SystemClock.uptimeMillis()
                    IpWidget.draw(context, if (ok) null else "НЕТ СЕТИ - НАЖМИ")
                    if (!ok) Toast.makeText(context, "Нет сети", Toast.LENGTH_SHORT).show()
                }
            }
        }

        override fun onDraw(c: Canvas) {
            val now = SystemClock.uptimeMillis()
            val w = width.toFloat(); val h = height.toFloat(); val u = w / 100
            c.drawColor(Color.BLACK)
            // точечный дождь с хвостами
            for (r in rain) for (k in 0..6) {
                p.color = 0xFF00FFC8.toInt(); p.alpha = 90 - k * 13
                c.drawCircle(r[0] * w, ((r[1] + now / 1000f * r[2]) % 1f) * h - k * u * 2, u * .35f, p)
            }
            // радар
            val cy = h * .24f
            val sweep = (now % 3000) / 3000f * 2 * PI.toFloat()
            for (ring in 1..4) for (k in 0 until ring * 20) {
                val a = k * 2 * PI.toFloat() / (ring * 20)
                val lag = (sweep - a + 2 * PI.toFloat()) % (2 * PI.toFloat())
                p.color = if (lag < 1f) 0xFF00FFC8.toInt() else 0xFFB04BFF.toInt()
                p.alpha = if (lag < 1f) (255 - lag * 180).toInt() else 60
                c.drawCircle(w / 2 + cos(a) * ring * u * 8, cy + sin(a) * ring * u * 8, u * .7f, p)
            }
            // волна от касания
            val age = now - tapT
            if (age < 800) for (k in 0 until 48) {
                val a = k * PI.toFloat() / 24
                p.color = Color.WHITE; p.alpha = (255 * (800 - age) / 800).toInt()
                c.drawCircle(tapX + cos(a) * age * u / 16, tapY + sin(a) * age * u / 16, u * .6f, p)
            }
            val shown = ((now - start) / 25).toInt()
            fun line(label: String, value: String, y: Float, size: Float, color: Int) {
                Dots.text(c, label, u * 6, y, u * .7f, w * .88f, 0xFF00FFC8.toInt())
                val v = if (busy) String(CharArray(12) { "0123456789#*+"[Random.nextInt(13)] })
                        else value.take(max(0, shown))
                v.chunked(24).forEachIndexed { n, s -> Dots.text(c, s, u * 6, y + u * 7 + n * size * 9, size, w * .9f, color) }
            }
            line(if (busy) "ПОИСК..." else "IP АДРЕС", info.ip, h * .48f, u * 1.3f, Color.WHITE)
            line("ГОРОД", info.city, h * .58f, u * 1.1f, 0xFFB04BFF.toInt())
            line("РЕГИОН / СТРАНА", "${info.region}, ${info.country}", h * .67f, u * .8f, Color.WHITE)
            line("ПРОВАЙДЕР", info.isp, h * .75f, u * .8f, Color.LTGRAY)
            line("ЧАСОВОЙ ПОЯС", info.tz, h * .83f, u * .8f, Color.LTGRAY)
            Dots.text(c, "НАЖАТЬ: ОБНОВИТЬ  ДЕРЖАТЬ: КОПИЯ", u * 6, h * .93f, u * .45f, w * .88f, Color.GRAY, false)
            Dots.text(c, "НАЖАТЬ ВВЕРХУ: ВИДЖЕТ", u * 6, h * .96f, u * .45f, w * .88f, Color.GRAY, false)
            postInvalidateDelayed(33)
        }

        private var down = 0L
        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.action == MotionEvent.ACTION_DOWN) down = e.eventTime
            if (e.action != MotionEvent.ACTION_UP) return true
            tapX = e.x; tapY = e.y; tapT = SystemClock.uptimeMillis()
            if (e.eventTime - down > 500) {
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("IP", info.ip))
                Toast.makeText(context, "IP скопирован", Toast.LENGTH_SHORT).show()
            } else if (e.y < height * .1f) {
                val m = AppWidgetManager.getInstance(context)
                if (m.isRequestPinAppWidgetSupported)
                    m.requestPinAppWidget(ComponentName(context, IpWidget::class.java), null, null)
                else Toast.makeText(context, "Добавьте виджет через меню рабочего стола", Toast.LENGTH_LONG).show()
            } else scan()
            performClick()
            return true
        }
    }
}
