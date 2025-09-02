package com.sidki.forumsinkin.fragments

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import android.widget.EditText
import android.widget.Button
import android.widget.ProgressBar
import com.google.android.material.textfield.TextInputLayout
import com.sidki.forumsinkin.MainActivity
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.api.RetrofitClient
import com.sidki.forumsinkin.models.Category
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import java.util.regex.Pattern
import android.widget.ImageView // Import ImageView

class AddCategoryFragment : Fragment() {

    // Deklarasi elemen UI
    private lateinit var tilCategoryName: TextInputLayout
    private lateinit var etCategoryName: EditText
    private lateinit var tilCategorySlug: TextInputLayout
    private lateinit var etCategorySlug: EditText
    private lateinit var tilCategoryDescription: TextInputLayout
    private lateinit var etCategoryDescription: EditText
    private lateinit var btnAddCategory: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var ivClose: ImageView // Deklarasi ivClose

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_add_category, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Inisialisasi elemen UI
        tilCategoryName = view.findViewById(R.id.tilCategoryName)
        etCategoryName = view.findViewById(R.id.etCategoryName)
        tilCategorySlug = view.findViewById(R.id.tilCategorySlug)
        etCategorySlug = view.findViewById(R.id.etCategorySlug)
        tilCategoryDescription = view.findViewById(R.id.tilCategoryDescription)
        etCategoryDescription = view.findViewById(R.id.etCategoryDescription)
        btnAddCategory = view.findViewById(R.id.btnAddCategory)
        progressBar = view.findViewById(R.id.progressBar)
        ivClose = view.findViewById(R.id.ivClose) // Inisialisasi ivClose

        // TextWatcher untuk otomatis menghasilkan slug dari nama kategori
        etCategoryName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val name = s.toString()
                val slug = generateSlug(name)
                etCategorySlug.setText(slug)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // Listener untuk tombol "Tambah Kategori"
        btnAddCategory.setOnClickListener {
            addCategory()
        }

        // Listener untuk tombol ivClose
        ivClose.setOnClickListener {
            context?.let { ctx ->
                com.google.android.material.dialog.MaterialAlertDialogBuilder(ctx) // Pastikan menggunakan MaterialAlertDialogBuilder
                    .setTitle("Batalkan Penambahan Kategori?")
                    .setMessage("Anda yakin ingin meninggalkan halaman ini? Perubahan Anda mungkin tidak disimpan.")
                    .setPositiveButton("Ya, Batalkan") { dialog, _ ->
                        activity?.supportFragmentManager?.popBackStack() // Kembali ke fragment sebelumnya
                        (activity as? MainActivity)?.selectHomeTab() // Set home tab di bottom nav
                        dialog.dismiss()
                    }
                    .setNegativeButton("Tidak, Lanjutkan") { dialog, _ ->
                        dialog.cancel()
                    }
                    .show()
            }
        }
    }

    private fun generateSlug(name: String): String {
        var slug = name.lowercase()
        slug = slug.replace(" ", "-")
        slug = Pattern.compile("[^a-z0-9-]")
            .matcher(slug)
            .replaceAll("")
        slug = slug.replace("-+".toRegex(), "-")
        slug = slug.trim('-')
        return slug
    }

    private fun addCategory() {
        val name = etCategoryName.text.toString().trim()
        val slug = etCategorySlug.text.toString().trim()
        val description = etCategoryDescription.text.toString().trim()

        // Validasi input
        if (name.isEmpty()) {
            tilCategoryName.error = "Nama kategori tidak boleh kosong"
            return
        } else {
            tilCategoryName.error = null
        }

        if (slug.isEmpty()) {
            tilCategorySlug.error = "Slug kategori tidak boleh kosong"
            return
        } else {
            tilCategorySlug.error = null
        }

        if (description.isEmpty()) {
            tilCategoryDescription.error = "Deskripsi kategori tidak boleh kosong"
            return
        } else {
            tilCategoryDescription.error = null
        }

        // Tampilkan progress bar dan nonaktifkan tombol
        progressBar.visibility = View.VISIBLE
        btnAddCategory.isEnabled = false

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.createCategory(name, slug, description)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        if (apiResponse != null && apiResponse.success) {
                            Toast.makeText(requireContext(), apiResponse.message ?: "Kategori berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
                            // Kembali ke CategoriesFragment setelah berhasil
                            (activity as? MainActivity)?.replaceFragment(CategoriesFragment())
                            // Perbarui kategori di drawer setelah menambahkan yang baru
                            (activity as? MainActivity)?.fetchAndPopulateDrawerCategories()
                            // Set judul app bar kembali ke "Kategori"
                        } else {
                            val errorMessage = apiResponse?.message ?: "Gagal menambahkan kategori."
                            Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show()
                            Log.e("AddCategoryFragment", "API Error: $errorMessage")
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        val errorMessage = "Gagal menambahkan kategori: ${response.code()} - $errorBody"
                        Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show()
                        Log.e("AddCategoryFragment", "HTTP Error: $errorMessage")
                    }
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    val errorMessage = "Kesalahan server: ${e.message()}"
                    Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show()
                    Log.e("AddCategoryFragment", "HttpException: $errorMessage", e)
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    val errorMessage = "Tidak ada koneksi internet: ${e.message}"
                    Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show()
                    Log.e("AddCategoryFragment", "IOException: $errorMessage", e)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    val errorMessage = "Terjadi kesalahan tak terduga: ${e.message}"
                    Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show()
                    Log.e("AddCategoryFragment", "Exception: $errorMessage", e)
                }
            } finally {
                // Sembunyikan progress bar dan aktifkan kembali tombol
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    btnAddCategory.isEnabled = true
                }
            }
        }
    }
}
