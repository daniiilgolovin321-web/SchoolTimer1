package ru.timer.school

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private val schedule = listOf(
        "1 урок" to ("08:30" to "09:05"), "2 урок" to ("09:15" to "09:50"),
        "3 урок" to ("10:05" to "10:40"), "4 урок" to ("10:55" to "11:30"),
        "5 урок" to ("11:45" to "12:20"), "6 урок" to ("12:25" to "13:00"),
        "7 урок" to ("13:05" to "13:40"), "8 урок" to ("13:45" to "14:20")
    )
    private lateinit var status: TextView
    private lateinit var countdown: TextView
    private lateinit var details: TextView
    private lateinit var scheduleContainer: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private val formatter = DateTimeFormatter.ofPattern("HH:mm")
    private val ticker = object : Runnable {
        override fun run() { updateTimer(); handler.postDelayed(this, 1000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(244, 246, 252)
        window.navigationBarColor = Color.rgb(244, 246, 252)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(26), dp(22), dp(28))
            setBackgroundColor(Color.rgb(244, 246, 252))
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = TextView(this).apply {
            text = "◷"; textSize = 30f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = rounded(Color.rgb(79, 91, 220), 16)
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(13), 0, 0, 0) }
        titles.addView(label("Таймер уроков", 21f, Color.rgb(25, 32, 61), true))
        titles.addView(label("Твоё расписание на сегодня", 13f, Color.rgb(125, 132, 155)))
        top.addView(logo); top.addView(titles); content.addView(top)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(22), dp(24), dp(22), dp(24))
            background = rounded(Color.rgb(34, 42, 91), 26)
        }
        val eyebrow = label("СЕЙЧАС", 12f, Color.rgb(184, 193, 255), true).apply { letterSpacing = 0.14f }
        status = label("Загружаем расписание…", 19f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(8))
        }
        countdown = label("--:--", 54f, Color.WHITE, true).apply { gravity = Gravity.CENTER }
        details = label("Осталось до звонка", 14f, Color.rgb(198, 204, 235)).apply { gravity = Gravity.CENTER }
        hero.addView(eyebrow); hero.addView(status); hero.addView(countdown); hero.addView(details)
        content.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(25) })

        content.addView(label("Расписание звонков", 18f, Color.rgb(30, 37, 67), true).apply {
            setPadding(0, dp(26), 0, dp(13))
        })
        scheduleContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(scheduleContainer)
        content.addView(label("Удачного учебного дня! ✨", 13f, Color.rgb(135, 141, 162)).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(22), 0, dp(8))
        })
        scroll.addView(content); setContentView(scroll); updateTimer()
    }

    override fun onResume() { super.onResume(); handler.removeCallbacks(ticker); handler.post(ticker) }
    override fun onPause() { handler.removeCallbacks(ticker); super.onPause() }

    private fun updateTimer() {
        val now = LocalTime.now()
        val currentIndex = schedule.indexOfFirst { (_, t) ->
            val start = LocalTime.parse(t.first, formatter)
            val end = LocalTime.parse(t.second, formatter)
            !now.isBefore(start) && now.isBefore(end)
        }
        val nextIndex = if (currentIndex >= 0) currentIndex else schedule.indexOfFirst { (_, t) ->
            now.isBefore(LocalTime.parse(t.first, formatter))
        }
        if (currentIndex >= 0) {
            val current = schedule[currentIndex]
            val end = LocalTime.parse(current.second.second, formatter)
            status.text = "Идёт ${current.first}"
            countdown.text = formatDuration(end.toSecondOfDay() - now.toSecondOfDay())
            details.text = "До конца урока осталось"
        } else if (nextIndex >= 0) {
            val next = schedule[nextIndex]
            val start = LocalTime.parse(next.second.first, formatter)
            status.text = "Перемена · скоро ${next.first}"
            countdown.text = formatDuration(start.toSecondOfDay() - now.toSecondOfDay())
            details.text = "До начала следующего урока"
        } else {
            status.text = "Уроки на сегодня закончились"
            countdown.text = "🎉"
            details.text = "Можно отдыхать!"
        }
        renderSchedule(currentIndex, nextIndex)
    }

    private fun renderSchedule(currentIndex: Int, nextIndex: Int) {
        scheduleContainer.removeAllViews()
        schedule.forEachIndexed { index, item ->
            val active = index == currentIndex
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = rounded(if (active) Color.rgb(231, 235, 255) else Color.WHITE, 18)
            }
            val left = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            left.addView(label(item.first, 15f, if (active) Color.rgb(66, 78, 195) else Color.rgb(42, 48, 73), true))
            left.addView(label(
                if (active) "Сейчас идёт" else if (index == nextIndex) "Следующий урок" else "Занятие",
                11f, if (active || index == nextIndex) Color.rgb(91, 103, 205) else Color.rgb(151, 156, 174)
            ).apply { setPadding(0, dp(3), 0, 0) })
            row.addView(left)
            row.addView(label("${item.second.first} – ${item.second.second}", 14f,
                if (active) Color.rgb(66, 78, 195) else Color.rgb(75, 82, 108), active))
            scheduleContainer.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
        }
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun formatDuration(totalSeconds: Int): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
        else "%02d:%02d".format(minutes, seconds)
    }
}
