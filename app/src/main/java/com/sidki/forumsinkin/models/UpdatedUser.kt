package com.sidki.forumsinkin.models

import com.google.gson.annotations.SerializedName

// Model data pengguna yang diharapkan dari respons API setelah update
// Pastikan nama variabel di sini sesuai dengan kunci JSON yang dikirim dari PHP
data class UpdatedUser(
    @SerializedName("uid") val uid: String,
    @SerializedName("fullName") val fullName: String,
    @SerializedName("username") val username: String,
    @SerializedName("email") val email: String,
    @SerializedName("bio") val bio: String?, // Bisa null
    @SerializedName("avatarUrl") val avatarUrl: String? // Bisa null
)


