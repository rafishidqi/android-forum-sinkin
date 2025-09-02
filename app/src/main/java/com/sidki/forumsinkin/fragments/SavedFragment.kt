package com.sidki.forumsinkin.fragments

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.sidki.forumsinkin.MainActivity
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.api.RetrofitClient
import com.sidki.forumsinkin.adapters.PostAdapter
import com.sidki.forumsinkin.models.Post
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class SavedFragment : Fragment() {

    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var rvSavedPosts: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmptyState: TextView
    private lateinit var postAdapter: PostAdapter
    private var currentUserId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Menggunakan requireActivity() untuk mendapatkan context Activity yang aman
        val sharedPref = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val userIdString = sharedPref.getString("user_id", null)
        currentUserId = userIdString?.toIntOrNull() ?: -1
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_saved, container, false)

        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayoutSavedPosts)
        rvSavedPosts = view.findViewById(R.id.rvSavedPosts)
        progressBar = view.findViewById(R.id.progressBarSavedPosts)
        tvEmptyState = view.findViewById(R.id.tvEmptyStateSavedPosts)

        postAdapter = PostAdapter(
            posts = mutableListOf(),
            listener = object : PostAdapter.OnPostActionListener {
                override fun onPostClick(post: Post) {
                    // TODO: Implementasi navigasi ke detail postingan
                    // Navigasi ke PostDetailFragment
                    val fragmentManager = requireActivity().supportFragmentManager
                    fragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, PostDetailFragment.newInstance(post.id))
                        .addToBackStack(null) // Tambahkan ke back stack agar bisa kembali
                        .commit()
                }

                override fun onUpvoteClick(post: Post, position: Int) {
                    (activity as? MainActivity)?.votePost(post.id, "up")
                    // Anda mungkin perlu memperbarui tampilan postingan secara individual jika vote berhasil
                }

                override fun onDownvoteClick(post: Post, position: Int) {
                    (activity as? MainActivity)?.votePost(post.id, "down")
                    // Anda mungkin perlu memperbarui tampilan postingan secara individual jika vote berhasil
                }

                override fun onCommentClick(post: Post) {
                    // TODO: Implementasi navigasi ke komentar
                    // Navigasi ke PostDetailFragment (sama seperti onPostClick)
                    val fragmentManager = requireActivity().supportFragmentManager
                    fragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, PostDetailFragment.newInstance(post.id))
                        .addToBackStack(null) // Tambahkan ke back stack agar bisa kembali
                        .commit()
                }

                override fun onSaveClick(post: Post, position: Int) {
                    (activity as? MainActivity)?.savePost(post.id)
                    // Setelah un-save, Anda mungkin ingin menghapus postingan dari daftar ini
                    fetchSavedPosts() // Refresh daftar setelah un-save
                }

                override fun onReportClick(post: Post) {
                    (activity as? MainActivity)?.reportPost(post.id)
                }

                override fun onDeleteClick(post: Post, position: Int) {
                    (activity as? MainActivity)?.deletePost(post.id)
                    // Setelah delete, Anda mungkin ingin menghapus postingan dari daftar ini
                    fetchSavedPosts() // Refresh daftar setelah delete
                }
            },
            currentUserId = currentUserId
        )
        rvSavedPosts.layoutManager = LinearLayoutManager(requireContext()) // Menggunakan requireContext()
        rvSavedPosts.adapter = postAdapter

        swipeRefreshLayout.setOnRefreshListener {
            fetchSavedPosts()
        }

        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fetchSavedPosts() // Muat postingan yang disimpan saat fragment dibuat
    }

    private fun fetchSavedPosts() {
        if (currentUserId == -1) {
            tvEmptyState.text = "Anda harus login untuk melihat postingan yang disimpan."
            tvEmptyState.visibility = View.VISIBLE
            progressBar.visibility = View.GONE
            swipeRefreshLayout.isRefreshing = false
            return
        }

        if (!swipeRefreshLayout.isRefreshing) {
            progressBar.visibility = View.VISIBLE
            tvEmptyState.visibility = View.GONE
        }
        rvSavedPosts.visibility = View.GONE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Asumsi ada endpoint di API Anda untuk mendapatkan postingan yang disimpan
                val response = RetrofitClient.instance.getSavedPosts(currentUserId)

                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false

                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                val posts = it.data ?: emptyList()
                                if (posts.isNotEmpty()) {
                                    postAdapter.updatePosts(posts)
                                    rvSavedPosts.visibility = View.VISIBLE
                                    tvEmptyState.visibility = View.GONE
                                } else {
                                    rvSavedPosts.visibility = View.GONE
                                    tvEmptyState.text = "Anda belum menyimpan postingan apa pun."
                                    tvEmptyState.visibility = View.VISIBLE
                                }
                            } else {
                                // Menggunakan requireContext() untuk Toast
                                Toast.makeText(requireContext(), it.message ?: "Gagal memuat postingan yang disimpan.", Toast.LENGTH_SHORT).show()
                                tvEmptyState.text = it.message ?: "Gagal memuat postingan yang disimpan."
                                tvEmptyState.visibility = View.VISIBLE
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("SavedPostsFragment", "HTTP Error fetching saved posts: ${response.code()} - $errorBody")
                        // Menggunakan requireContext() untuk Toast
                        Toast.makeText(requireContext(), "Gagal memuat postingan: ${response.message()}", Toast.LENGTH_LONG).show()
                        tvEmptyState.text = "Gagal memuat postingan yang disimpan: ${response.message()}"
                        tvEmptyState.visibility = View.VISIBLE
                    }
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("SavedPostsFragment", "HttpException fetching saved posts: ${e.message()}", e)
                    // Menggunakan requireContext() untuk Toast
                    Toast.makeText(requireContext(), "Kesalahan server saat memuat postingan yang disimpan.", Toast.LENGTH_SHORT).show()
                    tvEmptyState.text = "Terjadi kesalahan server."
                    tvEmptyState.visibility = View.VISIBLE
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("SavedPostsFragment", "IOException fetching saved posts: ${e.message}", e)
                    // Menggunakan requireContext() untuk Toast
                    Toast.makeText(requireContext(), "Tidak ada koneksi internet saat memuat postingan yang disimpan.", Toast.LENGTH_SHORT).show()
                    tvEmptyState.text = "Tidak ada koneksi internet."
                    tvEmptyState.visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("SavedPostsFragment", "Exception fetching saved posts: ${e.message}", e)
                    // Menggunakan requireContext() untuk Toast
                    Toast.makeText(requireContext(), "Terjadi kesalahan tak terduga saat memuat postingan yang disimpan.", Toast.LENGTH_SHORT).show()
                    tvEmptyState.text = "Terjadi kesalahan tak terduga."
                    tvEmptyState.visibility = View.VISIBLE
                }
            }
        }
    }
}
