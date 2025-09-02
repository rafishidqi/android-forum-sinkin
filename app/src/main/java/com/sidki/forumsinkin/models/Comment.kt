// app/src/main/java/com/sidki/forumsinkin/models/Comment.kt
package com.sidki.forumsinkin.models

data class Comment(
    val id: Int,
    val user_id: Int,
    val username: String, // Nama pengguna yang membuat komentar
    val post_id: Int,
    val parent_id: Int?,
    val content: String,
    val created_at: String,
    val updated_at: String,
    val children: List<Comment>? = null,
    val is_deleted: Boolean = false
)
