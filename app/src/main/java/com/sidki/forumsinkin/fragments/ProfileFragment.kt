package com.sidki.forumsinkin.fragments

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.util.Log // Import Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.bumptech.glide.Glide
import com.sidki.forumsinkin.MainActivity
import com.sidki.forumsinkin.fragments.ProfileUpdateListener
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.api.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.IOException // Import IOException

class ProfileFragment : Fragment() {

    private lateinit var ivProfileAvatar: ImageView
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileUsername: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvProfileBio: TextView
    private lateinit var btnEditProfile: Button
    private lateinit var ivCloseProfile: ImageView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout

    private var tempSelectedImageUri: Uri? = null
    private var dialogAvatarImageView: ImageView? = null

    private lateinit var pickImageLauncher: ActivityResultLauncher<Intent>

    // PENTING: Mendefinisikan listener untuk berkomunikasi dengan Activity
    private var listener: ProfileUpdateListener? = null

    override fun onAttach(context: Context) {
        super.onAttach(context)
        // PENTING: Mendapatkan referensi ke Activity yang mengimplementasikan interface
        if (context is ProfileUpdateListener) {
            listener = context
        } else {
            throw RuntimeException("$context must implement ProfileUpdateListener")
        }
    }

    override fun onDetach() {
        super.onDetach()
        // PENTING: Melepas referensi saat Fragment terlepas
        listener = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri ->
                    val contentResolver = requireActivity().contentResolver
                    val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    try {
                        contentResolver.takePersistableUriPermission(uri, takeFlags)
                    } catch (e: SecurityException) {
                        Log.e("ProfileFragment", "Gagal mendapatkan izin persisten untuk URI: ${e.message}")
                        Toast.makeText(requireContext(), "Gagal mendapatkan izin untuk gambar. Coba lagi.", Toast.LENGTH_SHORT).show()
                        return@registerForActivityResult
                    }

                    tempSelectedImageUri = uri
                    dialogAvatarImageView?.let {
                        Glide.with(this)
                            .load(uri)
                            .placeholder(R.drawable.ic_default_avatar)
                            .error(R.drawable.ic_default_avatar)
                            .circleCrop()
                            .into(it)
                    }
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar)
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileUsername = view.findViewById(R.id.tvProfileUsername)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        tvProfileBio = view.findViewById(R.id.tvProfileBio)
        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        ivCloseProfile = view.findViewById(R.id.ivCloseProfile)
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout)

        loadUserProfile()

        btnEditProfile.setOnClickListener {
            showEditProfileDialog()
        }

        ivCloseProfile.setOnClickListener {
            if (activity is MainActivity) {
                (activity as MainActivity).selectHomeTab()
            }
        }

        swipeRefreshLayout.setOnRefreshListener {
            loadUserProfile()
        }

        return view
    }

    private fun loadUserProfile() {
        val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val userName = sharedPref.getString("user_name", "Nama Pengguna")
        val userUsername = sharedPref.getString("user_username", "username")
        val userEmail = sharedPref.getString("user_email", "email@example.com")
        val userAvatarUrl = sharedPref.getString("user_avatar_url", "") // Ambil URL avatar
        val userBio = sharedPref.getString("user_bio", "")

        tvProfileName.text = userName
        tvProfileUsername.text = "u/$userUsername"
        tvProfileEmail.text = userEmail

        if (!userBio.isNullOrEmpty()) {
            tvProfileBio.text = userBio
            tvProfileBio.visibility = View.VISIBLE
        } else {
            tvProfileBio.text = "Anda belum memiliki bio"
            tvProfileBio.visibility = View.VISIBLE
        }

        if (!userAvatarUrl.isNullOrEmpty()) {
            // Pastikan URL adalah URL HTTP/HTTPS yang valid sebelum memuatnya
            if (userAvatarUrl.startsWith("http://") || userAvatarUrl.startsWith("https://")) {
                Glide.with(this)
                    .load(Uri.parse(userAvatarUrl))
                    .placeholder(R.drawable.ic_default_avatar)
                    .error(R.drawable.ic_default_avatar)
                    .circleCrop()
                    .into(ivProfileAvatar)
            } else {
                // Jika URL tidak valid (misalnya masih content://), gunakan avatar default
                Log.w("ProfileFragment", "URL avatar dari SharedPreferences tidak valid: $userAvatarUrl")
                ivProfileAvatar.setImageResource(R.drawable.ic_default_avatar)
            }
        } else {
            ivProfileAvatar.setImageResource(R.drawable.ic_default_avatar)
        }

        swipeRefreshLayout.isRefreshing = false
    }

    private fun showEditProfileDialog() {
        val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val currentUserId = sharedPref.getString("user_id", null)
        val currentName = sharedPref.getString("user_name", "Nama Pengguna")
        val currentUsername = sharedPref.getString("user_username", "username")
        val currentEmail = sharedPref.getString("user_email", "email@example.com")
        val currentBio = sharedPref.getString("user_bio", "")
        val currentAvatarUrl = sharedPref.getString("user_avatar_url", "")

        if (currentUserId == null) {
            Toast.makeText(requireContext(), "User ID tidak ditemukan. Silakan login ulang.", Toast.LENGTH_SHORT).show()
            return
        }

        val builder = AlertDialog.Builder(requireContext())
        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_profile, null)
        builder.setView(dialogView)

        val etEditName = dialogView.findViewById<EditText>(R.id.etEditName)
        val etEditUsername = dialogView.findViewById<EditText>(R.id.etEditUsername)
        val etEditEmail = dialogView.findViewById<EditText>(R.id.etEditEmail)
        val etEditBio = dialogView.findViewById<EditText>(R.id.etEditBio)
        val ivDialogAvatar = dialogView.findViewById<ImageView>(R.id.ivProfileAvatar)
        val tvChangeAvatar = dialogView.findViewById<TextView>(R.id.tvChangeAvatar)

        dialogAvatarImageView = ivDialogAvatar

        etEditName.setText(currentName)
        etEditUsername.setText(currentUsername)
        etEditEmail.setText(currentEmail)
        etEditBio.setText(currentBio)

        if (!currentAvatarUrl.isNullOrEmpty()) {
            // Pastikan URL adalah URL HTTP/HTTPS yang valid sebelum memuatnya di dialog
            if (currentAvatarUrl.startsWith("http://") || currentAvatarUrl.startsWith("https://")) {
                Glide.with(this)
                    .load(Uri.parse(currentAvatarUrl))
                    .placeholder(R.drawable.ic_default_avatar)
                    .error(R.drawable.ic_default_avatar)
                    .circleCrop()
                    .into(ivDialogAvatar)
            } else {
                // Jika URL tidak valid, gunakan avatar default
                Log.w("ProfileFragment", "URL avatar dari SharedPreferences tidak valid di dialog: $currentAvatarUrl")
                ivDialogAvatar.setImageResource(R.drawable.ic_default_avatar)
            }
        } else {
            ivDialogAvatar.setImageResource(R.drawable.ic_default_avatar)
        }

        tvChangeAvatar.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "image/*"
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            pickImageLauncher.launch(intent)
        }
        ivDialogAvatar.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "image/*"
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            pickImageLauncher.launch(intent)
        }

        builder.setPositiveButton("Simpan") { dialog, _ ->
            val newName = etEditName.text.toString().trim()
            val newUsername = etEditUsername.text.toString().trim()
            val newEmail = etEditEmail.text.toString().trim()
            val newBio = etEditBio.text.toString().trim()

            if (newName.isEmpty() || newUsername.isEmpty() || newEmail.isEmpty()) {
                Toast.makeText(requireContext(), "Nama, Username, dan Email tidak boleh kosong!", Toast.LENGTH_LONG).show()
                return@setPositiveButton
            }

            var base64Image: String? = null
            tempSelectedImageUri?.let { uri ->
                base64Image = uriToBase64(uri) // Konversi URI ke Base64
            }

            val loadingDialog = AlertDialog.Builder(requireContext())
                .setMessage("Memperbarui profil...")
                .setCancelable(false)
                .create()
            loadingDialog.show()

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val response = RetrofitClient.instance.updateProfile(
                        userId = currentUserId!!,
                        fullName = newName,
                        username = newUsername,
                        email = newEmail,
                        bio = newBio.ifEmpty { null },
                        avatarBase64 = base64Image, // Kirim string Base64
                        currentAvatarUrl = if (currentAvatarUrl.isNullOrEmpty() || currentAvatarUrl.startsWith("content://")) null else currentAvatarUrl // Kirim URL publik yang valid, atau null
                    )

                    withContext(Dispatchers.Main) {
                        loadingDialog.dismiss()

                        if (response.isSuccessful) {
                            val apiResponse = response.body()
                            if (apiResponse != null) {
                                if (apiResponse.success) {
                                    val updatedUser = apiResponse.data
                                    if (updatedUser != null) {
                                        val editor = sharedPref.edit()
                                        editor.putString("user_name", updatedUser.fullName)
                                        editor.putString("user_username", updatedUser.username)
                                        editor.putString("user_email", updatedUser.email)
                                        editor.putString("user_bio", updatedUser.bio)
                                        // HANYA SIMPAN URL AVATAR DARI SERVER JIKA TIDAK NULL/KOSONG
                                        // Karena server yang bertanggung jawab memberikan URL publik yang benar
                                        editor.putString("user_avatar_url", updatedUser.avatarUrl)
                                        editor.apply()

                                        // PENTING: Memanggil metode callback
                                        listener?.onProfileUpdated()

                                        loadUserProfile()
                                        Toast.makeText(requireContext(), "Profil berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                                        dialog.dismiss()
                                    } else {
                                        Toast.makeText(requireContext(), "Gagal memperbarui profil: Data pengguna tidak lengkap.", Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    Toast.makeText(requireContext(), "Gagal memperbarui profil: ${apiResponse.message}", Toast.LENGTH_LONG).show()
                                }
                            } else {
                                Toast.makeText(requireContext(), "Respons API kosong.", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            val errorBody = response.errorBody()?.string()
                            Toast.makeText(requireContext(), "Gagal memperbarui profil: ${response.code()} - ${errorBody ?: "Kesalahan tidak diketahui"}", Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        loadingDialog.dismiss()
                        Toast.makeText(requireContext(), "Terjadi kesalahan jaringan: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        builder.setNegativeButton("Batal") { dialog, _ ->
            tempSelectedImageUri = null
            dialogAvatarImageView = null
            dialog.cancel()
        }

        val dialog = builder.create()
        dialog.show()

        dialog.setOnDismissListener {
            tempSelectedImageUri = null
            dialogAvatarImageView = null
        }
    }

    private fun uriToBase64(uri: Uri): String? {
        return try {
            val inputStream: InputStream? = requireContext().contentResolver.openInputStream(uri)
            inputStream?.use { input ->
                val bytes = input.readBytes()
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
        } catch (e: IOException) { // Tangani IOException secara spesifik
            Log.e("ProfileFragment", "IOException saat mengonversi URI ke Base64: ${e.message}", e)
            Toast.makeText(requireContext(), "Gagal membaca gambar: ${e.message}", Toast.LENGTH_SHORT).show()
            null
        } catch (e: Exception) { // Tangani Exception umum lainnya
            Log.e("ProfileFragment", "Kesalahan tak terduga saat mengonversi URI ke Base64: ${e.message}", e)
            Toast.makeText(requireContext(), "Gagal mengonversi gambar ke Base64.", Toast.LENGTH_SHORT).show()
            null
        }
    }
}
