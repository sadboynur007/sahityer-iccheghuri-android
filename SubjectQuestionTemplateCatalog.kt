package com.example.data.model

import java.util.Locale

/**
 * PHASE 3: Subject-Wise Question Templates, Formatting Rules & Mathematical/Scientific Symbol Support
 * for West Bengal Board Style Question Maker (Class I–XII: WBBPE, WBBSE, WBCHSE & Custom).
 */

enum class SubjectCategoryGroup(val id: String, val labelBn: String) {
    LANGUAGE("language", "ভাষা ও সাহিত্য"),
    MATHEMATICS("mathematics", "গণিত"),
    SCIENCE("science", "বিজ্ঞান ও পরিবেশ"),
    HUMANITIES("humanities", "মানবিক ও সমাজবিজ্ঞান"),
    VOCATIONAL_OTHER("vocational_other", "অন্যান্য ও বৃত্তিমূলক")
}

data class SubjectQuestionTemplate(
    val templateId: String,
    val subjectKey: String,
    val subjectNameBn: String,
    val subcategoryNameBn: String,
    val subcategoryNameEn: String,
    val defaultWrittenSubtype: WrittenQuestionSubtype,
    val supportsMcq: Boolean = true,
    val supportsWritten: Boolean = true,
    val defaultMarks: Double = 2.0,
    val defaultAnswerLines: Int = 5,
    val defaultInstructionBn: String,
    val sampleStarterPrompt: String,
    val formattingRuleBn: String,
    val applicableClassLevels: Set<WbClassLevel> = WbClassLevel.entries.toSet(),
    val requiresMathScienceToolbar: Boolean = false
)

data class MathScienceSymbolItem(
    val symbol: String,
    val labelBn: String,
    val category: SymbolCategory
)

enum class SymbolCategory(val id: String, val labelBn: String) {
    MATH_SYMBOLS("math_symbols", "গাণিতিক চিহ্ন"),
    SUPERSCRIPT_SUBSCRIPT("super_sub", "ঘাত ও পাদচিহ্ন (x² / a₁)"),
    FRACTIONS_EQUATIONS("fractions_eq", "ভগ্নাংশ ও সমীকরণ"),
    CHEMICAL_EQUATIONS("chem_eq", "রাসায়নিক সংকেত ও সমীকরণ"),
    SCIENCE_UNITS("sci_units", "ভৌতবিজ্ঞান একক ও মাত্রা")
}

object MathAndScienceFormatter {

    private val superscriptMap: Map<Char, Char> = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
        'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', 'y' to 'ʸ'
    )

    private val subscriptMap: Map<Char, Char> = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
        'a' to 'ₐ', 'e' to 'ₑ', 'h' to 'ₕ', 'i' to 'ᵢ', 'j' to 'ⱼ',
        'k' to 'ₖ', 'l' to 'ₗ', 'm' to 'ₘ', 'n' to 'ₙ', 'o' to 'ₒ',
        'p' to 'ₚ', 'r' to 'ᵣ', 's' to 'ₛ', 't' to 'ₜ', 'u' to 'ᵤ',
        'v' to 'ᵥ', 'x' to 'ₓ'
    )

    val coreMathSymbols: List<MathScienceSymbolItem> = listOf(
        MathScienceSymbolItem("√", "বর্গমূল (√)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("∛", "ঘনমূল (∛)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("π", "পাই (π)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("θ", "থিটা (θ)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("±", "প্লাস-মাইনাস (±)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("≤", "ক্ষুদ্রতর বা সমান (≤)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("≥", "বৃহত্তর বা সমান (≥)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("≠", "সমান নয় (≠)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("×", "গুণ (×)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("÷", "ভাগ (÷)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("∞", "অসীম (∞)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("△", "ত্রিভুজ (△)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("∠", "কোণ (∠)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("⊥", "লম্ব (⊥)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("∥", "সমান্তরাল (∥)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("∑", "সমষ্টি (∑)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("∫", "সমাকলন (∫)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("°", "ডিগ্রি (°)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("∴", "অতএব (∴)", SymbolCategory.MATH_SYMBOLS),
        MathScienceSymbolItem("∵", "যেহেতু (∵)", SymbolCategory.MATH_SYMBOLS)
    )

    val superscriptSubscriptPresets: List<MathScienceSymbolItem> = listOf(
        MathScienceSymbolItem("x²", "x² (বর্গ)", SymbolCategory.SUPERSCRIPT_SUBSCRIPT),
        MathScienceSymbolItem("x³", "x³ (ঘন)", SymbolCategory.SUPERSCRIPT_SUBSCRIPT),
        MathScienceSymbolItem("xⁿ", "xⁿ (n-তম ঘাত)", SymbolCategory.SUPERSCRIPT_SUBSCRIPT),
        MathScienceSymbolItem("a₁", "a₁ (পাদচিহ্ন ১)", SymbolCategory.SUPERSCRIPT_SUBSCRIPT),
        MathScienceSymbolItem("a₂", "a₂ (পাদচিহ্ন ২)", SymbolCategory.SUPERSCRIPT_SUBSCRIPT),
        MathScienceSymbolItem("aₙ", "aₙ (পাদচিহ্ন n)", SymbolCategory.SUPERSCRIPT_SUBSCRIPT),
        MathScienceSymbolItem("10⁻³", "10⁻³", SymbolCategory.SUPERSCRIPT_SUBSCRIPT),
        MathScienceSymbolItem("10⁶", "10⁶", SymbolCategory.SUPERSCRIPT_SUBSCRIPT)
    )

    val fractionAndEquationPresets: List<MathScienceSymbolItem> = listOf(
        MathScienceSymbolItem("a/b", "ভগ্নাংশ (a/b)", SymbolCategory.FRACTIONS_EQUATIONS),
        MathScienceSymbolItem("½", "অর্ধেক (½)", SymbolCategory.FRACTIONS_EQUATIONS),
        MathScienceSymbolItem("¼", "এক-চতুর্থাংশ (¼)", SymbolCategory.FRACTIONS_EQUATIONS),
        MathScienceSymbolItem("¾", "তিন-চতুর্থাংশ (¾)", SymbolCategory.FRACTIONS_EQUATIONS),
        MathScienceSymbolItem("ax + b = 0", "রৈখিক সমীকরণ (ax + b = 0)", SymbolCategory.FRACTIONS_EQUATIONS),
        MathScienceSymbolItem("ax² + bx + c = 0", "দ্বিঘাত সমীকরণ (ax² + bx + c = 0)", SymbolCategory.FRACTIONS_EQUATIONS),
        MathScienceSymbolItem("(a + b)² = a² + 2ab + b²", "বীজগাণিতিক সূত্র", SymbolCategory.FRACTIONS_EQUATIONS),
        MathScienceSymbolItem("sin²θ + cos²θ = 1", "ত্রিকোণমিতিক অভেদ", SymbolCategory.FRACTIONS_EQUATIONS)
    )

    val chemicalFormulaPresets: List<MathScienceSymbolItem> = listOf(
        MathScienceSymbolItem("H₂O", "জল (H₂O)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("CO₂", "কার্বন ডাই-অক্সাইড (CO₂)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("H₂SO₄", "সালফিউরিক অ্যাসিড (H₂SO₄)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("O₂", "অক্সিজেন (O₂)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("NH₃", "অ্যামোনিয়া (NH₃)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("NaCl", "সোডিয়াম ক্লোরাইড (NaCl)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("CaCO₃", "ক্যালসিয়াম কার্বনেট (CaCO₃)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("→", "বিক্রিয়া তীর (→)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("⇌", "উভমুখী বিক্রিয়া (⇌)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("↑", "গ্যাস নির্গমন (↑)", SymbolCategory.CHEMICAL_EQUATIONS),
        MathScienceSymbolItem("↓", "অধঃক্ষেপ (↓)", SymbolCategory.CHEMICAL_EQUATIONS)
    )

    val scienceUnitPresets: List<MathScienceSymbolItem> = listOf(
        MathScienceSymbolItem("m/s", "বেগ (m/s)", SymbolCategory.SCIENCE_UNITS),
        MathScienceSymbolItem("m/s²", "ত্বরণ (m/s²)", SymbolCategory.SCIENCE_UNITS),
        MathScienceSymbolItem("kg·m/s", "ভরবেগ (kg·m/s)", SymbolCategory.SCIENCE_UNITS),
        MathScienceSymbolItem("N/m²", "চাপ (N/m²)", SymbolCategory.SCIENCE_UNITS),
        MathScienceSymbolItem("Ω", "ওহম (Ω)", SymbolCategory.SCIENCE_UNITS),
        MathScienceSymbolItem("°C", "সেলসিয়াস (°C)", SymbolCategory.SCIENCE_UNITS),
        MathScienceSymbolItem("K", "কেলভিন (K)", SymbolCategory.SCIENCE_UNITS),
        MathScienceSymbolItem("[MLT⁻²]", "বলের মাত্রা [MLT⁻²]", SymbolCategory.SCIENCE_UNITS),
        MathScienceSymbolItem("[ML²T⁻²]", "কার্যের মাত্রা [ML²T⁻²]", SymbolCategory.SCIENCE_UNITS)
    )

    fun getAllSymbolsByCategory(category: SymbolCategory): List<MathScienceSymbolItem> {
        return when (category) {
            SymbolCategory.MATH_SYMBOLS -> coreMathSymbols
            SymbolCategory.SUPERSCRIPT_SUBSCRIPT -> superscriptSubscriptPresets
            SymbolCategory.FRACTIONS_EQUATIONS -> fractionAndEquationPresets
            SymbolCategory.CHEMICAL_EQUATIONS -> chemicalFormulaPresets
            SymbolCategory.SCIENCE_UNITS -> scienceUnitPresets
        }
    }

    /**
     * Converts digits and supported Latin exponent characters to Unicode superscript.
     * Example: toSuperscript("x", "2") -> "x²", toSuperscript("x", "n") -> "xⁿ"
     */
    fun toSuperscript(base: String, exponent: String): String {
        val convertedExp = buildString(exponent.length) {
            for (ch in exponent) {
                append(superscriptMap[ch] ?: ch)
            }
        }
        return "$base$convertedExp"
    }

    /**
     * Converts digits and supported Latin subscript characters to Unicode subscript.
     * Example: toSubscript("a", "1") -> "a₁", toSubscript("a", "2") -> "a₂"
     */
    fun toSubscript(base: String, sub: String): String {
        val convertedSub = buildString(sub.length) {
            for (ch in sub) {
                append(subscriptMap[ch] ?: ch)
            }
        }
        return "$base$convertedSub"
    }

    /**
     * Formats numerator and denominator as a clean inline fraction (e.g., "a/b" or "(x+1)/(x-1)").
     */
    fun formatFraction(numerator: String, denominator: String): String {
        val numClean = numerator.trim()
        val denClean = denominator.trim()
        if (numClean.isEmpty() || denClean.isEmpty()) return "$numClean/$denClean"
        val numFormatted = if (numClean.contains(' ') || numClean.contains('+') || numClean.contains('-')) "($numClean)" else numClean
        val denFormatted = if (denClean.contains(' ') || denClean.contains('+') || denClean.contains('-')) "($denClean)" else denClean
        return "$numFormatted/$denFormatted"
    }

    /**
     * Formats linear or quadratic algebraic equations cleanly.
     */
    fun formatEquation(lhs: String, rhs: String = "0"): String {
        return "${lhs.trim()} = ${rhs.trim()}"
    }

    /**
     * Converts plain ASCII chemical formulas like "H2O", "CO2", "H2SO4", "Ca(OH)2"
     * into proper Unicode subscript chemical notation ("H₂O", "CO₂", "H₂SO₄", "Ca(OH)₂").
     */
    fun formatChemicalFormula(asciiFormula: String): String {
        if (asciiFormula.isBlank()) return asciiFormula
        val sb = StringBuilder(asciiFormula.length)
        for (i in asciiFormula.indices) {
            val ch = asciiFormula[i]
            val prev = if (i > 0) asciiFormula[i - 1] else ' '
            if (ch.isDigit() && (prev.isLetter() || prev == ')' || subscriptMap.values.contains(prev))) {
                sb.append(subscriptMap[ch] ?: ch)
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Inserts a mathematical/scientific symbol or snippet into existing text without corrupting
     * UTF-16 surrogate pairs or Bengali Unicode clusters (যুক্তাক্ষর, কার-ফলা, রেফ, হসন্ত).
     */
    fun insertSymbolPreservingBengaliUnicode(
        originalText: String,
        symbolOrSnippet: String,
        insertIndex: Int = originalText.length
    ): String {
        val safeIndex = insertIndex.coerceIn(0, originalText.length)
        // Avoid splitting right before a Bengali combining mark (কার, হসন্ত, চন্দ্রবিন্দু, ফলা)
        var adjustedIndex = safeIndex
        while (adjustedIndex < originalText.length && isBengaliCombiningOrDependentMark(originalText[adjustedIndex])) {
            adjustedIndex++
        }
        return buildString(originalText.length + symbolOrSnippet.length) {
            append(originalText.substring(0, adjustedIndex))
            append(symbolOrSnippet)
            append(originalText.substring(adjustedIndex))
        }
    }

    /**
     * Checks whether a character is a Bengali dependent vowel sign (কার), hasanta (্),
     * chandrabindu (ঁ), anusvara (ং), visarga (ঃ), or nukta (়) that must stay attached to its base consonant.
     */
    fun isBengaliCombiningOrDependentMark(ch: Char): Boolean {
        val code = ch.code
        return code in 0x0981..0x0983 ||
            code == 0x09BC ||
            code in 0x09BE..0x09CD ||
            code == 0x09D7 ||
            code in 0x09E2..0x09E3
    }

    /**
     * Verifies that Bengali Unicode text contains no replacement characters (\uFFFD)
     * and no orphaned dependent vowel signs or hasanta at index 0 or immediately after whitespace.
     */
    fun verifyBengaliUnicodeIntegrity(text: String): Boolean {
        if (text.contains('\uFFFD')) return false
        for (i in text.indices) {
            val ch = text[i]
            if (ch.code in 0x09BE..0x09CD) {
                if (i == 0) return false
                val prev = text[i - 1]
                // Previous char must be within Bengali block (base consonant, independent letter, or nukta)
                if (prev.code !in 0x0980..0x09FF) return false
            }
        }
        return true
    }
}

object SubjectQuestionTemplateCatalog {

    private val primaryClasses: Set<WbClassLevel> = setOf(
        WbClassLevel.CLASS_I,
        WbClassLevel.CLASS_II,
        WbClassLevel.CLASS_III,
        WbClassLevel.CLASS_IV
    )

    private val upperPrimaryClasses: Set<WbClassLevel> = setOf(
        WbClassLevel.CLASS_V,
        WbClassLevel.CLASS_VI,
        WbClassLevel.CLASS_VII,
        WbClassLevel.CLASS_VIII
    )

    private val secondaryClasses: Set<WbClassLevel> = setOf(
        WbClassLevel.CLASS_IX,
        WbClassLevel.CLASS_X
    )

    private val higherSecondaryClasses: Set<WbClassLevel> = setOf(
        WbClassLevel.CLASS_XI,
        WbClassLevel.CLASS_XII
    )

    private val upperPrimaryToHsClasses: Set<WbClassLevel> =
        upperPrimaryClasses + secondaryClasses + higherSecondaryClasses

    private val secondaryAndHsClasses: Set<WbClassLevel> =
        secondaryClasses + higherSecondaryClasses

    private val allClasses: Set<WbClassLevel> = WbClassLevel.entries.toSet()

    // Expandable registry for additional WBCHSE or custom subjects
    private val customSubjectTemplatesRegistry: MutableMap<String, MutableList<SubjectQuestionTemplate>> =
        mutableMapOf()

    private val builtInTemplates: List<SubjectQuestionTemplate> = listOf(
        // =====================================================================
        // ১. বাংলা (BENGALI)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "BN_PROSE",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "গদ্য (Prose)",
            subcategoryNameEn = "Prose",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 3.0,
            defaultAnswerLines = 6,
            defaultInstructionBn = "পাঠ্য গদ্যাংশ অনুসরণে নিচের প্রশ্নগুলির উত্তর দাও।",
            sampleStarterPrompt = "“উদ্ধৃত অংশটির বক্তা কে? কোন প্রসঙ্গে এই উক্তিটি করা হয়েছে?”",
            formattingRuleBn = "উদ্ধৃতি চিহ্ন (“ ”) এবং মূল গদ্য ও লেখকের নাম স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_POETRY",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "পদ্য / কবিতা (Poetry)",
            subcategoryNameEn = "Poetry",
            defaultWrittenSubtype = WrittenQuestionSubtype.EXPLANATORY,
            defaultMarks = 3.0,
            defaultAnswerLines = 6,
            defaultInstructionBn = "পাঠ্য কবিতা অবলম্বনে সপ্রসঙ্গ ব্যাখ্যা ও বিশ্লেষণমূলক উত্তর দাও।",
            sampleStarterPrompt = "“চরণটির অন্তর্নিহিত তাৎপর্য বিশ্লেষণ করো।”",
            formattingRuleBn = "কবিতার পঙ্‌ক্তি উদ্ধৃত করার সময় চরণ বিভাজন অক্ষুণ্ণ রাখুন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_DRAMA",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "নাটক (Drama)",
            subcategoryNameEn = "Drama",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 4.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "পাঠ্য নাট্যাংশ থেকে চরিত্র ও সংলাপ বিশ্লেষণ করে উত্তর দাও (কমবেশি ১৫০ শব্দ)।",
            sampleStarterPrompt = "নাট্যাংশ অবলম্বনে চরিত্রটির বৈশিষ্ট্য আলোচনা করো।",
            formattingRuleBn = "সংলাপ ও বক্তার নাম উল্লেখ করে নাট্যমুহূর্ত বিশ্লেষণ করুন।",
            applicableClassLevels = secondaryAndHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_SUPPLEMENTARY",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "সহায়ক পাঠ (Supplementary Reader)",
            subcategoryNameEn = "Supplementary Reader",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "সহায়ক পাঠ থেকে যেকোনো একটি প্রশ্নের উত্তর দাও।",
            sampleStarterPrompt = "সহায়ক পাঠের ঘটনাপ্রবাহ অবলম্বনে চরিত্রটির ভূমিকা আলোচনা করো।",
            formattingRuleBn = "উপন্যাস বা সহায়ক গ্রন্থের প্রাসঙ্গিক ঘটনা উল্লেখ আবশ্যক।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_AUTHOR_INTRO",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "কবি ও সাহিত্যিক পরিচিতি",
            subcategoryNameEn = "Author & Poet Introduction",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "পূর্ণবাক্যে উত্তর দাও।",
            sampleStarterPrompt = "পাঠ্য রচনাটির মূল কাব্যগ্রন্থ বা উৎস গ্রন্থের নাম লেখো।",
            formattingRuleBn = "গ্রন্থের নাম একক উদ্ধৃতি চিহ্নের (‘ ’) মধ্যে রাখুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_GRAMMAR",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "ব্যাকরণ ও নির্মিতি (Grammar)",
            subcategoryNameEn = "Grammar",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "নির্দেশ অনুযায়ী ব্যাকরণগত প্রশ্নগুলির উত্তর দাও (কারক, সমাস, সন্ধি, বাচ্য, বাক্য পরিবর্তন)।",
            sampleStarterPrompt = "নিম্নরেখ পদটির কারক ও বিভক্তি নির্ণয় করো / ব্যাসবাক্যসহ সমাসের নাম লেখো।",
            formattingRuleBn = "বিবেচ্য পদের নিচে দাগ বা উদ্ধৃতি চিহ্ন ব্যবহার করুন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_COMPREHENSION",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "বোধপরীক্ষণ (Comprehension)",
            subcategoryNameEn = "Comprehension",
            defaultWrittenSubtype = WrittenQuestionSubtype.PASSAGE,
            defaultMarks = 4.0,
            defaultAnswerLines = 6,
            defaultInstructionBn = "নিচের অনুচ্ছেদটি মনোযোগ দিয়ে পড়ে প্রশ্নগুলির উত্তর নিজের ভাষায় লেখো।",
            sampleStarterPrompt = "অনুচ্ছেদটি পড়ে প্রদত্ত প্রশ্নগুলির সংক্ষিপ্ত উত্তর দাও:",
            formattingRuleBn = "উদ্দীপক ঘরে অনুচ্ছেদ এবং মূল প্রশ্নে (ক), (খ), (গ) উপ-প্রশ্ন দিন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_PARAGRAPH",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "অনুচ্ছেদ রচনা (Paragraph Writing)",
            subcategoryNameEn = "Paragraph Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 5.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "যেকোনো একটি বিষয়ে অনুচ্ছেদ রচনা করো।",
            sampleStarterPrompt = "একটি অনুচ্ছেদ রচনা করো: বাংলার উৎসব / পরিবেশ দূষণ ও তার প্রতিকার।",
            formattingRuleBn = "একক অনুচ্ছেদে সুসংবদ্ধ ভাষায় রচনা করুন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_LETTER",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "পত্র রচনা (Letter Writing)",
            subcategoryNameEn = "Letter Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "যথাযথ কাঠামো অনুসরণ করে পত্র রচনা করো।",
            sampleStarterPrompt = "বিদ্যালয়ের গ্রন্থাগারে বইয়ের সংখ্যা বৃদ্ধির আবেদন জানিয়ে প্রধান শিক্ষকের কাছে একটি পত্র লেখো।",
            formattingRuleBn = "পত্রের শিরোনাম, সম্বোধন, মূল বক্তব্য ও ইতি/স্বাক্ষর স্থান স্পষ্ট রাখুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_DIALOGUE",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "সংলাপ রচনা (Dialogue Writing)",
            subcategoryNameEn = "Dialogue Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "কমবেশি ১৫০ শব্দে একটি কাল্পনিক সংলাপ রচনা করো।",
            sampleStarterPrompt = "বৃক্ষরোপণের উপযোগিতা বিষয়ে দুই বন্ধুর মধ্যে একটি কাল্পনিক সংলাপ রচনা করো।",
            formattingRuleBn = "চরিত্রের নাম ও কোলন (:) দিয়ে সংলাপের ধারাবাহিকতা বজায় রাখুন।",
            applicableClassLevels = secondaryAndHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_REPORT",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "প্রতিবেদন রচনা (Report Writing)",
            subcategoryNameEn = "Report Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "সংবাদপত্রে প্রকাশের উপযোগী একটি প্রতিবেদন রচনা করো (কমবেশি ১৫০ শব্দ)।",
            sampleStarterPrompt = "তোমার বিদ্যালয়ে অনুষ্ঠিত বিজ্ঞান প্রদর্শনী বিষয়ে একটি সংবাদপত্র প্রতিবেদন রচনা করো।",
            formattingRuleBn = "শিরোনাম, নিজস্ব সংবাদদাতা, স্থান ও তারিখ উল্লেখ আবশ্যক।",
            applicableClassLevels = secondaryAndHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_ESSAY",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "প্রবন্ধ রচনা (Essay Writing)",
            subcategoryNameEn = "Essay Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.ESSAY,
            defaultMarks = 10.0,
            defaultAnswerLines = 20,
            defaultInstructionBn = "প্রদত্ত সূত্র ও তথ্য অবলম্বনে যেকোনো একটি বিষয়ে প্রবন্ধ রচনা করো (কমবেশি ৪০০ শব্দ)।",
            sampleStarterPrompt = "প্রবন্ধ রচনা করো: দৈনন্দিন জীবনে বিজ্ঞান / বাংলার ঋতুবৈচিত্র্য।",
            formattingRuleBn = "ভূমিকা, মূল পর্বে উপ-শিরোনাম এবং উপসংহারসহ প্রবন্ধ সাজান।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "BN_TRANSLATION",
            subjectKey = "বাংলা",
            subjectNameBn = "বাংলা",
            subcategoryNameBn = "বঙ্গানুবাদ (Translation to Bengali)",
            subcategoryNameEn = "Translation to Bengali",
            defaultWrittenSubtype = WrittenQuestionSubtype.PASSAGE,
            defaultMarks = 4.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "নিচের ইংরেজি অনুচ্ছেদটির ভাবানুগ বঙ্গানুবাদ করো।",
            sampleStarterPrompt = "Translate into Bengali: Honesty is a great virtue. An honest person is respected by all.",
            formattingRuleBn = "উদ্দীপক ঘরে ইংরেজি অনুচ্ছেদটি দিন এবং সহজ-সাবলীল বাংলায় অনুবাদ নির্দেশ করুন।",
            applicableClassLevels = secondaryAndHsClasses
        ),

        // =====================================================================
        // ২. ENGLISH
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "EN_SEEN_COMP",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Seen Comprehension",
            subcategoryNameEn = "Seen Comprehension",
            defaultWrittenSubtype = WrittenQuestionSubtype.PASSAGE,
            defaultMarks = 5.0,
            defaultAnswerLines = 6,
            defaultInstructionBn = "Read the passage carefully and answer the questions that follow.",
            sampleStarterPrompt = "Complete the following sentences with information from the text:",
            formattingRuleBn = "পাঠ্যবইয়ের নির্ধারিত গদ্য/পদ্য অংশ উদ্দীপক ঘরে সংযুক্ত করুন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_UNSEEN_COMP",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Unseen Comprehension",
            subcategoryNameEn = "Unseen Comprehension",
            defaultWrittenSubtype = WrittenQuestionSubtype.PASSAGE,
            defaultMarks = 10.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "Read the following unseen passage and answer the questions given below.",
            sampleStarterPrompt = "State whether the following statements are True or False. Provide supporting sentences:",
            formattingRuleBn = "Unseen অনুচ্ছেদ উদ্দীপক ঘরে দিন এবং T/F বা সংক্ষিপ্ত প্রশ্ন যুক্ত করুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_GRAMMAR",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Grammar (Do as Directed)",
            subcategoryNameEn = "Grammar",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "Do as directed (Voice change, Narration, Joining, Transformation, Articles & Prepositions).",
            sampleStarterPrompt = "Change the voice / Turn into indirect speech / Join into a single sentence.",
            formattingRuleBn = "প্রশ্নের শেষে বন্ধনীর মধ্যে গ্রামার নির্দেশিকা উল্লেখ করুন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_VOCABULARY",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Vocabulary & Phrasal Verbs",
            subcategoryNameEn = "Vocabulary",
            defaultWrittenSubtype = WrittenQuestionSubtype.FILL_IN_BLANKS,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "Find words from the unseen passage which mean the following / Replace with proper Phrasal Verbs.",
            sampleStarterPrompt = "Choose the correct phrasal verb from the list given below:",
            formattingRuleBn = "প্রয়োজনে প্রদত্ত তালিকা (List of Phrasal Verbs) উদ্দীপকে উল্লেখ করুন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_PARAGRAPH",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Paragraph Writing",
            subcategoryNameEn = "Paragraph Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 10.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "Write a paragraph in about 100 words based on the following points.",
            sampleStarterPrompt = "Write a paragraph on 'The Value of Early Rising' using the hints given below:",
            formattingRuleBn = "Hints/Points গুলি উদ্দীপক ঘরে হাইফেন (-) দিয়ে সাজিয়ে দিন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_LETTER",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Letter Writing (Formal / Informal)",
            subcategoryNameEn = "Letter Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 10.0,
            defaultAnswerLines = 14,
            defaultInstructionBn = "Write a letter within 100 words using the given points.",
            sampleStarterPrompt = "Write a letter to the Headmaster/Headmistress or to the Editor of an English daily.",
            formattingRuleBn = "Sender's address, Date, Salutation, Body, Subscription-এর জন্য পর্যাপ্ত স্থান রাখুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_NOTICE",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Notice Writing",
            subcategoryNameEn = "Notice Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 10.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "Write a notice in about 100 words as the Secretary of your school club.",
            sampleStarterPrompt = "As the Cultural Secretary of your school, write a notice inviting students to participate in the Annual Sports.",
            formattingRuleBn = "NOTICE শিরোনাম, Date, Ref No. এবং Countersigned-এর নিয়ম অনুসরণ করুন।",
            applicableClassLevels = secondaryAndHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_REPORT",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Report Writing",
            subcategoryNameEn = "Report Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 10.0,
            defaultAnswerLines = 14,
            defaultInstructionBn = "Write a newspaper report in about 100–120 words based on the given points.",
            sampleStarterPrompt = "Write a newspaper report on an awareness camp organized in your locality using the following points:",
            formattingRuleBn = "Headline, By a Staff Reporter, Place ও Date উল্লেখ করার নির্দেশ দিন।",
            applicableClassLevels = secondaryAndHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_BIOGRAPHY",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Biography Writing",
            subcategoryNameEn = "Biography Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 10.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "Write a short biography in about 100 words based on the given points.",
            sampleStarterPrompt = "Write a biography of Ishwar Chandra Vidyasagar based on the following points:",
            formattingRuleBn = "জন্ম, শিক্ষা, কর্মজীবন ও অবদানের পয়েন্টগুলো উদ্দীপকে দিন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_STORY",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Story Writing",
            subcategoryNameEn = "Story Writing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 10.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "Write a readable story based on the following outlines and add a suitable title and moral.",
            sampleStarterPrompt = "Develop the following outlines into a complete story and add a suitable title:",
            formattingRuleBn = "Title এবং Moral যুক্ত করার জন্য নির্দেশনায় স্পষ্ট উল্লেখ রাখুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EN_TRANSLATION",
            subjectKey = "English",
            subjectNameBn = "English (ইংরেজি)",
            subcategoryNameBn = "Translation",
            subcategoryNameEn = "Translation",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 5.0,
            defaultAnswerLines = 6,
            defaultInstructionBn = "Translate the following sentences into English.",
            sampleStarterPrompt = "নিচের বাক্যগুলি ইংরেজিতে অনুবাদ করো:",
            formattingRuleBn = "প্রতিটি বাক্য স্পষ্টভাবে পৃথক লাইনে সাজান।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),

        // =====================================================================
        // ৩. গণিত (MATHEMATICS)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "MATH_ARITHMETIC",
            subjectKey = "গণিত",
            subjectNameBn = "গণিত",
            subcategoryNameBn = "পাটিগণিত (Arithmetic)",
            subcategoryNameEn = "Arithmetic",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "পাটিগণিতের সমস্যাগুলির ধাপে ধাপে সমাধান করো।",
            sampleStarterPrompt = "বার্ষিক শতকরা ৬ টাকা সরল সুদের হারে কত বছরে কোনো আসল সুদে-আসলে দ্বিগুণ হবে?",
            formattingRuleBn = "একক (টাকা, বছর, %) এবং প্রদত্ত রাশি স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = allClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "MATH_ALGEBRA",
            subjectKey = "গণিত",
            subjectNameBn = "গণিত",
            subcategoryNameBn = "বীজগণিত (Algebra)",
            subcategoryNameEn = "Algebra",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 3.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "নিচের বীজগাণিতিক সমস্যাটির সমাধান করো।",
            sampleStarterPrompt = "সমাধান করো: ax² + bx + c = 0 (যেখানে a ≠ 0) অথবা x + 1/x = 3 হলে x² + 1/x² = কত?",
            formattingRuleBn = "ঘাত (x², x³), পাদচিহ্ন (a₁, a₂) ও সমীকরণ টুলবার ব্যবহার করুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "MATH_GEOMETRY",
            subjectKey = "গণিত",
            subjectNameBn = "গণিত",
            subcategoryNameBn = "জ্যামিতি সংক্ষিপ্ত সমস্যা (Geometry)",
            subcategoryNameEn = "Geometry",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 5,
            defaultInstructionBn = "জ্যামিতিক যুক্তিসহ সংক্ষিপ্ত উত্তর দাও।",
            sampleStarterPrompt = "△ABC-এ AB = AC এবং ∠BAC = 70° হলে ∠ABC-এর মান নির্ণয় করো।",
            formattingRuleBn = "জ্যামিতিক চিহ্ন (△, ∠, ⊥, ∥, °) সঠিকভাবে ব্যবহার করুন।",
            applicableClassLevels = allClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "MATH_THEOREM",
            subjectKey = "গণিত",
            subjectNameBn = "গণিত",
            subcategoryNameBn = "উপপাদ্য প্রমাণ (Theorem Proof)",
            subcategoryNameEn = "Theorem Proof",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 14,
            defaultInstructionBn = "চিত্রসহ যুক্তি দিয়ে উপপাদ্যটি প্রমাণ করো।",
            sampleStarterPrompt = "প্রমাণ করো যে, অর্ধবৃত্তস্থ কোণ সমকোণ (∠ACB = 90°)।",
            formattingRuleBn = "প্রদত্ত, প্রামাণ্য, অঙ্কন এবং প্রমাণ — এই ৪টি ধাপ উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "MATH_CONSTRUCTION",
            subjectKey = "গণিত",
            subjectNameBn = "গণিত",
            subcategoryNameBn = "সম্পাদ্য অঙ্কন (Construction)",
            subcategoryNameEn = "Geometric Construction",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "কেবলমাত্র অঙ্কন চিহ্ন দিতে হবে (অঙ্কন প্রণালি লেখার প্রয়োজন নেই)।",
            sampleStarterPrompt = "6 সেমি বাহুবিশিষ্ট একটি সমবাহু ত্রিভুজ অঙ্কন করো এবং ত্রিভুজটির পরিবৃত্ত অঙ্কন করো।",
            formattingRuleBn = "বাহুর দৈর্ঘ্য ও কোণের পরিমাপ (°/সেমি) স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "MATH_TRIGONOMETRY",
            subjectKey = "গণিত",
            subjectNameBn = "গণিত",
            subcategoryNameBn = "ত্রিকোণমিতি (Trigonometry)",
            subcategoryNameEn = "Trigonometry",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 3.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "ত্রিকোণমিতিক অভেদ ও উচ্চতা-দূরত্বের সমস্যা সমাধান করো।",
            sampleStarterPrompt = "যদি sinθ + cosθ = √2 হয়, তবে প্রমাণ করো যে tanθ + cotθ = 2।",
            formattingRuleBn = "θ, °, √, sin²θ, cos²θ চিহ্নসমূহ টুলবার থেকে ব্যবহার করুন।",
            applicableClassLevels = secondaryAndHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "MATH_MENSURATION",
            subjectKey = "গণিত",
            subjectNameBn = "গণিত",
            subcategoryNameBn = "পরিমিতি (Mensuration)",
            subcategoryNameEn = "Mensuration",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 4.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "ক্ষেত্রফল ও আয়তন সংক্রান্ত সমস্যাটির সমাধান করো।",
            sampleStarterPrompt = "একটি লম্ব বৃত্তাকার চোঙের ভূমির ব্যাসার্ধ r একক এবং উচ্চতা h একক হলে বক্রতলের ক্ষেত্রফল 2πrh বর্গএকক নির্ণয় করো।",
            formattingRuleBn = "π, বর্গএকক (cm²/m²) ও ঘনএকক (cm³/m³) স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "MATH_STATISTICS",
            subjectKey = "গণিত",
            subjectNameBn = "গণিত",
            subcategoryNameBn = "রাশিবিজ্ঞান (Statistics)",
            subcategoryNameEn = "Statistics",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 4.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "প্রদত্ত পরিসংখ্যা বিভাজন ছক থেকে গড় / মধ্যমা / সংখ্যাগুরু মান নির্ণয় করো।",
            sampleStarterPrompt = "নিচের পরিসংখ্যা বিভাজন ছক থেকে যৌগিক গড় (x̄ = ∑fᵢxᵢ / ∑fᵢ) নির্ণয় করো:",
            formattingRuleBn = "∑, x₁, f₁ এবং পরিসংখ্যা ছক উদ্দীপকে সুশৃঙ্খলভাবে লিখুন।",
            applicableClassLevels = secondaryAndHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "MATH_FORMULA_SHORT",
            subjectKey = "গণিত",
            subjectNameBn = "গণিত",
            subcategoryNameBn = "সূত্র ও সংক্ষিপ্ত গাণিতিক সমস্যা",
            subcategoryNameEn = "Formula & Short Numericals",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "সংক্ষিপ্ত গাণিতিক উত্তর বা সূত্রটি লেখো।",
            sampleStarterPrompt = "(a + b)² - (a - b)² = কত?",
            formattingRuleBn = "বীজগাণিতিক ও গাণিতিক চিহ্নসমূহ স্পষ্টভাবে ব্যবহার করুন।",
            applicableClassLevels = allClasses,
            requiresMathScienceToolbar = true
        ),

        // =====================================================================
        // ৪. ভৌতবিজ্ঞান (PHYSICAL SCIENCE)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "PHYS_FORMULA_LAW",
            subjectKey = "ভৌতবিজ্ঞান",
            subjectNameBn = "ভৌতবিজ্ঞান",
            subcategoryNameBn = "সূত্র ও বৈজ্ঞানিক নীতি (Formula & Laws)",
            subcategoryNameEn = "Formula & Laws",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "সূত্রটি বিবৃত করো এবং গাণিতিক রূপটি লেখো।",
            sampleStarterPrompt = "বয়েলের সূত্রটি বিবৃত করো এবং এর গাণিতিক রূপ (PV = ধ্রুবক) লেখো।",
            formattingRuleBn = "গাণিতিক চলরাশিগুলির পরিচয় উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "PHYS_CHEMICAL_EQ",
            subjectKey = "ভৌতবিজ্ঞান",
            subjectNameBn = "ভৌতবিজ্ঞান",
            subcategoryNameBn = "রাসায়নিক সমীকরণ (Chemical Equations)",
            subcategoryNameEn = "Chemical Equations",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "সমতাবিধানসহ রাসায়নিক সমীকরণ লেখো।",
            sampleStarterPrompt = "জিংকের সঙ্গে লঘু সালফিউরিক অ্যাসিডের (H₂SO₄) বিক্রিয়ার সমতাবিধানসহ সমীকরণ লেখো: Zn + H₂SO₄ → ZnSO₄ + H₂↑",
            formattingRuleBn = "রাসায়নিক সংকেতে পাদচিহ্ন (H₂O, CO₂, H₂SO₄) এবং তীরচিহ্ন (→, ⇌, ↑, ↓) ব্যবহার করুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "PHYS_UNITS_DIMENSIONS",
            subjectKey = "ভৌতবিজ্ঞান",
            subjectNameBn = "ভৌতবিজ্ঞান",
            subcategoryNameBn = "একক ও মাত্রা (Units & Dimensions)",
            subcategoryNameEn = "Units & Dimensions",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "SI একক ও মাত্রীয় সংকেত উল্লেখ করো।",
            sampleStarterPrompt = "বল ও চাপের SI একক (N এবং N/m²) ও মাত্রীয় সংকেত ([MLT⁻²]) লেখো।",
            formattingRuleBn = "একক ও মাত্রায় সূচক (m/s², [MLT⁻²]) সঠিকভাবে ব্যবহার করুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "PHYS_NUMERICAL",
            subjectKey = "ভৌতবিজ্ঞান",
            subjectNameBn = "ভৌতবিজ্ঞান",
            subcategoryNameBn = "গাণিতিক সমস্যা (Numerical Problems)",
            subcategoryNameEn = "Numerical Problems",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 3.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "সূত্র ও এককসহ গাণিতিক সমস্যাটির সমাধান করো।",
            sampleStarterPrompt = "220V লাইনে একটি বৈদ্যুতিক বাতির রোধ 440Ω হলে তড়িৎপ্রবাহমাত্রা কত হবে?",
            formattingRuleBn = "প্রদত্ত রাশির মান ও SI একক স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "PHYS_SHORT",
            subjectKey = "ভৌতবিজ্ঞান",
            subjectNameBn = "ভৌতবিজ্ঞান",
            subcategoryNameBn = "সংক্ষিপ্ত উত্তর (Short Answer)",
            subcategoryNameEn = "Short Answer",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "দু-তিনটি বাক্যে সংক্ষিপ্ত ও যথাযথ উত্তর দাও।",
            sampleStarterPrompt = "আদর্শ গ্যাস ও বাস্তব গ্যাসের মধ্যে দুটি প্রধান পার্থক্য লেখো।",
            formattingRuleBn = "বৈজ্ঞানিক যুক্তি সংক্ষিপ্ত ও সুনির্দিষ্ট রাখুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "PHYS_LONG_ANALYTICAL",
            subjectKey = "ভৌতবিজ্ঞান",
            subjectNameBn = "ভৌতবিজ্ঞান",
            subcategoryNameBn = "দীর্ঘ ও বিশ্লেষণধর্মী উত্তর",
            subcategoryNameEn = "Long & Analytical Answer",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 3.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "বিভাগ ‘ঘ’-এর প্রশ্নগুলির ক্ষেত্রে (২+১ বা ১+২) নম্বর বিভাজন অনুযায়ী উত্তর দাও।",
            sampleStarterPrompt = "ওহমের সূত্রটি লেখো এবং রোধের ওপর উষ্ণতার প্রভাব ব্যাখ্যা করো। (২+১)",
            formattingRuleBn = "প্রশ্নের শেষে নম্বর বিভাজন (যেমন: ২+১ = ৩) উল্লেখ করুন।",
            applicableClassLevels = secondaryAndHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "PHYS_DIAGRAM",
            subjectKey = "ভৌতবিজ্ঞান",
            subjectNameBn = "ভৌতবিজ্ঞান",
            subcategoryNameBn = "চিত্রভিত্তিক প্রশ্ন (Ray / Circuit Diagram)",
            subcategoryNameEn = "Diagram-Based Question",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 3.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "পরিচ্ছন্ন রশ্মিচিত্র / বর্তনী চিত্র অঙ্কন করে ব্যাখ্যা করো।",
            sampleStarterPrompt = "উত্তল লেন্স দ্বারা সদ ও বিবর্ধিত প্রতিবিম্ব গঠনের রশ্মিচিত্র অঙ্কন করো।",
            formattingRuleBn = "চিত্রে রশ্মির অভিমুখ (→) ও বিন্দু চিহ্নিতকরণের নির্দেশ দিন।",
            applicableClassLevels = secondaryAndHsClasses,
            requiresMathScienceToolbar = true
        ),

        // =====================================================================
        // ৫. জীবনবিজ্ঞান (LIFE SCIENCE)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "LIFE_DEFINITION",
            subjectKey = "জীবনবিজ্ঞান",
            subjectNameBn = "জীবনবিজ্ঞান",
            subcategoryNameBn = "সংজ্ঞা ও জীববৈজ্ঞানিক পরিভাষা",
            subcategoryNameEn = "Definitions & Biological Terms",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "একটি বাক্যে সংজ্ঞা বা উদাহরণসহ উত্তর দাও।",
            sampleStarterPrompt = "ট্রপিক চলন কাকে বলে? উদাহরণ দাও।",
            formattingRuleBn = "উদাহরণ ও বিজ্ঞানসম্মত নাম স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "LIFE_DIFFERENCE",
            subjectKey = "জীবনবিজ্ঞান",
            subjectNameBn = "জীবনবিজ্ঞান",
            subcategoryNameBn = "পার্থক্য নির্ণয় (Distinguish Between)",
            subcategoryNameEn = "Distinguish / Differences",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 5,
            defaultInstructionBn = "নির্দেশিত বিষয়ের ভিত্তিতে দুটি পার্থক্য লেখো।",
            sampleStarterPrompt = "নিম্নলিখিত বিষয়ে মাইটোসিস ও মিয়োসিস কোশ বিভাজনের মধ্যে পার্থক্য লেখো: (ক) সম্পাদনের স্থান (খ) ক্রোমোজোম সংখ্যা।",
            formattingRuleBn = "পার্থক্যের ভিত্তি (Basis of difference) প্রশ্নে উল্লেখ করা বোর্ড স্টাইলের আদর্শ নিয়ম।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "LIFE_PROCESS",
            subjectKey = "জীবনবিজ্ঞান",
            subjectNameBn = "জীবনবিজ্ঞান",
            subcategoryNameBn = "জৈবিক প্রক্রিয়া (Biological Processes)",
            subcategoryNameEn = "Biological Processes",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "জৈবিক প্রক্রিয়াটির ধাপসমূহ ও গুরুত্ব ব্যাখ্যা করো।",
            sampleStarterPrompt = "সালোকসংশ্লেষের আলোক দশা ও অন্ধকার দশার প্রধান ঘটনাগুলি ব্যাখ্যা করো (6CO₂ + 12H₂O → C₆H₁₂O₆ + 6O₂ + 6H₂O)।",
            formattingRuleBn = "প্রয়োজনে জৈব রাসায়নিক সমীকরণ ও শব্দছক যুক্ত করুন।",
            applicableClassLevels = upperPrimaryToHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "LIFE_DIAGRAM_DRAW",
            subjectKey = "জীবনবিজ্ঞান",
            subjectNameBn = "জীবনবিজ্ঞান",
            subcategoryNameBn = "চিত্র অঙ্কন (Biological Diagram)",
            subcategoryNameEn = "Biological Diagram Drawing",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "পরিচ্ছন্ন বিজ্ঞানসম্মত চিত্র অঙ্কন করো। (৩+২ = ৫)",
            sampleStarterPrompt = "একটি আদর্শ নিউরোনের বিজ্ঞানসম্মত চিত্র অঙ্কন করো।",
            formattingRuleBn = "চিত্র অঙ্কন (৩ নম্বর) ও চিহ্নিতকরণ (২ নম্বর) বিভাজন উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "LIFE_LABELLING",
            subjectKey = "জীবনবিজ্ঞান",
            subjectNameBn = "জীবনবিজ্ঞান",
            subcategoryNameBn = "চিহ্নিতকরণ (Diagram Labelling)",
            subcategoryNameEn = "Diagram Labelling",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "অঙ্কিত চিত্রে নিম্নলিখিত অংশগুলি চিহ্নিত করো: (ক), (খ), (গ), (ঘ)।",
            sampleStarterPrompt = "নিম্নলিখিত অংশগুলি চিহ্নিত করো: (ক) ডেনড্রন (খ) অ্যাক্সন (গ) সোয়ান কোশ (ঘ) র‍্যানভিয়ারের পর্ব।",
            formattingRuleBn = "৪টি চিহ্নিত অংশ (ক, খ, গ, ঘ) স্পষ্টভাবে তালিকাভুক্ত করুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "LIFE_EXPLANATION",
            subjectKey = "জীবনবিজ্ঞান",
            subjectNameBn = "জীবনবিজ্ঞান",
            subcategoryNameBn = "ব্যাখ্যামূলক প্রশ্ন (Explanatory)",
            subcategoryNameEn = "Explanatory Question",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "উদাহরণ ও ছকের সাহায্যে বিশ্লেষণধর্মী উত্তর দাও।",
            sampleStarterPrompt = "মেন্ডেলের একসংকর জনন পরীক্ষাটি চেকার বোর্ডের সাহায্যে ব্যাখ্যা করো। (৩+২)",
            formattingRuleBn = "উপ-প্রশ্ন ও নম্বর বিভাজন স্পষ্ট রাখুন।",
            applicableClassLevels = secondaryAndHsClasses
        ),

        // =====================================================================
        // ৬. ভূগোল (GEOGRAPHY)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "GEO_MAP_POINTING",
            subjectKey = "ভূগোল",
            subjectNameBn = "ভূগোল",
            subcategoryNameBn = "মানচিত্র চিহ্নিতকরণ (Map Pointing)",
            subcategoryNameEn = "Map Pointing",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "প্রদত্ত ভারত / পশ্চিমবঙ্গের রেখা মানচিত্রে উপযুক্ত প্রতীক ও নামসহ চিহ্নিত করো।",
            sampleStarterPrompt = "মানচিত্রে চিহ্নিত করো: (১) আরাবল্লী পর্বত (২) লোকটাক হ্রদ (৩) ভারতের একটি কৃষ্ণমৃত্তিকা অঞ্চল।",
            formattingRuleBn = "মানচিত্র চিহ্নিতকরণের প্রতিটি স্থানের জন্য ১ নম্বর বরাদ্দ রাখুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "GEO_DIAGRAM",
            subjectKey = "ভূগোল",
            subjectNameBn = "ভূগোল",
            subcategoryNameBn = "ভৌগোলিক চিত্র অঙ্কন (Diagram)",
            subcategoryNameEn = "Geographical Diagram",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 12,
            defaultInstructionBn = "চিত্রসহ ভৌগোলিক প্রক্রিয়া ও ভূমিরূপের বর্ণনা দাও।",
            sampleStarterPrompt = "নদীর ক্ষয়কার্যের ফলে গঠিত তিনটি প্রধান ভূমিরূপের চিত্রসহ বর্ণনা দাও।",
            formattingRuleBn = "চিত্র ও ব্যাখ্যার নম্বর বিভাজন স্পষ্ট রাখুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "GEO_GRAPH",
            subjectKey = "ভূগোল",
            subjectNameBn = "ভূগোল",
            subcategoryNameBn = "লেখচিত্র ও গ্রাফ (Chart & Graph)",
            subcategoryNameEn = "Chart & Graph",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "প্রদত্ত উষ্ণতা ও বৃষ্টিপাতের তথ্য থেকে লেখচিত্র বিশ্লেষণ করো।",
            sampleStarterPrompt = "উষ্ণতা (°C) ও বৃষ্টিপাতের (cm) লেখচিত্র থেকে জলবায়ু অঞ্চলটি শনাক্ত করো।",
            formattingRuleBn = "°C, mm/cm এবং অক্ষাংশ/দ্রাঘিমাংশ ডিগ্রি (°) সঠিকভাবে ব্যবহার করুন।",
            applicableClassLevels = secondaryAndHsClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "GEO_TABLE_ANALYSIS",
            subjectKey = "ভূগোল",
            subjectNameBn = "ভূগোল",
            subcategoryNameBn = "সারণি বিশ্লেষণ (Table Data Analysis)",
            subcategoryNameEn = "Table Data Analysis",
            defaultWrittenSubtype = WrittenQuestionSubtype.PASSAGE,
            defaultMarks = 3.0,
            defaultAnswerLines = 6,
            defaultInstructionBn = "প্রদত্ত পরিসংখ্যান সারণিটি পর্যবেক্ষণ করে প্রশ্নগুলির উত্তর দাও।",
            sampleStarterPrompt = "নিচের সারণি থেকে সর্বাধিক উৎপাদনকারী রাজ্য ও তার ভৌগোলিক অনুকূল পরিবেশ লেখো:",
            formattingRuleBn = "উদ্দীপক ঘরে পরিসংখ্যান সারণি উল্লেখ করুন।",
            applicableClassLevels = secondaryAndHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "GEO_REASONING",
            subjectKey = "ভূগোল",
            subjectNameBn = "ভূগোল",
            subcategoryNameBn = "ভৌগোলিক কারণ ব্যাখ্যা (Geographical Reasoning)",
            subcategoryNameEn = "Geographical Reasoning",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 3.0,
            defaultAnswerLines = 6,
            defaultInstructionBn = "ভৌগোলিক কারণ ব্যাখ্যা করো।",
            sampleStarterPrompt = "পশ্চিমবাহিনী নদীগুলির মোহনায় বদ্বীপ গড়ে ওঠেনি কেন — ভৌগোলিক কারণ ব্যাখ্যা করো।",
            formattingRuleBn = "কারণগুলি পয়েন্ট আকারে লেখার নির্দেশ দিন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),

        // =====================================================================
        // ৭. ইতিহাস (HISTORY)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "HIST_CHRONOLOGY",
            subjectKey = "ইতিহাস",
            subjectNameBn = "ইতিহাস",
            subcategoryNameBn = "সাল ও সময়ক্রম (Chronology & Dates)",
            subcategoryNameEn = "Chronology & Dates",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "ঐতিহাসিক ঘটনাটির সাল উল্লেখ করো বা কালানুক্রমে সাজাও।",
            sampleStarterPrompt = "নীল বিদ্রোহ কত খ্রিস্টাব্দে শুরু হয়? / ঘটনাগুলি কালানুক্রমে সাজাও।",
            formattingRuleBn = "খ্রিস্টাব্দ / খ্রিস্টপূর্বাব্দ স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "HIST_SOURCES",
            subjectKey = "ইতিহাস",
            subjectNameBn = "ইতিহাস",
            subcategoryNameBn = "ঐতিহাসিক উপাদান ও উৎস (Historical Sources)",
            subcategoryNameEn = "Historical Sources",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "আধুনিক ভারতের ইতিহাস চর্চার উপাদান হিসেবে গুরুত্ব লেখো।",
            sampleStarterPrompt = "আধুনিক ভারতের ইতিহাস রচনার উপাদান হিসেবে ‘সোমপ্রকাশ’ পত্রিকার গুরুত্ব কী?",
            formattingRuleBn = "পত্রিকা বা গ্রন্থের নাম উদ্ধৃতি চিহ্নে রাখুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "HIST_SHORT",
            subjectKey = "ইতিহাস",
            subjectNameBn = "ইতিহাস",
            subcategoryNameBn = "সংক্ষিপ্ত উত্তর (২ নম্বর - দু-তিনটি বাক্যে)",
            subcategoryNameEn = "Short Answer",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "দুটি বা তিনটি বাক্যে উত্তর দাও।",
            sampleStarterPrompt = "‘মেকলে মিনিট’ কী?",
            formattingRuleBn = "সংক্ষিপ্ত ও তথ্যনিষ্ঠ উত্তর নির্দেশ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "HIST_ANALYTICAL",
            subjectKey = "ইতিহাস",
            subjectNameBn = "ইতিহাস",
            subcategoryNameBn = "বিশ্লেষণধর্মী উত্তর (৪ নম্বর - সাত-আটটি বাক্যে)",
            subcategoryNameEn = "Analytical Answer",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 4.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "সাত বা আটটি বাক্যে বিশ্লেষণধর্মী উত্তর দাও।",
            sampleStarterPrompt = "নারীশিক্ষা প্রসারে ঈশ্বরচন্দ্র বিদ্যাসাগরের অবদান সংক্ষেপে আলোচনা করো।",
            formattingRuleBn = "WBBSE বিভাগ ‘ঘ’-এর ৪ নম্বরের বিশ্লেষণধর্মী কাঠামো অনুসরণ করুন।",
            applicableClassLevels = secondaryAndHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "HIST_LONG",
            subjectKey = "ইতিহাস",
            subjectNameBn = "ইতিহাস",
            subcategoryNameBn = "রচনামূলক উত্তর (৮ নম্বর - পনেরো-ষোলোটি বাক্যে)",
            subcategoryNameEn = "Long Essay Answer",
            defaultWrittenSubtype = WrittenQuestionSubtype.ESSAY,
            defaultMarks = 8.0,
            defaultAnswerLines = 16,
            defaultInstructionBn = "পনেরো বা ষোলোটি বাক্যে যেকোনো একটি প্রশ্নের উত্তর দাও।",
            sampleStarterPrompt = "১৮৫৭ খ্রিস্টাব্দের মহাবিদ্রোহের প্রকৃতি ও চরিত্র বিশ্লেষণ করো।",
            formattingRuleBn = "WBBSE/WBCHSE ৮ নম্বরের রচনামূলক প্রশ্নের মানদণ্ড অনুসরণ করুন।",
            applicableClassLevels = secondaryAndHsClasses
        ),

        // =====================================================================
        // ৮. রাষ্ট্রবিজ্ঞান (POLITICAL SCIENCE)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "POL_CONSTITUTION",
            subjectKey = "রাষ্ট্রবিজ্ঞান",
            subjectNameBn = "রাষ্ট্রবিজ্ঞান",
            subcategoryNameBn = "সংবিধান ও মৌলিক অধিকার (Constitution)",
            subcategoryNameEn = "Constitution",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "ভারতীয় সংবিধানের ধারা ও বৈশিষ্ট্য উল্লেখ করে উত্তর দাও।",
            sampleStarterPrompt = "ভারতীয় সংবিধানে বর্ণিত মৌলিক অধিকার ও নির্দেশমূলক নীতির দুটি পার্থক্য লেখো।",
            formattingRuleBn = "সংবিধানের ধারা (Article) ও সংশোধনী স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = higherSecondaryClasses
        ),
        SubjectQuestionTemplate(
            templateId = "POL_CONCEPTS",
            subjectKey = "রাষ্ট্রবিজ্ঞান",
            subjectNameBn = "রাষ্ট্রবিজ্ঞান",
            subcategoryNameBn = "রাজনৈতিক ধারণা ও সংজ্ঞা (Political Concepts)",
            subcategoryNameEn = "Political Concepts",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "পূর্ণবাক্যে রাজনৈতিক ধারণাটির সংজ্ঞা দাও।",
            sampleStarterPrompt = "ক্ষমতা স্বতন্ত্রীকরণ নীতি বলতে কী বোঝায়?",
            formattingRuleBn = "রাষ্ট্রবিজ্ঞানীদের উদ্ধৃতি বা মূল সংজ্ঞা স্পষ্ট রাখুন।",
            applicableClassLevels = higherSecondaryClasses
        ),
        SubjectQuestionTemplate(
            templateId = "POL_INSTITUTIONS",
            subjectKey = "রাষ্ট্রবিজ্ঞান",
            subjectNameBn = "রাষ্ট্রবিজ্ঞান",
            subcategoryNameBn = "রাজনৈতিক প্রতিষ্ঠান ও তুলনামূলক আলোচনা",
            subcategoryNameEn = "Political Institutions",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 4.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "ক্ষমতা ও কার্যাবলি তুলনামূলকভাবে আলোচনা করো।",
            sampleStarterPrompt = "ভারতের রাষ্ট্রপতির জরুরি অবস্থা সংক্রান্ত ক্ষমতাগুলি আলোচনা করো।",
            formattingRuleBn = "প্রতিষ্ঠানের গঠন, ক্ষমতা ও পদমর্যাদা পৃথক অনুচ্ছেদে লেখার নির্দেশ দিন।",
            applicableClassLevels = higherSecondaryClasses
        ),
        SubjectQuestionTemplate(
            templateId = "POL_ANALYTICAL",
            subjectKey = "রাষ্ট্রবিজ্ঞান",
            subjectNameBn = "রাষ্ট্রবিজ্ঞান",
            subcategoryNameBn = "বিশ্লেষণধর্মী প্রশ্ন (Analytical Question)",
            subcategoryNameEn = "Analytical Question",
            defaultWrittenSubtype = WrittenQuestionSubtype.ESSAY,
            defaultMarks = 8.0,
            defaultAnswerLines = 16,
            defaultInstructionBn = "বিশ্লেষণধর্মী দীর্ঘ উত্তর দাও।",
            sampleStarterPrompt = "আন্তর্জাতিক সম্পর্কের সংজ্ঞা দাও। আন্তর্জাতিক সম্পর্ক ও আন্তর্জাতিক রাজনীতির মধ্যে পার্থক্য আলোচনা করো। (৩+৫)",
            formattingRuleBn = "WBCHSE রাষ্ট্রবিজ্ঞান প্রশ্নপত্রের নম্বর বিভাজন (যেমন ৩+৫ বা ৪+৪) উল্লেখ করুন।",
            applicableClassLevels = higherSecondaryClasses
        ),

        // =====================================================================
        // ৯. শিক্ষাবিজ্ঞান (EDUCATION)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "EDU_CONCEPTS",
            subjectKey = "শিক্ষাবিজ্ঞান",
            subjectNameBn = "শিক্ষাবিজ্ঞান",
            subcategoryNameBn = "শিক্ষার ধারণা ও লক্ষ্য (Educational Concepts)",
            subcategoryNameEn = "Educational Concepts",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "সংক্ষিপ্ত ও সুনির্দিষ্ট উত্তর দাও।",
            sampleStarterPrompt = "ব্যাপক অর্থে ও সংকীর্ণ অর্থে শিক্ষার মধ্যে দুটি পার্থক্য লেখো।",
            formattingRuleBn = "শিক্ষাবিদদের মতামত ও মূল ধারণা স্পষ্ট রাখুন।",
            applicableClassLevels = higherSecondaryClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EDU_PSYCHOLOGY",
            subjectKey = "শিক্ষাবিজ্ঞান",
            subjectNameBn = "শিক্ষাবিজ্ঞান",
            subcategoryNameBn = "শিক্ষা মনোবিজ্ঞান (Educational Psychology)",
            subcategoryNameEn = "Educational Psychology",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 4.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "মনোবৈজ্ঞানিক তত্ত্ব ও শিক্ষাগত তাৎপর্য আলোচনা করো।",
            sampleStarterPrompt = "মনোযোগ কাকে বলে? শিক্ষাক্ষেত্রে মনোযোগের ভূমিকা আলোচনা করো। (২+২)",
            formattingRuleBn = "সংজ্ঞা ও শিক্ষাগত গুরুত্বের নম্বর বিভাজন দিন।",
            applicableClassLevels = higherSecondaryClasses
        ),
        SubjectQuestionTemplate(
            templateId = "EDU_TEACHING_LEARNING",
            subjectKey = "শিক্ষাবিজ্ঞান",
            subjectNameBn = "শিক্ষাবিজ্ঞান",
            subcategoryNameBn = "শিখন-শিক্ষণ প্রক্রিয়া ও রাশিবিজ্ঞান",
            subcategoryNameEn = "Teaching-Learning Process",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 8.0,
            defaultAnswerLines = 14,
            defaultInstructionBn = "শিখন কৌশল বা শিক্ষাগত রাশিবিজ্ঞান (গড়/মধ্যমা) নির্ণয় করো।",
            sampleStarterPrompt = "থর্নডাইকের শিখনের মূল সূত্রগুলি লেখো এবং শিক্ষাক্ষেত্রে যেকোনো দুটি সূত্রের গুরুত্ব আলোচনা করো। (৩+৫)",
            formattingRuleBn = "রাশিবিজ্ঞানের প্রশ্নে ∑ চিহ্ন ও স্কোর ছক ব্যবহার করা যাবে।",
            applicableClassLevels = higherSecondaryClasses,
            requiresMathScienceToolbar = true
        ),
        SubjectQuestionTemplate(
            templateId = "EDU_ANALYTICAL",
            subjectKey = "শিক্ষাবিজ্ঞান",
            subjectNameBn = "শিক্ষাবিজ্ঞান",
            subcategoryNameBn = "বিশ্লেষণধর্মী প্রশ্ন (কমিশন ও শিক্ষানীতি)",
            subcategoryNameEn = "Analytical Question",
            defaultWrittenSubtype = WrittenQuestionSubtype.ESSAY,
            defaultMarks = 8.0,
            defaultAnswerLines = 16,
            defaultInstructionBn = "ভারতের বিভিন্ন শিক্ষা কমিশনের সুপারিশ ও গুরুত্ব বিশ্লেষণ করো।",
            sampleStarterPrompt = "কোঠারি কমিশনের সুপারিশ অনুযায়ী মাধ্যমিক শিক্ষার কাঠামো ও লক্ষ্য আলোচনা করো। (৪+৪)",
            formattingRuleBn = "সাল ও কমিশনের নাম স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = higherSecondaryClasses
        ),

        // =====================================================================
        // ১০. সংস্কৃত (SANSKRIT)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "SAN_GRAMMAR",
            subjectKey = "সংস্কৃত",
            subjectNameBn = "সংস্কৃত",
            subcategoryNameBn = "ব্যাকরণ (কারক, সমাস, সন্ধি, প্রত্যয়)",
            subcategoryNameEn = "Sanskrit Grammar",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 3,
            defaultInstructionBn = "নির্দেশ অনুযায়ী সংস্কৃত ব্যাকরণগত প্রশ্নগুলির উত্তর দাও।",
            sampleStarterPrompt = "কারক ও বিভক্তি নির্ণয় করো / ব্যাসবাক্যসহ সমাসের নাম লেখো।",
            formattingRuleBn = "সংস্কৃত শব্দ ও সূত্র নির্ভুল বানানে লিখুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "SAN_TRANSLATION",
            subjectKey = "সংস্কৃত",
            subjectNameBn = "সংস্কৃত",
            subcategoryNameBn = "অনুবাদ (সংস্কৃত থেকে বাংলা / সংস্কৃতে অনুবাদ)",
            subcategoryNameEn = "Sanskrit Translation",
            defaultWrittenSubtype = WrittenQuestionSubtype.PASSAGE,
            defaultMarks = 5.0,
            defaultAnswerLines = 8,
            defaultInstructionBn = "নিচের অংশটি বাংলায় বা সংস্কৃতে অনুবাদ করো।",
            sampleStarterPrompt = "সংস্কৃতে অনুবাদ করো: বিদ্যা বিনয় দান করে।",
            formattingRuleBn = "মূল অনুচ্ছেদটি উদ্দীপক ঘরে পরিষ্কারভাবে উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "SAN_VOCABULARY",
            subjectKey = "সংস্কৃত",
            subjectNameBn = "সংস্কৃত",
            subcategoryNameBn = "শব্দভাণ্ডার ও শব্দরূপ-ধাতুরূপ (Vocabulary)",
            subcategoryNameEn = "Sanskrit Vocabulary",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "এককথায় প্রকাশ, বাচ্য বা শব্দরূপ-ধাতুরূপ লেখো।",
            sampleStarterPrompt = "অর্থ পার্থক্য লেখো অথবা এককথায় প্রকাশ করো।",
            formattingRuleBn = "বিভক্তি ও বচন স্পষ্টভাবে উল্লেখ করুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "SAN_PROSE",
            subjectKey = "সংস্কৃত",
            subjectNameBn = "সংস্কৃত",
            subcategoryNameBn = "গদ্যাংশ (Sanskrit Prose)",
            subcategoryNameEn = "Sanskrit Prose",
            defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
            defaultMarks = 5.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "পাঠ্য সংস্কৃত গদ্যাংশ অবলম্বনে প্রশ্নটির উত্তর দাও।",
            sampleStarterPrompt = "পাঠ্য গদ্যাংশ অনুসরণে মূল কাহিনি বা চরিত্রটি নিজের ভাষায় বর্ণনা করো।",
            formattingRuleBn = "পাঠ্যাংশের নাম উল্লেখ করে উত্তর লেখার নির্দেশ দিন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),
        SubjectQuestionTemplate(
            templateId = "SAN_POETRY",
            subjectKey = "সংস্কৃত",
            subjectNameBn = "সংস্কৃত",
            subcategoryNameBn = "পদ্যাংশ ও শ্লোক (Sanskrit Poetry)",
            subcategoryNameEn = "Sanskrit Poetry",
            defaultWrittenSubtype = WrittenQuestionSubtype.EXPLANATORY,
            defaultMarks = 5.0,
            defaultAnswerLines = 10,
            defaultInstructionBn = "শ্লোকটির তাৎপর্য ও সপ্রসঙ্গ ব্যাখ্যা লেখো।",
            sampleStarterPrompt = "পাঠ্য শ্লোকটির ভাবার্থ নিজের ভাষায় বিশ্লেষণ করো।",
            formattingRuleBn = "শ্লোকের উদ্ধৃতি ও প্রসঙ্গ স্পষ্ট রাখুন।",
            applicableClassLevels = upperPrimaryToHsClasses
        ),

        // =====================================================================
        // ১১. পরিবেশবিদ্যা (ENVIRONMENTAL STUDIES / আমাদের পরিবেশ)
        // =====================================================================
        SubjectQuestionTemplate(
            templateId = "ENV_NATURE",
            subjectKey = "পরিবেশবিদ্যা",
            subjectNameBn = "পরিবেশবিদ্যা / আমাদের পরিবেশ",
            subcategoryNameBn = "পরিবেশ ও প্রকৃতি (Environment & Nature)",
            subcategoryNameEn = "Environment & Nature",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "আমাদের চারপাশের পরিবেশ ও প্রকৃতি সম্পর্কে সংক্ষিপ্ত উত্তর দাও।",
            sampleStarterPrompt = "গাছপালা আমাদের পরিবেশকে কীভাবে নির্মল রাখে — দুটি বাক্যে লেখো।",
            formattingRuleBn = "সহজ ও বয়স-উপযোগী ভাষায় প্রশ্ন তৈরি করুন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "ENV_OBSERVATION",
            subjectKey = "পরিবেশবিদ্যা",
            subjectNameBn = "পরিবেশবিদ্যা / আমাদের পরিবেশ",
            subcategoryNameBn = "পর্যবেক্ষণমূলক প্রশ্ন (Observation-Based)",
            subcategoryNameEn = "Observation-Based Question",
            defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
            defaultMarks = 2.0,
            defaultAnswerLines = 4,
            defaultInstructionBn = "দৈনন্দিন জীবনের অভিজ্ঞতা ও পর্যবেক্ষণ থেকে উত্তর দাও।",
            sampleStarterPrompt = "বৃষ্টির পর আকাশে রংধনু দেখা যায় কেন? তোমার পর্যবেক্ষণ লেখো।",
            formattingRuleBn = "শিক্ষার্থীর প্রত্যক্ষ অভিজ্ঞতা যাচাইয়ের উপযোগী ভাষা ব্যবহার করুন।",
            applicableClassLevels = allClasses
        ),
        SubjectQuestionTemplate(
            templateId = "ENV_PICTURE_BASED",
            subjectKey = "পরিবেশবিদ্যা",
            subjectNameBn = "পরিবেশবিদ্যা / আমাদের পরিবেশ",
            subcategoryNameBn = "ছবি দেখে উত্তর (Picture-Based Question)",
            subcategoryNameEn = "Picture-Based Question",
            defaultWrittenSubtype = WrittenQuestionSubtype.VERY_SHORT,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "ছবিটি মনোযোগ দিয়ে দেখে নিচের প্রশ্নগুলির উত্তর দাও।",
            sampleStarterPrompt = "প্রদত্ত চিত্রটি পর্যবেক্ষণ করে প্রাণী বা উদ্ভিদটির নাম ও একটি বৈশিষ্ট্য লেখো।",
            formattingRuleBn = "প্রশ্নের চিত্রের URL ঘরে ছবি যুক্ত করুন অথবা চিত্রের বর্ণনা দিন।",
            applicableClassLevels = primaryClasses + upperPrimaryClasses
        ),
        SubjectQuestionTemplate(
            templateId = "ENV_FILL_MATCH",
            subjectKey = "পরিবেশবিদ্যা",
            subjectNameBn = "পরিবেশবিদ্যা / আমাদের পরিবেশ",
            subcategoryNameBn = "শূন্যস্থান ও স্তম্ভ মিলকরণ",
            subcategoryNameEn = "Fill in the Blanks & Matching",
            defaultWrittenSubtype = WrittenQuestionSubtype.FILL_IN_BLANKS,
            defaultMarks = 1.0,
            defaultAnswerLines = 2,
            defaultInstructionBn = "সঠিক শব্দ বসিয়ে শূন্যস্থান পূরণ করো অথবা বাম স্তম্ভের সঙ্গে ডান স্তম্ভ মেলাও।",
            sampleStarterPrompt = "শূন্যস্থান পূরণ করো: উদ্ভিদের পাতায় ________ থাকার জন্য পাতা সবুজ দেখায়।",
            formattingRuleBn = "শূন্যস্থানের জন্য স্পষ্ট আন্ডারস্কোর (________) ব্যবহার করুন।",
            applicableClassLevels = primaryClasses + upperPrimaryClasses
        )
    )

    /**
     * Canonical list of the 11 core West Bengal Board subjects plus any registered WBCHSE subjects.
     */
    fun getAllSupportedSubjects(): List<String> {
        val core = listOf(
            "বাংলা",
            "English",
            "গণিত",
            "ভৌতবিজ্ঞান",
            "জীবনবিজ্ঞান",
            "ভূগোল",
            "ইতিহাস",
            "রাষ্ট্রবিজ্ঞান",
            "শিক্ষাবিজ্ঞান",
            "সংস্কৃত",
            "পরিবেশবিদ্যা"
        )
        return (core + customSubjectTemplatesRegistry.keys).distinct()
    }

    /**
     * Normalizes user-entered or board-selected subject names to canonical subject keys.
     */
    fun normalizeSubjectKey(rawSubject: String): String {
        val trimmed = rawSubject.trim()
        if (trimmed.isEmpty()) return ""
        val lower = trimmed.lowercase(Locale.US)
        return when {
            lower.contains("বাংলা") || lower.contains("bengali") || lower.contains("পাতাবাহার") || lower.contains("সাহিত্য") -> "বাংলা"
            lower.contains("english") || lower.contains("ইংরেজি") || lower.contains("butterfly") || lower.contains("blossoms") -> "English"
            lower.contains("গণিত") || lower.contains("math") || lower.contains("অঙ্ক") -> "গণিত"
            lower.contains("ভৌতবিজ্ঞান") || lower.contains("physical science") || lower.contains("পদার্থবিদ্যা") || lower.contains("রসায়ন") || lower.contains("physics") || lower.contains("chemistry") -> "ভৌতবিজ্ঞান"
            lower.contains("জীবনবিজ্ঞান") || lower.contains("life science") || lower.contains("জীববিদ্যা") || lower.contains("biology") -> "জীবনবিজ্ঞান"
            lower.contains("ভূগোল") || lower.contains("geography") -> "ভূগোল"
            lower.contains("ইতিহাস") || lower.contains("history") -> "ইতিহাস"
            lower.contains("রাষ্ট্রবিজ্ঞান") || lower.contains("political science") -> "রাষ্ট্রবিজ্ঞান"
            lower.contains("শিক্ষাবিজ্ঞান") || lower.contains("education") -> "শিক্ষাবিজ্ঞান"
            lower.contains("সংস্কৃত") || lower.contains("sanskrit") -> "সংস্কৃত"
            lower.contains("পরিবেশ") || lower.contains("environment") || lower.contains("evs") || lower.contains("সমন্বয়") || lower.contains("স্বাস্থ্য") -> "পরিবেশবিদ্যা"
            else -> trimmed
        }
    }

    /**
     * Resolves a class name string (e.g. "দশম শ্রেণি (Class X)", "Class I", "প্রথম শ্রেণি", "দ্বাদশ")
     * to a WbClassLevel enum if possible, or null if unspecified.
     */
    fun resolveClassLevel(rawClassName: String): WbClassLevel? {
        if (rawClassName.isBlank()) return null
        WbClassLevel.fromAnyString(rawClassName)?.let { return it }
        val lower = rawClassName.trim().lowercase(Locale.US)
        return when {
            lower.contains("দ্বাদশ") || lower.contains("class xii") || lower == "xii" || lower == "12" || lower == "১২" -> WbClassLevel.CLASS_XII
            lower.contains("একাদশ") || lower.contains("class xi") || lower == "xi" || lower == "11" || lower == "১১" -> WbClassLevel.CLASS_XI
            lower.contains("দশম") || lower.contains("মাধ্যমিক") || lower.contains("class x") || lower == "x" || lower == "10" || lower == "১০" -> WbClassLevel.CLASS_X
            lower.contains("নবম") || lower.contains("class ix") || lower == "ix" || lower == "9" || lower == "৯" -> WbClassLevel.CLASS_IX
            lower.contains("অষ্টম") || lower.contains("class viii") || lower == "viii" || lower == "8" || lower == "৮" -> WbClassLevel.CLASS_VIII
            lower.contains("সপ্তম") || lower.contains("class vii") || lower == "vii" || lower == "7" || lower == "৭" -> WbClassLevel.CLASS_VII
            lower.contains("ষষ্ঠ") || lower.contains("class vi") || lower == "vi" || lower == "6" || lower == "৬" -> WbClassLevel.CLASS_VI
            lower.contains("পঞ্চম") || lower.contains("class v") || lower == "v" || lower == "5" || lower == "৫" -> WbClassLevel.CLASS_V
            lower.contains("চতুর্থ") || lower.contains("class iv") || lower == "iv" || lower == "4" || lower == "৪" -> WbClassLevel.CLASS_IV
            lower.contains("তৃতীয়") || lower.contains("class iii") || lower == "iii" || lower == "3" || lower == "৩" -> WbClassLevel.CLASS_III
            lower.contains("দ্বিতীয়") || lower.contains("class ii") || lower == "ii" || lower == "2" || lower == "২" -> WbClassLevel.CLASS_II
            lower.contains("প্রথম") || lower.contains("class i") || lower == "i" || lower == "1" || lower == "১" -> WbClassLevel.CLASS_I
            else -> null
        }
    }

    /**
     * Returns templates strictly filtered by Subject AND (optionally) Class Level.
     * - Switching subjects immediately returns ONLY templates for that subject.
     * - Specifying a Primary class (Class I–IV) filters out secondary/HS-only templates
     *   (such as Theorem Proof, Trigonometry, Drama, Report Writing, etc.).
     */
    fun getTemplatesForSubjectAndClass(
        rawSubject: String,
        classLevel: WbClassLevel? = null
    ): List<SubjectQuestionTemplate> {
        val canonicalKey = normalizeSubjectKey(rawSubject)
        if (canonicalKey.isEmpty()) return emptyList()

        val customList = customSubjectTemplatesRegistry[canonicalKey].orEmpty()
        val combined = builtInTemplates.filter { it.subjectKey == canonicalKey } + customList

        val filteredByClass = if (classLevel != null) {
            combined.filter { classLevel in it.applicableClassLevels }
        } else {
            combined
        }

        // If a known WBCHSE/custom subject has no specific templates yet, provide expandable generic fallback
        if (filteredByClass.isEmpty() && customList.isEmpty() && builtInTemplates.none { it.subjectKey == canonicalKey }) {
            return createDefaultExpandableTemplatesForSubject(canonicalKey)
        }
        return filteredByClass
    }

    /**
     * Returns the list of age- and board-appropriate WrittenQuestionSubtypes for a given Subject and Class.
     * Primary classes (Class I–IV) only get age-appropriate subtypes (VERY_SHORT, SHORT, FILL_IN_BLANKS,
     * TRUE_FALSE, MATCHING, PASSAGE) and exclude heavy secondary subtypes like ESSAY or CREATIVE.
     */
    fun getApplicableWrittenSubtypes(
        rawSubject: String,
        classLevel: WbClassLevel? = null
    ): List<WrittenQuestionSubtype> {
        if (classLevel != null && classLevel in primaryClasses) {
            return listOf(
                WrittenQuestionSubtype.VERY_SHORT,
                WrittenQuestionSubtype.SHORT,
                WrittenQuestionSubtype.FILL_IN_BLANKS,
                WrittenQuestionSubtype.TRUE_FALSE,
                WrittenQuestionSubtype.MATCHING,
                WrittenQuestionSubtype.PASSAGE
            )
        }
        val templates = getTemplatesForSubjectAndClass(rawSubject, classLevel)
        if (templates.isEmpty()) return WrittenQuestionSubtype.entries
        val templateSubtypes = templates.map { it.defaultWrittenSubtype }.distinct()
        return (templateSubtypes + WrittenQuestionSubtype.entries).distinct()
    }

    /**
     * Checks whether the currently selected templateId is valid for the given subject and class.
     * If the user switches subject or class and the template is no longer valid, returns null so the UI resets cleanly.
     */
    fun validateTemplateForSubjectAndClass(
        templateId: String,
        rawSubject: String,
        classLevel: WbClassLevel? = null
    ): SubjectQuestionTemplate? {
        if (templateId.isBlank()) return null
        return getTemplatesForSubjectAndClass(rawSubject, classLevel)
            .find { it.templateId == templateId }
    }

    /**
     * Determines whether the Mathematical & Scientific Symbol Toolbar should be highlighted/auto-expanded
     * for the given subject or template.
     */
    fun isMathOrScienceSubject(rawSubject: String, templateId: String = ""): Boolean {
        val key = normalizeSubjectKey(rawSubject)
        if (key in setOf("গণিত", "ভৌতবিজ্ঞান", "জীবনবিজ্ঞান", "ভূগোল")) return true
        val lower = rawSubject.lowercase(Locale.US)
        if (lower.contains("পদার্থ") || lower.contains("রসায়ন") || lower.contains("রাশিবিজ্ঞান") ||
            lower.contains("অর্থনীতি") || lower.contains("হিসাবশাস্ত্র") || lower.contains("কম্পিউটার")
        ) {
            return true
        }
        val matchingTemplate = builtInTemplates.find { it.templateId == templateId }
        return matchingTemplate?.requiresMathScienceToolbar == true
    }

    /**
     * Allows registering custom templates for additional WBCHSE subjects (e.g., দর্শন, অর্থনীতি, হিসাবশাস্ত্র, কম্পিউটার অ্যাপ্লিকেশন).
     */
    fun registerCustomSubjectTemplates(
        subjectNameBn: String,
        templates: List<SubjectQuestionTemplate>
    ) {
        val key = normalizeSubjectKey(subjectNameBn).ifBlank { subjectNameBn.trim() }
        val list = customSubjectTemplatesRegistry.getOrPut(key) { mutableListOf() }
        templates.forEach { t ->
            list.removeAll { it.templateId == t.templateId }
            list.add(t)
        }
    }

    private fun createDefaultExpandableTemplatesForSubject(subjectNameBn: String): List<SubjectQuestionTemplate> {
        return listOf(
            SubjectQuestionTemplate(
                templateId = "CUSTOM_${subjectNameBn}_SHORT",
                subjectKey = subjectNameBn,
                subjectNameBn = subjectNameBn,
                subcategoryNameBn = "$subjectNameBn — সংক্ষিপ্ত প্রশ্ন (SAQ)",
                subcategoryNameEn = "Short Answer Question",
                defaultWrittenSubtype = WrittenQuestionSubtype.SHORT,
                defaultMarks = 2.0,
                defaultAnswerLines = 4,
                defaultInstructionBn = "সংক্ষিপ্ত ও যথাযথ উত্তর দাও।",
                sampleStarterPrompt = "$subjectNameBn বিষয়ের সংক্ষিপ্ত প্রশ্নটি এখানে লিখুন।",
                formattingRuleBn = "বোর্ড স্টাইল অনুযায়ী প্রশ্নের মান ও নির্দেশিকা উল্লেখ করুন।"
            ),
            SubjectQuestionTemplate(
                templateId = "CUSTOM_${subjectNameBn}_ANALYTICAL",
                subjectKey = subjectNameBn,
                subjectNameBn = subjectNameBn,
                subcategoryNameBn = "$subjectNameBn — বিশ্লেষণধর্মী ও রচনামূলক প্রশ্ন (LAQ)",
                subcategoryNameEn = "Analytical & Long Answer Question",
                defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
                defaultMarks = 5.0,
                defaultAnswerLines = 12,
                defaultInstructionBn = "বিস্তারিত ও বিশ্লেষণধর্মী উত্তর দাও।",
                sampleStarterPrompt = "$subjectNameBn বিষয়ের রচনামূলক প্রশ্নটি এখানে লিখুন।",
                formattingRuleBn = "উপ-প্রশ্ন থাকলে নম্বর বিভাজন (যেমন ২+৩ = ৫) উল্লেখ করুন।"
            )
        )
    }
}
