package com.example

import com.example.data.model.Tutorial
import com.example.data.model.TutorialLinkUtil
import org.junit.Assert.*
import org.junit.Test

class TutorialFeatureTest {

    @Test
    fun testYouTubeLinkDetectionAndIdExtraction() {
        val url1 = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        assertEquals(TutorialLinkUtil.TYPE_YOUTUBE, TutorialLinkUtil.detectVideoType(url1))
        assertEquals("dQw4w9WgXcQ", TutorialLinkUtil.extractYouTubeVideoId(url1))

        val url2 = "https://youtu.be/dQw4w9WgXcQ?si=abcdef"
        assertEquals(TutorialLinkUtil.TYPE_YOUTUBE, TutorialLinkUtil.detectVideoType(url2))
        assertEquals("dQw4w9WgXcQ", TutorialLinkUtil.extractYouTubeVideoId(url2))

        val url3 = "https://www.youtube.com/shorts/dQw4w9WgXcQ"
        assertEquals(TutorialLinkUtil.TYPE_YOUTUBE, TutorialLinkUtil.detectVideoType(url3))
        assertEquals("dQw4w9WgXcQ", TutorialLinkUtil.extractYouTubeVideoId(url3))

        val autoThumb = TutorialLinkUtil.getAutoThumbnail(url1, null)
        assertEquals("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg", autoThumb)
    }

    @Test
    fun testFacebookLinkDetection() {
        val fbUrl1 = "https://www.facebook.com/watch/?v=123456789"
        assertEquals(TutorialLinkUtil.TYPE_FACEBOOK, TutorialLinkUtil.detectVideoType(fbUrl1))

        val fbUrl2 = "https://fb.watch/xyz123/"
        assertEquals(TutorialLinkUtil.TYPE_FACEBOOK, TutorialLinkUtil.detectVideoType(fbUrl2))
    }

    @Test
    fun testGoogleDriveLinkDetectionAndStreamUrl() {
        val driveUrl1 = "https://drive.google.com/file/d/1A2B3C4D5E6F7G8H9I0J/view?usp=sharing"
        assertEquals(TutorialLinkUtil.TYPE_GOOGLE_DRIVE, TutorialLinkUtil.detectVideoType(driveUrl1))
        assertEquals("1A2B3C4D5E6F7G8H9I0J", TutorialLinkUtil.extractGoogleDriveFileId(driveUrl1))
        assertEquals("https://drive.google.com/uc?export=download&id=1A2B3C4D5E6F7G8H9I0J", TutorialLinkUtil.getGoogleDriveDirectStreamUrl(driveUrl1))

        val driveUrl2 = "https://drive.google.com/open?id=XYZ987654321"
        assertEquals(TutorialLinkUtil.TYPE_GOOGLE_DRIVE, TutorialLinkUtil.detectVideoType(driveUrl2))
        assertEquals("XYZ987654321", TutorialLinkUtil.extractGoogleDriveFileId(driveUrl2))
    }

    @Test
    fun testDirectVideoUrlDetection() {
        val mp4Url = "https://example.com/videos/sample.mp4"
        assertEquals(TutorialLinkUtil.TYPE_DIRECT, TutorialLinkUtil.detectVideoType(mp4Url))

        val mkvUrl = "https://example.com/videos/clip.mkv"
        assertEquals(TutorialLinkUtil.TYPE_DIRECT, TutorialLinkUtil.detectVideoType(mkvUrl))
    }

    @Test
    fun testTutorialModelSerialization() {
        val tutorial = Tutorial(
            id = "tut_101",
            title = "কীভাবে কবিতা প্রকাশ করবেন",
            description = "সহজ ৫ ধাপে লেখা জমার বিস্তারিত নিয়মাবলী।",
            videoUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            thumbnailUrl = "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            videoType = TutorialLinkUtil.TYPE_YOUTUBE,
            category = "লেখা জমা সহায়িকা",
            published = true,
            displayOrder = 1,
            createdAt = 1700000000000L,
            updatedAt = 1700000000000L,
            createdBy = "admin@test.com"
        )

        val map = tutorial.toMap()
        assertEquals("কীভাবে কবিতা প্রকাশ করবেন", map["title"])
        assertEquals("লেখা জমা সহায়িকা", map["category"])
        assertEquals(true, map["published"])
        assertEquals(1, map["displayOrder"])

        val deserialized = Tutorial.fromMap("tut_101", map)
        assertEquals("tut_101", deserialized.id)
        assertEquals(tutorial.title, deserialized.title)
        assertEquals(tutorial.videoUrl, deserialized.videoUrl)
        assertEquals(tutorial.videoType, deserialized.videoType)
        assertEquals(tutorial.published, deserialized.published)
        assertEquals(tutorial.displayOrder, deserialized.displayOrder)
    }

    @Test
    fun testDisplayOrderAndPublishFiltering() {
        val list = listOf(
            Tutorial(id = "1", title = "Unpublished", published = false, displayOrder = 1),
            Tutorial(id = "2", title = "Second", published = true, displayOrder = 2),
            Tutorial(id = "3", title = "First", published = true, displayOrder = 1)
        )

        val publishedSorted = list.filter { it.published }.sortedWith(compareBy<Tutorial> { it.displayOrder }.thenByDescending { it.createdAt })
        assertEquals(2, publishedSorted.size)
        assertEquals("First", publishedSorted[0].title)
        assertEquals("Second", publishedSorted[1].title)
    }
}
