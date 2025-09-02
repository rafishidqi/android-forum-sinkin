// app/src/main/java/com/sidki/forumsinkin/fragments/SearchFragment.kt
package com.sidki.forumsinkin.fragments

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import androidx.appcompat.widget.SearchView // Pastikan ini adalah import yang benar
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.api.RetrofitClient
import com.sidki.forumsinkin.adapters.PostAdapter // Menggunakan PostAdapter yang Anda berikan
import com.sidki.forumsinkin.models.Post // Menggunakan kelas Post yang Anda berikan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class SearchFragment : Fragment() {

    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var rvSearchResults: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoResults: TextView
    private lateinit var searchView: SearchView // Ini sekarang akan mereferensikan androidx.appcompat.widget.SearchView

    private lateinit var postAdapter: PostAdapter // Menggunakan PostAdapter yang Anda berikan
    private var currentUserId: Int = -1
    private var searchJob: Job? = null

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
        val view = inflater.inflate(R.layout.fragment_search, container, false)

        // Inisialisasi View dari layout
        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayoutSearch)
        rvSearchResults = view.findViewById(R.id.rvSearchResults)
        progressBar = view.findViewById(R.id.progressBarSearch)
        tvNoResults = view.findViewById(R.id.tvNoResults)
        searchView = view.findViewById(R.id.searchViewSearch)

        // Setup RecyclerView dan Adapter menggunakan PostAdapter yang Anda berikan
        postAdapter = PostAdapter(
            posts = mutableListOf(), // Inisialisasi dengan list kosong
            listener = object : PostAdapter.OnPostActionListener {
                override fun onPostClick(post: Post) {
                    Toast.makeText(context, "Postingan hasil pencarian diklik: ${post.title}", Toast.LENGTH_SHORT).show()
                    // TODO: Implementasi navigasi ke detail postingan
                }

                override fun onUpvoteClick(post: Post, position: Int) {
                    Toast.makeText(context, "Upvote postingan: ${post.title}", Toast.LENGTH_SHORT).show()
                    // TODO: Panggil API untuk upvote
                }

                override fun onDownvoteClick(post: Post, position: Int) {
                    Toast.makeText(context, "Downvote postingan: ${post.title}", Toast.LENGTH_SHORT).show()
                    // TODO: Panggil API untuk downvote
                }

                override fun onCommentClick(post: Post) {
                    Toast.makeText(context, "Komentar postingan: ${post.title}", Toast.LENGTH_SHORT).show()
                    // TODO: Implementasi navigasi ke komentar
                }

                override fun onSaveClick(post: Post, position: Int) {
                    Toast.makeText(context, "Simpan/Batal simpan postingan: ${post.title}", Toast.LENGTH_SHORT).show()
                    // TODO: Panggil API untuk menyimpan/membatalkan simpan
                }

                override fun onReportClick(post: Post) {
                    Toast.makeText(context, "Laporkan postingan: ${post.title}", Toast.LENGTH_SHORT).show()
                    // TODO: Panggil API untuk melaporkan
                }

                override fun onDeleteClick(post: Post, position: Int) {
                    Toast.makeText(context, "Hapus postingan: ${post.title}", Toast.LENGTH_SHORT).show()
                    // TODO: Panggil API untuk menghapus postingan
                }
            },
            currentUserId = currentUserId
        )
        rvSearchResults.layoutManager = LinearLayoutManager(context)
        rvSearchResults.adapter = postAdapter

        // Listener untuk SwipeRefreshLayout (pull-to-refresh)
        swipeRefreshLayout.setOnRefreshListener {
            val currentQuery = searchView.query.toString()
            if (currentQuery.isNotEmpty()) {
                fetchSearchResults(currentQuery)
            } else {
                swipeRefreshLayout.isRefreshing = false
                // Karena PostAdapter Anda tidak memiliki updatePosts, kita akan membuat list baru dan set ulang adapter
                // Atau, lebih baik, tambahkan fungsi updatePosts ke PostAdapter Anda.
                // Untuk saat ini, saya akan mengasumsikan Anda akan menambahkan updatePosts atau mengelola list secara manual.
                // Jika tidak, baris ini akan menyebabkan error kompilasi.
                // Misalnya: postAdapter.posts.clear(); postAdapter.notifyDataSetChanged();
                // Atau yang lebih baik:
                postAdapter.updatePosts(emptyList()) // Ini memerlukan fungsi updatePosts di PostAdapter
                tvNoResults.text = "Ketik sesuatu untuk mencari..."
                tvNoResults.visibility = View.VISIBLE
            }
        }

        // Listener untuk SearchView (pencarian teks)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                query?.let {
                    fetchSearchResults(it)
                }
                searchView.clearFocus() // Sembunyikan keyboard setelah submit
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                searchJob?.cancel() // Batalkan job pencarian sebelumnya jika ada

                if (newText.isNullOrEmpty()) {
                    // Jika teks kosong, tampilkan pesan default dan sembunyikan hasil
                    postAdapter.updatePosts(emptyList()) // Ini memerlukan fungsi updatePosts di PostAdapter
                    tvNoResults.text = "Ketik sesuatu untuk mencari..."
                    tvNoResults.visibility = View.VISIBLE
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                } else {
                    // Tunda pencarian untuk menghindari terlalu banyak request saat mengetik
                    searchJob = CoroutineScope(Dispatchers.Main).launch {
                        delay(500) // Tunda 500ms
                        fetchSearchResults(newText)
                    }
                }
                return false
            }
        })

        return view
    }

    // Fungsi untuk mengambil hasil pencarian dari API
    private fun fetchSearchResults(query: String) {
        if (query.isBlank()) {
            // Jika query kosong atau hanya spasi, reset tampilan
            postAdapter.updatePosts(emptyList()) // Ini memerlukan fungsi updatePosts di PostAdapter
            tvNoResults.text = "Ketik sesuatu untuk mencari..."
            tvNoResults.visibility = View.VISIBLE
            progressBar.visibility = View.GONE
            swipeRefreshLayout.isRefreshing = false
            return
        }

        // Tampilkan progress bar dan sembunyikan pesan "no results" jika bukan dari refresh
        if (!swipeRefreshLayout.isRefreshing) {
            progressBar.visibility = View.VISIBLE
            tvNoResults.visibility = View.GONE
        }
        rvSearchResults.visibility = View.GONE // Sembunyikan RecyclerView saat loading

        // Lakukan panggilan API di CoroutineScope (background thread)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Asumsi RetrofitClient.instance.searchPosts mengembalikan ApiResponse<List<Post>>
                // dengan struktur yang sesuai dengan model Post Anda.
                val response = RetrofitClient.instance.searchPosts(currentUserId, query)

                // Kembali ke Main thread untuk update UI
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false // Hentikan indikator refresh

                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                val posts = it.data ?: emptyList()
                                if (posts.isNotEmpty()) {
                                    postAdapter.updatePosts(posts) // Ini memerlukan fungsi updatePosts di PostAdapter
                                    rvSearchResults.visibility = View.VISIBLE // Tampilkan hasil
                                    tvNoResults.visibility = View.GONE
                                } else {
                                    // Jika tidak ada hasil
                                    rvSearchResults.visibility = View.GONE
                                    tvNoResults.text = "Tidak ada hasil ditemukan untuk '${query}'."
                                    tvNoResults.visibility = View.VISIBLE
                                }
                            } else {
                                // Jika API mengembalikan sukses=false
                                Toast.makeText(context, it.message ?: "Gagal memuat hasil pencarian.", Toast.LENGTH_LONG).show()
                                tvNoResults.text = it.message ?: "Gagal memuat hasil pencarian."
                                tvNoResults.visibility = View.VISIBLE
                            }
                        }
                    } else {
                        // Jika respons HTTP tidak sukses (misal: 404, 500)
                        val errorBody = response.errorBody()?.string()
                        Log.e("SearchFragment", "HTTP Error fetching search results: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal memuat hasil pencarian: ${response.message()}", Toast.LENGTH_LONG).show()
                        tvNoResults.text = "Gagal memuat hasil pencarian: ${response.message()}"
                        tvNoResults.visibility = View.VISIBLE
                    }
                }
            } catch (e: HttpException) {
                // Tangani kesalahan HTTP (misal: tidak ada koneksi, timeout)
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("SearchFragment", "HttpException fetching search results: ${e.message()}", e)
                    Toast.makeText(context, "Kesalahan server saat memuat hasil pencarian.", Toast.LENGTH_LONG).show()
                    tvNoResults.text = "Terjadi kesalahan server."
                    tvNoResults.visibility = View.VISIBLE
                }
            } catch (e: IOException) {
                // Tangani kesalahan I/O (misal: masalah jaringan)
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("SearchFragment", "IOException fetching search results: ${e.message}", e)
                    Toast.makeText(context, "Tidak ada koneksi internet saat memuat hasil pencarian.", Toast.LENGTH_LONG).show()
                    tvNoResults.text = "Tidak ada koneksi internet."
                    tvNoResults.visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                // Tangani kesalahan umum lainnya
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("SearchFragment", "Exception fetching search results: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan tak terduga saat memuat hasil pencarian.", Toast.LENGTH_LONG).show()
                    tvNoResults.text = "Terjadi kesalahan tak terduga."
                    tvNoResults.visibility = View.VISIBLE
                }
            }
        }
    }

    // Tambahkan fungsi ini ke PostAdapter Anda jika belum ada
    // fun updatePosts(newPosts: List<Post>) {
    //     posts.clear()
    //     posts.addAll(newPosts)
    //     notifyDataSetChanged()
    // }
}
