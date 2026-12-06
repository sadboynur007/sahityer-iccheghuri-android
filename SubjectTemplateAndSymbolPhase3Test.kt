package com.example

import com.example.data.model.MathAndScienceFormatter
import com.example.data.model.QuestionItem
import com.example.data.model.SubjectQuestionTemplate
import com.example.data.model.SubjectQuestionTemplateCatalog
import com.example.data.model.SymbolCategory
import com.example.data.model.WbClassLevel
import com.example.data.model.WrittenQuestionSubtype
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SubjectTemplateAndSymbolPhase3Test {

    @Test
    fun `1 subject wise template filtering covers all 11 core WB subjects and expandable WBCHSE registry`() {
        val supportedSubjects = SubjectQuestionTemplateCatalog.getAllSupportedSubjects()
        val expected11Subjects = listOf(
            "বাংলা", "English", "গণিত", "ভৌতবিজ্ঞান", "জীবনবিজ্ঞান",
            "ভূগোল", "ইতিহাস", "রাষ্ট্রবিজ্ঞান", "শিক্ষাবিজ্ঞান", "সংস্কৃত", "পরিবেশবিদ্যা"
        )
        expected11Subjects.forEach { subj ->
            assertTrue("Supported subjects must contain $subj", supportedSubjects.contains(subj))
        }

        // Verify Bengali (13 required subcategories)
        val bengaliTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("বাংলা", WbClassLevel.CLASS_X)
        val bengaliIds = bengaliTemplates.map { it.templateId }.toSet()
        assertEquals(
            setOf(
                "BN_PROSE", "BN_POETRY", "BN_DRAMA", "BN_SUPPLEMENTARY", "BN_AUTHOR_INTRO",
                "BN_GRAMMAR", "BN_COMPREHENSION", "BN_PARAGRAPH", "BN_LETTER", "BN_DIALOGUE",
                "BN_REPORT", "BN_ESSAY", "BN_TRANSLATION"
            ),
            bengaliIds
        )

        // Verify English (11 required subcategories)
        val englishTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("English", WbClassLevel.CLASS_X)
        val englishIds = englishTemplates.map { it.templateId }.toSet()
        assertEquals(
            setOf(
                "EN_SEEN_COMP", "EN_UNSEEN_COMP", "EN_GRAMMAR", "EN_VOCABULARY", "EN_PARAGRAPH",
                "EN_LETTER", "EN_NOTICE", "EN_REPORT", "EN_BIOGRAPHY", "EN_STORY", "EN_TRANSLATION"
            ),
            englishIds
        )

        // Verify Mathematics (9 required subcategories)
        val mathTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("গণিত", WbClassLevel.CLASS_X)
        val mathIds = mathTemplates.map { it.templateId }.toSet()
        assertEquals(
            setOf(
                "MATH_ARITHMETIC", "MATH_ALGEBRA", "MATH_GEOMETRY", "MATH_THEOREM",
                "MATH_CONSTRUCTION", "MATH_TRIGONOMETRY", "MATH_MENSURATION", "MATH_STATISTICS",
                "MATH_FORMULA_SHORT"
            ),
            mathIds
        )

        // Verify Physical Science (7 required subcategories)
        val physTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("ভৌতবিজ্ঞান", WbClassLevel.CLASS_X)
        assertEquals(
            setOf(
                "PHYS_FORMULA_LAW", "PHYS_CHEMICAL_EQ", "PHYS_UNITS_DIMENSIONS", "PHYS_NUMERICAL",
                "PHYS_SHORT", "PHYS_LONG_ANALYTICAL", "PHYS_DIAGRAM"
            ),
            physTemplates.map { it.templateId }.toSet()
        )

        // Verify Life Science (6 required subcategories)
        val lifeTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("জীবনবিজ্ঞান", WbClassLevel.CLASS_X)
        assertEquals(
            setOf(
                "LIFE_DEFINITION", "LIFE_DIFFERENCE", "LIFE_PROCESS",
                "LIFE_DIAGRAM_DRAW", "LIFE_LABELLING", "LIFE_EXPLANATION"
            ),
            lifeTemplates.map { it.templateId }.toSet()
        )

        // Verify Geography (5 required subcategories)
        val geoTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("ভূগোল", WbClassLevel.CLASS_X)
        assertEquals(
            setOf("GEO_MAP_POINTING", "GEO_DIAGRAM", "GEO_GRAPH", "GEO_TABLE_ANALYSIS", "GEO_REASONING"),
            geoTemplates.map { it.templateId }.toSet()
        )

        // Verify History (5 required subcategories)
        val histTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("ইতিহাস", WbClassLevel.CLASS_X)
        assertEquals(
            setOf("HIST_CHRONOLOGY", "HIST_SOURCES", "HIST_SHORT", "HIST_ANALYTICAL", "HIST_LONG"),
            histTemplates.map { it.templateId }.toSet()
        )

        // Verify Political Science (4 required subcategories for HS)
        val polTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("রাষ্ট্রবিজ্ঞান", WbClassLevel.CLASS_XII)
        assertEquals(
            setOf("POL_CONSTITUTION", "POL_CONCEPTS", "POL_INSTITUTIONS", "POL_ANALYTICAL"),
            polTemplates.map { it.templateId }.toSet()
        )

        // Verify Education (4 required subcategories for HS)
        val eduTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("শিক্ষাবিজ্ঞান", WbClassLevel.CLASS_XII)
        assertEquals(
            setOf("EDU_CONCEPTS", "EDU_PSYCHOLOGY", "EDU_TEACHING_LEARNING", "EDU_ANALYTICAL"),
            eduTemplates.map { it.templateId }.toSet()
        )

        // Verify Sanskrit (5 required subcategories)
        val sanTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("সংস্কৃত", WbClassLevel.CLASS_XI)
        assertEquals(
            setOf("SAN_GRAMMAR", "SAN_TRANSLATION", "SAN_VOCABULARY", "SAN_PROSE", "SAN_POETRY"),
            sanTemplates.map { it.templateId }.toSet()
        )

        // Verify Environmental Studies (4 required subcategories)
        val envTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("পরিবেশবিদ্যা", WbClassLevel.CLASS_IV)
        assertEquals(
            setOf("ENV_NATURE", "ENV_OBSERVATION", "ENV_PICTURE_BASED", "ENV_FILL_MATCH"),
            envTemplates.map { it.templateId }.toSet()
        )

        // Verify Expandable WBCHSE Subject Registry
        SubjectQuestionTemplateCatalog.registerCustomSubjectTemplates(
            subjectNameBn = "দর্শন",
            templates = listOf(
                SubjectQuestionTemplate(
                    templateId = "PHIL_LOGIC_SYLLOGISM",
                    subjectKey = "দর্শন",
                    subjectNameBn = "দর্শন (Philosophy)",
                    subcategoryNameBn = "নিরপেক্ষ ন্যায় ও বচন (Logic & Syllogism)",
                    subcategoryNameEn = "Logic & Syllogism",
                    defaultWrittenSubtype = WrittenQuestionSubtype.BROAD,
                    defaultMarks = 8.0,
                    defaultAnswerLines = 14,
                    defaultInstructionBn = "বচনে রূপান্তর করে মূর্তি ও সংস্থান উল্লেখপূর্বক বৈধতা বিচার করো।",
                    sampleStarterPrompt = "নিরপেক্ষ ন্যায়টির বৈধতা বিচার করো:",
                    formattingRuleBn = "প্রধান আশ্রয়বাক্য, অপ্রধান আশ্রয়বাক্য ও সিদ্ধান্ত স্পষ্টভাবে চিহ্নিত করুন।",
                    applicableClassLevels = setOf(WbClassLevel.CLASS_XI, WbClassLevel.CLASS_XII)
                )
            )
        )
        val philTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("দর্শন", WbClassLevel.CLASS_XII)
        assertEquals(1, philTemplates.size)
        assertEquals("PHIL_LOGIC_SYLLOGISM", philTemplates.first().templateId)
    }

    @Test
    fun `2 class I to XII compatibility filters out advanced secondary templates from primary and resets on subject switch`() {
        // Primary Class II Math should NOT get Theorem Proof, Trigonometry, or Statistics
        val primaryMathTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("গণিত", WbClassLevel.CLASS_II)
        val primaryMathIds = primaryMathTemplates.map { it.templateId }.toSet()
        assertTrue(primaryMathIds.contains("MATH_ARITHMETIC"))
        assertFalse("Primary Class II must not show Theorem Proof", primaryMathIds.contains("MATH_THEOREM"))
        assertFalse("Primary Class II must not show Trigonometry", primaryMathIds.contains("MATH_TRIGONOMETRY"))
        assertFalse("Primary Class II must not show Statistics", primaryMathIds.contains("MATH_STATISTICS"))

        // Primary Class I Bengali should NOT get Drama, Report Writing, Dialogue, Essay, or Translation
        val primaryBnTemplates = SubjectQuestionTemplateCatalog.getTemplatesForSubjectAndClass("বাংলা", WbClassLevel.CLASS_I)
        val primaryBnIds = primaryBnTemplates.map { it.templateId }.toSet()
        assertTrue(primaryBnIds.contains("BN_PROSE"))
        assertTrue(primaryBnIds.contains("BN_GRAMMAR"))
        assertFalse("Primary Class I must not show Drama", primaryBnIds.contains("BN_DRAMA"))
        assertFalse("Primary Class I must not show Report Writing", primaryBnIds.contains("BN_REPORT"))
        assertFalse("Primary Class I must not show Essay", primaryBnIds.contains("BN_ESSAY"))

        // Primary Written Subtypes must exclude ESSAY and CREATIVE
        val primarySubtypes = SubjectQuestionTemplateCatalog.getApplicableWrittenSubtypes("বাংলা", WbClassLevel.CLASS_III)
        assertFalse(primarySubtypes.contains(WrittenQuestionSubtype.ESSAY))
        assertFalse(primarySubtypes.contains(WrittenQuestionSubtype.CREATIVE))
        assertTrue(primarySubtypes.contains(WrittenQuestionSubtype.FILL_IN_BLANKS))
        assertTrue(primarySubtypes.contains(WrittenQuestionSubtype.MATCHING))

        // Switching Subject from Mathematics to History must invalidate MATH_THEOREM
        val validInMath = SubjectQuestionTemplateCatalog.validateTemplateForSubjectAndClass(
            templateId = "MATH_THEOREM",
            rawSubject = "গণিত",
            classLevel = WbClassLevel.CLASS_X
        )
        assertNotNull(validInMath)

        val invalidInHistory = SubjectQuestionTemplateCatalog.validateTemplateForSubjectAndClass(
            templateId = "MATH_THEOREM",
            rawSubject = "ইতিহাস",
            classLevel = WbClassLevel.CLASS_X
        )
        assertNull("Switching from Mathematics to History must invalidate MATH_THEOREM", invalidInHistory)
    }

    @Test
    fun `3 mathematical and geometric symbol support includes all 17 required board symbols`() {
        val mathSymbols = MathAndScienceFormatter.getAllSymbolsByCategory(SymbolCategory.MATH_SYMBOLS)
            .map { it.symbol }
            .toSet()

        val requiredSymbols = listOf(
            "√", "∛", "π", "θ", "±", "≤", "≥", "≠", "×", "÷",
            "∞", "△", "∠", "⊥", "∥", "∑", "∫"
        )
        requiredSymbols.forEach { sym ->
            assertTrue("Missing required mathematical symbol: $sym", mathSymbols.contains(sym))
        }
    }

    @Test
    fun `4 superscript subscript fraction and equation formatting works accurately`() {
        assertEquals("x²", MathAndScienceFormatter.toSuperscript("x", "2"))
        assertEquals("x³", MathAndScienceFormatter.toSuperscript("x", "3"))
        assertEquals("xⁿ", MathAndScienceFormatter.toSuperscript("x", "n"))
        assertEquals("10⁻³", MathAndScienceFormatter.toSuperscript("10", "-3"))

        assertEquals("a₁", MathAndScienceFormatter.toSubscript("a", "1"))
        assertEquals("a₂", MathAndScienceFormatter.toSubscript("a", "2"))
        assertEquals("aₙ", MathAndScienceFormatter.toSubscript("a", "n"))

        assertEquals("a/b", MathAndScienceFormatter.formatFraction("a", "b"))
        assertEquals("(x + 1)/(x - 1)", MathAndScienceFormatter.formatFraction("x + 1", "x - 1"))
        assertEquals("ax + b = 0", MathAndScienceFormatter.formatEquation("ax + b", "0"))
        assertEquals("ax² + bx + c = 0", MathAndScienceFormatter.formatEquation("ax² + bx + c", "0"))
    }

    @Test
    fun `5 chemical equation and physical science unit formatting works accurately`() {
        assertEquals("H₂O", MathAndScienceFormatter.formatChemicalFormula("H2O"))
        assertEquals("CO₂", MathAndScienceFormatter.formatChemicalFormula("CO2"))
        assertEquals("H₂SO₄", MathAndScienceFormatter.formatChemicalFormula("H2SO4"))
        assertEquals("Ca(OH)₂", MathAndScienceFormatter.formatChemicalFormula("Ca(OH)2"))

        val chemPresets = MathAndScienceFormatter.getAllSymbolsByCategory(SymbolCategory.CHEMICAL_EQUATIONS)
            .map { it.symbol }
            .toSet()
        assertTrue(chemPresets.contains("H₂O"))
        assertTrue(chemPresets.contains("CO₂"))
        assertTrue(chemPresets.contains("H₂SO₄"))
        assertTrue(chemPresets.contains("→"))
        assertTrue(chemPresets.contains("⇌"))

        val unitPresets = MathAndScienceFormatter.getAllSymbolsByCategory(SymbolCategory.SCIENCE_UNITS)
            .map { it.symbol }
            .toSet()
        assertTrue(unitPresets.contains("m/s"))
        assertTrue(unitPresets.contains("m/s²"))
        assertTrue(unitPresets.contains("[MLT⁻²]"))
    }

    @Test
    fun `6 bengali unicode conjuncts vowel signs ref and hasanta remain 100 percent intact during symbol insertion`() {
        val complexBengaliText = "বিজ্ঞান ও গণিতের সমন্বিত অভীক্ষা: ক্ষুদ্রতম কণা, জ্ঞানচক্ষু, শ্রদ্ধা, ত্রিকোণমিতি, অর্ধবৃত্তস্থ কোণ ∠ACB = 90° এবং চাঁদের আলোয় রবীন্দ্রনাথ ঠাকুরের ‘গীতাঞ্জলি’।"
        assertTrue(MathAndScienceFormatter.verifyBengaliUnicodeIntegrity(complexBengaliText))

        // Attempt to insert symbol right inside a Bengali consonant+vowel cluster ("বিজ্ঞান" where index 1 is 'ি')
        val wordWithKar = "বিজ্ঞান"
        // Index 0 = 'ব', Index 1 = 'ি' (dependent vowel sign). Inserting at index 1 must adjust past 'ি' so 'ি' is never orphaned!
        val afterInsert = MathAndScienceFormatter.insertSymbolPreservingBengaliUnicode(
            originalText = wordWithKar,
            symbolOrSnippet = " (π) ",
            insertIndex = 1
        )
        assertTrue(
            "Dependent vowel sign must not be detached from its base consonant",
            MathAndScienceFormatter.verifyBengaliUnicodeIntegrity(afterInsert)
        )
        assertTrue(afterInsert.startsWith("বি (π) জ্ঞান"))

        // Append chemical & math symbols at the end of complex Bengali sentence
        val combinedSentence = MathAndScienceFormatter.insertSymbolPreservingBengaliUnicode(
            originalText = "সালোকসংশ্লেষের সমীকরণ ও দ্বিঘাত সমীকরণ: ",
            symbolOrSnippet = "6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂↑ এবং ax² + bx + c = 0 (a ≠ 0), √2, ∛8, △ABC ⊥ BC"
        )
        assertTrue(MathAndScienceFormatter.verifyBengaliUnicodeIntegrity(combinedSentence))
        assertTrue(combinedSentence.contains("সালোকসংশ্লেষের"))
        assertTrue(combinedSentence.contains("H₂O"))
        assertTrue(combinedSentence.contains("ax² + bx + c = 0"))
        assertTrue(combinedSentence.contains("△ABC"))
    }

    @Test
    fun `7 legacy QuestionItem JSON deserializes safely and Phase 3 template fields round-trip without data loss`() {
        val legacyJson = JSONObject().apply {
            put("id", "legacy_q_101")
            put("isMcq", false)
            put("writtenSubtype", "broad")
            put("questionText", "প্রমাণ করো যে অর্ধবৃত্তস্থ কোণ সমকোণ।")
            put("marks", 5.0)
            put("answerSpaceLines", 12)
            put("className", "দশম শ্রেণি (Class X)")
            put("subject", "গণিত")
        }
        val fromLegacy = QuestionItem.fromJson(legacyJson)
        assertEquals("legacy_q_101", fromLegacy.id)
        assertEquals("", fromLegacy.subjectTemplateId)
        assertEquals("", fromLegacy.subjectSubcategory)
        assertEquals(5.0, fromLegacy.marks, 0.001)
        assertEquals(12, fromLegacy.answerSpaceLines)

        // Round-trip with Phase 3 fields and scientific notation
        val phase3Question = fromLegacy.copy(
            subjectTemplateId = "MATH_THEOREM",
            subjectSubcategory = "উপপাদ্য প্রমাণ (Theorem Proof)",
            questionText = "প্রমাণ করো যে, অর্ধবৃত্তস্থ কোণ সমকোণ (∠ACB = 90° এবং AB ⊥ CD)।",
            specialInstruction = "চিত্রসহ যুক্তি দিয়ে উপপাদ্যটি প্রমাণ করো।",
            modelAnswer = "প্রদত্ত: O কেন্দ্রীয় বৃত্তে ∠ACB অর্ধবৃত্তস্থ কোণ। প্রামাণ্য: ∠ACB = 90°।"
        )
        val serialized = phase3Question.toJson(includeAnswers = true)
        val restored = QuestionItem.fromJson(serialized)

        assertEquals("MATH_THEOREM", restored.subjectTemplateId)
        assertEquals("উপপাদ্য প্রমাণ (Theorem Proof)", restored.subjectSubcategory)
        assertEquals(phase3Question.questionText, restored.questionText)
        assertEquals(phase3Question.specialInstruction, restored.specialInstruction)
        assertEquals(phase3Question.modelAnswer, restored.modelAnswer)
        assertEquals(5.0, restored.marks, 0.001)
        assertEquals(12, restored.answerSpaceLines)
    }
}
