// app/src/main/java/com/sidki/forumsinkin/LoginActivity.kt
package com.sidki.forumsinkin

import android.content.Context // Pastikan import ini ada
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.sidki.forumsinkin.api.RetrofitClient
import com.sidki.forumsinkin.models.ApiResponse
import com.sidki.forumsinkin.models.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import android.graphics.LinearGradient
import android.graphics.Shader
import androidx.core.content.ContextCompat

class LoginActivity : AppCompatActivity() {

    private lateinit var tvAppTitle: TextView
    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvRegisterPrompt: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // --- Periksa status login di sini sebelum mengatur layout ---
        val sharedPref = getSharedPreferences("app_prefs", Context.MODE_PRIVATE) // Menggunakan Context.MODE_PRIVATE
        val authToken = sharedPref.getString("auth_token", null)

        if (!authToken.isNullOrEmpty()) {
            // Jika token ada, berarti sudah login, langsung ke MainActivity
            startActivity(Intent(this, MainActivity::class.java))
            finish() // Tutup LoginActivity agar tidak bisa kembali
            return // Penting: Hentikan eksekusi onCreate()
        }
        // --- Akhir pemeriksaan status login ---

        setContentView(R.layout.activity_login)

        tvAppTitle = findViewById(R.id.tvAppTitle)
        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvRegisterPrompt = findViewById(R.id.tvRegisterPrompt)

        // Menerapkan gradient pada teks "SinkIn"
        val startColor = ContextCompat.getColor(this, R.color.blue_gradient_start)
        val endColor = ContextCompat.getColor(this, R.color.purple_gradient_end)

        val textShader = LinearGradient(
            0f, 0f, tvAppTitle.paint.measureText(tvAppTitle.text.toString()), tvAppTitle.textSize,
            intArrayOf(startColor, endColor),
            null,
            Shader.TileMode.CLAMP
        )
        tvAppTitle.paint.shader = textShader

        btnLogin.setOnClickListener {
            performLogin()
        }

        tvRegisterPrompt.setOnClickListener {
            // Toast "Membuka halaman registrasi..." dihapus karena redundan
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun performLogin() {
        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Username dan password tidak boleh kosong", Toast.LENGTH_SHORT).show()
            return
        }

        // Jalankan operasi jaringan di CoroutineScope IO
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Panggil API login dengan username dan password
                val response = RetrofitClient.instance.login(username, password)

                // Kembali ke Main thread untuk update UI
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                // Pastikan it.user dan it.user?.id tidak null sebelum menyimpan
                                if (it.user?.id != null && it.token != null) {
                                    val sharedPref = getSharedPreferences("app_prefs", MODE_PRIVATE)
                                    with(sharedPref.edit()) {
                                        putString("auth_token", it.token)
                                        putString("user_id", it.user.id.toString()) // Simpan user_id
                                        putString("user_name", it.user.name)
                                        putString("user_username", it.user.username)
                                        putString("user_email", it.user.email)
                                        putString("user_avatar", it.user.avatar)
                                        putString("user_bio", it.user.bio)
                                        putBoolean("user_is_active", it.user.is_active)
                                        apply()
                                    }
                                    val messageToShow = it.message ?: "Login berhasil!"
                                    Toast.makeText(this@LoginActivity, messageToShow, Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                                    finish()
                                } else {
                                    // Jika user ID atau token null meskipun sukses
                                    Toast.makeText(this@LoginActivity, "Login berhasil, tetapi data pengguna tidak lengkap.", Toast.LENGTH_LONG).show()
                                    Log.e("LoginActivity", "Login success but user ID or token is null. API Response: $it")
                                }
                            } else {
                                val messageToShow = it.message ?: "Login gagal. Periksa kredensial Anda."
                                Toast.makeText(this@LoginActivity, messageToShow, Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("LoginActivity", "Error HTTP: ${response.code()} - $errorBody")
                        val errorMessage = errorBody ?: "Terjadi kesalahan tidak dikenal."
                        Toast.makeText(this@LoginActivity, "Login gagal: ${response.message()}\n${errorMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    Log.e("LoginActivity", "HttpException: ${e.message()}", e)
                    Toast.makeText(this@LoginActivity, "Kesalahan server: ${e.message()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    Log.e("LoginActivity", "IOException: ${e.message}", e)
                    Toast.makeText(this@LoginActivity, "Tidak ada koneksi internet atau server tidak dapat dijangkau.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("LoginActivity", "Exception: ${e.message}", e)
                    Toast.makeText(this@LoginActivity, "Terjadi kesalahan tak terduga: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
