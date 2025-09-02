package com.sidki.forumsinkin.fragments

/**
 * Antarmuka ini digunakan sebagai listener untuk mengirimkan notifikasi dari sebuah Fragment
 * (misalnya ProfileFragment) ke Activity induknya (misalnya MainActivity)
 * ketika ada data profil yang diperbarui.
 */
interface ProfileUpdateListener {
    /**
     * Metode ini dipanggil ketika profil pengguna berhasil diperbarui.
     * Activity yang mengimplementasikan listener ini dapat menanggapi pembaruan
     * dengan memperbarui UI-nya, seperti memuat ulang avatar atau nama pengguna.
     */
    fun onProfileUpdated()
}
