// app/src/main/java/com/sidki/forumsinkin/adapters/CategoryListAdapter.kt
package com.sidki.forumsinkin.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.sidki.forumsinkin.R
import com.sidki.forumsinkin.models.Category

// Adapter untuk menampilkan daftar kategori di RecyclerView
// DIUBAH: Nama kelas menjadi CategoryListAdapter
class CategoryListAdapter(
    private val categories: MutableList<Category>, // Daftar kategori yang akan ditampilkan
    private val currentUserId: Int, // ID pengguna yang sedang login, untuk menentukan visibilitas tombol follow
    private val onFollowToggle: (category: Category) -> Unit, // Callback saat tombol follow/unfollow diklik
    private val onCategoryClick: (category: Category) -> Unit // Callback saat item kategori diklik
) : RecyclerView.Adapter<CategoryListAdapter.CategoryViewHolder>() {

    // ViewHolder untuk setiap item kategori di RecyclerView
    class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCategoryName: TextView = itemView.findViewById(R.id.tvCategoryName)
        val tvCategorySlug: TextView = itemView.findViewById(R.id.tvCategorySlug) // TextView untuk menampilkan slug kategori
        val btnFollowToggle: Button = itemView.findViewById(R.id.btnFollowToggle) // Tombol untuk follow/unfollow
    }

    // Dipanggil saat RecyclerView membutuhkan ViewHolder baru
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        // Mengembang layout item_category.xml untuk setiap item
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_category, parent, false)
        return CategoryViewHolder(view)
    }

    // Dipanggil untuk mengikat data ke ViewHolder pada posisi tertentu
    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val category = categories[position] // Dapatkan objek Category pada posisi saat ini

        holder.tvCategoryName.text = category.name // Set nama kategori
        holder.tvCategorySlug.text = "/${category.slug}" // Set slug kategori dengan prefiks "/"

        // Atur teks dan warna tombol "Ikuti" / "Diikuti" berdasarkan status is_followed_by_user
        // Properti is_followed_by_user adalah Boolean? (nullable), jadi kita cek `== true`
        if (category.is_followed_by_user == true) {
            holder.btnFollowToggle.text = "Diikuti"
            // Set warna latar belakang tombol dari resources (button_followed_bg)
            holder.btnFollowToggle.setBackgroundTintList(ContextCompat.getColorStateList(holder.itemView.context, R.color.gray_button_tint))
            // Set warna teks tombol dari resources (gray_text_color)
            holder.btnFollowToggle.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.gray_text_color))
        } else {
            holder.btnFollowToggle.text = "Ikuti" // Teks default "Follow"
            // Set warna latar belakang tombol dari resources (button_follow_bg)
            holder.btnFollowToggle.setBackgroundTintList(ContextCompat.getColorStateList(holder.itemView.context, R.color.blue_button_tint))
            // Set warna teks tombol dari resources (white)
            holder.btnFollowToggle.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.white))
        }

        // Sembunyikan tombol follow/unfollow jika user belum login (currentUserId == -1)
        if (currentUserId == -1) {
            holder.btnFollowToggle.visibility = View.GONE
        } else {
            holder.btnFollowToggle.visibility = View.VISIBLE // Tampilkan jika user sudah login
            // Set OnClickListener untuk tombol follow/unfollow
            holder.btnFollowToggle.setOnClickListener {
                onFollowToggle.invoke(category) // Panggil callback dengan objek Category lengkap
            }
        }

        // Set OnClickListener untuk seluruh item (kartu) kategori
        holder.itemView.setOnClickListener {
            onCategoryClick.invoke(category) // Panggil callback saat item diklik
        }
    }

    // Mengembalikan jumlah total item dalam daftar
    override fun getItemCount(): Int = categories.size

    // Fungsi untuk memperbarui daftar kategori dan memberitahu adapter tentang perubahan data
    fun updateCategories(newCategories: List<Category>) {
        categories.clear() // Hapus semua item lama
        categories.addAll(newCategories) // Tambahkan semua item baru
        notifyDataSetChanged() // Beritahu RecyclerView bahwa data set telah berubah
    }

    // Fungsi untuk memperbarui status follow secara lokal setelah API call berhasil
    fun toggleFollowStatus(categoryId: Int) {
        // Cari indeks kategori yang statusnya perlu diubah
        val index = categories.indexOfFirst { it.id == categoryId }
        if (index != -1) {
            // Buat salinan objek Category dengan status is_followed_by_user yang dibalik
            // Jika is_followed_by_user null, anggap false (belum diikuti)
            val updatedCategory = categories[index].copy(is_followed_by_user = !(categories[index].is_followed_by_user ?: false))
            categories[index] = updatedCategory // Ganti objek lama dengan objek yang diperbarui
            notifyItemChanged(index) // Beritahu adapter bahwa item pada indeks ini telah berubah
        }
    }
}
