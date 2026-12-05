package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.model.Announcement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AnnouncementTest {

    @Test
    fun `test announcement default fields and requirements`() {
        val announcement = Announcement(
            id = "test_1",
            text = "সাহিত্যের ইচ্ছেঘুড়ি নতুন প্রতিযোগিতা শুরু হয়েছে!",
            isActive = true,
            order = 1,
            backgroundColor = "#1E293B",
            textColor = "#F8FAFC",
            fontSize = 14,
            scrollSpeed = 20,
            targetUrl = "https://example.com/contest",
            createdAt = 1000L,
            updatedAt = 2000L,
            createdBy = "Admin"
        )

        assertEquals("test_1", announcement.id)
        assertEquals("সাহিত্যের ইচ্ছেঘুড়ি নতুন প্রতিযোগিতা শুরু হয়েছে!", announcement.text)
        assertTrue(announcement.isActive)
        assertEquals(1, announcement.order)
        assertEquals("#1E293B", announcement.backgroundColor)
        assertEquals("#F8FAFC", announcement.textColor)
        assertEquals(14, announcement.fontSize)
        assertEquals(20, announcement.scrollSpeed)
        assertEquals("https://example.com/contest", announcement.targetUrl)
        assertEquals(1000L, announcement.createdAt)
        assertEquals(2000L, announcement.updatedAt)
        assertEquals("Admin", announcement.createdBy)
    }

    @Test
    fun `test announcement toMap and fromMap serialization`() {
        val original = Announcement(
            id = "ann_99",
            text = "বিশেষ ছড়া ও কবিতা উৎসব ২০২৬",
            isActive = true,
            order = 2,
            backgroundColor = "#881337",
            textColor = "#FDE047",
            fontSize = 15,
            scrollSpeed = 16,
            targetUrl = "https://sahityericcheghuri.com/festival",
            createdAt = 5000L,
            updatedAt = 6000L,
            createdBy = "SuperAdmin"
        )

        val map = original.toMap()
        assertEquals("বিশেষ ছড়া ও কবিতা উৎসব ২০২৬", map["text"])
        assertEquals(true, map["isActive"])
        assertEquals(2, map["order"])
        assertEquals("#881337", map["backgroundColor"])
        assertEquals("#FDE047", map["textColor"])
        assertEquals(15, map["fontSize"])
        assertEquals(16, map["scrollSpeed"])
        assertEquals("https://sahityericcheghuri.com/festival", map["targetUrl"])
        assertEquals(5000L, map["createdAt"])
        assertEquals(6000L, map["updatedAt"])
        assertEquals("SuperAdmin", map["createdBy"])

        val deserialized = Announcement.fromMap("ann_99", map)
        assertEquals(original.id, deserialized.id)
        assertEquals(original.text, deserialized.text)
        assertEquals(original.isActive, deserialized.isActive)
        assertEquals(original.order, deserialized.order)
        assertEquals(original.backgroundColor, deserialized.backgroundColor)
        assertEquals(original.textColor, deserialized.textColor)
        assertEquals(original.fontSize, deserialized.fontSize)
        assertEquals(original.scrollSpeed, deserialized.scrollSpeed)
        assertEquals(original.targetUrl, deserialized.targetUrl)
        assertEquals(original.createdAt, deserialized.createdAt)
        assertEquals(original.updatedAt, deserialized.updatedAt)
        assertEquals(original.createdBy, deserialized.createdBy)
    }

    @Test
    fun `test sorting announcements by order ascending then createdAt descending`() {
        val a1 = Announcement(id = "1", text = "First", order = 2, createdAt = 100L)
        val a2 = Announcement(id = "2", text = "Second", order = 1, createdAt = 200L)
        val a3 = Announcement(id = "3", text = "Third", order = 1, createdAt = 300L) // same order as a2, newer
        val a4 = Announcement(id = "4", text = "Fourth", order = 3, createdAt = 50L)

        val list = listOf(a1, a2, a3, a4)
        val sorted = list.sortedWith(compareBy<Announcement> { it.order }.thenByDescending { it.createdAt })

        assertEquals("3", sorted[0].id) // order 1, createdAt 300L
        assertEquals("2", sorted[1].id) // order 1, createdAt 200L
        assertEquals("1", sorted[2].id) // order 2, createdAt 100L
        assertEquals("4", sorted[3].id) // order 3, createdAt 50L
    }

    @Test
    fun `test filtering active announcements`() {
        val a1 = Announcement(id = "1", text = "Active 1", isActive = true)
        val a2 = Announcement(id = "2", text = "Inactive", isActive = false)
        val a3 = Announcement(id = "3", text = "Active 2", isActive = true)

        val list = listOf(a1, a2, a3)
        val activeList = list.filter { it.isActive }

        assertEquals(2, activeList.size)
        assertTrue(activeList.any { it.id == "1" })
        assertTrue(activeList.any { it.id == "3" })
        assertFalse(activeList.any { it.id == "2" })
    }

    @Test
    fun `test color parsing fallback handles invalid or empty values gracefully`() {
        val fallback = Color.Cyan
        assertEquals(fallback, Announcement.parseColorSafely("", fallback))
        assertEquals(fallback, Announcement.parseColorSafely(null, fallback))
        assertEquals(fallback, Announcement.parseColorSafely("invalid_color", fallback))
    }

    @Test
    fun `test announcement json array caching serialization and deserialization`() {
        val list = listOf(
            Announcement(
                id = "c1",
                text = "নজরুল জয়ন্তী উপলক্ষে বিশেষ কবিতা সংকলন আহ্বান।",
                isActive = true,
                order = 1,
                backgroundColor = "#064E3B",
                textColor = "#F8FAFC",
                fontSize = 14,
                scrollSpeed = 20,
                targetUrl = "https://sahityericcheghuri.com/nazrul"
            ),
            Announcement(
                id = "c2",
                text = "ইচ্ছেঘুড়ি সাহিত্য পত্রিকা ২০২৬ সংখ্যা প্রকাশিত হয়েছে!",
                isActive = false,
                order = 2
            )
        )

        // Serialize to JSONArray string
        val arr = org.json.JSONArray()
        for (item in list) {
            val obj = org.json.JSONObject(item.toMap().filterValues { it != null }.plus("id" to item.id))
            arr.put(obj)
        }
        val jsonString = arr.toString()

        // Deserialize back
        val parsedArr = org.json.JSONArray(jsonString)
        val restored = mutableListOf<Announcement>()
        for (i in 0 until parsedArr.length()) {
            val obj = parsedArr.getJSONObject(i)
            val id = obj.optString("id", "")
            val map = mutableMapOf<String, Any?>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = obj.opt(key)
            }
            restored.add(Announcement.fromMap(id, map))
        }

        assertEquals(2, restored.size)
        assertEquals("c1", restored[0].id)
        assertEquals("নজরুল জয়ন্তী উপলক্ষে বিশেষ কবিতা সংকলন আহ্বান।", restored[0].text)
        assertTrue(restored[0].isActive)
        assertEquals("https://sahityericcheghuri.com/nazrul", restored[0].targetUrl)
        assertEquals("c2", restored[1].id)
        assertFalse(restored[1].isActive)
    }

    @Test
    fun `test nine modern text colors parse safely and accurately`() {
        val testColors = listOf(
            "#FFFFFF" to Color(0xFFFFFFFF), // Classic White
            "#FFEB3B" to Color(0xFFFFEB3B), // Vibrant Yellow
            "#29B6F6" to Color(0xFF29B6F6), // Vibrant Sky Blue
            "#FF8A80" to Color(0xFFFF8A80), // Soft Coral Pink
            "#00E676" to Color(0xFF00E676), // Neon Lime Green
            "#FF9800" to Color(0xFFFF9800), // Golden Orange
            "#1DE9B6" to Color(0xFF1DE9B6), // Aqua Mint
            "#E1BEE7" to Color(0xFFE1BEE7), // Soft Lavender
            "#FFF9C4" to Color(0xFFFFF9C4)  // Premium Ivory Cream
        )

        for ((hex, expected) in testColors) {
            val parsed = Announcement.parseColorSafely(hex, Color.Black)
            assertEquals("Failed for $hex", expected, parsed)
        }
    }

    @Test
    fun `test color parsing supports 0x prefix and legacy colors backward compatibility`() {
        val parsedWith0x = Announcement.parseColorSafely("0xFF00E676", Color.Black)
        assertEquals(Color(0xFF00E676), parsedWith0x)

        val legacyWhite = Announcement.parseColorSafely("#F8FAFC", Color.Black)
        assertNotNull(legacyWhite)

        val legacyYellow = Announcement.parseColorSafely("#FDE047", Color.Black)
        assertNotNull(legacyYellow)
    }
}

