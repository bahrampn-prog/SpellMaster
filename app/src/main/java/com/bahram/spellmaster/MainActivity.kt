package com.bahram.spellmaster

import android.app.Activity
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import android.text.InputType
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class Word(val spelling: String, val meaning: String, val level: Int)

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private val prefs by lazy { getSharedPreferences("spell_master", MODE_PRIVATE) }
    private val words = listOf(
        Word("apple", "سیب", 1), Word("book", "کتاب", 1), Word("water", "آب", 1),
        Word("friend", "دوست", 1), Word("school", "مدرسه", 1), Word("window", "پنجره", 1),
        Word("beautiful", "زیبا", 1), Word("because", "زیرا / چون", 1), Word("family", "خانواده", 1),
        Word("morning", "صبح", 1), Word("answer", "پاسخ", 2), Word("different", "متفاوت", 2),
        Word("important", "مهم", 2), Word("environment", "محیط زیست", 2), Word("knowledge", "دانش", 2),
        Word("necessary", "ضروری", 2), Word("February", "فوریه", 2), Word("business", "کسب‌وکار", 2),
        Word("language", "زبان", 2), Word("remember", "به خاطر سپردن", 2), Word("accommodation", "محل اقامت", 3),
        Word("conscience", "وجدان", 3), Word("entrepreneur", "کارآفرین", 3), Word("miscellaneous", "متفرقه", 3),
        Word("pronunciation", "تلفظ", 3), Word("rhythm", "ریتم / آهنگ", 3), Word("bureaucracy", "دیوان‌سالاری", 3),
        Word("perseverance", "پشتکار", 3), Word("embarrassment", "خجالت", 3), Word("indispensable", "ضروری و حیاتی", 3)
    )
    private var current: Word? = null
    private var questionCount = 0
    private var correctCount = 0
    private var streak = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        showHome()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale.US)
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
            tts.setSpeechRate(0.82f)
        }
    }

    private fun base(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            setBackgroundColor(Color.rgb(245, 247, 251))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
    }

    private fun showHome() {
        val root = base()
        root.addView(label("Spell Master", 30, "#172554", true))
        root.addView(label("استاد املای انگلیسی", 17, "#475569"))
        root.addView(space(22))
        val total = prefs.getInt("total", 0)
        val best = prefs.getInt("best", 0)
        val daily = prefs.getInt(todayKey(), 0)
        root.addView(card("امروز $daily پاسخ درست     |     رکورد $best از ۱۰"))
        root.addView(space(16))
        root.addView(action("شروع تمرین روزانه", "#3867D6") { startQuiz(10, null) })
        root.addView(space(10))
        root.addView(action("تمرین کلمات اشتباه", "#0F766E") { startMistakes() })
        root.addView(space(10))
        root.addView(action("انتخاب سطح", "#475569") { showLevels() })
        root.addView(space(10))
        root.addView(action("آمار و پیشرفت", "#7C3AED") { showStats() })
        root.addView(space(22))
        root.addView(label("روش کار", 18, "#172554", true))
        root.addView(label("به تلفظ آمریکایی کلمه گوش بده، املای انگلیسی را بنویس و معنی فارسی و نتیجه را ببین.", 15, "#475569"))
        setContentView(root)
    }

    private fun showLevels() {
        val root = base()
        root.addView(label("انتخاب سطح", 26, "#172554", true))
        listOf("مبتدی" to 1, "متوسط" to 2, "پیشرفته" to 3).forEach { (name, level) ->
            root.addView(space(12)); root.addView(action(name, "#3867D6") { startQuiz(10, level) })
        }
        root.addView(space(20)); root.addView(action("بازگشت", "#64748B") { showHome() })
        setContentView(root)
    }

    private fun startQuiz(count: Int, level: Int?) {
        val pool = words.filter { level == null || it.level == level }.shuffled().take(count)
        if (pool.isEmpty()) { showHome(); return }
        questionCount = 0; correctCount = 0
        ask(pool, 0)
    }

    private fun ask(pool: List<Word>, index: Int) {
        if (index >= pool.size) { finishQuiz(); return }
        current = pool[index]
        val word = current!!
        val root = base()
        root.addView(label("تمرین ${index + 1} از ${pool.size}", 16, "#64748B"))
        root.addView(space(18))
        root.addView(label("به کلمه گوش کن و املای آن را بنویس", 21, "#172554", true))
        root.addView(space(22))
        root.addView(action("🔊 پخش تلفظ آمریکایی", "#3867D6") { speak(word.spelling) })
        root.addView(space(20))
        root.addView(label("املای انگلیسی:", 15, "#475569"))
        val input = EditText(this).apply {
            textDirection = View.TEXT_DIRECTION_LTR
            gravity = Gravity.CENTER
            textSize = 22f
            hint = "Type the word"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine(true)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(Color.WHITE)
        }
        root.addView(input, LinearLayout.LayoutParams(-1, dp(58)))
        root.addView(space(14))
        val feedback = label("", 17, "#334155", true)
        root.addView(feedback)
        root.addView(space(10))
        root.addView(action("بررسی پاسخ", "#0F766E") {
            val typed = input.text.toString().trim()
            if (typed.isBlank()) { feedback.text = "لطفاً پاسخ را بنویس."; return@action }
            questionCount++
            val ok = typed.equals(word.spelling, ignoreCase = true)
            if (ok) {
                correctCount++
                saveCorrect()
                removeMistake(word.spelling)
                feedback.text = "آفرین! درست نوشتی. معنی: ${word.meaning}"
            } else {
                addMistake(word.spelling)
                feedback.text = "املای درست: ${word.spelling}\nمعنی: ${word.meaning}"
            }
            input.isEnabled = false
            (root.getChildAt(root.childCount - 1) as Button).text = "کلمه بعدی"
            (root.getChildAt(root.childCount - 1) as Button).setOnClickListener { ask(pool, index + 1) }
            hideKeyboard(input)
        })
        setContentView(root)
        speak(word.spelling)
    }

    private fun finishQuiz() {
        val best = maxOf(prefs.getInt("best", 0), correctCount)
        prefs.edit().putInt("best", best).putInt("total", prefs.getInt("total", 0) + correctCount).apply()
        val root = base()
        root.addView(label("تمرین تمام شد!", 28, "#172554", true))
        root.addView(space(20))
        root.addView(label("امتیاز این دور: $correctCount از ۱۰", 22, "#0F766E", true))
        root.addView(label("بهترین رکورد: $best", 18, "#475569"))
        root.addView(space(20)); root.addView(action("تمرین دوباره", "#3867D6") { startQuiz(10, null) })
        root.addView(space(10)); root.addView(action("صفحه اصلی", "#64748B") { showHome() })
        setContentView(root)
    }

    private fun startMistakes() {
        val arr = JSONArray(prefs.getString("mistakes", "[]"))
        val list = mutableListOf<Word>()
        for (i in 0 until arr.length()) words.find { it.spelling == arr.optString(i) }?.let { list.add(it) }
        if (list.isEmpty()) {
            val root = base(); root.addView(label("فعلاً کلمه اشتباهی ثبت نشده است.", 20, "#172554", true)); root.addView(space(18)); root.addView(action("بازگشت", "#3867D6") { showHome() }); setContentView(root)
        } else ask(list.shuffled(), 0)
    }

    private fun showStats() {
        val root = base()
        root.addView(label("آمار و پیشرفت", 26, "#172554", true))
        root.addView(space(18))
        root.addView(card("مجموع پاسخ‌های درست: ${prefs.getInt("total", 0)}"))
        root.addView(space(10)); root.addView(card("بهترین رکورد یک دور: ${prefs.getInt("best", 0)} از ۱۰"))
        root.addView(space(10)); root.addView(card("پاسخ درست امروز: ${prefs.getInt(todayKey(), 0)}"))
        root.addView(space(10)); root.addView(card("کلمات نیازمند مرور: ${JSONArray(prefs.getString("mistakes", "[]")).length()}"))
        root.addView(space(22)); root.addView(action("بازگشت", "#3867D6") { showHome() })
        setContentView(root)
    }

    private fun speak(text: String) {
        if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "spell_${System.currentTimeMillis()}")
        else Toast.makeText(this, "صدای انگلیسی در گوشی آماده نیست؛ موتور گفتار انگلیسی را نصب کنید.", Toast.LENGTH_LONG).show()
    }

    private fun saveCorrect() { prefs.edit().putInt(todayKey(), prefs.getInt(todayKey(), 0) + 1).apply() }
    private fun todayKey() = "day_" + SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    private fun addMistake(w: String) {
        val a = JSONArray(prefs.getString("mistakes", "[]")); if ((0 until a.length()).none { a.optString(it) == w }) a.put(w)
        prefs.edit().putString("mistakes", a.toString()).apply()
    }
    private fun removeMistake(w: String) {
        val old = JSONArray(prefs.getString("mistakes", "[]")); val next = JSONArray()
        for (i in 0 until old.length()) if (old.optString(i) != w) next.put(old.optString(i))
        prefs.edit().putString("mistakes", next.toString()).apply()
    }
    private fun label(text: String, size: Int, color: String, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(Color.parseColor(color)); if (bold) setTypeface(null, 1)
        gravity = Gravity.RIGHT; setPadding(0, dp(5), 0, dp(5))
    }
    private fun card(text: String) = TextView(this).apply {
        this.text = text; textSize = 16f; setTextColor(Color.parseColor("#1E293B")); gravity = Gravity.CENTER
        setPadding(dp(14), dp(18), dp(14), dp(18)); setBackgroundColor(Color.WHITE)
    }
    private fun action(text: String, color: String, onClick: () -> Unit) = Button(this).apply {
        this.text = text; isAllCaps = false; textSize = 16f; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor(color)); setOnClickListener { onClick() }
    }
    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun hideKeyboard(v: View) { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(v.windowToken, 0) }
    override fun onDestroy() { if (::tts.isInitialized) { tts.stop(); tts.shutdown() }; super.onDestroy() }
}
