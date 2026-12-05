package com.example.data.model

data class EbookChapter(
    val id: String = "",
    val chapterNumber: Int = 1,
    val title: String = "",
    val content: String = "",
    val imageUrl: String = ""
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "chapterNumber" to chapterNumber,
            "title" to title,
            "content" to content,
            "imageUrl" to imageUrl
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): EbookChapter {
            return EbookChapter(
                id = map["id"] as? String ?: "",
                chapterNumber = (map["chapterNumber"] as? Number)?.toInt() ?: 1,
                title = map["title"] as? String ?: "",
                content = map["content"] as? String ?: "",
                imageUrl = map["imageUrl"] as? String ?: ""
            )
        }
    }
}

data class Ebook(
    val ebookId: String = "",
    val title: String = "",
    val authorName: String = "",
    val category: String = "উপন্যাস",
    val description: String = "",
    val coverImage: String = "",
    val preface: String = "",
    val authorBio: String = "",
    val authorPhotoUrl: String = "",
    val publisherNote: String = "",
    val chapters: List<EbookChapter> = emptyList(),
    val published: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "ebookId" to ebookId,
            "title" to title,
            "authorName" to authorName,
            "category" to category,
            "description" to description,
            "coverImage" to coverImage,
            "preface" to preface,
            "authorBio" to authorBio,
            "authorPhotoUrl" to authorPhotoUrl,
            "publisherNote" to publisherNote,
            "chapters" to chapters.map { it.toMap() },
            "published" to published,
            "createdAt" to createdAt,
            "updatedAt" to updatedAt
        )
    }

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(id: String, map: Map<String, Any?>): Ebook {
            val chaptersRaw = map["chapters"] as? List<Map<String, Any?>> ?: emptyList()
            val chaptersList = chaptersRaw.map { EbookChapter.fromMap(it) }

            return Ebook(
                ebookId = (map["ebookId"] as? String)?.takeIf { it.isNotBlank() } ?: id,
                title = map["title"] as? String ?: "",
                authorName = map["authorName"] as? String ?: "",
                category = map["category"] as? String ?: "উপন্যাস",
                description = map["description"] as? String ?: "",
                coverImage = map["coverImage"] as? String ?: "",
                preface = map["preface"] as? String ?: "",
                authorBio = map["authorBio"] as? String ?: "",
                authorPhotoUrl = map["authorPhotoUrl"] as? String ?: "",
                publisherNote = map["publisherNote"] as? String ?: "",
                chapters = chaptersList,
                published = map["published"] as? Boolean ?: true,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}
