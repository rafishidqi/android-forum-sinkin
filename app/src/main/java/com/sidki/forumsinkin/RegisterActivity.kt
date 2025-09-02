// app/src/main/java/com/sidki/forumsinkin/RegisterActivity.kt
package com.sidki.forumsinkin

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

class RegisterActivity : AppCompatActivity() {

    private lateinit var tvAppTitle: TextView
    private lateinit var etUsername: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etPasswordConfirmation: EditText
    private lateinit var btnRegister: Button
    private lateinit var tvLoginPrompt: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register) // Pastikan Anda memiliki layout activity_register.xml

        tvAppTitle = findViewById(R.id.tvAppTitle)
        etUsername = findViewById(R.id.etUsername)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etPasswordConfirmation = findViewById(R.id.etPasswordConfirmation)
        btnRegister = findViewById(R.id.btnRegister)
        tvLoginPrompt = findViewById(R.id.tvLoginPrompt)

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

        btnRegister.setOnClickListener {
            performRegister()
        }

        tvLoginPrompt.setOnClickListener {
            // Arahkan kembali ke halaman login
            startActivity(Intent(this, LoginActivity::class.java))
            finish() // Tutup RegisterActivity
        }
    }

    private fun performRegister() {
        val username = etUsername.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val passwordConfirmation = etPasswordConfirmation.text.toString().trim()

        if (username.isEmpty() || email.isEmpty() || password.isEmpty() || passwordConfirmation.isEmpty()) {
            Toast.makeText(this, "Semua field wajib diisi", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.length < 3) {
            Toast.makeText(this, "Password minimal 8 karakter", Toast.LENGTH_SHORT).show()
            return
        }

        if (password != passwordConfirmation) {
            Toast.makeText(this, "Konfirmasi password tidak cocok", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.register(username, email, password, passwordConfirmation)

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(this@RegisterActivity, it.message ?: "Registrasi berhasil!", Toast.LENGTH_SHORT).show()
                                // Setelah registrasi berhasil, arahkan ke halaman login
                                startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                                finish() // Tutup RegisterActivity
                            } else {
                                Toast.makeText(this@RegisterActivity, it.message ?: "Registrasi gagal.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("RegisterActivity", "Error HTTP: ${response.code()} - $errorBody")
                        val errorMessage = errorBody ?: "Terjadi kesalahan tidak dikenal."
                        Toast.makeText(this@RegisterActivity, "Registrasi gagal: ${response.message()}\n${errorMessage}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    Log.e("RegisterActivity", "HttpException: ${e.message()}", e)
                    Toast.makeText(this@RegisterActivity, "Kesalahan server: ${e.message()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    Log.e("RegisterActivity", "IOException: ${e.message}", e)
                    Toast.makeText(this@RegisterActivity, "Tidak ada koneksi internet atau server tidak dapat dijangkau.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("RegisterActivity", "Exception: ${e.message}", e)
                    Toast.makeText(this@RegisterActivity, "Terjadi kesalahan tak terduga: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
