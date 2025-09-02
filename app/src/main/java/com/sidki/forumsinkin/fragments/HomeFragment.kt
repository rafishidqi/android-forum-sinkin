// app/src/main/java/com/sidki/forumsinkin/fragments/HomeFragment.kt
package com.sidki.forumsinkin.fragments

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.adapters.PostAdapter
import com.sidki.forumsinkin.api.RetrofitClient
import com.sidki.forumsinkin.models.Post
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import android.util.Log
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.fragment.app.setFragmentResultListener

class HomeFragment : Fragment(), PostAdapter.OnPostActionListener {

    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var rvPosts: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoPosts: TextView

    private lateinit var postAdapter: PostAdapter
    private val postsList: MutableList<Post> = mutableListOf()

    private var currentUserId: Int = -1
    private var filterCategoryId: Int? = null
    private var filterCategoryName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sharedPref = activity?.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val userIdString = sharedPref?.getString("user_id", null)
        currentUserId = userIdString?.toIntOrNull() ?: -1

        arguments?.let {
            filterCategoryId = it.getInt(ARG_CATEGORY_ID, -1).takeIf { id -> id != -1 }
            filterCategoryName = it.getString(ARG_CATEGORY_NAME)
        }

        setFragmentResultListener("post_action_completed") { requestKey, bundle ->
            val refreshPosts = bundle.getBoolean("refresh_posts", false)
            if (refreshPosts) {
                Log.d("HomeFragment", "Received refresh_posts signal. Fetching posts...")
                fetchPosts()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        swipeRefreshLayout = view.findViewById(R.id.swipeRefreshLayout)
        rvPosts = view.findViewById(R.id.rvPosts)
        progressBar = view.findViewById(R.id.progressBar)
        tvNoPosts = view.findViewById(R.id.tvNoPosts)

        Log.d("HomeFragment", "Current User ID: $currentUserId")
        Log.d("HomeFragment", "Filter Category ID: $filterCategoryId, Name: $filterCategoryName")

        postAdapter = PostAdapter(postsList, this, currentUserId)
        rvPosts.layoutManager = LinearLayoutManager(context)
        rvPosts.adapter = postAdapter

        fetchPosts()

        swipeRefreshLayout.setOnRefreshListener {
            Log.d("HomeFragment", "SwipeRefresh triggered. Fetching posts...")
            fetchPosts()
        }

        return view
    }

    private fun fetchPosts() {
        if (!isAdded) { // Pastikan fragment masih terpasang
            Log.w("HomeFragment", "Fragment not added, skipping fetchPosts.")
            return
        }

        if (!swipeRefreshLayout.isRefreshing) {
            progressBar.visibility = View.VISIBLE
        }
        tvNoPosts.visibility = View.GONE
        rvPosts.visibility = View.GONE

        if (currentUserId == -1) {
            if (isAdded) { // Pastikan fragment masih terpasang sebelum menampilkan Toast
                Toast.makeText(requireContext(), "User ID tidak ditemukan. Harap login kembali.", Toast.LENGTH_LONG).show()
            }
            progressBar.visibility = View.GONE
            swipeRefreshLayout.isRefreshing = false
            tvNoPosts.text = "User ID tidak ditemukan. Harap login."
            tvNoPosts.visibility = View.VISIBLE
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = if (filterCategoryId != null) {
                    Log.d("HomeFragment", "Calling API: getPostsByCategoryId for category_id: $filterCategoryId, user_id: $currentUserId")
                    RetrofitClient.instance.getPostsByCategoryId(filterCategoryId!!, currentUserId)
                } else {
                    Log.d("HomeFragment", "Calling API: getFollowedCategoryPosts for user_id: $currentUserId")
                    RetrofitClient.instance.getFollowedCategoryPosts(currentUserId)
                }

                withContext(Dispatchers.Main) {
                    if (!isAdded) { // Pastikan fragment masih terpasang sebelum memperbarui UI
                        Log.w("HomeFragment", "Fragment detached, skipping UI update after fetchPosts.")
                        return@withContext
                    }

                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false

                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            Log.d("HomeFragment", "API Response Success: ${it.success}, Message: ${it.message}")
                            if (it.success) {
                                val newPosts = it.data
                                Log.d("HomeFragment", "Number of posts received: ${newPosts?.size ?: 0}")
                                if (!newPosts.isNullOrEmpty()) {
                                    val visiblePosts = newPosts.filter { post -> post.is_published == 1 }.toMutableList()
                                    postsList.clear()
                                    postsList.addAll(visiblePosts)
                                    postAdapter.notifyDataSetChanged()
                                    rvPosts.visibility = View.VISIBLE
                                    tvNoPosts.visibility = View.GONE
                                } else {
                                    postsList.clear()
                                    postAdapter.notifyDataSetChanged()
                                    tvNoPosts.text = it.message ?: "Tidak ada postingan yang ditemukan."
                                    tvNoPosts.visibility = View.VISIBLE
                                    rvPosts.visibility = View.GONE
                                }
                            } else {
                                tvNoPosts.text = it.message ?: "Gagal memuat postingan."
                                tvNoPosts.visibility = View.VISIBLE
                                rvPosts.visibility = View.GONE
                                Toast.makeText(requireContext(), "Error: ${it.message}", Toast.LENGTH_LONG).show()
                            }
                        } ?: run {
                            Log.e("HomeFragment", "API Response body is null.")
                            tvNoPosts.text = "Respons API kosong."
                            tvNoPosts.visibility = View.VISIBLE
                            rvPosts.visibility = View.GONE
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("HomeFragment", "Error HTTP: ${response.code()} - $errorBody")
                        val errorMessage = errorBody ?: "Terjadi kesalahan tidak dikenal."
                        tvNoPosts.text = "Gagal memuat postingan: ${response.message()}\n${errorMessage}"
                        tvNoPosts.visibility = View.VISIBLE
                        rvPosts.visibility = View.GONE
                        Toast.makeText(requireContext(), "Gagal memuat postingan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: HttpException) {
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("HomeFragment", "HttpException: ${e.message()}", e)
                    tvNoPosts.text = "Kesalahan server: ${e.message()}"
                    tvNoPosts.visibility = View.VISIBLE
                    rvPosts.visibility = View.GONE
                    Toast.makeText(requireContext(), "Kesalahan server: ${e.message()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: IOException) {
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("HomeFragment", "IOException: ${e.message}", e)
                    tvNoPosts.text = "Tidak ada koneksi internet atau server tidak dapat dijangkau."
                    tvNoPosts.visibility = View.VISIBLE
                    rvPosts.visibility = View.GONE
                    Toast.makeText(requireContext(), "Tidak ada koneksi internet atau server tidak dapat dijangkau.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    progressBar.visibility = View.GONE
                    swipeRefreshLayout.isRefreshing = false
                    Log.e("HomeFragment", "Exception: ${e.message}", e)
                    tvNoPosts.text = "Terjadi kesalahan tak terduga: ${e.message}"
                    tvNoPosts.visibility = View.VISIBLE
                    rvPosts.visibility = View.GONE
                    Toast.makeText(requireContext(), "Terjadi kesalahan tak terduga: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onPostClick(post: Post) {
        if (!isAdded) return
        val fragmentManager = activity?.supportFragmentManager
        fragmentManager?.beginTransaction()
            ?.replace(R.id.fragment_container, PostDetailFragment.newInstance(post.id))
            ?.addToBackStack(null)
            ?.commit()
    }

    override fun onUpvoteClick(post: Post, position: Int) {
        if (!isAdded) return
        performVoteAction(post, position, "up")
    }

    override fun onDownvoteClick(post: Post, position: Int) {
        if (!isAdded) return
        performVoteAction(post, position, "down")
    }

    override fun onCommentClick(post: Post) {
        if (!isAdded) return
        val fragmentManager = activity?.supportFragmentManager
        fragmentManager?.beginTransaction()
            ?.replace(R.id.fragment_container, PostDetailFragment.newInstance(post.id))
            ?.addToBackStack(null)
            ?.commit()
    }

    override fun onSaveClick(post: Post, position: Int) {
        if (!isAdded) return
        performSaveAction(post, position)
    }

    override fun onReportClick(post: Post) {
        if (!isAdded) return
        if (currentUserId == -1) {
            Toast.makeText(requireContext(), "Anda harus login untuk melaporkan postingan.", Toast.LENGTH_SHORT).show()
            return
        }

        context?.let { ctx ->
            val inputEditText = EditText(ctx).apply {
                hint = "Masukkan alasan laporan..."
                setSingleLine(false)
                minLines = 3
                maxLines = 5
                setPadding(30, 30, 30, 30)
            }

            MaterialAlertDialogBuilder(ctx)
                .setTitle("Laporkan Postingan")
                .setMessage("Mohon berikan alasan Anda melaporkan postingan ini:")
                .setView(inputEditText)
                .setPositiveButton("Laporkan") { dialog, _ ->
                    val reason = inputEditText.text.toString().trim()
                    if (reason.isEmpty()) {
                        Toast.makeText(requireContext(), "Alasan laporan tidak boleh kosong.", Toast.LENGTH_SHORT).show()
                    } else {
                        performReportAction(post, reason)
                    }
                    dialog.dismiss()
                }
                .setNegativeButton("Batal") { dialog, _ ->
                    dialog.cancel()
                }
                .show()
        }
    }

    override fun onDeleteClick(post: Post, position: Int) {
        if (!isAdded) return
        if (currentUserId == -1) {
            Toast.makeText(requireContext(), "Anda harus login untuk menghapus postingan.", Toast.LENGTH_SHORT).show()
            return
        }
        if (post.user_id != currentUserId) {
            Toast.makeText(requireContext(), "Anda hanya dapat menghapus postingan Anda sendiri.", Toast.LENGTH_SHORT).show()
            return
        }

        context?.let { ctx ->
            MaterialAlertDialogBuilder(ctx)
                .setTitle("Hapus Postingan")
                .setMessage("Anda yakin ingin menghapus postingan ini? Postingan akan disembunyikan dari semua pengguna, tetapi admin masih dapat melihat dan memulihkannya.")
                .setPositiveButton("Hapus") { dialog, _ ->
                    performSoftDeletePost(post, position)
                    dialog.dismiss()
                }
                .setNegativeButton("Batal") { dialog, _ ->
                    dialog.cancel()
                }
                .show()
        }
    }

    private fun performSoftDeletePost(post: Post, position: Int) {
        if (!isAdded) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.softDeletePost(currentUserId, post.id)
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(requireContext(), it.message ?: "Postingan berhasil dihapus.", Toast.LENGTH_SHORT).show()
                                postsList.removeAt(position)
                                rvPosts.adapter?.notifyItemRemoved(position)
                                if (postsList.isEmpty()) {
                                    tvNoPosts.text = "Tidak ada postingan dari kategori yang Anda ikuti."
                                    tvNoPosts.visibility = View.VISIBLE
                                }
                            } else {
                                Toast.makeText(requireContext(), it.message ?: "Gagal menghapus postingan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("HomeFragment", "Soft Delete Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(requireContext(), "Gagal menghapus postingan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    Log.e("HomeFragment", "Soft Delete Exception: ${e.message}", e)
                    Toast.makeText(requireContext(), "Terjadi kesalahan saat menghapus postingan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun performReportAction(post: Post, reason: String) {
        if (!isAdded) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.reportPost(currentUserId, post.id, reason)
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(requireContext(), it.message ?: "Laporan berhasil dikirim!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(requireContext(), it.message ?: "Gagal mengirim laporan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("HomeFragment", "Report Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(requireContext(), "Gagal melaporkan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    Log.e("HomeFragment", "Report Exception: ${e.message}", e)
                    Toast.makeText(requireContext(), "Terjadi kesalahan saat melaporkan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun performVoteAction(post: Post, position: Int, voteType: String) {
        if (!isAdded) return
        if (currentUserId == -1) {
            Toast.makeText(requireContext(), "Anda harus login untuk melakukan vote.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.votePost(currentUserId, post.id, voteType)
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(requireContext(), it.message ?: "Vote berhasil!", Toast.LENGTH_SHORT).show()
                                val updatedPost = it.data
                                updatedPost?.let {
                                    val index = postsList.indexOfFirst { p -> p.id == updatedPost.id }
                                    if (index != -1) {
                                        postsList[index] = updatedPost
                                        rvPosts.adapter?.notifyItemChanged(index)
                                    }
                                }
                            } else {
                                Toast.makeText(requireContext(), it.message ?: "Gagal melakukan vote.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("HomeFragment", "Vote Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(requireContext(), "Gagal vote: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    Log.e("HomeFragment", "Vote Exception: ${e.message}", e)
                    Toast.makeText(requireContext(), "Terjadi kesalahan saat vote: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun performSaveAction(post: Post, position: Int) {
        if (!isAdded) return
        if (currentUserId == -1) {
            Toast.makeText(requireContext(), "Anda harus login untuk menyimpan postingan.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.savePost(currentUserId, post.id)
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(requireContext(), it.message ?: "Aksi simpan berhasil!", Toast.LENGTH_SHORT).show()
                                val updatedPost = it.data
                                updatedPost?.let {
                                    val index = postsList.indexOfFirst { p -> p.id == updatedPost.id }
                                    if (index != -1) {
                                        postsList[index] = updatedPost
                                        rvPosts.adapter?.notifyItemChanged(index)
                                    }
                                }
                            } else {
                                Toast.makeText(requireContext(), it.message ?: "Gagal menyimpan postingan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("HomeFragment", "Save Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(requireContext(), "Gagal simpan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (!isAdded) return@withContext
                    Log.e("HomeFragment", "Save Exception: ${e.message}", e)
                    Toast.makeText(requireContext(), "Terjadi kesalahan saat menyimpan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    companion object {
        private const val ARG_CATEGORY_ID = "category_id"
        private const val ARG_CATEGORY_NAME = "category_name"

        @JvmStatic
        fun newInstance() = HomeFragment()

        @JvmStatic
        fun newInstanceWithCategory(categoryId: Int, categoryName: String) =
            HomeFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_CATEGORY_ID, categoryId)
                    putString(ARG_CATEGORY_NAME, categoryName)
                }
            }
    }
}
