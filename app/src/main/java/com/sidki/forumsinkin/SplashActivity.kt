package com.sidki.forumsinkin // Ganti dengan paket aplikasi Anda

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    // Durasi tampilan splash screen dalam milidetik (misalnya, 3 detik)
    private val SPLASH_TIME_OUT: Long = 3000

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val appLogo: ImageView = findViewById(R.id.iv_app_logo)

        // Buat animasi fade in untuk logo
        val fadeInAnimation = AlphaAnimation(0.0f, 1.0f) // Dari transparan ke penuh
        fadeInAnimation.duration = 1500 // Durasi animasi fade in (1.5 detik)
        fadeInAnimation.fillAfter = true // Pertahankan status akhir animasi

        // Mulai animasi pada logo
        appLogo.startAnimation(fadeInAnimation)

        // Gunakan Handler untuk menunda transisi ke aktivitas utama
        Handler(Looper.getMainLooper()).postDelayed({
            // Buat Intent untuk meluncurkan aktivitas utama Anda (misalnya, MainActivity)
            val intent = Intent(this, MainActivity::class.java) // Ganti MainActivity dengan aktivitas utama Anda
            startActivity(intent)

            // Terapkan animasi fade untuk transisi antar aktivitas
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)

            // Tutup aktivitas splash screen agar pengguna tidak bisa kembali ke sana
            finish()
        }, SPLASH_TIME_OUT)
    }
}
