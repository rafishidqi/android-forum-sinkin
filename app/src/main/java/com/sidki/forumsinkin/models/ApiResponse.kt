package com.sidki.forumsinkin.models

data class ApiResponse<T>(
    val success: Boolean,
    val message: String? = null,
    val data: T? = null, // Digunakan untuk data umum (misal daftar postingan)
    val user: User? = null, // Digunakan khusus untuk respons login/register
    val token: String? = null // Digunakan khusus untuk respons login/register
)