package ru.timer.school

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private val schedule = listOf(
        "1 урок" to ("08:30" to "09:05"),
        "2 урок" to ("09:15" to "09:50"),
        "3 урок" to ("10:05" to "10:40"),
        "4 урок" to ("10:55" to "11:30"),
        "5 урок" to ("11:45" to "12:20"),
        "6 урок" to ("12:25" to "13:00"),
        "7 урок" to ("13:05" to "13:40"),
        "8 урок" to ("13:45" to "14:20")
    )
    private lateinit var status: TextView
    private lateinit var countdown: TextView
    private lateinit var details: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val formatter = DateTimeFormatter.ofPattern("HH:mm")

    private val ticker = object : Runnable {
        override fun run() {
            updateTimer()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(20, 32, 58)
        window.navigationBarColor = Color.rgb(20, 32, 58)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 36, 24, 24)
            setBackgroundColor(Color.rgb(245, 247, 252))
        }

        val heading = TextView(this).apply {
            text = "ТАЙМЕР УРОКОВ"
            textSize = 23f
            setTextColor(Color.rgb(20, 32, 58))
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            textSize = 20f
            setTextColor(Color.rgb(45, 65, 100))
            gravity = Gravity.CENTER
            setPadding(0, 34, 0, 12)
        }
        countdown = TextView(this).apply {
            textSize = 48f
            setTextColor(Color.rgb(25, 105, 190))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 8)
        }
        details = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 28)
        }
        val scheduleTitle = TextView(this).apply {
            text = "РАСПИСАНИЕ ЗВОНКОВ"
            textSize = 16f
            setTextColor(Color.rgb(20, 32, 58))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 12)
        }
        val scheduleText = TextView(this).apply {
            text = schedule.joinToString("\n") { (name, times) ->
                "$name     ${times.first} — ${times.second}"
            }
            textSize = 16f
            setTextColor(Color.rgb(55, 65, 80))
            setLineSpacing(8f, 1f)
            gravity = Gravity.CENTER
        }

        root.addView(heading)
        root.addView(status)
        root.addView(countdown)
        root.addView(details)
        root.addView(scheduleTitle)
        root.addView(scheduleText)
        setContentView(root)
        updateTimer()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    private fun updateTimer() {
        val now = LocalTime.now()
        val current = schedule.firstOrNull { (_, times) ->
            val start = LocalTime.parse(times.first, formatter)
            val end = LocalTime.parse(times.second, formatter)
            !now.isBefore(start) && now.isBefore(end)
        }

        if (current != null) {
            val end = LocalTime.parse(current.second.second, formatter)
            val seconds = end.toSecondOfDay() - now.toSecondOfDay()
            status.text = "Сейчас идёт ${current.first}"
            countdown.text = formatDuration(seconds)
            details.text = "До конца урока осталось"
            return
        }

        val next = schedule.firstOrNull { (_, times) ->
            now.isBefore(LocalTime.parse(times.first, formatter))
        }
        if (next != null) {
            val start = LocalTime.parse(next.second.first, formatter)
            val seconds = start.toSecondOfDay() - now.toSecondOfDay()
            status.text = "Перемена · следующий — ${next.first}"
            countdown.text = formatDuration(seconds)
            details.text = "До начала следующего урока"
        } else {
            status.text = "Уроки на сегодня закончились"
            countdown.text = "🎉"
            details.text = "Хорошего отдыха!"
        }
    }

    private fun formatDuration(totalSeconds: Int): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
        else "%02d:%02d".format(minutes, seconds)
    }
}
