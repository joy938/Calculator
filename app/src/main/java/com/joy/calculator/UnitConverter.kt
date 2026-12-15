package com.joy.calculator

import java.util.Locale

data class UnitDef(val name: String, val toBaseFactor: Double)

object UnitConverter {

    val CATEGORIES = listOf("দৈর্ঘ্য", "ওজন", "জমি", "তাপমাত্রা", "ডেটা", "সময়")

    fun unitsFor(cat: String): List<UnitDef> = when (cat) {
        "দৈর্ঘ্য" -> listOf(
            UnitDef("মিটার (m)", 1.0),
            UnitDef("কিলোমিটার (km)", 1000.0),
            UnitDef("সেন্টিমিটার (cm)", 0.01),
            UnitDef("মিলিমিটার (mm)", 0.001),
            UnitDef("ফুট (ft)", 0.3048),
            UnitDef("ইঞ্চি (inch)", 0.0254),
            UnitDef("মাইল (mile)", 1609.344)
        )
        "ওজন" -> listOf(
            UnitDef("কিলোগ্রাম (kg)", 1.0),
            UnitDef("গ্রাম (g)", 0.001),
            UnitDef("মণ (৪০ কেজি)", 40.0),
            UnitDef("সের (~০.৯৩৩ কেজি)", 0.933104),
            UnitDef("পাউন্ড (lb)", 0.45359237),
            UnitDef("ভরি (১১.৬৬৪ গ্রাম)", 0.011664)
        )
        "জমি" -> listOf(
            UnitDef("বর্গফুট (sq ft)", 1.0),
            UnitDef("ছটাক (৪৫ বর্গফুট)", 45.0),
            UnitDef("শতক / ডেসিমেল", 435.6),
            UnitDef("কাঠা (৭২০ বর্গফুট)", 720.0),
            UnitDef("বিঘা (২০ কাঠা)", 14400.0),
            UnitDef("একর (১০০ শতক)", 43560.0),
            UnitDef("বর্গমিটার (sq m)", 10.76391)
        )
        "তাপমাত্রা" -> listOf(
            UnitDef("সেলসিয়াস (°C)", 1.0),
            UnitDef("ফারেনহাইট (°F)", 1.0),
            UnitDef("কেলভিন (K)", 1.0)
        )
        "ডেটা" -> listOf(
            UnitDef("মেগাবাইট (MB)", 1024.0),
            UnitDef("কিলোবাইট (KB)", 1.0),
            UnitDef("গিগাবাইট (GB)", 1024.0 * 1024.0),
            UnitDef("টেরাবাইট (TB)", 1024.0 * 1024.0 * 1024.0)
        )
        else -> listOf(
            UnitDef("মিনিট", 60.0),
            UnitDef("সেকেন্ড", 1.0),
            UnitDef("ঘণ্টা", 3600.0),
            UnitDef("দিন", 86400.0),
            UnitDef("সপ্তাহ", 604800.0)
        )
    }

    fun convert(cat: String, value: Double, fromIdx: Int, toIdx: Int): Double {
        if (cat == "তাপমাত্রা") {
            val c = when (fromIdx) {
                0 -> value
                1 -> (value - 32.0) * 5.0 / 9.0
                else -> value - 273.15
            }
            return when (toIdx) {
                0 -> c
                1 -> c * 9.0 / 5.0 + 32.0
                else -> c + 273.15
            }
        }
        val list = unitsFor(cat)
        val base = value * list[fromIdx].toBaseFactor
        return base / list[toIdx].toBaseFactor
    }

    fun fmt(v: Double): String {
        val s = String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
        return if (s.isEmpty() || s == "-0") "0" else s
    }
}
