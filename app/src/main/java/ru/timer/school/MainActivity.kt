package ru.timer.school

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.text.InputType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private val schedule = mutableListOf(
        "1 урок" to ("08:30" to "09:05"), "2 урок" to ("09:15" to "09:50"),
        "3 урок" to ("10:05" to "10:40"), "4 урок" to ("10:55" to "11:30"),
        "5 урок" to ("11:45" to "12:20"), "6 урок" to ("12:25" to "13:00"),
        "7 урок" to ("13:05" to "13:40"), "8 урок" to ("13:45" to "14:20")
    )
    private val days = linkedMapOf(
        DayOfWeek.MONDAY to ("Понедельник" to mutableListOf("Разговоры о важном", "Литература", "Химия", "Биология", "География", "Информатика", "Обществознание")),
        DayOfWeek.TUESDAY to ("Вторник" to mutableListOf("Геометрия", "Физика", "Физика", "Физическая культура", "Английский язык", "Литература")),
        DayOfWeek.WEDNESDAY to ("Среда" to mutableListOf("Алгебра", "История", "География", "Труд", "Русский язык", "Русский язык", "Вероятность и статистика")),
        DayOfWeek.THURSDAY to ("Четверг" to mutableListOf("ОБЗР", "Английский язык", "Английский язык", "Алгебра", "Алгебра", "Биология", "Литература", "Россия — мои горизонты")),
        DayOfWeek.FRIDAY to ("Пятница" to mutableListOf("Русский язык", "История", "Химия", "Геометрия", "Физическая культура", "Физика"))
    )
    private lateinit var status: TextView
    private lateinit var countdown: TextView
    private lateinit var details: TextView
    private lateinit var bellContainer: LinearLayout
    private lateinit var bellHeader: LinearLayout
    private lateinit var bellArrow: TextView
    private lateinit var lessonsContainer: LinearLayout
    private lateinit var dayTabs: LinearLayout
    private var bellsExpanded = false
    private var selectedDay = LocalDate.now().dayOfWeek.takeIf { days.containsKey(it) } ?: DayOfWeek.MONDAY
    private val handler = Handler(Looper.getMainLooper())
    private val formatter = DateTimeFormatter.ofPattern("HH:mm")
    private val ticker = object : Runnable {
        override fun run() { updateTimer(); handler.postDelayed(this, 1000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(238, 241, 255)
        window.navigationBarColor = Color.rgb(238, 241, 255)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(30))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(235, 239, 255), Color.rgb(248, 246, 255), Color.rgb(239, 246, 255)))
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = TextView(this).apply {
            text = "◷"; textSize = 30f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = rounded(Color.rgb(91, 83, 220), 17)
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(13), 0, 0, 0) }
        titles.addView(label("Таймер уроков", 22f, Color.rgb(27, 34, 69), true))
        titles.addView(label("Твой школьный помощник", 13f, Color.rgb(119, 126, 158)))
        top.addView(logo); top.addView(titles); content.addView(top)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(22), dp(24), dp(22), dp(24))
            background = rounded(Color.rgb(39, 45, 105), 27)
        }
        hero.addView(label("СЕЙЧАС", 12f, Color.rgb(190, 197, 255), true).apply { letterSpacing = 0.14f })
        status = label("Загружаем расписание…", 19f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(8))
        }
        countdown = label("--:--", 54f, Color.WHITE, true).apply { gravity = Gravity.CENTER }
        details = label("Осталось до звонка", 14f, Color.rgb(205, 210, 240)).apply { gravity = Gravity.CENTER }
        hero.addView(status); hero.addView(countdown); hero.addView(details)
        content.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })

        bellHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(17), dp(17), dp(17), dp(17)); background = rounded(Color.WHITE, 18)
            isClickable = true; isFocusable = true
            setOnClickListener { bellsExpanded = !bellsExpanded; renderBellSchedule() }
        }
        val bellTitle = label("🔔  Расписание звонков", 17f, Color.rgb(37, 43, 78), true)
        bellHeader.addView(bellTitle, LinearLayout.LayoutParams(0, -2, 1f))
        bellArrow = label("⌄", 25f, Color.rgb(91, 83, 220), true)
        bellHeader.addView(bellArrow)
        content.addView(bellHeader, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(20) })
        bellContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        content.addView(bellContainer)

        content.addView(label("Расписание уроков", 19f, Color.rgb(31, 38, 76), true).apply {
            setPadding(0, dp(25), 0, dp(12))
        })
        dayTabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        content.addView(dayTabs)
        lessonsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(lessonsContainer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        content.addView(label("Удачного учебного дня! ✨", 13f, Color.rgb(129, 135, 164)).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(24), 0, dp(8))
        })

        scroll.addView(content); setContentView(scroll)
        loadSavedSchedule(); renderBellSchedule(); renderDayTabs(); renderLessons(); updateTimer()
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
    }

    private fun renderBellSchedule() {
        bellContainer.removeAllViews()
        bellContainer.visibility = if (bellsExpanded) View.VISIBLE else View.GONE
        bellArrow.text = if (bellsExpanded) "⌃" else "⌄"
        if (!bellsExpanded) return
        schedule.forEachIndexed { index, item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(13), dp(16), dp(13))
                background = rounded(Color.WHITE, 15)
            }
            row.addView(label(item.first, 14f, Color.rgb(48, 54, 91), true),
                LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(label("${item.second.first} – ${item.second.second}", 14f, Color.rgb(91, 83, 190), true), LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(label("✎", 20f, Color.rgb(91, 83, 220), true))
            row.isClickable = true; row.isFocusable = true
            row.setOnClickListener { editBell(index) }
            bellContainer.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
        }
    }

    private fun renderDayTabs() {
        dayTabs.removeAllViews()
        val short = mapOf(DayOfWeek.MONDAY to "ПН", DayOfWeek.TUESDAY to "ВТ",
            DayOfWeek.WEDNESDAY to "СР", DayOfWeek.THURSDAY to "ЧТ", DayOfWeek.FRIDAY to "ПТ")
        days.forEach { (day, _) ->
            val selected = day == selectedDay
            val tab = TextView(this).apply {
                text = short[day]; textSize = 12f; gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (selected) Color.WHITE else Color.rgb(82, 88, 125))
                background = rounded(if (selected) Color.rgb(91, 83, 220) else Color.WHITE, 13)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                isClickable = true; isFocusable = true
                setOnClickListener { selectedDay = day; renderDayTabs(); renderLessons() }
            }
            dayTabs.addView(tab, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                marginEnd = dp(5); marginStart = dp(2)
            })
        }
    }

    private fun renderLessons() {
        lessonsContainer.removeAllViews()
        val (dayName, subjects) = days[selectedDay] ?: return
        lessonsContainer.addView(label(dayName, 15f, Color.rgb(105, 111, 150), true).apply {
            setPadding(dp(3), dp(3), 0, dp(8))
        })
        subjects.forEachIndexed { index, subject ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(15), dp(14), dp(15), dp(14))
                background = rounded(Color.WHITE, 16)
            }
            val number = TextView(this).apply {
                text = (index + 1).toString(); textSize = 14f; gravity = Gravity.CENTER
                setTextColor(Color.rgb(91, 83, 205)); setTypeface(typeface, Typeface.BOLD)
                background = rounded(Color.rgb(239, 239, 255), 11)
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
            }
            row.addView(number)
            row.addView(label(subject, 14f, Color.rgb(43, 49, 82), true).apply {
                setPadding(dp(13), 0, 0, 0)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(label("✎", 20f, Color.rgb(91, 83, 220), true))
            row.isClickable = true; row.isFocusable = true
            row.setOnClickListener { editSubject(index) }
            lessonsContainer.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
    }


    private fun loadSavedSchedule() {
        val prefs = getSharedPreferences("user_schedule", MODE_PRIVATE)
        schedule.indices.forEach { i ->
            val start = prefs.getString("bell_${i}_start", null)
            val end = prefs.getString("bell_${i}_end", null)
            if (start != null && end != null) schedule[i] = schedule[i].first to (start to end)
        }
        days.forEach { (day, pair) ->
            pair.second.indices.forEach { i ->
                prefs.getString("subject_${day.value}_$i", null)?.let { pair.second[i] = it }
            }
        }
    }

    private fun editSubject(index: Int) {
        val subjects = days[selectedDay]?.second ?: return
        val field = EditText(this).apply {
            setText(subjects[index]); textSize = 16f
            setPadding(dp(16), dp(12), dp(16), dp(12))
            hint = "Название предмета"
        }
        AlertDialog.Builder(this).setTitle("Урок ${index + 1}")
            .setMessage("Измени название предмета").setView(field)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val value = field.text.toString().trim()
                if (value.isNotEmpty()) {
                    subjects[index] = value
                    getSharedPreferences("user_schedule", MODE_PRIVATE).edit()
                        .putString("subject_${selectedDay.value}_$index", value).apply()
                    renderLessons()
                }
            }.show()
    }

    private fun editBell(index: Int) {
        val current = schedule[index]
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(8), dp(22), 0) }
        val startField = EditText(this).apply {
            hint = "Начало, например 08:30"; setText(current.second.first)
            inputType = InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_TIME
        }
        val endField = EditText(this).apply {
            hint = "Конец, например 09:05"; setText(current.second.second)
            inputType = InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_TIME
        }
        panel.addView(label("Начало урока", 13f, Color.DKGRAY)); panel.addView(startField)
        panel.addView(label("Конец урока", 13f, Color.DKGRAY)); panel.addView(endField)
        AlertDialog.Builder(this).setTitle("Изменить время · ${current.first}").setView(panel)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val start = startField.text.toString().trim()
                val end = endField.text.toString().trim()
                try {
                    val a = LocalTime.parse(start, formatter)
                    val b = LocalTime.parse(end, formatter)
                    if (b.isAfter(a)) {
                        schedule[index] = current.first to (start to end)
                        getSharedPreferences("user_schedule", MODE_PRIVATE).edit()
                            .putString("bell_${index}_start", start).putString("bell_${index}_end", end).apply()
                        renderBellSchedule(); updateTimer()
                    } else android.widget.Toast.makeText(this, "Конец должен быть позже начала", android.widget.Toast.LENGTH_LONG).show()
                } catch (_: Exception) {
                    android.widget.Toast.makeText(this, "Введи время в формате ЧЧ:ММ", android.widget.Toast.LENGTH_LONG).show()
                }
            }.show()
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
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
        else "%02d:%02d".format(minutes, seconds)
    }
}
