package com.sidki.forumsinkin.models

import com.google.gson.annotations.SerializedName

data class UpdateProfileResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: UpdatedUser? // Data pengguna yang diperbarui, bisa null jika gagal
)