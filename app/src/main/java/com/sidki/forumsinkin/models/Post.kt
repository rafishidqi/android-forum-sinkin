// app/src/main/java/com/sidki/forumsinkin/models/Post.kt
package com.sidki.forumsinkin.models

data class Post(
    val id: Int,
    val user_id: Int,
    val username: String, // Dari join di PHP
    val category_id: Int,
    val category_name: String, // Dari join di PHP
    val title: String,
    val slug: String,
    val content: String,
    val image: String?, // Bisa null
    val type: String,
    val is_published: Int, // Atau Boolean jika Anda mengonversi di PHP
    val is_banned: Int,    // Atau Boolean jika Anda mengonversi di PHP
    val created_at: String,
    val updated_at: String,
    // Properti baru untuk aksi
    val upvote_count: Int,
    val downvote_count: Int,
    val comment_count: Int, // Jumlah komentar
    val is_saved_by_user: Boolean, // Apakah pengguna saat ini telah menyimpan postingan ini
    val user_vote_type: String?, // Tipe vote pengguna saat ini: "upvote", "downvote", atau null
    val comments: List<Comment>? = null
)
