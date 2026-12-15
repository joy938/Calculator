package com.joy.calculator

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var tabButtons: List<Button>
    private lateinit var calcPanel: LinearLayout
    private lateinit var convPanel: LinearLayout
    private lateinit var toolsPanel: LinearLayout

    // Calculator views
    private lateinit var etExpr: EditText
    private lateinit var tvPreview: TextView
    private lateinit var sciRow1: LinearLayout
    private lateinit var sciRow2: LinearLayout
    private lateinit var btnSciToggle: Button
    private lateinit var btnDegRad: Button

    private var expr = ""
    private var lastAns = "0"
    private var showSci = false
    private var useDeg = true

    private var isLightTheme = false
    private fun cPage() = if (isLightTheme) "#F8FAFC" else "#0B1320"
    private fun cCard() = if (isLightTheme) "#FFFFFF" else "#131E30"
    private fun cSub() = if (isLightTheme) "#F1F5F9" else "#0F172A"
    private fun cDeep() = if (isLightTheme) "#E2E8F0" else "#0B1320"
    private fun cStroke() = if (isLightTheme) "#CBD5E1" else "#24324A"
    private fun cText() = if (isLightTheme) "#0F172A" else "#F8FAFC"
    private fun cSubText() = if (isLightTheme) "#475569" else "#94A3B8"
    private fun cBtnTxt() = if (isLightTheme) "#1E293B" else "#CBD5E1"
    private fun cSciTxt() = if (isLightTheme) "#0284C7" else "#38BDF8"
    private fun cGreen() = if (isLightTheme) "#059669" else "#34D399"
    private fun cOpBg() = if (isLightTheme) "#EFF6FF" else "#1E3A5F"
    private fun cOpTxt() = if (isLightTheme) "#2563EB" else "#60A5FA"
    private fun cAcBg() = if (isLightTheme) "#FEE2E2" else "#334155"
    private fun cAcTxt() = if (isLightTheme) "#DC2626" else "#FCA5A5"
    private fun cParenBg() = if (isLightTheme) "#E2E8F0" else "#1E293B"
    private fun cParenTxt() = if (isLightTheme) "#0F172A" else "#E2E8F0"
    private fun cDelBg() = if (isLightTheme) "#FEF3C7" else "#334155"
    private fun cDelTxt() = if (isLightTheme) "#D97706" else "#FBBF24"

    private fun toggleTheme() {
        getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).edit().putBoolean("is_light", !isLightTheme).apply()
        recreate()
    }

    private var activeTab = 0 // 0=Calc, 1=Conv, 2=Tools

    // Converter views
    private lateinit var convCatButtons: List<Button>
    private lateinit var spFrom: Spinner
    private lateinit var spTo: Spinner
    private lateinit var etConvVal: EditText
    private lateinit var tvConvResult: TextView
    private var activeCat = UnitConverter.CATEGORIES[0]

    override fun onCreate(savedInstanceState: Bundle?) {
        isLightTheme = getSharedPreferences("theme_prefs", Context.MODE_PRIVATE).getBoolean("is_light", false)
        setTheme(if (isLightTheme) android.R.style.Theme_DeviceDefault_Light_NoActionBar else android.R.style.Theme_DeviceDefault_NoActionBar)
        super.onCreate(savedInstanceState)
        lastAns = getSharedPreferences("calc_prefs", Context.MODE_PRIVATE).getString("last_ans", "0") ?: "0"
        if (savedInstanceState != null) {
            expr = savedInstanceState.getString("expr", "")
            lastAns = savedInstanceState.getString("lastAns", lastAns)
            activeTab = savedInstanceState.getInt("activeTab", 0)
        }
        buildUi()
        refreshTabStyles()
        updateCalcDisplay()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("expr", expr)
        outState.putString("lastAns", lastAns)
        outState.putInt("activeTab", activeTab)
    }

    private fun refreshTabStyles() {
        tabButtons.forEachIndexed { idx, b ->
            val act = idx == activeTab
            b.background = roundBg(if (act) "#F97316" else cCard(), 10, if (act) "#FB923C" else cStroke())
            b.setTextColor(Color.parseColor(if (act) "#FFFFFF" else cSubText()))
        }
        calcPanel.visibility = if (activeTab == 0) View.VISIBLE else View.GONE
        convPanel.visibility = if (activeTab == 1) View.VISIBLE else View.GONE
        toolsPanel.visibility = if (activeTab == 2) View.VISIBLE else View.GONE
    }

    // ---- Calculator Logic (Cursor-aware mid-expression editing) ----
    private fun appendToken(tok: String) {
        val editable = etExpr.text
        val rawStart = etExpr.selectionStart
        val rawEnd = etExpr.selectionEnd
        val start = if (rawStart < 0) editable.length else rawStart.coerceIn(0, editable.length)
        val end = if (rawEnd < 0) editable.length else rawEnd.coerceIn(0, editable.length)
        val minPos = minOf(start, end)
        val maxPos = maxOf(start, end)
        editable.replace(minPos, maxPos, tok)
        etExpr.setSelection((minPos + tok.length).coerceAtMost(editable.length))
        expr = editable.toString()
        updateCalcDisplay()
    }

    private fun backspace() {
        val editable = etExpr.text
        val rawStart = etExpr.selectionStart
        val rawEnd = etExpr.selectionEnd
        val start = if (rawStart < 0) editable.length else rawStart.coerceIn(0, editable.length)
        val end = if (rawEnd < 0) editable.length else rawEnd.coerceIn(0, editable.length)
        if (start != end) {
            val minPos = minOf(start, end)
            val maxPos = maxOf(start, end)
            editable.delete(minPos, maxPos)
            etExpr.setSelection(minPos)
        } else if (start >= 3 && editable.subSequence(start - 3, start).toString() == "Ans") {
            editable.delete(start - 3, start)
            etExpr.setSelection(start - 3)
        } else if (start > 0) {
            editable.delete(start - 1, start)
            etExpr.setSelection(start - 1)
        }
        expr = editable.toString()
        updateCalcDisplay()
    }

    private fun clearAll() {
        expr = ""
        etExpr.setText("")
        etExpr.setSelection(0)
        tvPreview.text = ""
    }

    private fun evalWithAns(raw: String): Double {
        val ansVal = if (lastAns.isEmpty()) "0" else "($lastAns)"
        return MathEngine.evaluate(raw.replace("Ans", ansVal), useDeg)
    }

    private fun updateCalcDisplay() {
        expr = etExpr.text.toString()
        if (expr.isEmpty()) {
            tvPreview.text = ""
            return
        }
        try {
            val res = evalWithAns(expr)
            tvPreview.text = "= ${MathEngine.formatResult(res)}"
            tvPreview.setTextColor(Color.parseColor(cSubText()))
        } catch (_: Exception) {
            tvPreview.text = ""
        }
    }

    private fun pressEquals() {
        expr = etExpr.text.toString()
        if (expr.isEmpty()) return
        try {
            val res = evalWithAns(expr)
            val formatted = MathEngine.formatResult(res)
            if (formatted == "ভুল হিসাব") {
                tvPreview.text = "ভুল হিসাব"
                tvPreview.setTextColor(Color.parseColor("#F87171"))
                return
            }
            lastAns = formatted
            getSharedPreferences("calc_prefs", Context.MODE_PRIVATE).edit().putString("last_ans", lastAns).apply()
            saveHistory("$expr = $formatted")
            expr = formatted
            etExpr.setText(formatted)
            etExpr.setSelection(formatted.length)
            tvPreview.text = ""
        } catch (_: Exception) {
            tvPreview.text = "সঠিক সমীকরণ নয়"
            tvPreview.setTextColor(Color.parseColor("#F87171"))
        }
    }

    private fun saveHistory(entry: String) {
        val prefs = getSharedPreferences("calc_prefs", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("history", "[]"))
        val next = JSONArray()
        next.put(entry)
        for (i in 0 until minOf(arr.length(), 29)) next.put(arr.getString(i))
        prefs.edit().putString("history", next.toString()).apply()
    }

    private fun showHistoryDialog() {
        val prefs = getSharedPreferences("calc_prefs", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("history", "[]"))
        if (arr.length() == 0) {
            Toast.makeText(this, "কোনো হিস্ট্রি নেই", Toast.LENGTH_SHORT).show()
            return
        }
        val items = Array(arr.length()) { i -> arr.getString(i) }
        AlertDialog.Builder(this)
            .setTitle("হিসাবের ইতিহাস (ট্যাপ করে নিন)")
            .setItems(items) { _, which ->
                val parts = items[which].split(" = ")
                expr = parts.firstOrNull() ?: ""
                etExpr.setText(expr)
                etExpr.setSelection(expr.length)
                updateCalcDisplay()
            }
            .setNeutralButton("সব মুছুন") { _, _ ->
                prefs.edit().remove("history").apply()
            }
            .setNegativeButton("বন্ধ", null)
            .show()
    }

    // ---- Converter Logic ----
    private fun loadCategoryUnits(cat: String) {
        activeCat = cat
        val cats = UnitConverter.CATEGORIES
        convCatButtons.forEachIndexed { idx, b ->
            val act = cats[idx] == cat
            b.background = roundBg(if (act) "#0284C7" else cSub(), 10, if (act) "#38BDF8" else cStroke())
            b.setTextColor(Color.parseColor(if (act) "#FFFFFF" else cSubText()))
        }
        val names = UnitConverter.unitsFor(cat).map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
        spFrom.adapter = adapter
        spTo.adapter = adapter
        if (names.size > 1) spTo.setSelection(1)
        recalcConverter()
    }

    private fun recalcConverter() {
        val raw = etConvVal.text.toString().toDoubleOrNull()
        if (raw == null) {
            tvConvResult.text = "০"
            return
        }
        val fromIdx = spFrom.selectedItemPosition.coerceAtLeast(0)
        val toIdx = spTo.selectedItemPosition.coerceAtLeast(0)
        val res = UnitConverter.convert(activeCat, raw, fromIdx, toIdx)
        val unitName = UnitConverter.unitsFor(activeCat).getOrNull(toIdx)?.name ?: ""
        tvConvResult.text = "${UnitConverter.fmt(res)}  $unitName"
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(cPage()))
            setPadding(dp(14), dp(22), dp(14), dp(14))
        }

        // Top Tabs
        val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val tabLabels = listOf("ক্যালকুলেটর", "কনভার্টার", "শতাংশ ও বিল")
        tabButtons = tabLabels.mapIndexed { idx, lbl ->
            val b = Button(this).apply {
                text = lbl
                textSize = 12.5f
                isAllCaps = false
                minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
                setPadding(dp(6), dp(9), dp(6), dp(9))
                setOnClickListener {
                    activeTab = idx
                    refreshTabStyles()
                }
            }
            tabRow.addView(b, LinearLayout.LayoutParams(0, -2, 1f).apply { if (idx < 2) rightMargin = dp(6) })
            b
        }
        val btnTheme = Button(this).apply {
            text = if (isLightTheme) "🌙" else "☀️"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.parseColor(cText()))
            background = roundBg(cCard(), 10, cStroke())
            minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
            setPadding(dp(10), dp(7), dp(10), dp(7))
            setOnClickListener { toggleTheme() }
        }
        tabRow.addView(btnTheme, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(6) })
        root.addView(tabRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        // 1. CALCULATOR PANEL
        calcPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Display Box (tapping expression moves cursor without keyboard; tapping preview copies result)
        val dispCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END or Gravity.BOTTOM
            background = roundBg(cCard(), 18, cStroke())
            setPadding(dp(16), dp(16), dp(16), dp(14))
            setOnLongClickListener {
                val txt = etExpr.text.toString()
                if (txt.isNotEmpty()) {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Expression", txt))
                    Toast.makeText(this@MainActivity, "হিসাব কপি হয়েছে", Toast.LENGTH_SHORT).show()
                }
                true
            }
        }
        etExpr = EditText(this).apply {
            hint = "0"
            setHintTextColor(Color.parseColor(cSubText()))
            setTextColor(Color.parseColor(cText()))
            textSize = 34f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.END
            background = null
            showSoftInputOnFocus = false
            isCursorVisible = true
            maxLines = 3
            setPadding(0, 0, 0, 0)
            setText(expr)
            setSelection(expr.length)
        }
        tvPreview = makeText("", 20f, cSubText()).apply {
            gravity = Gravity.END
            setPadding(0, dp(6), 0, 0)
            setOnClickListener {
                val txt = text.toString().removePrefix("= ").trim()
                if (txt.isNotEmpty()) {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Result", txt))
                    Toast.makeText(this@MainActivity, "ফলাফল কপি হয়েছে", Toast.LENGTH_SHORT).show()
                }
            }
        }
        dispCard.addView(etExpr, LinearLayout.LayoutParams(-1, -2))
        dispCard.addView(tvPreview, LinearLayout.LayoutParams(-1, -2))
        calcPanel.addView(dispCard, LinearLayout.LayoutParams(-1, 0, 1f).apply { bottomMargin = dp(10) })

        // Quick Toolbar (SCI, DEG/RAD, History)
        val barRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnSciToggle = smallToolBtn("SCI (সায়েন্টিফিক)") {
            showSci = !showSci
            val vis = if (showSci) View.VISIBLE else View.GONE
            sciRow1.visibility = vis
            sciRow2.visibility = vis
            btnSciToggle.background = roundBg(if (showSci) "#0284C7" else cCard(), 10, cStroke())
            btnSciToggle.setTextColor(Color.parseColor(if (showSci) "#FFFFFF" else cBtnTxt()))
        }
        btnDegRad = smallToolBtn("DEG") {
            useDeg = !useDeg
            btnDegRad.text = if (useDeg) "DEG" else "RAD"
            updateCalcDisplay()
        }
        val btnAns = smallToolBtn("Ans") { appendToken("Ans") }.apply {
            setTextColor(Color.parseColor(cGreen()))
        }
        val btnHist = smallToolBtn("📜 হিস্ট্রি") { showHistoryDialog() }
        barRow.addView(btnSciToggle, LinearLayout.LayoutParams(0, -2, 1.2f).apply { rightMargin = dp(5) })
        barRow.addView(btnDegRad, LinearLayout.LayoutParams(0, -2, 0.7f).apply { rightMargin = dp(5) })
        barRow.addView(btnAns, LinearLayout.LayoutParams(0, -2, 0.7f).apply { rightMargin = dp(5) })
        barRow.addView(btnHist, LinearLayout.LayoutParams(0, -2, 0.9f))
        calcPanel.addView(barRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

        // Scientific Rows (Collapsible)
        sciRow1 = keypadRow(listOf("sin(" to "sin", "cos(" to "cos", "tan(" to "tan", "log(" to "log", "ln(" to "ln"), cSub(), cSciTxt()).apply {
            visibility = View.GONE
        }
        sciRow2 = keypadRow(listOf("√(" to "√", "^" to "^", "π" to "π", "e" to "e", "!" to "!"), cSub(), cSciTxt()).apply {
            visibility = View.GONE
        }
        calcPanel.addView(sciRow1, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
        calcPanel.addView(sciRow2, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })

        // Main Keypad
        calcPanel.addView(makeKeyRow(listOf("AC", "(", ")", "÷"), listOf(cAcBg(), cParenBg(), cParenBg(), cOpBg()), listOf(cAcTxt(), cParenTxt(), cParenTxt(), cOpTxt())))
        calcPanel.addView(makeKeyRow(listOf("7", "8", "9", "×"), listOf(cCard(), cCard(), cCard(), cOpBg()), listOf(cText(), cText(), cText(), cOpTxt())))
        calcPanel.addView(makeKeyRow(listOf("4", "5", "6", "−"), listOf(cCard(), cCard(), cCard(), cOpBg()), listOf(cText(), cText(), cText(), cOpTxt())))
        calcPanel.addView(makeKeyRow(listOf("1", "2", "3", "+"), listOf(cCard(), cCard(), cCard(), cOpBg()), listOf(cText(), cText(), cText(), cOpTxt())))
        calcPanel.addView(makeKeyRow(listOf("%", "0", ".", "⌫", "="), listOf(cCard(), cCard(), cCard(), cDelBg(), "#F97316"), listOf(cSubText(), cText(), cText(), cDelTxt(), "#FFFFFF")))

        root.addView(calcPanel, LinearLayout.LayoutParams(-1, 0, 1f))

        // 2. CONVERTER PANEL
        convPanel = buildConverterPanel()
        root.addView(convPanel, LinearLayout.LayoutParams(-1, 0, 1f))

        // 3. TOOLS PANEL (Discount, %, Split Bill)
        toolsPanel = buildToolsPanel()
        root.addView(toolsPanel, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
        loadCategoryUnits(UnitConverter.CATEGORIES[0])
    }

    private fun buildConverterPanel(): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this)
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val catScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val catRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        convCatButtons = UnitConverter.CATEGORIES.map { cat ->
            val b = Button(this).apply {
                text = cat
                textSize = 12f
                isAllCaps = false
                minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setOnClickListener { loadCategoryUnits(cat) }
            }
            catRow.addView(b, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(6) })
            b
        }
        catScroll.addView(catRow)
        inner.addView(catScroll, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        val card = cardLayout()
        card.addView(makeText("মান লিখুন:", 12.5f, cSubText()))
        etConvVal = EditText(this).apply {
            hint = "যেমন 1"
            setText("1")
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            textSize = 20f
            setTextColor(Color.parseColor(cText()))
            background = roundBg(cDeep(), 12, cStroke())
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) { recalcConverter() }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        card.addView(etConvVal, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6); bottomMargin = dp(12) })

        card.addView(makeText("থেকে (From):", 12f, cSubText()))
        spFrom = Spinner(this).apply {
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { recalcConverter() }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
        card.addView(spFrom, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        card.addView(makeText("তে (To):", 12f, cSubText()))
        spTo = Spinner(this).apply {
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { recalcConverter() }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
        card.addView(spTo, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

        tvConvResult = makeText("০", 22f, cGreen(), bold = true).apply {
            background = roundBg(cDeep(), 14, cStroke())
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        card.addView(tvConvResult, LinearLayout.LayoutParams(-1, -2))
        inner.addView(card)

        scroll.addView(inner)
        wrap.addView(scroll)
        return wrap
    }

    private fun buildToolsPanel(): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this)
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // 1. Discount & VAT
        val discCard = cardLayout()
        discCard.addView(makeText("🏷 ডিসকাউন্ট ও ছাড় হিসাব", 14.5f, cText(), bold = true))
        val etPrice = numInput("আসল দাম (টাকা)")
        val etDisc = numInput("ছাড় (%) — যেমন 15")
        val tvDiscRes = makeText("ফলাফল এখানে দেখাবে", 13.5f, cGreen(), bold = true)
        val recalcDisc = {
            val p = etPrice.text.toString().toDoubleOrNull() ?: 0.0
            val d = etDisc.text.toString().toDoubleOrNull() ?: 0.0
            val saved = p * (d / 100.0)
            val finalP = p - saved
            tvDiscRes.text = String.format(Locale.US, "দিতে হবে: %.2f টাকা  (সাশ্রয়: %.2f টাকা)", finalP, saved)
        }
        watchInputs(listOf(etPrice, etDisc), recalcDisc)
        discCard.addView(etPrice, lpTop(8)); discCard.addView(etDisc, lpTop(8)); discCard.addView(tvDiscRes, lpTop(10))
        inner.addView(discCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        // 2. Percentage Tool
        val pctCard = cardLayout()
        pctCard.addView(makeText("📊 শতাংশ (%) হিসাব", 14.5f, cText(), bold = true))
        val etBase = numInput("মোট সংখ্যা (যেমন 500)")
        val etPart = numInput("শতাংশ বা অংশ (যেমন 20)")
        val tvPctRes = makeText("ফলাফল এখানে দেখাবে", 13f, cSciTxt(), bold = true)
        val recalcPct = {
            val b = etBase.text.toString().toDoubleOrNull() ?: 0.0
            val x = etPart.text.toString().toDoubleOrNull() ?: 0.0
            val ofPct = b * (x / 100.0)
            val isPct = if (b != 0.0) (x * 100.0) / b else 0.0
            tvPctRes.text = String.format(Locale.US, "%.0f-এর %.1f%% = %.2f\n%.1f হলো %.0f-এর %.2f%%", b, x, ofPct, x, b, isPct)
        }
        watchInputs(listOf(etBase, etPart), recalcPct)
        pctCard.addView(etBase, lpTop(8)); pctCard.addView(etPart, lpTop(8)); pctCard.addView(tvPctRes, lpTop(10))
        inner.addView(pctCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        // 3. Split Bill
        val splitCard = cardLayout()
        splitCard.addView(makeText("👥 বিল ভাগ (Split Bill)", 14.5f, cText(), bold = true))
        val etTotalBill = numInput("মোট বিল (টাকা)")
        val etPeople = numInput("কত জন? (যেমন 4)")
        val tvSplitRes = makeText("জনপ্রতি হিসাব এখানে দেখাবে", 13.5f, "#FBBF24", bold = true)
        val recalcSplit = {
            val bill = etTotalBill.text.toString().toDoubleOrNull() ?: 0.0
            val ppl = (etPeople.text.toString().toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
            tvSplitRes.text = String.format(Locale.US, "জনপ্রতি দিতে হবে: %.2f টাকা", bill / ppl)
        }
        watchInputs(listOf(etTotalBill, etPeople), recalcSplit)
        splitCard.addView(etTotalBill, lpTop(8)); splitCard.addView(etPeople, lpTop(8)); splitCard.addView(tvSplitRes, lpTop(10))
        inner.addView(splitCard)

        scroll.addView(inner)
        wrap.addView(scroll)
        return wrap
    }

    private fun watchInputs(inputs: List<EditText>, onUpdate: () -> Unit) {
        val tw = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) { onUpdate() }
            override fun afterTextChanged(s: Editable?) {}
        }
        inputs.forEach { it.addTextChangedListener(tw) }
    }

    private fun numInput(hintTxt: String): EditText = EditText(this).apply {
        hint = hintTxt
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        textSize = 14f
        setTextColor(Color.parseColor(cText()))
        setHintTextColor(Color.parseColor("#64748B"))
        background = roundBg(cDeep(), 10, cStroke())
        setPadding(dp(12), dp(9), dp(12), dp(9))
    }

    private fun keypadRow(tokens: List<Pair<String, String>>, bgHex: String, txtHex: String): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tokens.forEachIndexed { idx, (tok, lbl) ->
            val b = Button(this).apply {
                text = lbl
                textSize = 13f
                isAllCaps = false
                setTextColor(Color.parseColor(txtHex))
                background = roundBg(bgHex, 10, cStroke())
                minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
                setPadding(dp(4), dp(9), dp(4), dp(9))
                setOnClickListener { appendToken(tok) }
            }
            row.addView(b, LinearLayout.LayoutParams(0, -2, 1f).apply { if (idx < tokens.size - 1) rightMargin = dp(6) })
        }
        return row
    }

    private fun makeKeyRow(labels: List<String>, bgs: List<String>, txts: List<String>): LinearLayout {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        labels.forEachIndexed { idx, lbl ->
            val b = Button(this).apply {
                text = lbl
                textSize = 20f
                isAllCaps = false
                setTextColor(Color.parseColor(txts[idx]))
                setTypeface(typeface, Typeface.BOLD)
                background = roundBg(bgs[idx], 14, if (isLightTheme && bgs[idx] == "#FFFFFF") "#CBD5E1" else null)
                minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
                setPadding(dp(4), dp(14), dp(4), dp(14))
                setOnClickListener {
                    when (lbl) {
                        "AC" -> clearAll()
                        "⌫" -> backspace()
                        "=" -> pressEquals()
                        else -> appendToken(lbl)
                    }
                }
            }
            row.addView(b, LinearLayout.LayoutParams(0, -2, 1f).apply { if (idx < labels.size - 1) rightMargin = dp(6) })
        }
        row.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) }
        return row
    }

    private fun smallToolBtn(lbl: String, onClick: () -> Unit): Button = Button(this).apply {
        text = lbl
        textSize = 11.5f
        isAllCaps = false
        setTextColor(Color.parseColor(cBtnTxt()))
        background = roundBg(cCard(), 10, cStroke())
        minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
        setPadding(dp(8), dp(7), dp(8), dp(7))
        setOnClickListener { onClick() }
    }

    private fun cardLayout(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundBg(cCard(), 18, cStroke())
        setPadding(dp(14), dp(14), dp(14), dp(14))
    }

    private fun lpTop(v: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(v) }

    private fun makeText(txt: String, size: Float, colorHex: String, bold: Boolean = false): TextView = TextView(this).apply {
        text = txt
        textSize = size
        setTextColor(Color.parseColor(colorHex))
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun roundBg(colorHex: String, radiusDp: Int, strokeHex: String? = null): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor(colorHex))
        cornerRadius = dp(radiusDp).toFloat()
        if (strokeHex != null) setStroke(dp(1), Color.parseColor(strokeHex))
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
}
