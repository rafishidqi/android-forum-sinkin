// app/src/main/java/com/sidki/forumsinkin/adapters/PostAdapter.kt
package com.sidki.forumsinkin.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.models.Post
import com.google.android.material.card.MaterialCardView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy

class PostAdapter(private val posts: MutableList<Post>, private val listener: OnPostActionListener, private val currentUserId: Int) : RecyclerView.Adapter<PostAdapter.PostViewHolder>() {

    // Interface untuk mendefinisikan aksi yang dapat dilakukan pada postingan
    interface OnPostActionListener {
        fun onPostClick(post: Post) // Ketika seluruh kartu postingan diklik
        fun onUpvoteClick(post: Post, position: Int) // Ketika tombol upvote diklik
        fun onDownvoteClick(post: Post, position: Int) // Ketika tombol downvote diklik
        fun onCommentClick(post: Post) // Ketika tombol komentar diklik
        fun onSaveClick(post: Post, position: Int) // Ketika tombol simpan diklik
        fun onReportClick(post: Post)
        fun onDeleteClick(post: Post, position: Int) // Tambahkan listener untuk hapus
    }

    // ViewHolder untuk menampung tampilan setiap item postingan
    inner class PostViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cardView: MaterialCardView = itemView.findViewById(R.id.post_card_view)
        val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        val tvUsername: TextView = itemView.findViewById(R.id.tvUsername)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvContent: TextView = itemView.findViewById(R.id.tvContent)
        val tvCreatedAt: TextView = itemView.findViewById(R.id.tvCreatedAt)

        // UI elemen untuk gambar postingan
        val ivPostImage: ImageView = itemView.findViewById(R.id.ivPostImage)

        // UI elemen untuk aksi upvote/downvote
        val llUpvote: LinearLayout = itemView.findViewById(R.id.llUpvote)
        val ivUpvote: ImageView = itemView.findViewById(R.id.ivUpvote)
        val tvUpvoteCount: TextView = itemView.findViewById(R.id.tvUpvoteCount)

        val llDownvote: LinearLayout = itemView.findViewById(R.id.llDownvote)
        val ivDownvote: ImageView = itemView.findViewById(R.id.ivDownvote)
        val tvDownvoteCount: TextView = itemView.findViewById(R.id.tvDownvoteCount)

        // UI elemen untuk aksi komentar
        val llComment: LinearLayout = itemView.findViewById(R.id.llComment)
        val ivComment: ImageView = itemView.findViewById(R.id.ivComment)
        val tvCommentCount: TextView = itemView.findViewById(R.id.tvCommentCount)

        // UI elemen untuk aksi simpan, lapor, dan HAPUS
        val ivSave: ImageView = itemView.findViewById(R.id.ivSave)
        val ivReport: ImageView = itemView.findViewById(R.id.ivReport)
        val ivDelete: ImageView = itemView.findViewById(R.id.ivDelete)

        init {
            // Set OnClickListener untuk seluruh CardView (untuk melihat detail postingan)
            cardView.setOnClickListener {
                // Pastikan adapterPosition valid sebelum mengakses posts[adapterPosition]
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    listener.onPostClick(posts[adapterPosition])
                }
            }

            // Set OnClickListener untuk tombol aksi
            llUpvote.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    listener.onUpvoteClick(posts[adapterPosition], adapterPosition)
                }
            }
            llDownvote.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    listener.onDownvoteClick(posts[adapterPosition], adapterPosition)
                }
            }
            // Ini adalah bagian yang menangani klik pada bagian komentar
            llComment.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    listener.onCommentClick(posts[adapterPosition])
                }
            }
            ivSave.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    listener.onSaveClick(posts[adapterPosition], adapterPosition)
                }
            }
            ivReport.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    listener.onReportClick(posts[adapterPosition])
                }
            }
            // Set OnClickListener untuk tombol hapus
            ivDelete.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    listener.onDeleteClick(posts[adapterPosition], adapterPosition)
                }
            }
        }
    }

    // Membuat dan mengembalikan ViewHolder baru
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_post, parent, false)
        return PostViewHolder(view)
    }

    // Mengikat data dari objek Post ke tampilan di ViewHolder
    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        val post = posts[position]
        holder.tvCategory.text = "s/${post.category_name}"
        holder.tvUsername.text = "u/${post.username}"
        holder.tvTitle.text = post.title
        holder.tvContent.text = post.content
        holder.tvCreatedAt.text = post.created_at

        // Implementasi loading gambar menggunakan Glide
        if (!post.image.isNullOrEmpty()) {
            holder.ivPostImage.visibility = View.VISIBLE
            Glide.with(holder.itemView.context)
                .load(post.image)
                .diskCacheStrategy(DiskCacheStrategy.ALL) // Cache gambar
                .placeholder(R.drawable.ic_image_placeholder) // Placeholder saat memuat
                .error(R.drawable.ic_broken_image) // Gambar error jika gagal
                .into(holder.ivPostImage)
        } else {
            holder.ivPostImage.visibility = View.GONE
        }

        // Perbarui jumlah vote dan komentar
        holder.tvUpvoteCount.text = post.upvote_count.toString()
        holder.tvDownvoteCount.text = post.downvote_count.toString()
        holder.tvCommentCount.text = post.comment_count.toString()

        // Perbarui ikon dan warna vote berdasarkan user_vote_type
        val defaultTint = ContextCompat.getColor(holder.itemView.context, R.color.bottom_nav_item_color_inactive) // Warna abu-abu default
        val upvoteTint = ContextCompat.getColor(holder.itemView.context, R.color.upvote_color) // Warna untuk upvote
        val downvoteTint = ContextCompat.getColor(holder.itemView.context, R.color.downvote_color) // Warna untuk downvote
        val saveActiveTint = ContextCompat.getColor(holder.itemView.context, R.color.save_color) // Warna untuk status disimpan

        // Reset ikon ke outline dan warna default terlebih dahulu
        holder.ivUpvote.setImageResource(R.drawable.ic_upvote_outline)
        holder.ivDownvote.setImageResource(R.drawable.ic_downvote_outline)
        holder.ivUpvote.setColorFilter(defaultTint)
        holder.ivDownvote.setColorFilter(defaultTint)

        // Atur ikon dan warna sesuai dengan tipe vote pengguna
        when (post.user_vote_type) {
            "up" -> {
                holder.ivUpvote.setImageResource(R.drawable.ic_upvote_filled)
                holder.ivUpvote.setColorFilter(upvoteTint)
            }
            "down" -> {
                holder.ivDownvote.setImageResource(R.drawable.ic_downvote_filled)
                holder.ivDownvote.setColorFilter(downvoteTint)
            }
        }

        // Perbarui ikon simpan berdasarkan is_saved_by_user
        if (post.is_saved_by_user) {
            holder.ivSave.setImageResource(R.drawable.ic_bookmark_filled)
            holder.ivSave.setColorFilter(saveActiveTint)
        } else {
            holder.ivSave.setImageResource(R.drawable.ic_bookmark_outline)
            holder.ivSave.setColorFilter(defaultTint)
        }
        // Ikon report dan comment selalu outline dengan warna default
        holder.ivReport.setColorFilter(defaultTint)
        holder.ivComment.setColorFilter(defaultTint)

        // Tampilkan tombol hapus hanya jika pengguna adalah pemilik postingan
        if (post.user_id == currentUserId) {
            holder.ivDelete.visibility = View.VISIBLE
            holder.ivDelete.setColorFilter(ContextCompat.getColor(holder.itemView.context, R.color.red_delete_color)) // Warna merah untuk hapus
        } else {
            holder.ivDelete.visibility = View.GONE
        }
    }

    // Mengembalikan jumlah item dalam daftar
    override fun getItemCount(): Int = posts.size

    fun updatePosts(newPosts: List<Post>) {
             posts.clear()
             posts.addAll(newPosts)
             notifyDataSetChanged()
    }
}
