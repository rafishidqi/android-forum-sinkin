package com.sidki.forumsinkin.models

data class User( // Properti didefinisikan langsung di konstruktor utama
    val id: Int,
    val name: String?,
    val username: String,
    val email: String,
    val avatar: String?,
    val bio: String?,
    val is_active: Boolean
)
