// app/src/main/java/com/sidki/forumsinkin/adapters/CommentAdapter.kt
package com.sidki.forumsinkin.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.models.Comment

class CommentAdapter(
    private var comments: MutableList<Comment>,
    private val onReplyClick: ((Comment) -> Unit)? = null,
    private val onDeleteClick: ((Comment) -> Unit)? = null, // Callback untuk hapus
    private val indentationLevel: Int = 0,
    private val currentUserId: Int // currentUserId untuk cek kepemilikan
) : RecyclerView.Adapter<CommentAdapter.CommentViewHolder>() {

    // Konstanta untuk indentasi per level
    private val INDENTATION_DP = 8 // 8dp per level indentasi

    class CommentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // DIUBAH: Menggunakan R.id.root_comment_layout sesuai item_comment.xml terbaru
        val rootCommentLayout: LinearLayout = itemView.findViewById(R.id.root_comment_layout)
        // DIUBAH: verticalLineIndicator diaktifkan kembali
        val verticalLineIndicator: View = itemView.findViewById(R.id.vertical_line_indicator)
        val tvCommentUsername: TextView = itemView.findViewById(R.id.tvCommentUsername)
        val tvCommentCreatedAt: TextView = itemView.findViewById(R.id.tvCommentCreatedAt)
        val tvCommentContent: TextView = itemView.findViewById(R.id.tvCommentContent)
        val tvReplyButton: TextView = itemView.findViewById(R.id.tvReplyButton)
        val tvDeleteButton: TextView = itemView.findViewById(R.id.tvDeleteButton) // Tombol hapus
        val rvNestedComments: RecyclerView = itemView.findViewById(R.id.rvNestedComments)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_comment, parent, false)
        return CommentViewHolder(view)
    }

    override fun onBindViewHolder(holder: CommentViewHolder, position: Int) {
        val comment = comments[position]

        // Tampilkan [dihapus] jika komentar dihapus
        if (comment.is_deleted) {
            holder.tvCommentUsername.text = "[dihapus]"
            holder.tvCommentContent.text = "[komentar dihapus]"
            holder.tvCommentCreatedAt.visibility = View.GONE // Sembunyikan waktu jika dihapus
            holder.tvReplyButton.visibility = View.GONE // Sembunyikan tombol balas
            holder.tvDeleteButton.visibility = View.GONE // Sembunyikan tombol hapus
            holder.itemView.alpha = 0.6f // Sedikit transparan
        } else {
            holder.tvCommentUsername.text = "u/${comment.username}"
            holder.tvCommentContent.text = comment.content
            holder.tvCommentCreatedAt.visibility = View.VISIBLE // Pastikan terlihat
            holder.itemView.alpha = 1.0f // Normal

            // Tampilkan atau sembunyikan tombol balas
            if (onReplyClick != null) {
                holder.tvReplyButton.visibility = View.VISIBLE
                holder.tvReplyButton.setOnClickListener {
                    onReplyClick.invoke(comment)
                }
            } else {
                holder.tvReplyButton.visibility = View.GONE
            }

            // Tampilkan atau sembunyikan tombol hapus
            // Tombol hapus hanya terlihat jika comment.user_id cocok dengan currentUserId
            if (onDeleteClick != null && comment.user_id == currentUserId) {
                holder.tvDeleteButton.visibility = View.VISIBLE
                holder.tvDeleteButton.setOnClickListener {
                    onDeleteClick.invoke(comment)
                }
            } else {
                holder.tvDeleteButton.visibility = View.GONE
            }
        }

        // Atur indentasi berdasarkan indentationLevel pada root_comment_layout
        val layoutParams = holder.rootCommentLayout.layoutParams as ViewGroup.MarginLayoutParams
        val marginPx = (indentationLevel * INDENTATION_DP * holder.itemView.context.resources.displayMetrics.density).toInt()
        layoutParams.marginStart = marginPx
        holder.rootCommentLayout.layoutParams = layoutParams

        // DIUBAH: Logika verticalLineIndicator diaktifkan kembali
        // Tampilkan garis vertikal jika ini adalah komentar bersarang (indentationLevel > 0)
        if (indentationLevel > 0) {
            holder.verticalLineIndicator.visibility = View.VISIBLE
        } else {
            holder.verticalLineIndicator.visibility = View.GONE
        }

        // Tangani komentar anak (rekursif)
        if (!comment.children.isNullOrEmpty()) {
            holder.rvNestedComments.visibility = View.VISIBLE
            // Menggunakan LinearLayoutManager.VERTICAL untuk scrolling vertikal
            holder.rvNestedComments.layoutManager = LinearLayoutManager(holder.itemView.context, LinearLayoutManager.VERTICAL, false)
            holder.rvNestedComments.adapter = CommentAdapter(
                comment.children.toMutableList(),
                onReplyClick,
                onDeleteClick, // Teruskan callback hapus ke adapter anak
                indentationLevel + 1,
                currentUserId // Teruskan currentUserId ke adapter anak
            )
            // DIUBAH: Gunakan post {} untuk memaksa layout ulang RecyclerView bersarang
            holder.rvNestedComments.post { holder.rvNestedComments.requestLayout() }
        } else {
            holder.rvNestedComments.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = comments.size

    fun updateComments(newComments: List<Comment>) {
        this.comments.clear()
        this.comments.addAll(newComments)
        notifyDataSetChanged()
    }

    // Fungsi untuk menandai komentar sebagai dihapus (soft delete)
    fun markCommentAsDeleted(commentId: Int) {
        if (markCommentInListAsDeleted(comments, commentId)) {
            notifyDataSetChanged()
        }
    }

    // Fungsi rekursif untuk menandai komentar sebagai dihapus di daftar
    private fun markCommentInListAsDeleted(commentList: MutableList<Comment>, commentId: Int): Boolean {
        for (i in commentList.indices) {
            val comment = commentList[i]
            if (comment.id == commentId) {
                // Buat salinan komentar dengan is_deleted = true dan konten/username diubah
                commentList[i] = comment.copy(
                    username = "[dihapus]",
                    content = "[komentar dihapus]",
                    is_deleted = true
                )
                return true
            }
            if (!comment.children.isNullOrEmpty()) {
                val mutableChildren = comment.children?.toMutableList() ?: mutableListOf()
                if (markCommentInListAsDeleted(mutableChildren, commentId)) {
                    commentList[i] = comment.copy(children = mutableChildren)
                    return true
                }
            }
        }
        return false
    }

    fun addComment(newComment: Comment) {
        if (newComment.parent_id == null) {
            this.comments.add(newComment)
        } else {
            addCommentToParent(this.comments, newComment)
        }
        notifyDataSetChanged()
    }

    private fun addCommentToParent(commentList: MutableList<Comment>, newComment: Comment): Boolean {
        for (i in commentList.indices) {
            val comment = commentList[i]
            if (comment.id == newComment.parent_id) {
                val updatedChildren = comment.children?.toMutableList() ?: mutableListOf()
                updatedChildren.add(newComment)
                commentList[i] = comment.copy(children = updatedChildren)
                return true
            }
            if (!comment.children.isNullOrEmpty()) {
                val mutableChildren = comment.children.toMutableList()
                val foundInChild = addCommentToParent(mutableChildren, newComment)
                if (foundInChild) {
                    commentList[i] = comment.copy(children = mutableChildren)
                    return true
                }
            }
        }
        return false
    }
}
