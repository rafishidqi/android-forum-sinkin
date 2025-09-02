// app/src/main/java/com/sidki/forumsinkin/fragments/PostDetailFragment.kt
package com.sidki.forumsinkin.fragments

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.api.RetrofitClient
import com.sidki.forumsinkin.adapters.CommentAdapter
import com.sidki.forumsinkin.models.Post
import com.sidki.forumsinkin.models.Comment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException
import android.util.Log
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class PostDetailFragment : Fragment() {

    private var postId: Int = -1
    private var currentUserId: Int = -1
    internal var currentPost: Post? = null // Visibilitas internal untuk akses dari luar

    private lateinit var swipeRefreshLayoutDetail: SwipeRefreshLayout
    private lateinit var tvDetailTitle: TextView
    private lateinit var tvDetailCategory: TextView
    private lateinit var tvDetailUsername: TextView
    private lateinit var tvDetailCreatedAt: TextView
    private lateinit var ivDetailPostImage: ImageView
    private lateinit var tvDetailContent: TextView
    private lateinit var tvDetailSlug: TextView
    private lateinit var tvFragmentTitle: TextView

    // UI elemen untuk aksi vote, save, report, dan DELETE
    private lateinit var llDetailUpvote: LinearLayout
    private lateinit var ivDetailUpvote: ImageView
    private lateinit var tvDetailUpvoteCount: TextView
    private lateinit var llDetailDownvote: LinearLayout
    private lateinit var ivDetailDownvote: ImageView
    private lateinit var tvDetailDownvoteCount: TextView
    private lateinit var ivDetailSave: ImageView
    private lateinit var ivDetailReport: ImageView
    private lateinit var ivDetailDelete: ImageView // DIKEMBALIKAN: Deklarasi ImageView untuk tombol hapus

    // UI elemen untuk komentar
    private lateinit var etCommentInput: EditText
    private lateinit var ivSendComment: ImageView
    private lateinit var rvComments: RecyclerView
    private lateinit var tvNoComments: TextView
    private lateinit var pbCommentsLoading: ProgressBar
    private lateinit var ivBack: ImageView
    private lateinit var tvReplyingTo: TextView
    private lateinit var ivCancelReply: ImageView

    private lateinit var commentAdapter: CommentAdapter

    private var replyingToCommentId: Int? = null
    private var replyingToUsername: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            postId = it.getInt(ARG_POST_ID)
        }
        val sharedPref = activity?.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val userIdString = sharedPref?.getString("user_id", null)
        currentUserId = userIdString?.toIntOrNull() ?: -1
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_post_detail, container, false)

        swipeRefreshLayoutDetail = view.findViewById(R.id.swipeRefreshLayoutDetail)
        tvDetailTitle = view.findViewById(R.id.tvDetailTitle)
        tvDetailCategory = view.findViewById(R.id.tvDetailCategory)
        tvDetailUsername = view.findViewById(R.id.tvDetailUsername)
        tvDetailCreatedAt = view.findViewById(R.id.tvDetailCreatedAt)
        ivDetailPostImage = view.findViewById(R.id.ivDetailPostImage)
        tvDetailContent = view.findViewById(R.id.tvDetailContent)
        tvDetailSlug = view.findViewById(R.id.tvDetailSlug)
        tvFragmentTitle = view.findViewById(R.id.tvFragmentTitle)

        // Inisialisasi UI elemen aksi
        llDetailUpvote = view.findViewById(R.id.llDetailUpvote)
        ivDetailUpvote = view.findViewById(R.id.ivDetailUpvote)
        tvDetailUpvoteCount = view.findViewById(R.id.tvDetailUpvoteCount)
        llDetailDownvote = view.findViewById(R.id.llDetailDownvote)
        ivDetailDownvote = view.findViewById(R.id.ivDetailDownvote)
        tvDetailDownvoteCount = view.findViewById(R.id.tvDetailDownvoteCount)
        ivDetailSave = view.findViewById(R.id.ivDetailSave)
        ivDetailReport = view.findViewById(R.id.ivDetailReport)
        ivDetailDelete = view.findViewById(R.id.ivDelete) // DIKEMBALIKAN: Inisialisasi ImageView untuk tombol hapus

        // Inisialisasi UI elemen komentar
        etCommentInput = view.findViewById(R.id.etCommentInput)
        ivSendComment = view.findViewById(R.id.ivSendComment)
        rvComments = view.findViewById(R.id.rvComments)
        tvNoComments = view.findViewById(R.id.tvNoComments)
        pbCommentsLoading = view.findViewById(R.id.pbCommentsLoading)
        ivBack = view.findViewById(R.id.ivBack)
        tvReplyingTo = view.findViewById(R.id.tvReplyingTo)
        ivCancelReply = view.findViewById(R.id.ivCancelReply)

        // Inisialisasi CommentAdapter dengan callback onReplyClick, onDeleteClick, dan currentUserId
        commentAdapter = CommentAdapter(
            comments = mutableListOf(),
            onReplyClick = { comment: Comment ->
                // Ketika tombol balas diklik, set replyingToCommentId dan tampilkan UI
                replyingToCommentId = comment.id
                replyingToUsername = comment.username
                tvReplyingTo.text = "Membalas @${comment.username}"
                tvReplyingTo.visibility = View.VISIBLE
                ivCancelReply.visibility = View.VISIBLE
                etCommentInput.requestFocus() // Fokuskan input field
                etCommentInput.setText("@${comment.username} ") // Opsional: tambahkan mention otomatis
                etCommentInput.setSelection(etCommentInput.text.length)
            },
            onDeleteClick = { comment: Comment ->
                // Panggil fungsi untuk konfirmasi dan hapus komentar (soft delete)
                confirmAndDeleteComment(comment)
            },
            indentationLevel = 0,
            currentUserId = currentUserId // Meneruskan currentUserId ke adapter
        )
        rvComments.layoutManager = LinearLayoutManager(context)
        rvComments.adapter = commentAdapter

        ivBack.setOnClickListener {
            activity?.supportFragmentManager?.popBackStack()
        }

        // Set listener untuk aksi vote, save, report
        llDetailUpvote.setOnClickListener {
            currentPost?.let { post ->
                performVoteAction(post, "up")
            }
        }
        llDetailDownvote.setOnClickListener {
            currentPost?.let { post ->
                performVoteAction(post, "down")
            }
        }
        ivDetailSave.setOnClickListener {
            currentPost?.let { post ->
                performSaveAction(post)
            }
        }
        ivDetailReport.setOnClickListener {
            currentPost?.let { post ->
                performReportAction(post)
            }
        }
        // DIKEMBALIKAN: Set listener untuk tombol hapus postingan
        ivDetailDelete.setOnClickListener {
            currentPost?.let { post ->
                confirmAndDeletePost(post)
            }
        }

        // Tambahkan OnClickListener untuk gambar postingan
        ivDetailPostImage.setOnClickListener {
            currentPost?.image?.let { imageUrl ->
                if (imageUrl.isNotEmpty()) {
                    ImageFullScreenDialogFragment.newInstance(imageUrl)
                        .show(childFragmentManager, "ImageFullScreenDialog")
                }
            }
        }

        ivSendComment.setOnClickListener {
            addComment()
        }

        // Listener untuk membatalkan balasan
        ivCancelReply.setOnClickListener {
            cancelReply()
        }

        swipeRefreshLayoutDetail.setOnRefreshListener {
            Log.d("PostDetailFragment", "SwipeRefresh triggered. Fetching post detail...")
            fetchPostDetail()
        }

        fetchPostDetail()

        return view
    }

    // Fungsi untuk membatalkan mode balasan
    private fun cancelReply() {
        replyingToCommentId = null
        replyingToUsername = null
        tvReplyingTo.visibility = View.GONE
        ivCancelReply.visibility = View.GONE
        etCommentInput.setText("") // Hapus teks jika ada mention otomatis
    }

    // Fungsi untuk memperbarui semua UI elemen postingan
    private fun updatePostUI(post: Post) {
        tvDetailTitle.text = post.title
        tvDetailCategory.text = "s/${post.category_name}"
        tvDetailUsername.text = "u/${post.username}"
        tvDetailCreatedAt.text = post.created_at
        tvDetailContent.text = post.content
        tvDetailSlug.text = "/${post.slug}"

        // Perbarui jumlah vote
        tvDetailUpvoteCount.text = post.upvote_count.toString()
        tvDetailDownvoteCount.text = post.downvote_count.toString()

        // Perbarui ikon dan warna vote berdasarkan user_vote_type
        val defaultTint = ContextCompat.getColor(requireContext(), R.color.bottom_nav_item_color_inactive)
        val upvoteTint = ContextCompat.getColor(requireContext(), R.color.upvote_color)
        val downvoteTint = ContextCompat.getColor(requireContext(), R.color.downvote_color)
        val saveActiveTint = ContextCompat.getColor(requireContext(), R.color.save_color)
        val deleteTint = ContextCompat.getColor(requireContext(), R.color.red_delete_color) // Warna untuk ikon hapus

        // Reset ikon ke outline dan warna default terlebih dahulu
        ivDetailUpvote.setImageResource(R.drawable.ic_upvote_outline)
        ivDetailDownvote.setImageResource(R.drawable.ic_downvote_outline)
        ivDetailUpvote.setColorFilter(defaultTint)
        ivDetailDownvote.setColorFilter(defaultTint)

        // Atur ikon dan warna sesuai dengan tipe vote pengguna
        when (post.user_vote_type) {
            "up" -> {
                ivDetailUpvote.setImageResource(R.drawable.ic_upvote_filled)
                ivDetailUpvote.setColorFilter(upvoteTint)
            }
            "down" -> {
                ivDetailDownvote.setImageResource(R.drawable.ic_downvote_filled)
                ivDetailDownvote.setColorFilter(downvoteTint)
            }
        }

        // Perbarui ikon simpan berdasarkan is_saved_by_user
        if (post.is_saved_by_user) {
            ivDetailSave.setImageResource(R.drawable.ic_bookmark_filled)
            ivDetailSave.setColorFilter(saveActiveTint)
        } else {
            ivDetailSave.setImageResource(R.drawable.ic_bookmark_outline)
            ivDetailSave.setColorFilter(defaultTint)
        }
        // Ikon report selalu outline dengan warna default
        ivDetailReport.setColorFilter(defaultTint)

        // DIKEMBALIKAN: Logika visibility untuk ivDetailDelete (tombol hapus)
        if (post.user_id == currentUserId) {
            ivDetailDelete.visibility = View.VISIBLE
            ivDetailDelete.setColorFilter(deleteTint)
        } else {
            ivDetailDelete.visibility = View.GONE
        }

        // Penanganan Gambar Postingan dengan Glide
        if (!post.image.isNullOrEmpty()) {
            ivDetailPostImage.visibility = View.VISIBLE
            Glide.with(this@PostDetailFragment)
                .load(post.image)
                .diskCacheStrategy(DiskCacheStrategy.ALL) // Cache gambar
                .placeholder(R.drawable.ic_image_placeholder) // Placeholder saat memuat
                .error(R.drawable.ic_broken_image) // Gambar error jika gagal
                .into(ivDetailPostImage)
        } else {
            ivDetailPostImage.visibility = View.GONE
        }

        // Perbarui daftar komentar
        post.comments?.let { comments ->
            if (comments.isNotEmpty()) {
                commentAdapter.updateComments(comments)
                rvComments.visibility = View.VISIBLE
                tvNoComments.visibility = View.GONE
            } else {
                rvComments.visibility = View.GONE
                tvNoComments.visibility = View.VISIBLE
            }
        } ?: run {
            rvComments.visibility = View.GONE
            tvNoComments.visibility = View.VISIBLE
        }
    }


    internal fun fetchPostDetail() {
        if (postId == -1) {
            Toast.makeText(context, "Post ID tidak valid.", Toast.LENGTH_SHORT).show()
            swipeRefreshLayoutDetail.isRefreshing = false
            return
        }

        if (!swipeRefreshLayoutDetail.isRefreshing) {
            pbCommentsLoading.visibility = View.VISIBLE
        }
        tvNoComments.visibility = View.GONE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.getPostDetail(postId, currentUserId)
                withContext(Dispatchers.Main) {
                    pbCommentsLoading.visibility = View.GONE
                    swipeRefreshLayoutDetail.isRefreshing = false

                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                val post = it.data
                                post?.let { p ->
                                    currentPost = p
                                    updatePostUI(p)
                                }
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal memuat detail postingan.", Toast.LENGTH_LONG).show()
                                tvNoComments.text = it.message ?: "Gagal memuat detail postingan."
                                tvNoComments.visibility = View.VISIBLE
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("PostDetailFragment", "Error HTTP: ${response.code()} - $errorBody")
                        // DIUBAH: Tangani 404 Not Found secara spesifik
                        if (response.code() == 404 && errorBody?.contains("Postingan tidak ditemukan") == true) {
                            Toast.makeText(context, "Postingan ini tidak ditemukan atau telah dihapus.", Toast.LENGTH_LONG).show()
                            activity?.supportFragmentManager?.popBackStack() // Kembali ke layar sebelumnya
                        } else {
                            Toast.makeText(context, "Gagal memuat detail postingan: ${response.message()}", Toast.LENGTH_LONG).show()
                            tvNoComments.text = "Gagal memuat detail postingan: ${response.message()}"
                            tvNoComments.visibility = View.VISIBLE
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    pbCommentsLoading.visibility = View.GONE
                    swipeRefreshLayoutDetail.isRefreshing = false
                    Log.e("PostDetailFragment", "Exception: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat memuat detail postingan: ${e.message}", Toast.LENGTH_LONG).show()
                    tvNoComments.text = "Terjadi kesalahan: ${e.message}"
                    tvNoComments.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun performVoteAction(post: Post, voteType: String) {
        if (currentUserId == -1) {
            Toast.makeText(context, "Anda harus login untuk melakukan vote.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.votePost(currentUserId, post.id, voteType)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(context, it.message ?: "Vote berhasil!", Toast.LENGTH_SHORT).show()
                                it.data?.let { updatedPost ->
                                    currentPost = updatedPost
                                    updatePostUI(updatedPost)
                                }
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal melakukan vote.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("PostDetailFragment", "Vote Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal vote: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("PostDetailFragment", "Vote Exception: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat vote: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun performSaveAction(post: Post) {
        if (currentUserId == -1) {
            Toast.makeText(context, "Anda harus login untuk menyimpan postingan.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.savePost(currentUserId, post.id)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(context, it.message ?: "Aksi simpan berhasil!", Toast.LENGTH_SHORT).show()
                                it.data?.let { updatedPost ->
                                    currentPost = updatedPost
                                    updatePostUI(updatedPost)
                                }
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal menyimpan postingan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("PostDetailFragment", "Save Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal simpan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("PostDetailFragment", "Save Exception: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat menyimpan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun performReportAction(post: Post) {
        if (currentUserId == -1) {
            Toast.makeText(context, "Anda harus login untuk melaporkan postingan.", Toast.LENGTH_SHORT).show()
            return
        }

        context?.let { ctx ->
            val editText = EditText(ctx)
            editText.hint = "Masukkan alasan laporan"
            editText.setPadding(32, 32, 32, 32)
            editText.setBackgroundResource(R.drawable.rounded_edittext_bg)
            editText.setTextColor(ContextCompat.getColor(ctx, R.color.white))
            editText.setHintTextColor(ContextCompat.getColor(ctx, R.color.bottom_nav_item_color_inactive))

            MaterialAlertDialogBuilder(ctx)
                .setTitle("Laporkan Postingan")
                .setView(editText)
                .setPositiveButton("Kirim Laporan") { dialog, _ ->
                    val reason = editText.text.toString().trim()
                    if (reason.isNotEmpty()) {
                        sendReport(post, reason)
                    } else {
                        Toast.makeText(ctx, "Alasan laporan tidak boleh kosong.", Toast.LENGTH_SHORT).show()
                    }
                    dialog.dismiss()
                }
                .setNegativeButton("Batal") { dialog, _ ->
                    dialog.cancel()
                }
                .show()
        }
    }

    private fun sendReport(post: Post, reason: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.reportPost(currentUserId, post.id, reason)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(context, it.message ?: "Laporan berhasil dikirim!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal mengirim laporan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("PostDetailFragment", "Report Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal melaporkan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("PostDetailFragment", "Report Exception: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat melaporkan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun confirmAndDeletePost(post: Post) {
        context?.let { ctx ->
            MaterialAlertDialogBuilder(ctx)
                .setTitle("Hapus Postingan")
                .setMessage("Anda yakin ingin menghapus postingan ini? Postingan akan disembunyikan dari semua pengguna, tetapi admin masih dapat melihat dan memulihkannya.")
                .setPositiveButton("Hapus") { dialog, _ ->
                    performSoftDeletePost(post)
                    dialog.dismiss()
                }
                .setNegativeButton("Batal") { dialog, _ ->
                    dialog.cancel()
                }
                .show()
        }
    }

    private fun performSoftDeletePost(post: Post) {
        if (currentUserId == -1) {
            Toast.makeText(context, "Anda harus login untuk menghapus postingan.", Toast.LENGTH_SHORT).show()
            return
        }
        if (post.user_id != currentUserId) {
            Toast.makeText(context, "Anda hanya dapat menghapus postingan Anda sendiri.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.instance.softDeletePost(currentUserId, post.id)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(context, it.message ?: "Postingan berhasil dihapus.", Toast.LENGTH_SHORT).show()
                                // Setelah berhasil dihapus (soft delete), kembali ke layar sebelumnya (HomeFragment)
                                activity?.supportFragmentManager?.popBackStack()
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal menghapus postingan.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("PostDetailFragment", "Soft Delete Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal menghapus postingan: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("PostDetailFragment", "Soft Delete Exception: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat menghapus postingan: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun confirmAndDeleteComment(comment: Comment) {
        context?.let { ctx ->
            MaterialAlertDialogBuilder(ctx)
                .setTitle("Hapus Komentar")
                .setMessage("Anda yakin ingin menghapus komentar ini? Aksi ini tidak dapat dibatalkan.")
                .setPositiveButton("Hapus") { dialog, _ ->
                    deleteComment(comment)
                    dialog.dismiss()
                }
                .setNegativeButton("Batal") { dialog, _ ->
                    dialog.cancel()
                }
                .show()
        }
    }

    private fun deleteComment(comment: Comment) {
        if (currentUserId == -1) {
            Toast.makeText(context, "Anda harus login untuk menghapus komentar.", Toast.LENGTH_SHORT).show()
            return
        }
        if (comment.user_id != currentUserId) {
            Toast.makeText(context, "Anda hanya dapat menghapus komentar Anda sendiri.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Panggil API untuk "soft delete" komentar
                val response = RetrofitClient.instance.softDeleteComment(comment.id, currentUserId)

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(context, it.message ?: "Komentar berhasil dihapus!", Toast.LENGTH_SHORT).show()
                                // Panggil markCommentAsDeleted di adapter
                                commentAdapter.markCommentAsDeleted(comment.id)
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal menghapus komentar.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("PostDetailFragment", "Delete Comment Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal menghapus komentar: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("PostDetailFragment", "Delete Comment Exception: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat menghapus komentar: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }


    private fun addComment() {
        if (currentUserId == -1) {
            Toast.makeText(context, "Anda harus login untuk berkomentar.", Toast.LENGTH_SHORT).show()
            return
        }

        val commentContent = etCommentInput.text.toString().trim()
        if (commentContent.isEmpty()) {
            Toast.makeText(context, "Komentar tidak boleh kosong.", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Kirim parent_id jika sedang membalas
                val response = RetrofitClient.instance.addComment(currentUserId, postId, commentContent, replyingToCommentId)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        apiResponse?.let {
                            if (it.success) {
                                Toast.makeText(context, it.message ?: "Komentar berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
                                etCommentInput.setText("") // Kosongkan input
                                cancelReply() // Batalkan mode balasan

                                it.data?.let { newComment ->
                                    // Tambahkan komentar baru ke adapter
                                    commentAdapter.addComment(newComment)
                                    rvComments.scrollToPosition(commentAdapter.itemCount - 1) // Scroll ke komentar terbaru
                                    tvNoComments.visibility = View.GONE
                                    rvComments.visibility = View.VISIBLE
                                }
                                // Refresh post detail untuk update comment_count di Post object
                                fetchPostDetail()
                            } else {
                                Toast.makeText(context, it.message ?: "Gagal menambahkan komentar.", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("PostDetailFragment", "Add Comment Error HTTP: ${response.code()} - $errorBody")
                        Toast.makeText(context, "Gagal menambahkan komentar: ${response.message()}", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e("PostDetailFragment", "Add Comment Exception: ${e.message}", e)
                    Toast.makeText(context, "Terjadi kesalahan saat menambahkan komentar: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    companion object {
        private const val ARG_POST_ID = "post_id"

        @JvmStatic
        fun newInstance(postId: Int) =
            PostDetailFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_POST_ID, postId)
                }
            }
    }
}
