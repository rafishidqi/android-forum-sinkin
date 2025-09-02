// app/src/main/java/com/sidki/forumsinkin/fragments/CategoriesFragment.kt
package com.sidki.forumsinkin.fragments

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.sidki.forumsinkin.MainActivity
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.adapters.CategoryListAdapter
import com.sidki.forumsinkin.api.RetrofitClient
import com.sidki.forumsinkin.models.Category
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class CategoriesFragment : Fragment() {

    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var rvCategories: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoCategories: TextView

    private lateinit var categoryAdapter: CategoryListAdapter
    private var currentUserId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sharedPref = activity?.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val userIdString = sharedPref?.getString("user_id", null)
        currentUserId = userIdString?.toIntOrNull() ?: -1
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_categories, container, false)

        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayoutCategories)
        rvCategories = view.findViewById(R.id.rvCategories)
        progressBar = view.findViewById(R.id.progressBarCategories)
        tvNoCategories = view.findViewById(R.id.tvNoCategories)

        // Inisialisasi adapter dengan daftar kosong dan callback
        categoryAdapter = CategoryListAdapter(
            categories = mutableListOf(),
            currentUserId = currentUserId,
            onFollowToggle = { category ->
                // Panggil API untuk follow/unfollow
                toggleCategoryFollow(category)
            },
            onCategoryClick = { category ->
                // Logika untuk navigasi ke HomeFragment dengan filter kategori yang dipilih
                (activity as? MainActivity)?.let { mainActivity ->
                    mainActivity.replaceFragment(
                        HomeFragment.newInstanceWithCategory(
                            categoryId = category.id,
                            categoryName = category.name
                        )
                    )
                    // HAPUS BARIS INI: mainActivity.selectHomeTab()
                    // Kita tidak ingin tab Home dipilih secara visual
                    // mainActivity.selectHomeTab()

                    // Perbarui judul app bar untuk menunjukkan kategori yang difilter
                    mainActivity.setAppBarTitle("Kategori: ${category.name}")
                    mainActivity.clearAppBarTitleGradient()
                }
            }
        )
        rvCategories.layoutManager = LinearLayoutManager(context)
        rvCategories.adapter = categoryAdapter

        swipeRefreshLayout.setOnRefreshListener {
            fetchAllCategories()
        }

        fetchAllCategories()

        return view
    }

    private fun fetchAllCategories() {
        if (!swipeRefreshLayout.isRefreshing) {
            progressBar.visibility = View.VISIBLE
            tvNoCategories.visibility = View.GONE
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val allCategoriesResponse = RetrofitClient.instance.getAllCategories(currentUserId)

                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false

                    if (allCategoriesResponse.isSuccessful) {
                        val allCategoriesApiResponse = allCategoriesResponse.body()
                        allCategoriesApiResponse?.let { allResp ->
                            if (allResp.success) {
                                val categories = allResp.data ?: emptyList()

                                if (categories.isNotEmpty()) {
                                    categoryAdapter.updateCategories(categories)
                                    rvCategories.visibility = View.VISIBLE
                                    tvNoCategories.visibility = View.GONE
                                } else {
                                    rvCategories.visibility = View.GONE
                                    tvNoCategories.text = "Tidak ada kategori yang tersedia."
                                    tvNoCategories.visibility = View.VISIBLE
                                }
                            } else {
                                Toast.makeText(context, allResp.message ?: "Gagal memuat semua kategori.", Toast.LENGTH_LONG).show()
                                tvNoCategories.text = allResp.message ?: "Gagal memuat semua kategori."
                                tvNoCategories.visibility = View.VISIBLE
                            }
                        }
                    } else {
                        val errorBody = allCategoriesResponse.errorBody()?.string()
                        Log.e("CategoriesFragment", "HTTP Error fetching all categories: ${allCategoriesResponse.code()} - $errorBody")
                        Toast.makeText(context, "Gagal memuat kategori: ${allCategoriesResponse.message()}", Toast.LENGTH_LONG).show()
                        tvNoCategories.text = "Gagal memuat kategori: ${allCategoriesResponse.message()}"
                        tvNoCategories.visibility = View.VISIBLE
                    }
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("CategoriesFragment", "HttpException fetching categories: ${e.message()}", e)
                    Toast.makeText(context, "Kesalahan server saat memuat kategori.", Toast.LENGTH_LONG).show()
                    tvNoCategories.text = "Terjadi kesalahan server."
                    tvNoCategories.visibility = View.VISIBLE
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("CategoriesFragment", "IOException fetching categories: ${e.message}", e)
                    Toast.makeText(context, "Tidak ada koneksi internet saat memuat kategori.", Toast.LENGTH_LONG).show()
                    tvNoCategories.text = "Tidak ada koneksi internet."
                    tvNoCategories.visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("CategoriesFragment", "Exception fetching categories: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan tak terduga saat memuat kategori.", Toast.LENGTH_LONG).show()
                    tvNoCategories.text = "Terjadi kesalahan tak terduga."
                    tvNoCategories.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun toggleCategoryFollow(category: Category) {
        if (currentUserId == -1) {
            Toast.makeText(context, "Anda harus login untuk mengikuti kategori.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Menggunakan category.is_followed_by_user dan memberikan default false jika null
                val isCurrentlyFollowed = category.is_followed_by_user ?: false

                val response = if (isCurrentlyFollowed) {
                    // Jika sudah diikuti, panggil unfollow
                    RetrofitClient.instance.unfollowCategory(currentUserId, category.id)
                } else {
                    // Jika belum diikuti, panggil follow
                    RetrofitClient.instance.followCategory(currentUserId, category.id)
                }

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show()
                                // Perbarui status di adapter secara lokal
                                categoryAdapter.toggleFollowStatus(category.id)
                                // Refresh drawer categories in MainActivity
                                (activity as? MainActivity)?.fetchAndPopulateDrawerCategories()
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal mengubah status ikuti.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("CategoriesFragment", "Follow/Unfollow Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal mengubah status ikuti: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("CategoriesFragment", "Follow/Unfollow Exception: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat mengubah status ikuti: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
