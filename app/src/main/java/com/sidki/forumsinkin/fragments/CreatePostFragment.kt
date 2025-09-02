package com.sidki.forumsinkin.fragments

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.setFragmentResult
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
import android.util.Log
import android.net.Uri
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import android.widget.AdapterView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.OpenableColumns // Untuk mendapatkan nama file dari Uri
import android.util.Base64 // Untuk konversi Base64
import com.sidki.forumsinkin.models.ImageUploadRequest

class CreatePostFragment : Fragment() {

    private var postIdToEdit: Int? = null // Null jika membuat, ada nilai jika mengedit
    private var currentUserId: Int = -1

    private lateinit var ivClose: ImageView
    private lateinit var btnPostOrUpdate: Button
    private lateinit var spinnerCategory: Spinner
    private lateinit var etPostTitle: EditText
    private lateinit var ivAddImage: ImageView
    private lateinit var etPostImage: EditText // EditText untuk menampilkan/memasukkan URL gambar
    private lateinit var etPostContent: EditText
    private lateinit var progressBarCreatePost: ProgressBar
    private lateinit var tvCreatePostTitle: TextView

    // UI elemen baru untuk pratinjau gambar
    private lateinit var ivSelectedImagePreview: ImageView
    private lateinit var tvSelectedImageName: TextView
    private lateinit var ivClearImage: ImageView
    private lateinit var llImagePreviewInfo: LinearLayout // Container untuk nama file dan tombol hapus

    private var selectedCategoryId: Int? = null
    private var categoriesList: MutableList<Category> = mutableListOf()
    private var selectedImageUri: Uri? = null // URI dari gambar lokal yang dipilih
    private var uploadedImageUrl: String? = null // URL gambar yang dikembalikan dari server setelah diunggah
    private var originalImageUrl: String? = null // Untuk melacak gambar asli saat edit (URL dari DB)

    // Launcher untuk memilih gambar dari galeri
    private lateinit var imagePickerLauncher: ActivityResultLauncher<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sharedPref = activity?.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val userIdString = sharedPref?.getString("user_id", null)
        currentUserId = userIdString?.toIntOrNull() ?: -1

        arguments?.let {
            postIdToEdit = it.getInt(ARG_POST_ID_TO_EDIT, -1).takeIf { id -> id != -1 }
        }

        // Inisialisasi ActivityResultLauncher di onCreate
        imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                selectedImageUri = it
                uploadedImageUrl = null // Reset URL yang diunggah sebelumnya
                displaySelectedImage(it) // Tampilkan gambar dari URI lokal
                etPostImage.setText("") // Kosongkan EditText URL gambar, karena gambar lokal yang dipilih
                Toast.makeText(context, "Gambar lokal dipilih. Akan diunggah saat posting.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_create_post, container, false)

        ivClose = view.findViewById(R.id.ivClose)
        btnPostOrUpdate = view.findViewById(R.id.btnPostOrUpdate)
        spinnerCategory = view.findViewById(R.id.spinnerCategory)
        etPostTitle = view.findViewById(R.id.etPostTitle)
        ivAddImage = view.findViewById(R.id.ivAddImage)
        etPostImage = view.findViewById(R.id.etPostImage)
        etPostContent = view.findViewById(R.id.etPostContent)
        progressBarCreatePost = view.findViewById(R.id.progressBarCreatePost)
        tvCreatePostTitle = view.findViewById(R.id.tvCreatePostTitle)

        // Inisialisasi UI elemen baru
        ivSelectedImagePreview = view.findViewById(R.id.ivSelectedImagePreview)
        tvSelectedImageName = view.findViewById(R.id.tvSelectedImageName)
        ivClearImage = view.findViewById(R.id.ivClearImage)
        llImagePreviewInfo = view.findViewById(R.id.llImagePreviewInfo)

        if (postIdToEdit != null) {
            tvCreatePostTitle.text = "Edit Postingan"
            btnPostOrUpdate.text = "Update Postingan"
            fetchPostDetailsForEdit(postIdToEdit!!)
        } else {
            tvCreatePostTitle.text = "Buat Postingan Baru"
            btnPostOrUpdate.text = "Buat Postingan"
        }

        setupListeners()
        fetchCategories() // Panggil fungsi untuk memuat kategori

        return view
    }

    override fun onResume() {
        super.onResume()
        // Ini akan memastikan kategori dimuat ulang setiap kali fragment kembali ke foreground
        fetchCategories()
    }

    private fun setupListeners() {
        ivClose.setOnClickListener {
            context?.let { ctx ->
                MaterialAlertDialogBuilder(ctx)
                    .setTitle("Batalkan Postingan?")
                    .setMessage("Anda yakin ingin meninggalkan halaman ini? Perubahan Anda mungkin tidak disimpan.")
                    .setPositiveButton("Ya, Batalkan") { dialog, _ ->
                        activity?.supportFragmentManager?.popBackStack()
                        (activity as? MainActivity)?.selectHomeTab()
                        dialog.dismiss()
                    }
                    .setNegativeButton("Tidak, Lanjutkan") { dialog, _ ->
                        dialog.cancel()
                    }
                    .show()
            }
        }

        btnPostOrUpdate.setOnClickListener {
            if (postIdToEdit != null) {
                performUpdatePost()
            } else {
                performCreatePost()
            }
        }

        // ivAddImage sekarang memicu pemilihan gambar dari galeri
        ivAddImage.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        ivClearImage.setOnClickListener {
            clearSelectedImage()
        }

        // Listener untuk EditText URL gambar (jika user memasukkan URL manual)
        etPostImage.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus && etPostImage.text.toString().isNotEmpty()) {
                val urlString = etPostImage.text.toString().trim()
                if (urlString.startsWith("http://") || urlString.startsWith("https://")) {
                    // Jika ada URI lokal yang dipilih, prioritas ke URI lokal.
                    // Jika tidak, gunakan URL manual.
                    if (selectedImageUri == null) {
                        uploadedImageUrl = urlString // Simpan URL manual sebagai URL yang akan digunakan
                        displaySelectedImage(urlString)
                    }
                } else {
                    // Jika bukan URL valid, bersihkan pratinjau dan tampilkan pesan
                    clearSelectedImage()
                    Toast.makeText(context, "URL gambar tidak valid. Harus dimulai dengan http:// atau https://", Toast.LENGTH_LONG).show()
                }
            } else if (hasFocus && etPostImage.text.toString().isEmpty()) {
                // Jika fokus dan EditText kosong, sembunyikan pratinjau
                clearSelectedImage()
            }
        }
    }

    // Menampilkan gambar dari URI lokal
    private fun displaySelectedImage(uri: Uri) {
        Glide.with(this)
            .load(uri)
            .diskCacheStrategy(DiskCacheStrategy.NONE) // Jangan cache URI lokal
            .skipMemoryCache(true) // Jangan cache di memori untuk URI lokal
            .placeholder(R.drawable.ic_image_placeholder)
            .error(R.drawable.ic_broken_image)
            .into(ivSelectedImagePreview)
        ivSelectedImagePreview.visibility = View.VISIBLE

        tvSelectedImageName.text = getFileName(uri)
        llImagePreviewInfo.visibility = View.VISIBLE
    }

    // Menampilkan gambar dari URL publik
    private fun displaySelectedImage(imageUrl: String) {
        Glide.with(this)
            .load(imageUrl)
            .diskCacheStrategy(DiskCacheStrategy.ALL) // Cache gambar dari URL
            .placeholder(R.drawable.ic_image_placeholder)
            .error(R.drawable.ic_broken_image)
            .into(ivSelectedImagePreview)
        ivSelectedImagePreview.visibility = View.VISIBLE

        val fileName = try {
            Uri.parse(imageUrl).lastPathSegment ?: "Gambar dari URL"
        } catch (e: Exception) {
            "Gambar dari URL"
        }
        tvSelectedImageName.text = fileName
        llImagePreviewInfo.visibility = View.VISIBLE
    }

    private fun clearSelectedImage() {
        selectedImageUri = null
        uploadedImageUrl = null
        originalImageUrl = null // Reset original image URL juga
        ivSelectedImagePreview.setImageDrawable(null)
        ivSelectedImagePreview.visibility = View.GONE
        tvSelectedImageName.text = ""
        llImagePreviewInfo.visibility = View.GONE
        etPostImage.setText("") // Pastikan EditText juga dikosongkan
    }

    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = requireContext().contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        result = it.getString(nameIndex)
                    }
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != -1) {
                result = result?.substring(cut!! + 1)
            }
        }
        return result ?: "Tidak diketahui"
    }

    private fun fetchCategories() {
        if (currentUserId == -1) {
            Toast.makeText(context, "User ID tidak ditemukan. Tidak dapat memuat kategori yang diikuti.", Toast.LENGTH_LONG).show()
            return
        }

        progressBarCreatePost.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.getFollowedCategories(currentUserId)
                withContext(Dispatchers.Main) {
                    progressBarCreatePost.visibility = View.GONE
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                it.data?.let { fetchedCategories ->
                                    categoriesList.clear()
                                    categoriesList.addAll(fetchedCategories)
                                    setupCategorySpinner()
                                }
                                if (it.data.isNullOrEmpty()) {
                                    Toast.makeText(context, "Anda belum mengikuti kategori apa pun.", Toast.LENGTH_LONG).show()
                                }
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal memuat kategori yang diikuti.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("CreatePostFragment", "Error HTTP Fetch Followed Categories: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal memuat kategori yang diikuti: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBarCreatePost.visibility = View.GONE
                    Log.e("CreatePostFragment", "Exception Fetch Followed Categories: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat memuat kategori yang diikuti: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupCategorySpinner() {
        val categoryNames = categoriesList.map { it.name }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categoryNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategory.adapter = adapter

        spinnerCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedCategoryId = categoriesList[position].id
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedCategoryId = null
            }
        }
    }

    private fun fetchPostDetailsForEdit(postId: Int) {
        progressBarCreatePost.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.getPostDetail(postId, currentUserId)
                withContext(Dispatchers.Main) {
                    progressBarCreatePost.visibility = View.GONE
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                val post = it.data
                                post?.let { p ->
                                    etPostTitle.setText(p.title)
                                    etPostContent.setText(p.content)
                                    // Jika ada URL gambar, tampilkan dan atur originalImageUrl
                                    if (!p.image.isNullOrEmpty()) {
                                        originalImageUrl = p.image // Simpan URL gambar asli dari DB
                                        uploadedImageUrl = p.image // Anggap ini sebagai URL yang sudah diunggah
                                        etPostImage.setText(p.image) // Tampilkan di EditText
                                        displaySelectedImage(p.image) // Tampilkan gambar dari URL
                                    } else {
                                        clearSelectedImage()
                                    }

                                    // Pilih kategori di spinner
                                    val selectedIndex = categoriesList.indexOfFirst { cat -> cat.id == p.category_id }
                                    if (selectedIndex != -1) {
                                        spinnerCategory.setSelection(selectedIndex)
                                        selectedCategoryId = p.category_id
                                    } else {
                                        val originalCategory = Category(
                                            id = p.category_id,
                                            name = p.category_name,
                                            slug = "",
                                            created_at = "",
                                            updated_at = "",
                                        )
                                        if (!categoriesList.any { cat -> cat.id == originalCategory.id }) {
                                            categoriesList.add(0, originalCategory)
                                            setupCategorySpinner()
                                            spinnerCategory.setSelection(0)
                                            selectedCategoryId = p.category_id
                                            Toast.makeText(context, "Kategori asli postingan ini tidak Anda ikuti, tetapi ditampilkan untuk diedit.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal memuat detail postingan untuk edit.", Toast.LENGTH_LONG).show()
                                activity?.supportFragmentManager?.popBackStack()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("CreatePostFragment", "Error HTTP Fetch Post for Edit: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal memuat detail postingan untuk edit: ${response.message()}", Toast.LENGTH_LONG).show()
                        activity?.supportFragmentManager?.popBackStack()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBarCreatePost.visibility = View.GONE
                    Log.e("CreatePostFragment", "Exception Fetch Post for Edit: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat memuat detail postingan untuk edit: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Mengunggah gambar lokal ke server sebagai Base64 dan mengembalikan URL publiknya.
     * @param imageUri URI gambar lokal yang akan diunggah.
     * @return Result<String> yang berisi URL gambar jika berhasil, atau pesan error jika gagal.
     */
    private suspend fun uploadImage(imageUri: Uri): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val inputStream = requireContext().contentResolver.openInputStream(imageUri)
                val bytes = inputStream?.readBytes()
                inputStream?.close()

                if (bytes == null) {
                    return@withContext Result.failure(Exception("Gagal membaca data gambar dari URI."))
                }

                val base64Image = Base64.encodeToString(bytes, Base64.NO_WRAP)
                Log.d("CreatePostFragment", "Image Base64 length: ${base64Image.length}")

                // -- PENTING: BARIS INI HARUS DIUBAH --
                // Ganti cara memanggil fungsi agar sesuai dengan definisi API
                val response = RetrofitClient.instance.uploadImage(
                    imageBase64 = base64Image,
                    userId = currentUserId.toString() // Ambil user ID dari variabel fragment
                )
                // -- AKHIR PERUBAHAN --

                if (response.isSuccessful) {
                    val apiResponse = response.body()
                    if (apiResponse != null && apiResponse.success) {
                        apiResponse.data?.image_url?.let { url ->
                            Log.d("CreatePostFragment", "Image uploaded successfully: $url")
                            Result.success(url)
                        } ?: Result.failure(Exception("URL gambar kosong dari server."))
                    } else {
                        val errorMessage = apiResponse?.message ?: "Gagal mengunggah gambar."
                        Log.e("CreatePostFragment", "Image upload API error: $errorMessage")
                        Result.failure(Exception(errorMessage))
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("CreatePostFragment", "Image upload HTTP error: ${response.code()} - $errorBody")
                    Result.failure(Exception("Gagal mengunggah gambar: ${response.message()}"))
                }
            } catch (e: IOException) {
                Log.e("CreatePostFragment", "Image upload IOException: ${e.message}", e)
                Result.failure(Exception("Kesalahan koneksi saat mengunggah gambar: ${e.message}"))
            } catch (e: HttpException) {
                Log.e("CreatePostFragment", "Image upload HttpException: ${e.message()}", e)
                Result.failure(Exception("Kesalahan server saat mengunggah gambar: ${e.message()}"))
            } catch (e: Exception) {
                Log.e("CreatePostFragment", "Image upload unexpected Exception: ${e.message}", e)
                Result.failure(Exception("Terjadi kesalahan tak terduga saat mengunggah gambar: ${e.message}"))
            }
        }
    }

    private fun performCreatePost() {
        if (currentUserId == -1) {
            Toast.makeText(context, "Anda harus login untuk membuat postingan.", Toast.LENGTH_SHORT).show()
            return
        }

        val title = etPostTitle.text.toString().trim()
        val content = etPostContent.text.toString().trim()
        val categoryId = selectedCategoryId

        if (categoryId == null) {
            Toast.makeText(context, "Pilih kategori terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        if (title.isEmpty()) {
            Toast.makeText(context, "Judul tidak boleh kosong.", Toast.LENGTH_SHORT).show()
            return
        }
        if (content.isEmpty()) {
            Toast.makeText(context, "Konten tidak boleh kosong.", Toast.LENGTH_SHORT).show()
            return
        }

        progressBarCreatePost.visibility = View.VISIBLE
        btnPostOrUpdate.isEnabled = false

        CoroutineScope(Dispatchers.Main).launch { // Gunakan Dispatchers.Main untuk update UI
            var finalImageUrl: String? = null

            // Prioritas: 1. Gambar lokal yang dipilih, 2. URL manual di EditText
            if (selectedImageUri != null) {
                Toast.makeText(context, "Mengunggah gambar...", Toast.LENGTH_SHORT).show()
                val uploadResult = uploadImage(selectedImageUri!!)
                uploadResult.onSuccess { url ->
                    finalImageUrl = url
                }.onFailure { e ->
                    Toast.makeText(context, e.message ?: "Gagal mengunggah gambar.", Toast.LENGTH_LONG).show()
                    progressBarCreatePost.visibility = View.GONE
                    btnPostOrUpdate.isEnabled = true
                    return@launch // Hentikan proses jika upload gagal
                }
            } else if (etPostImage.text.toString().trim().isNotEmpty()) {
                val manualUrl = etPostImage.text.toString().trim()
                if (manualUrl.startsWith("http://") || manualUrl.startsWith("https://")) {
                    finalImageUrl = manualUrl
                } else {
                    Toast.makeText(context, "URL gambar tidak valid. Harus dimulai dengan http:// atau https://", Toast.LENGTH_LONG).show()
                    progressBarCreatePost.visibility = View.GONE
                    btnPostOrUpdate.isEnabled = true
                    return@launch
                }
            }

            Log.d("CreatePostFragment", "Data to be sent:")
            Log.d("CreatePostFragment", "  User ID: $currentUserId")
            Log.d("CreatePostFragment", "  Category ID: $selectedCategoryId")
            Log.d("CreatePostFragment", "  Title: \"$title\"")
            Log.d("CreatePostFragment", "  Content: \"$content\"")
            Log.d("CreatePostFragment", "  Final Image URL: \"$finalImageUrl\"")

            try {
                val response = RetrofitClient.instance.createPost(
                    currentUserId,
                    selectedCategoryId!!,
                    title,
                    content,
                    finalImageUrl // Gunakan URL yang sudah diunggah atau manual
                )
                withContext(Dispatchers.Main) {
                    progressBarCreatePost.visibility = View.GONE
                    btnPostOrUpdate.isEnabled = true

                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(context, it.message ?: "Postingan berhasil dibuat!", Toast.LENGTH_SHORT).show()
                                setFragmentResult("post_action_completed", Bundle().apply {
                                    putBoolean("refresh_posts", true)
                                })
                                activity?.supportFragmentManager?.popBackStack()
                                (activity as? MainActivity)?.selectHomeTab()
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal membuat postingan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("CreatePostFragment", "Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal membuat postingan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBarCreatePost.visibility = View.GONE
                    btnPostOrUpdate.isEnabled = true
                    Log.e("CreatePostFragment", "Exception: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat membuat postingan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun performUpdatePost() {
        val postId = postIdToEdit ?: run {
            Toast.makeText(context, "Post ID untuk update tidak valid.", Toast.LENGTH_SHORT).show()
            return
        }
        if (currentUserId == -1) {
            Toast.makeText(context, "Anda harus login untuk mengedit postingan.", Toast.LENGTH_SHORT).show()
            return
        }

        val title = etPostTitle.text.toString().trim()
        val content = etPostContent.text.toString().trim()
        val categoryId = selectedCategoryId

        if (categoryId == null) {
            Toast.makeText(context, "Pilih kategori terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        if (title.isEmpty()) {
            Toast.makeText(context, "Judul tidak boleh kosong.", Toast.LENGTH_SHORT).show()
            return
        }
        if (content.isEmpty()) {
            Toast.makeText(context, "Konten tidak boleh kosong.", Toast.LENGTH_SHORT).show()
            return
        }

        progressBarCreatePost.visibility = View.VISIBLE
        btnPostOrUpdate.isEnabled = false

        CoroutineScope(Dispatchers.Main).launch { // Gunakan Dispatchers.Main untuk update UI
            var finalImageUrl: String? = null

            // Prioritas: 1. Gambar lokal yang dipilih, 2. URL manual di EditText, 3. URL asli dari database
            if (selectedImageUri != null) {
                Toast.makeText(context, "Mengunggah gambar...", Toast.LENGTH_SHORT).show()
                val uploadResult = uploadImage(selectedImageUri!!)
                uploadResult.onSuccess { url ->
                    finalImageUrl = url
                }.onFailure { e ->
                    Toast.makeText(context, e.message ?: "Gagal mengunggah gambar.", Toast.LENGTH_LONG).show()
                    progressBarCreatePost.visibility = View.GONE
                    btnPostOrUpdate.isEnabled = true
                    return@launch // Hentikan proses jika upload gagal
                }
            } else if (etPostImage.text.toString().trim().isNotEmpty()) {
                val manualUrl = etPostImage.text.toString().trim()
                if (manualUrl.startsWith("http://") || manualUrl.startsWith("https://")) {
                    finalImageUrl = manualUrl
                } else {
                    Toast.makeText(context, "URL gambar tidak valid. Harus dimulai dengan http:// atau https://", Toast.LENGTH_LONG).show()
                    progressBarCreatePost.visibility = View.GONE
                    btnPostOrUpdate.isEnabled = true
                    return@launch
                }
            } else {
                // Jika tidak ada gambar lokal baru dan EditText URL kosong, berarti user ingin menghapus gambar
                // atau tidak ada perubahan pada gambar yang sudah ada.
                // Jika originalImageUrl tidak null, itu berarti ada gambar sebelumnya dan sekarang dihapus.
                finalImageUrl = null // Set ke null jika tidak ada input gambar baru
            }

            // Jika user memilih gambar lokal, finalImageUrl akan diisi dari hasil upload.
            // Jika user memasukkan URL manual, finalImageUrl akan diisi dari EditText.
            // Jika user tidak melakukan apa-apa pada gambar, dan sebelumnya ada gambar,
            // maka originalImageUrl akan tetap menjadi URL yang digunakan.
            // Jika user menghapus URL di EditText atau tidak memilih gambar baru,
            // maka finalImageUrl akan menjadi null, yang berarti gambar dihapus.
            if (selectedImageUri == null && etPostImage.text.toString().trim().isEmpty() && originalImageUrl != null) {
                // Kasus user menghapus gambar yang sudah ada
                finalImageUrl = null
            } else if (selectedImageUri == null && etPostImage.text.toString().trim().isNotEmpty() && uploadedImageUrl == null) {
                // Kasus user memasukkan URL manual baru tanpa memilih file lokal
                finalImageUrl = etPostImage.text.toString().trim()
            } else if (selectedImageUri == null && etPostImage.text.toString().trim().isEmpty() && originalImageUrl == null) {
                // Kasus tidak ada gambar sebelumnya dan tidak ada gambar baru
                finalImageUrl = null
            }


            Log.d("CreatePostFragment", "Data to be sent for update:")
            Log.d("CreatePostFragment", "  Post ID: $postId")
            Log.d("CreatePostFragment", "  User ID: $currentUserId")
            Log.d("CreatePostFragment", "  Category ID: $categoryId")
            Log.d("CreatePostFragment", "  Title: \"$title\"")
            Log.d("CreatePostFragment", "  Content: \"$content\"")
            Log.d("CreatePostFragment", "  Final Image URL: \"$finalImageUrl\"")

            try {
                val response = RetrofitClient.instance.updatePost(
                    postId,
                    currentUserId,
                    categoryId!!,
                    title,
                    content,
                    finalImageUrl // Gunakan URL yang sudah diunggah, manual, atau null
                )

                withContext(Dispatchers.Main) {
                    progressBarCreatePost.visibility = View.GONE
                    btnPostOrUpdate.isEnabled = true

                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(context, it.message ?: "Postingan berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                                setFragmentResult("post_action_completed", Bundle().apply {
                                    putBoolean("refresh_posts", true)
                                })
                                activity?.supportFragmentManager?.popBackStack()
                                (activity as? MainActivity)?.selectHomeTab()
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal memperbarui postingan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("CreatePostFragment", "Error HTTP Update: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal memperbarui postingan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBarCreatePost.visibility = View.GONE
                    btnPostOrUpdate.isEnabled = true
                    Log.e("CreatePostFragment", "Exception Update: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat memperbarui postingan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    companion object {
        private const val ARG_POST_ID_TO_EDIT = "post_id_to_edit"

        @JvmStatic
        fun newInstance() = CreatePostFragment()

        @JvmStatic
        fun newInstanceForEdit(postId: Int) =
            CreatePostFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_POST_ID_TO_EDIT, postId)
                }
            }
    }
}
