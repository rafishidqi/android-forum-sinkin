// app/src/main/java/com/sidki/forumsinkin/models/Category.kt
package com.sidki.forumsinkin.models

data class Category(
    val id: Int,
    val name: String,
    val slug: String,
    val created_at: String?, // DIUBAH: Menjadi nullable
    val updated_at: String?,  // DIUBAH: Menjadi nullable
    val is_followed_by_user: Boolean? = null // DIUBAH: Tambahkan properti ini, nullable
)
