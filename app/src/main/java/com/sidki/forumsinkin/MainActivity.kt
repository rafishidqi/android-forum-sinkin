package com.sidki.forumsinkin

import android.content.Context
import android.content.Intent
import android.graphics.LinearGradient
import android.graphics.Shader
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.WindowCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView
import com.sidki.forumsinkin.api.RetrofitClient
import com.sidki.forumsinkin.fragments.AddCategoryFragment
import com.sidki.forumsinkin.fragments.CategoriesFragment
import com.sidki.forumsinkin.fragments.CreatePostFragment
import com.sidki.forumsinkin.fragments.HomeFragment
import com.sidki.forumsinkin.fragments.ProfileFragment
import com.sidki.forumsinkin.fragments.ProfileUpdateListener // PENTING: Import listener
import com.sidki.forumsinkin.fragments.SavedFragment
import com.sidki.forumsinkin.fragments.SearchFragment
import com.sidki.forumsinkin.models.Category
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

// PENTING: Implementasikan interface ProfileUpdateListener di MainActivity
class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener, ProfileUpdateListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var ivMenu: ImageView
    private lateinit var tvAppBarTitle: TextView
    private lateinit var ivProfileAvatar: ImageView // Deklarasi untuk avatar di top app bar
    private lateinit var bottomNavigationView: BottomNavigationView

    private lateinit var navHeaderLayout: View // Deklarasi untuk layout header drawer
    private lateinit var tvDrawerName: TextView // Deklarasi untuk TextView nama di header drawer
    private lateinit var tvDrawerUsername: TextView // Tambahkan deklarasi untuk username di drawer
    private lateinit var ivDrawerAvatar: ImageView // Deklarasi untuk avatar di drawer header

    private var currentUserId: Int = -1 // Untuk menyimpan user ID yang sedang login

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)


        // Ambil user ID dari SharedPreferences
        val sharedPref = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val userIdString = sharedPref.getString("user_id", null)
        currentUserId = userIdString?.toIntOrNull() ?: -1

        // Inisialisasi elemen UI
        drawerLayout = findViewById(R.id.drawer_layout)
        navigationView = findViewById(R.id.nav_view)
        ivMenu = findViewById(R.id.ivMenu)
        tvAppBarTitle = findViewById(R.id.tvAppBarTitle)
        ivProfileAvatar = findViewById(R.id.ivProfileAvatar) // Inisialisasi ivProfileAvatar
        bottomNavigationView = findViewById(R.id.bottom_navigation)

        // Menerapkan gradient pada teks "SinkIn" di Top App Bar
        applyAppBarTitleGradient()

        // Setup Navigation Drawer
        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, R.string.navigation_drawer_open, R.string.navigation_drawer_close
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // Set OnClickListener untuk ikon menu (hamburger)
        ivMenu.setOnClickListener {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                drawerLayout.openDrawer(GravityCompat.START)
            }
        }

        // Set listener untuk NavigationView
        navigationView.setNavigationItemSelectedListener(this)

        // Ambil referensi ke view di header drawer
        val headerView = navigationView.getHeaderView(0)
        navHeaderLayout = headerView.findViewById(R.id.navHeaderLayout) // Inisialisasi navHeaderLayout
        tvDrawerUsername = headerView.findViewById(R.id.tvDrawerUsername) // Inisialisasi tvDrawerUsername
        tvDrawerName = headerView.findViewById(R.id.tvDrawerName) // Inisialisasi tvDrawerName
        ivDrawerAvatar = headerView.findViewById(R.id.imageView) // Inisialisasi ivDrawerAvatar dengan ID 'imageView' dari XML Anda

        // Set username dan nama di header drawer
        val username = sharedPref.getString("user_username", "Guest")
        val name = sharedPref.getString("user_name", "SinkIn") // Ambil nama dari SharedPreferences
        tvDrawerUsername.text = "u/$username"
        tvDrawerName.text = name // Atur nama pengguna di sini

        // Set OnClickListener untuk seluruh header drawer
        navHeaderLayout.setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START) // Tutup drawer terlebih dahulu
            replaceFragment(ProfileFragment()) // Navigasi ke ProfileFragment
            setAppBarTitle("Profil") // Atur judul app bar
            clearAppBarTitleGradient() // Hapus gradient jika tidak diinginkan
        }

        // Set OnClickListener untuk avatar profil (jika berbeda dari header drawer)
        ivProfileAvatar.setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START) // Tutup drawer terlebih dahulu
            replaceFragment(ProfileFragment()) // Navigasi ke ProfileFragment
            setAppBarTitle("Profil") // Atur judul app bar
            clearAppBarTitleGradient() // Hapus gradient jika tidak diinginkan
        }

        // Set listener untuk BottomNavigationView
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    replaceFragment(HomeFragment())
                    setAppBarTitle("SinkIn")
                    applyAppBarTitleGradient()
                    true
                }
                R.id.nav_search -> {
                    replaceFragment(SearchFragment())
                    setAppBarTitle("Search")
                    clearAppBarTitleGradient()
                    true
                }
                R.id.nav_create -> {
                    replaceFragment(CreatePostFragment())
                    setAppBarTitle("Buat Postingan")
                    clearAppBarTitleGradient()
                    true
                }
                R.id.nav_categories -> {
                    replaceFragment(CategoriesFragment())
                    setAppBarTitle("Kategori")
                    clearAppBarTitleGradient()
                    true
                }
                R.id.nav_saved -> {
                    replaceFragment(SavedFragment())
                    setAppBarTitle("Saved Posts")
                    clearAppBarTitleGradient()
                    true
                }
                else -> false
            }
        }

        // Set HomeFragment sebagai fragment default saat pertama kali dibuka
        if (savedInstanceState == null) {
            bottomNavigationView.selectedItemId = R.id.nav_home
        }

        // Muat kategori untuk drawer
        fetchAndPopulateDrawerCategories()

        // Muat avatar saat Activity dibuat
        loadAvatars()
    }

    override fun onResume() {
        super.onResume()
        // Refresh avatar dan info profil setiap kali Activity kembali ke foreground
        loadAvatars()
        // Juga refresh nama/username di drawer header
        val sharedPref = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val username = sharedPref.getString("user_username", "Guest")
        val name = sharedPref.getString("user_name", "SinkIn")
        tvDrawerUsername.text = "u/$username"
        tvDrawerName.text = name
    }

    // Override onBackPressed untuk menutup drawer jika terbuka
    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }

    // Handler untuk item yang dipilih di Navigation Drawer
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_add_category -> {
                Toast.makeText(this, "Tambah Kategori Baru clicked!", Toast.LENGTH_SHORT).show()
                replaceFragment(AddCategoryFragment())
                setAppBarTitle("Tambah Kategori")
                clearAppBarTitleGradient()
                // Set home tab agar tidak ada item lain yang terpilih di bottom nav
            }
            R.id.nav_manage_categories -> {
                Toast.makeText(this, "Kelola Kategori clicked!", Toast.LENGTH_SHORT).show()
                replaceFragment(CategoriesFragment())
                bottomNavigationView.selectedItemId = R.id.nav_categories
                setAppBarTitle("Kategori")
                clearAppBarTitleGradient()
            }
            R.id.nav_logout -> {
                confirmLogout()
            }
            else -> {
                val followedCategoriesHeader = navigationView.menu.findItem(R.id.nav_followed_categories_header)
                val followedCategoriesSubMenu = followedCategoriesHeader?.subMenu
                if (followedCategoriesSubMenu != null && item.groupId == followedCategoriesSubMenu.getItem(0)?.groupId && item.order >= 1000) {
                    val categoryId = item.itemId - 1000
                    val categoryName = item.title.toString()
                    Toast.makeText(this, "Kategori: $categoryName (ID: $categoryId) diklik!", Toast.LENGTH_SHORT).show()
                    replaceFragment(HomeFragment.newInstanceWithCategory(categoryId, categoryName))
                    bottomNavigationView.selectedItemId = R.id.nav_home // Set home tab agar tidak ada item lain yang terpilih di bottom nav
                }
            }
        }
        drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    // Fungsi untuk mengganti fragment di FrameLayout
    fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction().apply {
            replace(R.id.fragment_container, fragment)
            addToBackStack(null)
            commit()
        }
    }

    fun selectHomeTab() {
        bottomNavigationView.selectedItemId = R.id.nav_home
        setAppBarTitle("SinkIn")
        applyAppBarTitleGradient()
    }

    fun setAppBarTitle(title: String) {
        tvAppBarTitle.text = title
    }

    private fun applyAppBarTitleGradient() {
        val startColor = ContextCompat.getColor(this, R.color.blue_gradient_start)
        val endColor = ContextCompat.getColor(this, R.color.purple_gradient_end)

        val textShader = LinearGradient(
            0f, 0f, tvAppBarTitle.paint.measureText(tvAppBarTitle.text.toString()), tvAppBarTitle.textSize,
            intArrayOf(startColor, endColor),
            null,
            Shader.TileMode.CLAMP
        )
        tvAppBarTitle.paint.shader = textShader
    }

    fun clearAppBarTitleGradient() {
        tvAppBarTitle.paint.shader = null
        tvAppBarTitle.setTextColor(ContextCompat.getColor(this, R.color.white))
    }

    /**
     * Memuat avatar pengguna dari SharedPreferences dan menampilkannya di
     * top app bar dan drawer header.
     */
    private fun loadAvatars() {
        val sharedPref = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val userAvatarUrl = sharedPref.getString("user_avatar_url", "")

        Log.d("MainActivity", "Loading avatar. URL from SharedPreferences: $userAvatarUrl")

        // List semua ImageView yang akan menampilkan avatar
        val targetViews = listOf(ivProfileAvatar, ivDrawerAvatar)

        targetViews.forEach { imageView ->
            if (!userAvatarUrl.isNullOrEmpty() && (userAvatarUrl.startsWith("http://") || userAvatarUrl.startsWith("https://"))) {
                // Jika URL valid (HTTP/HTTPS), muat dengan Glide
                Glide.with(this)
                    .load(userAvatarUrl)
                    .placeholder(R.drawable.ic_default_avatar) // Placeholder saat memuat
                    .error(R.drawable.ic_default_avatar) // Gambar jika gagal memuat
                    .circleCrop() // Potong menjadi lingkaran
                    .into(imageView)
            } else {
                // Jika URL kosong atau tidak valid, gunakan avatar default
                Log.w("MainActivity", "Invalid or empty avatar URL. Using default avatar for ${imageView.id}")
                imageView.setImageResource(R.drawable.ic_default_avatar)
            }
        }
    }

    // PENTING: Implementasi metode dari ProfileUpdateListener
    override fun onProfileUpdated() {
        Log.d("MainActivity", "onProfileUpdated dipanggil. Memperbarui UI.")
        // Muat ulang data pengguna dari SharedPreferences
        val sharedPref = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val username = sharedPref.getString("user_username", "Guest")
        val name = sharedPref.getString("user_name", "SinkIn")

        // Perbarui TextViews di navigation drawer
        tvDrawerUsername.text = "u/$username"
        tvDrawerName.text = name

        // Muat ulang avatar di top app bar dan navigation drawer
        loadAvatars()
        Toast.makeText(this, "Profil berhasil diperbarui.", Toast.LENGTH_SHORT).show()
    }


    fun fetchAndPopulateDrawerCategories() {
        Log.d("MainActivity", "Fetching and populating drawer categories for user ID: $currentUserId")

        if (currentUserId == -1) {
            Log.w("MainActivity", "User ID not found, cannot fetch followed categories for drawer.")
            navigationView.menu.findItem(R.id.nav_followed_categories_header)?.isVisible = false
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.getFollowedCategories(currentUserId)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                val followedCategories = it.data ?: emptyList()
                                Log.d("MainActivity", "Successfully fetched ${followedCategories.size} followed categories.")
                                updateDrawerCategories(followedCategories)
                            } else {
                                Log.e("MainActivity", "Failed to load followed categories: ${it.message}")
                                Toast.makeText(this@MainActivity, it.message ?: "Gagal memuat kategori yang diikuti.", Toast.LENGTH_SHORT).show()
                                updateDrawerCategories(emptyList())
                            }
                        } ?: run {
                            Log.e("MainActivity", "API Response body is null for followed categories.")
                            Toast.makeText(this@MainActivity, "Respons API kategori kosong.", Toast.LENGTH_SHORT).show()
                            updateDrawerCategories(emptyList())
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("MainActivity", "HTTP Error fetching followed categories: ${response.code()} - $errorBody")
                        Toast.makeText(this@MainActivity, "Gagal memuat kategori: ${response.message()}", Toast.LENGTH_SHORT).show()
                        updateDrawerCategories(emptyList())
                    }
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    Log.e("MainActivity", "HttpException fetching followed categories: ${e.message()}", e)
                    Toast.makeText(this@MainActivity, "Kesalahan server saat memuat kategori.", Toast.LENGTH_SHORT).show()
                    updateDrawerCategories(emptyList())
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    Log.e("MainActivity", "IOException fetching followed categories: ${e.message}", e)
                    Toast.makeText(this@MainActivity, "Tidak ada koneksi internet saat memuat kategori.", Toast.LENGTH_SHORT).show()
                    updateDrawerCategories(emptyList())
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("MainActivity", "Exception fetching followed categories: ${e.message}", e)
                    Toast.makeText(this@MainActivity, "Terjadi kesalahan tak terduga saat memuat kategori.", Toast.LENGTH_SHORT).show()
                    updateDrawerCategories(emptyList())
                }
            }
        }
    }

    private fun updateDrawerCategories(categories: List<Category>) {
        val menu = navigationView.menu
        val followedCategoriesHeader = menu.findItem(R.id.nav_followed_categories_header)
        val categoryGroup = followedCategoriesHeader?.subMenu

        categoryGroup?.let { subMenu ->
            subMenu.clear()
        }

        if (categories.isNotEmpty()) {
            followedCategoriesHeader?.isVisible = true

            categories.forEachIndexed { index, category ->
                categoryGroup?.add(
                    R.id.nav_group_categories,
                    1000 + category.id,
                    1000 + index,
                    category.name
                )?.setIcon(R.drawable.ic_category_outline)
            }
        } else {
            followedCategoriesHeader?.isVisible = false
        }
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Konfirmasi Logout")
            .setMessage("Anda yakin ingin keluar dari akun ini?")
            .setPositiveButton("Logout") { dialog, _ ->
                performLogout()
                dialog.dismiss()
            }
            .setNegativeButton("Batal") { dialog, _ ->
                dialog.cancel()
            }
            .show()
    }

    private fun performLogout() {
        val sharedPref = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            clear()
            apply()
        }
        Toast.makeText(this, "Anda telah logout.", Toast.LENGTH_SHORT).show()

        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    /**
     * Memproses aksi upvote/downvote pada postingan.
     * @param postId ID postingan yang akan divote.
     * @param voteType Tipe vote: "up" atau "down".
     */
    fun votePost(postId: Int, voteType: String) {
        if (currentUserId == -1) {
            Toast.makeText(this, "Anda harus login untuk vote postingan.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.votePost(currentUserId, postId, voteType)

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(this@MainActivity, it.message, Toast.LENGTH_SHORT).show()
                                // TODO: Perbarui UI di fragment yang sedang aktif jika diperlukan
                            } else {
                                Toast.makeText(this@MainActivity, it.message ?: "Gagal vote postingan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("MainActivity", "Vote Post HTTP Error: ${response.code()} - $errorBody")
                        Toast.makeText(this@MainActivity, "Gagal vote: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("MainActivity", "Vote Post Exception: ${e.message}", e)
                    Toast.makeText(this@MainActivity, "Terjadi kesalahan saat vote postingan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Memproses aksi simpan/unsave pada postingan.
     * @param postId ID postingan yang akan disimpan/unsave.
     */
    fun savePost(postId: Int) {
        if (currentUserId == -1) {
            Toast.makeText(this, "Anda harus login untuk menyimpan postingan.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.savePost(currentUserId, postId)

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(this@MainActivity, it.message, Toast.LENGTH_SHORT).show()
                                // TODO: Perbarui UI di fragment yang sedang aktif jika diperlukan
                            } else {
                                Toast.makeText(this@MainActivity, it.message ?: "Gagal menyimpan postingan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("MainActivity", "Save Post HTTP Error: ${response.code()} - $errorBody")
                        Toast.makeText(this@MainActivity, "Gagal menyimpan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("MainActivity", "Save Post Exception: ${e.message}", e)
                    Toast.makeText(this@MainActivity, "Terjadi kesalahan saat menyimpan postingan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Memproses aksi laporan pada postingan.
     * @param postId ID postingan yang akan dilaporkan.
     */
    fun reportPost(postId: Int) {
        if (currentUserId == -1) {
            Toast.makeText(this, "Anda harus login untuk melaporkan postingan.", Toast.LENGTH_SHORT).show()
            return
        }
        // Implementasi dialog dan logika pelaporan sebelumnya telah dihapus
        Toast.makeText(this, "Fungsi laporan belum diimplementasikan sepenuhnya.", Toast.LENGTH_SHORT).show()
    }

    /**
     * Memproses aksi hapus (soft delete) pada postingan.
     * @param postId ID postingan yang akan dihapus.
     */
    fun deletePost(postId: Int) {
        if (currentUserId == -1) {
            Toast.makeText(this, "Anda harus login untuk menghapus postingan.", Toast.LENGTH_SHORT).show()
            return
        }
        // Implementasi dialog dan logika hapus sebelumnya telah dihapus
        Toast.makeText(this, "Fungsi hapus belum diimplementasikan sepenuhnya.", Toast.LENGTH_SHORT).show()
    }
}
