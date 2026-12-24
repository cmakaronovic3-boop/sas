package com.ipdot

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.widget.RemoteViews
import kotlin.concurrent.thread

class IpWidget : AppWidgetProvider() {
    companion object {
        const val NET = "com.ipdot.NET"
        const val TAP = "com.ipdot.TAP"

        private fun pending(c: Context, a: String, flag: Int) = PendingIntent.getBroadcast(
            c, a.hashCode(), Intent(c, IpWidget::class.java).setAction(a),
            flag or PendingIntent.FLAG_UPDATE_CURRENT)

        // Система разбудит виджет при смене сети, даже если приложение закрыто
        fun watch(c: Context) {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build()
            val flag = if (android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val cm = c.getSystemService(ConnectivityManager::class.java)
            try { cm.registerNetworkCallback(req, pending(c, NET, flag)) } catch (_: Exception) {}
        }

        fun draw(c: Context, status: String? = null) {
            val i = Ip.cached(c)
            val b = Bitmap.createBitmap(720, 330, Bitmap.Config.ARGB_8888)
            val cv = Canvas(b)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = Color.BLACK
            cv.drawRoundRect(0f, 0f, 720f, 330f, 48f, 48f, p)
            p.color = 0xFF17332D.toInt()
            for (x in 20..700 step 20) for (y in 20..310 step 20) cv.drawCircle(x.toFloat(), y.toFloat(), 1.5f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.strokeCap = Paint.Cap.ROUND
            p.pathEffect = DashPathEffect(floatArrayOf(1f, 14f), 0f)
            p.shader = LinearGradient(0f, 0f, 720f, 330f, 0xFF00FFC8.toInt(), 0xFFB04BFF.toInt(), Shader.TileMode.CLAMP)
            cv.drawRoundRect(8f, 8f, 712f, 322f, 40f, 40f, p)
            Dots.text(cv, status ?: "МОЙ IP  ${i.time}", 36f, 34f, 4f, 640f, 0xFF00FFC8.toInt())
            val parts = if (i.ip.length > 20) i.ip.chunked(20) else listOf(i.ip)
            parts.forEachIndexed { n, s -> Dots.text(cv, s, 36f, 84f + n * 46, 9f, 650f, Color.WHITE) }
            Dots.text(cv, "${i.city}, ${i.country}", 36f, 182f, 6f, 650f, 0xFFB04BFF.toInt())
            Dots.text(cv, i.region, 36f, 236f, 4f, 650f, Color.LTGRAY)
            Dots.text(cv, i.isp, 36f, 280f, 3.5f, 650f, Color.GRAY, false)
            val v = RemoteViews(c.packageName, R.layout.widget)
            v.setImageViewBitmap(R.id.img, b)
            v.setOnClickPendingIntent(R.id.img, pending(c, TAP, PendingIntent.FLAG_IMMUTABLE))
            AppWidgetManager.getInstance(c).updateAppWidget(ComponentName(c, IpWidget::class.java), v)
        }
    }

    override fun onReceive(c: Context, intent: Intent) {
        super.onReceive(c, intent)
        val ids = AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, IpWidget::class.java))
        if (ids.isEmpty()) return
        val a = intent.action
        // NET не регистрирует заново, иначе получится цикл
        if (a != NET) watch(c)
        draw(c, "ПОИСК...")
        val res = goAsync()
        thread {
            try {
                val ok = Ip.refresh(c)
                draw(c, if (ok) null else "НЕТ СЕТИ - НАЖМИ")
            } finally { res.finish() }
        }
    }
}
