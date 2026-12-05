package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// OFFICIAL NINE-COLOR SYSTEM (SAHITYER ICCHHEGHURI MASTER SPECIFICATION)
// ============================================================================
// 8 Official Accent Colors (Exact HEX Codes — Unchanged)
val OfficialColorBlack = Color(0xFF171717)    // 1. BLACK (#171717)
val OfficialColorPurple = Color(0xFF7136B5)   // 2. PURPLE (#7136B5)
val OfficialColorSkyBlue = Color(0xFF168BCB)  // 3. SKY BLUE (#168BCB)
val OfficialColorYellow = Color(0xFFD49A00)   // 4. YELLOW (#D49A00)
val OfficialColorGreen = Color(0xFF219653)    // 5. GREEN (#219653)
val OfficialColorGolden = Color(0xFFC18A16)   // 6. GOLDEN (#C18A16)
val OfficialColorPink = Color(0xFFE83E91)     // 7. PINK (#E83E91)
val OfficialColorRed = Color(0xFFD93636)      // 8. RED (#D93636)

// 9th Color — Card & Surface Background
val OfficialColorPureWhite = Color(0xFFFFFFFF) // 9. PURE WHITE (#FFFFFF)

// Core Premium White UI Surface, Text & Border Tokens
val PremiumWhiteBg = OfficialColorPureWhite
val PremiumWhiteCardBg = OfficialColorPureWhite
val PremiumMainText = OfficialColorBlack
val PremiumSecondaryText = Color(0xFF4B5563)
val PremiumCardBorder = Color(0xFFE5E7EB)

// Complete Pure White Card & Main Black Text System
val PureWhiteCardBg = OfficialColorPureWhite
val PureBlackCardText = OfficialColorBlack
val PureWhiteCardBorder = PremiumCardBorder
val PureWhiteCardPrimaryText = OfficialColorBlack
val PureWhiteCardSecondaryText = PremiumSecondaryText
val PureWhiteCardMutedText = PremiumSecondaryText

// Literary Light Palette (Unified to Premium White & Official 9-Color System)
val PaperLight = OfficialColorPureWhite
val PaperLightSurface = OfficialColorPureWhite
val TerracottaRed = OfficialColorRed
val TerracottaRedDark = OfficialColorRed
val TerracottaRedLight = OfficialColorRed
val LiteraryGold = OfficialColorGolden
val AntiqueGold = OfficialColorGolden
val SubtleCreamGold = OfficialColorPureWhite
val DeepInkCharcoal = OfficialColorBlack
val SoftInkText = OfficialColorBlack
val MutedPaperText = PremiumSecondaryText
val PaperCardBorder = PremiumCardBorder
val WarmSage = OfficialColorGreen
val WarmSageLight = OfficialColorPureWhite

// Legacy Royal Plum & Ink Dark Tokens (Remapped to Premium White UI to eliminate dark purple/white-on-white)
val RoyalPlumPrimaryBg = OfficialColorPureWhite
val RoyalPlumPrimaryCard = OfficialColorPureWhite
val RoyalPlumSecondaryCard = OfficialColorPureWhite
val RoyalPlumElevatedCard = OfficialColorPureWhite
val RoyalPlumDeepSurface = OfficialColorPureWhite
val RoyalPlumPrimaryAccent = OfficialColorPink
val RoyalPlumPrimaryText = OfficialColorBlack
val RoyalPlumSecondaryText = PremiumSecondaryText
val RoyalPlumSubtleDivider = PremiumCardBorder

val InkDarkBg = OfficialColorPureWhite
val InkDarkSurface = OfficialColorPureWhite
val InkDarkSurfaceVariant = OfficialColorPureWhite
val InkDarkBorder = PremiumCardBorder
val InkDarkTextPrimary = OfficialColorBlack
val InkDarkTextSecondary = PremiumSecondaryText
val TerracottaRedAccent = OfficialColorSkyBlue
val GoldAccentDark = OfficialColorGolden

// Literature Design System Palette (Remapped to Premium White UI + Official 9-Color System)
val DarkLitBgPrimary = OfficialColorPureWhite
val DarkLitBgSecondary = OfficialColorPureWhite
val DarkLitCardPrimary = OfficialColorPureWhite
val DarkLitCardSecondary = OfficialColorPureWhite
val DarkLitNeonMagenta = OfficialColorPink
val DarkLitPinkRed = OfficialColorRed
val DarkLitTextPrimary = OfficialColorBlack
val DarkLitTextSecondary = PremiumSecondaryText
val DarkLitVerifiedBlue = OfficialColorSkyBlue
val DarkLitRatingYellow = OfficialColorYellow
val DarkLitSuccessGreen = OfficialColorGreen
val DarkLitPillBg = OfficialColorPureWhite
val DarkLitPillText = OfficialColorPurple

// Nine-Color Category Title & Icon System (Mapped strictly to the 8 Official Accent Colors)
val CategoryColor1Black = OfficialColorBlack        // 1. Black (#171717)
val CategoryColor2RoyalPurple = OfficialColorPurple // 2. Purple (#7136B5)
val CategoryColor3SkyBlue = OfficialColorSkyBlue    // 3. Sky Blue (#168BCB)
val CategoryColor4GoldenYellow = OfficialColorYellow// 4. Yellow (#D49A00)
val CategoryColor5EmeraldGreen = OfficialColorGreen // 5. Green (#219653)
val CategoryColor6AntiqueGold = OfficialColorGolden // 6. Golden (#C18A16)
val CategoryColor7RosePink = OfficialColorPink      // 7. Pink (#E83E91)
val CategoryColor8CrimsonRed = OfficialColorRed     // 8. Red (#D93636)
val CategoryColor9DeepTeal = OfficialColorSkyBlue   // 9. Sky Blue (#168BCB) compatibility alias

val CategoryNineColorPalette: List<Color> = listOf(
    CategoryColor1Black,        // 1. #171717 (BLACK)
    CategoryColor2RoyalPurple,  // 2. #7136B5 (PURPLE)
    CategoryColor3SkyBlue,      // 3. #168BCB (SKY BLUE)
    CategoryColor4GoldenYellow, // 4. #D49A00 (YELLOW)
    CategoryColor5EmeraldGreen, // 5. #219653 (GREEN)
    CategoryColor6AntiqueGold,  // 6. #C18A16 (GOLDEN)
    CategoryColor7RosePink,     // 7. #E83E91 (PINK)
    CategoryColor8CrimsonRed    // 8. #D93636 (RED)
)

// Canonical category order with balanced Official 8-Accent Color distribution
private val CanonicalCategoryColorMap: Map<String, Color> = mapOf(
    "কবিতা" to OfficialColorPink,        // PINK (#E83E91)
    "উপন্যাস" to OfficialColorPurple,    // PURPLE (#7136B5)
    "গল্প" to OfficialColorSkyBlue,      // SKY BLUE (#168BCB)
    "ইবুক" to OfficialColorGolden,       // GOLDEN (#C18A16)
    "প্রবন্ধ" to OfficialColorGreen,      // GREEN (#219653)
    "ইসলামিক" to OfficialColorGolden,    // GOLDEN (#C18A16)
    "জীবনী" to OfficialColorYellow,      // YELLOW (#D49A00)
    "অনুপ্রেরণা" to OfficialColorRed,    // RED (#D93636)
    "নাটক" to OfficialColorPurple,       // PURPLE (#7136B5)
    "ছড়া" to OfficialColorPink,         // PINK (#E83E91)
    "রম্যরচনা" to OfficialColorSkyBlue,   // SKY BLUE (#168BCB)
    "অনুবাদ" to OfficialColorGreen,       // GREEN (#219653)
    "স্মৃতিকথা" to OfficialColorYellow,   // YELLOW (#D49A00)
    "প্রেম" to OfficialColorPink,        // PINK (#E83E91)
    "সামাজিক" to OfficialColorGolden,    // GOLDEN (#C18A16)
    "জীবনধর্মী" to OfficialColorGreen,    // GREEN (#219653)
    "অন্যান্য" to OfficialColorRed,      // RED (#D93636)
    "সকল" to OfficialColorBlack          // BLACK (#171717)
)

/**
 * Deterministic category color resolver ensuring:
 * 1. Exact Official 8 Accent Colors across all predefined and custom categories.
 * 2. The exact same category always receives the exact same color across ALL screens.
 * 3. Zero randomness; 100% consistent across app restarts and refreshes.
 */
fun resolveCategoryNineColor(categoryName: String, fallbackIndex: Int? = null): Color {
    val clean = categoryName.trim()
        .replace("ছড়া", "ছড়া")
    val normalized = when {
        clean == "সব" -> "সকল"
        clean == "কবিতা সংকলন" -> "কবিতা"
        clean == "গল্পগ্রন্থ" -> "গল্প"
        else -> clean
    }
    CanonicalCategoryColorMap[normalized]?.let { return it }
    if (fallbackIndex != null && fallbackIndex >= 0) {
        return CategoryNineColorPalette[fallbackIndex % CategoryNineColorPalette.size]
    }
    val stableIndex = (clean.hashCode() and 0x7FFFFFFF) % CategoryNineColorPalette.size
    return CategoryNineColorPalette[stableIndex]
}

val HighContrastNineColorAccents: List<Color> = listOf(
    CategoryColor2RoyalPurple, // #7136B5
    CategoryColor3SkyBlue,     // #168BCB
    CategoryColor5EmeraldGreen,// #219653
    CategoryColor6AntiqueGold, // #C18A16
    CategoryColor7RosePink,    // #E83E91
    CategoryColor8CrimsonRed,  // #D93636
    CategoryColor4GoldenYellow,// #D49A00
    CategoryColor1Black        // #171717
)

// High-Contrast Form Input / Textarea / Select Colors on Pure White Surfaces
val PureWhiteInputText = OfficialColorBlack        // Input Text: #171717
val PureWhiteInputLabel = PremiumSecondaryText     // Floating Label (Unfocused): #4B5563
val PureWhiteInputPlaceholder = Color(0xFF6B7280)  // Placeholder Text
val PureWhiteInputBg = OfficialColorPureWhite      // Input Background: #FFFFFF
val PureWhiteInputBorder = Color(0xFF9CA3AF)       // Input Border (Unfocused)
val PureWhiteInputDisabledText = Color(0xFF6B7280) // Disabled Text
val PureWhiteInputError = OfficialColorRed         // Error Text / Border / Label: #D93636

@androidx.compose.runtime.Composable
fun pureWhiteOutlinedTextFieldColors(
    focusedAccentColor: Color = OfficialColorSkyBlue,
    unfocusedBorderColor: Color = PureWhiteInputBorder,
    containerColor: Color = PureWhiteInputBg
): androidx.compose.material3.TextFieldColors =
    androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedTextColor = PureWhiteInputText,
        unfocusedTextColor = PureWhiteInputText,
        disabledTextColor = PureWhiteInputDisabledText,
        errorTextColor = PureWhiteInputText,
        focusedContainerColor = containerColor,
        unfocusedContainerColor = containerColor,
        disabledContainerColor = OfficialColorPureWhite,
        errorContainerColor = containerColor,
        cursorColor = PureWhiteInputText,
        errorCursorColor = PureWhiteInputError,
        focusedBorderColor = focusedAccentColor,
        unfocusedBorderColor = unfocusedBorderColor,
        disabledBorderColor = PremiumCardBorder,
        errorBorderColor = PureWhiteInputError,
        focusedLabelColor = focusedAccentColor,
        unfocusedLabelColor = PureWhiteInputLabel,
        disabledLabelColor = PureWhiteInputDisabledText,
        errorLabelColor = PureWhiteInputError,
        focusedPlaceholderColor = PureWhiteInputPlaceholder,
        unfocusedPlaceholderColor = PureWhiteInputPlaceholder,
        disabledPlaceholderColor = PureWhiteInputPlaceholder,
        errorPlaceholderColor = PureWhiteInputPlaceholder,
        focusedLeadingIconColor = PureWhiteInputLabel,
        unfocusedLeadingIconColor = PureWhiteInputLabel,
        disabledLeadingIconColor = PureWhiteInputDisabledText,
        errorLeadingIconColor = PureWhiteInputError,
        focusedTrailingIconColor = PureWhiteInputLabel,
        unfocusedTrailingIconColor = PureWhiteInputLabel,
        disabledTrailingIconColor = PureWhiteInputDisabledText,
        errorTrailingIconColor = PureWhiteInputError,
        focusedSupportingTextColor = PureWhiteInputLabel,
        unfocusedSupportingTextColor = PureWhiteInputLabel,
        disabledSupportingTextColor = PureWhiteInputDisabledText,
        errorSupportingTextColor = PureWhiteInputError
    )

// ============================================================================
// SAHITYER ICCHHEGHURI ADMIN PANEL PURE WHITE UI DESIGN SYSTEM
// (Unified 100% with the Official Nine-Color System)
// ============================================================================

val AdminWhiteBg = OfficialColorPureWhite          // 1. All Admin Screen Background: #FFFFFF
val AdminCardWhiteBg = OfficialColorPureWhite      // 2. All Card & Dialog Background: #FFFFFF
val AdminPrimaryText = OfficialColorBlack          // 3. Primary Text: #171717
val AdminSecondaryText = PremiumSecondaryText      // 4. Secondary Text: #4B5563
val AdminBorderLight = PremiumCardBorder           // 5. Border / Divider: #E5E7EB

// 8 Official Admin Category Accent Colors (Mapped strictly to the 8 Official Accent HEX Codes)
val AdminCatBlue = OfficialColorSkyBlue            // 1. Sky Blue (#168BCB)
val AdminCatGreen = OfficialColorGreen             // 2. Green (#219653)
val AdminCatYellow = OfficialColorYellow           // 3. Yellow (#D49A00)
val AdminCatBlack = OfficialColorBlack             // 4. Black (#171717)
val AdminCatRed = OfficialColorRed                 // 5. Red (#D93636)
val AdminCatGolden = OfficialColorGolden           // 6. Golden (#C18A16)
val AdminCatPurple = OfficialColorPurple           // 7. Purple (#7136B5)
val AdminCatOrange = OfficialColorPink             // 8. Pink (#E83E91)

val AdminCategoryEightColorPalette: List<Color> = listOf(
    AdminCatBlue,
    AdminCatGreen,
    AdminCatYellow,
    AdminCatBlack,
    AdminCatRed,
    AdminCatGolden,
    AdminCatPurple,
    AdminCatOrange
)

/**
 * Maps each Admin Dashboard tab index (0..15) to its designated color from the 8 Official Accent Colors.
 */
fun resolveAdminTabAccentColor(tabIndex: Int): Color = when (tabIndex) {
    0 -> AdminCatBlue    // সংক্ষিপ্ত চিত্র (Overview) -> #168BCB
    1 -> AdminCatGreen   // লেখা পরিচালনা (Writing Management) -> #219653
    2 -> AdminCatYellow  // নির্বাচিত সাহিত্য (Featured Literature) -> #D49A00
    3 -> AdminCatPurple  // ইবুক (Ebook Management) -> #7136B5
    4 -> AdminCatRed     // টিউটোরিয়াল (Tutorial Management) -> #D93636
    5 -> AdminCatOrange  // স্ক্রলিং ঘোষণা (Scrolling Announcements) -> #E83E91
    6 -> AdminCatGolden  // প্রমোশনাল ব্যানার (Promotional Banners) -> #C18A16
    7 -> AdminCatGolden  // জাদুর বাক্স পরিচালনা (Magic Box) -> #C18A16
    8 -> AdminCatBlue    // শেয়ার স্টুডিও লিঙ্ক (Share Studio Link) -> #168BCB
    9 -> AdminCatGolden  // সাহিত্য প্রতিযোগিতা (Competitions) -> #C18A16
    10 -> AdminCatPurple // PDF ওয়াটারমার্ক (PDF Watermark) -> #7136B5
    11 -> AdminCatOrange // ক্যাটাগরি পরিচালনা (Category Management) -> #E83E91
    12 -> AdminCatGreen  // পেমেন্ট যাচাই (Payment Verification) -> #219653
    13 -> AdminCatRed    // বার্তা / নোটিশ (Notices & Broadcast) -> #D93636
    14 -> AdminCatBlack  // এডমিন লগ (Admin Audit Logs) -> #171717
    15 -> AdminCatBlack  // এডমিন ও ইউজার (Admin & User Management) -> #171717
    16 -> AdminCatPurple // ইনভয়েস ও হিসাব (Invoice Management) -> #7136B5
    else -> AdminCatBlue
}

@androidx.compose.runtime.Composable
fun adminWhiteCardColors(): androidx.compose.material3.CardColors =
    androidx.compose.material3.CardDefaults.cardColors(
        containerColor = AdminCardWhiteBg,
        contentColor = AdminPrimaryText,
        disabledContainerColor = AdminCardWhiteBg,
        disabledContentColor = AdminSecondaryText
    )

@androidx.compose.runtime.Composable
fun adminWhiteCardElevation(): androidx.compose.material3.CardElevation =
    androidx.compose.material3.CardDefaults.cardElevation(
        defaultElevation = androidx.compose.ui.unit.Dp(2f),
        pressedElevation = androidx.compose.ui.unit.Dp(3f),
        focusedElevation = androidx.compose.ui.unit.Dp(2f),
        hoveredElevation = androidx.compose.ui.unit.Dp(3f)
    )

fun adminWhiteCardBorder(color: Color = AdminBorderLight): androidx.compose.foundation.BorderStroke =
    androidx.compose.foundation.BorderStroke(androidx.compose.ui.unit.Dp(1f), color)

@androidx.compose.runtime.Composable
fun AdminPureWhiteTheme(
    accentColor: Color = AdminCatBlue,
    content: @androidx.compose.runtime.Composable () -> Unit
) {
    val scheme = androidx.compose.material3.lightColorScheme(
        primary = accentColor,
        onPrimary = Color.White,
        primaryContainer = AdminCardWhiteBg,
        onPrimaryContainer = AdminPrimaryText,
        inversePrimary = accentColor,
        secondary = accentColor,
        onSecondary = Color.White,
        secondaryContainer = AdminCardWhiteBg,
        onSecondaryContainer = AdminPrimaryText,
        tertiary = AdminCatPurple,
        onTertiary = Color.White,
        tertiaryContainer = AdminCardWhiteBg,
        onTertiaryContainer = AdminPrimaryText,
        background = AdminWhiteBg,
        onBackground = AdminPrimaryText,
        surface = AdminCardWhiteBg,
        onSurface = AdminPrimaryText,
        surfaceVariant = AdminCardWhiteBg,
        onSurfaceVariant = AdminSecondaryText,
        surfaceTint = Color.Transparent,
        inverseSurface = AdminPrimaryText,
        inverseOnSurface = AdminWhiteBg,
        error = AdminCatRed,
        onError = Color.White,
        errorContainer = AdminCardWhiteBg,
        onErrorContainer = AdminCatRed,
        outline = AdminBorderLight,
        outlineVariant = AdminBorderLight,
        scrim = Color(0x66000000),
        surfaceBright = AdminCardWhiteBg,
        surfaceDim = AdminCardWhiteBg,
        surfaceContainer = AdminCardWhiteBg,
        surfaceContainerHigh = AdminCardWhiteBg,
        surfaceContainerHighest = AdminCardWhiteBg,
        surfaceContainerLow = AdminCardWhiteBg,
        surfaceContainerLowest = AdminCardWhiteBg
    )

    androidx.compose.material3.MaterialTheme(
        colorScheme = scheme,
        typography = androidx.compose.material3.MaterialTheme.typography,
        shapes = androidx.compose.material3.MaterialTheme.shapes,
        content = content
    )
}
