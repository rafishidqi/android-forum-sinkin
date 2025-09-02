// app/src/main/java/com/sidki/forumsinkin/fragments/ImageFullScreenDialogFragment.kt
package com.sidki.forumsinkin.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.fragment.app.DialogFragment
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.sidki.forumsinkin.R

class ImageFullScreenDialogFragment : DialogFragment() {

    private lateinit var ivFullScreenImage: ImageView
    private lateinit var ivCloseFullScreen: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mengatur gaya dialog agar menjadi full screen tanpa title bar
        setStyle(STYLE_NORMAL, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_image_fullscreen, container, false)

        ivFullScreenImage = view.findViewById(R.id.ivFullScreenImage)
        ivCloseFullScreen = view.findViewById(R.id.ivCloseFullScreen)

        // Dapatkan URL gambar dari argumen
        val imageUrl = arguments?.getString(ARG_IMAGE_URL)

        imageUrl?.let {
            Glide.with(this)
                .load(it)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.ic_image_placeholder) // Placeholder saat memuat
                .error(R.drawable.ic_broken_image) // Gambar error jika gagal
                .into(ivFullScreenImage)
        }

        ivCloseFullScreen.setOnClickListener {
            dismiss() // Tutup dialog saat tombol close diklik
        }

        // Opsional: Tutup dialog saat gambar diklik (jika diinginkan)
        ivFullScreenImage.setOnClickListener {
            dismiss()
        }

        return view
    }

    companion object {
        private const val ARG_IMAGE_URL = "image_url"

        @JvmStatic
        fun newInstance(imageUrl: String) =
            ImageFullScreenDialogFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_IMAGE_URL, imageUrl)
                }
            }
    }
}
