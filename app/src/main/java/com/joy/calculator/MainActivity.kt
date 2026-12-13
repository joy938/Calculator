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
import android.view.ViewGroup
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
    private lateinit var tvExpr: TextView
    private lateinit var tvPreview: TextView
    private lateinit var sciRow1: LinearLayout
    private lateinit var sciRow2: LinearLayout
    private lateinit var btnSciToggle: Button
    private lateinit var btnDegRad: Button

    private var expr = ""
    private var showSci = false
    private var useDeg = true
    private var activeTab = 0 // 0=Calc, 1=Conv, 2=Tools

    // Converter views
    private lateinit var convCatButtons: List<Button>
    private lateinit var spFrom: Spinner
    private lateinit var spTo: Spinner
    private lateinit var etConvVal: EditText
    private lateinit var tvConvResult: TextView
    private var activeCat = UnitConverter.CATEGORIES[0]

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        refreshTabStyles()
    }

    private fun refreshTabStyles() {
        tabButtons.forEachIndexed { idx, b ->
            val act = idx == activeTab
            b.background = roundBg(if (act) "#F97316" else "#131E30", 10, if (act) "#FB923C" else "#24324A")
            b.setTextColor(Color.parseColor(if (act) "#FFFFFF" else "#94A3B8"))
        }
        calcPanel.visibility = if (activeTab == 0) View.VISIBLE else View.GONE
        convPanel.visibility = if (activeTab == 1) View.VISIBLE else View.GONE
        toolsPanel.visibility = if (activeTab == 2) View.VISIBLE else View.GONE
    }

    // ---- Calculator Logic ----
    private fun appendToken(tok: String) {
        expr += tok
        updateCalcDisplay()
    }

    private fun backspace() {
        if (expr.isNotEmpty()) {
            expr = expr.dropLast(1)
            updateCalcDisplay()
        }
    }

    private fun clearAll() {
        expr = ""
        tvExpr.text = "0"
        tvPreview.text = ""
    }

    private fun updateCalcDisplay() {
        tvExpr.text = if (expr.isEmpty()) "0" else expr
        if (expr.isEmpty()) {
            tvPreview.text = ""
            return
        }
        try {
            val res = MathEngine.evaluate(expr, useDeg)
            tvPreview.text = "= ${MathEngine.formatResult(res)}"
            tvPreview.setTextColor(Color.parseColor("#94A3B8"))
        } catch (_: Exception) {
            tvPreview.text = ""
        }
    }

    private fun pressEquals() {
        if (expr.isEmpty()) return
        try {
            val res = MathEngine.evaluate(expr, useDeg)
            val formatted = MathEngine.formatResult(res)
            if (formatted == "ভুল হিসাব") {
                tvPreview.text = "ভুল হিসাব"
                tvPreview.setTextColor(Color.parseColor("#F87171"))
                return
            }
            saveHistory("$expr = $formatted")
            expr = formatted
            tvExpr.text = formatted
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
            b.background = roundBg(if (act) "#0284C7" else "#0F172A", 10, if (act) "#38BDF8" else "#24324A")
            b.setTextColor(Color.parseColor(if (act) "#FFFFFF" else "#94A3B8"))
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
            setBackgroundColor(Color.parseColor("#0B1320"))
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
        root.addView(tabRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        // 1. CALCULATOR PANEL
        calcPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Display Box
        val dispCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END or Gravity.BOTTOM
            background = roundBg("#131E30", 18, "#24324A")
            setPadding(dp(16), dp(16), dp(16), dp(14))
            setOnClickListener {
                val txt = tvExpr.text.toString()
                if (txt.isNotEmpty() && txt != "0") {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Result", txt))
                    Toast.makeText(this@MainActivity, "ফলাফল কপি হয়েছে", Toast.LENGTH_SHORT).show()
                }
            }
        }
        tvExpr = makeText("0", 34f, "#F8FAFC", bold = true).apply { gravity = Gravity.END }
        tvPreview = makeText("", 20f, "#94A3B8").apply {
            gravity = Gravity.END
            setPadding(0, dp(6), 0, 0)
        }
        dispCard.addView(tvExpr, LinearLayout.LayoutParams(-1, -2))
        dispCard.addView(tvPreview, LinearLayout.LayoutParams(-1, -2))
        calcPanel.addView(dispCard, LinearLayout.LayoutParams(-1, 0, 1f).apply { bottomMargin = dp(10) })

        // Quick Toolbar (SCI, DEG/RAD, History)
        val barRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnSciToggle = smallToolBtn("SCI (সায়েন্টিফিক)") {
            showSci = !showSci
            val vis = if (showSci) View.VISIBLE else View.GONE
            sciRow1.visibility = vis
            sciRow2.visibility = vis
            btnSciToggle.background = roundBg(if (showSci) "#0284C7" else "#131E30", 10, "#24324A")
        }
        btnDegRad = smallToolBtn("DEG") {
            useDeg = !useDeg
            btnDegRad.text = if (useDeg) "DEG" else "RAD"
            updateCalcDisplay()
        }
        val btnHist = smallToolBtn("📜 হিস্ট্রি") { showHistoryDialog() }
        barRow.addView(btnSciToggle, LinearLayout.LayoutParams(0, -2, 1.3f).apply { rightMargin = dp(6) })
        barRow.addView(btnDegRad, LinearLayout.LayoutParams(0, -2, 0.8f).apply { rightMargin = dp(6) })
        barRow.addView(btnHist, LinearLayout.LayoutParams(0, -2, 1f))
        calcPanel.addView(barRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })

        // Scientific Rows (Collapsible)
        sciRow1 = keypadRow(listOf("sin(" to "sin", "cos(" to "cos", "tan(" to "tan", "log(" to "log", "ln(" to "ln"), "#0F172A", "#38BDF8").apply {
            visibility = View.GONE
        }
        sciRow2 = keypadRow(listOf("√(" to "√", "^" to "^", "π" to "π", "e" to "e", "!" to "!"), "#0F172A", "#38BDF8").apply {
            visibility = View.GONE
        }
        calcPanel.addView(sciRow1, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
        calcPanel.addView(sciRow2, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })

        // Main Keypad
        calcPanel.addView(makeKeyRow(listOf("AC", "(", ")", "÷"), listOf("#334155", "#1E293B", "#1E293B", "#1E3A5F"), listOf("#FCA5A5", "#E2E8F0", "#E2E8F0", "#60A5FA")))
        calcPanel.addView(makeKeyRow(listOf("7", "8", "9", "×"), listOf("#131E30", "#131E30", "#131E30", "#1E3A5F"), listOf("#F8FAFC", "#F8FAFC", "#F8FAFC", "#60A5FA")))
        calcPanel.addView(makeKeyRow(listOf("4", "5", "6", "−"), listOf("#131E30", "#131E30", "#131E30", "#1E3A5F"), listOf("#F8FAFC", "#F8FAFC", "#F8FAFC", "#60A5FA")))
        calcPanel.addView(makeKeyRow(listOf("1", "2", "3", "+"), listOf("#131E30", "#131E30", "#131E30", "#1E3A5F"), listOf("#F8FAFC", "#F8FAFC", "#F8FAFC", "#60A5FA")))
        calcPanel.addView(makeKeyRow(listOf("%", "0", ".", "⌫", "="), listOf("#131E30", "#131E30", "#131E30", "#334155", "#F97316"), listOf("#94A3B8", "#F8FAFC", "#F8FAFC", "#FBBF24", "#FFFFFF")))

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
        card.addView(makeText("মান লিখুন:", 12.5f, "#94A3B8"))
        etConvVal = EditText(this).apply {
            hint = "যেমন 1"
            setText("1")
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
            textSize = 20f
            setTextColor(Color.WHITE)
            background = roundBg("#0B1320", 12, "#24324A")
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) { recalcConverter() }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        card.addView(etConvVal, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6); bottomMargin = dp(12) })

        card.addView(makeText("থেকে (From):", 12f, "#94A3B8"))
        spFrom = Spinner(this).apply {
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { recalcConverter() }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
        card.addView(spFrom, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        card.addView(makeText("তে (To):", 12f, "#94A3B8"))
        spTo = Spinner(this).apply {
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { recalcConverter() }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
        }
        card.addView(spTo, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

        tvConvResult = makeText("০", 22f, "#34D399", bold = true).apply {
            background = roundBg("#0B1320", 14, "#1E293B")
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
        discCard.addView(makeText("🏷 ডিসকাউন্ট ও ছাড় হিসাব", 14.5f, "#F8FAFC", bold = true))
        val etPrice = numInput("আসল দাম (টাকা)")
        val etDisc = numInput("ছাড় (%) — যেমন 15")
        val tvDiscRes = makeText("ফলাফল এখানে দেখাবে", 13.5f, "#34D399", bold = true)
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
        pctCard.addView(makeText("📊 শতাংশ (%) হিসাব", 14.5f, "#F8FAFC", bold = true))
        val etBase = numInput("মোট সংখ্যা (যেমন 500)")
        val etPart = numInput("শতাংশ বা অংশ (যেমন 20)")
        val tvPctRes = makeText("ফলাফল এখানে দেখাবে", 13f, "#38BDF8", bold = true)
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
        splitCard.addView(makeText("👥 বিল ভাগ (Split Bill)", 14.5f, "#F8FAFC", bold = true))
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
        setTextColor(Color.WHITE)
        setHintTextColor(Color.parseColor("#64748B"))
        background = roundBg("#0B1320", 10, "#24324A")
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
                background = roundBg(bgHex, 10, "#24324A")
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
                background = roundBg(bgs[idx], 14)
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
        setTextColor(Color.parseColor("#CBD5E1"))
        background = roundBg("#131E30", 10, "#24324A")
        minWidth = 0; minimumWidth = 0; minHeight = 0; minimumHeight = 0
        setPadding(dp(8), dp(7), dp(8), dp(7))
        setOnClickListener { onClick() }
    }

    private fun cardLayout(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundBg("#131E30", 18, "#24324A")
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
