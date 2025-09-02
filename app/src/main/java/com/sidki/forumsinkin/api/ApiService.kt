// app/src/main/java/com/sidki/forumsinkin/api/ApiService.kt
package com.sidki.forumsinkin.api

import com.sidki.forumsinkin.models.ApiResponse
import com.sidki.forumsinkin.models.Category
import com.sidki.forumsinkin.models.Comment
import com.sidki.forumsinkin.models.ImageUploadRequest
import com.sidki.forumsinkin.models.ImageUploadResponseData
import com.sidki.forumsinkin.models.Post
import com.sidki.forumsinkin.models.UpdateProfileResponse
import com.sidki.forumsinkin.models.User
// import okhttp3.MultipartBody // DIHAPUS: Tidak lagi diperlukan untuk upload file
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
// import retrofit2.http.Multipart // DIHAPUS: Tidak lagi diperlukan untuk upload file
// import retrofit2.http.Part // DIHAPUS: Tidak lagi diperlukan untuk upload file

interface ApiService {

    // Login API Endpoint
    @FormUrlEncoded
    @POST("auth/login.php")
    suspend fun login(
        @Field("username") username: String,
        @Field("password") password: String
    ): Response<ApiResponse<User>>

    // Register API Endpoint
    @FormUrlEncoded
    @POST("auth/register.php")
    suspend fun register(
        @Field("username") username: String,
        @Field("email") email: String,
        @Field("password") password: String,
        @Field("password_confirmation") passwordConfirmation: String
    ): Response<ApiResponse<String>>

    // Endpoint untuk mendapatkan postingan umum
    @GET("posts/index.php")
    suspend fun getPosts(@Query("user_id") userId: Int? = null): Response<ApiResponse<List<Post>>>

    // Endpoint untuk mendapatkan postingan dari kategori yang diikuti oleh user yang sedang login
    @GET("posts/followed_categories.php")
    suspend fun getFollowedCategoryPosts(@Query("user_id") userId: Int): Response<ApiResponse<List<Post>>>

    // Endpoint untuk mendapatkan postingan berdasarkan ID kategori
    @GET("posts/by_category.php") // Asumsi ada endpoint PHP ini
    suspend fun getPostsByCategoryId(
        @Query("category_id") categoryId: Int,
        @Query("user_id") userId: Int // Masih perlu user_id untuk status vote/save
    ): Response<ApiResponse<List<Post>>>

    // Endpoint untuk mendapatkan semua kategori
    // DIUBAH: Menambahkan parameter user_id opsional agar API dapat mengembalikan status 'is_followed_by_user'
    @GET("categories/index.php")
    suspend fun getAllCategories(@Query("user_id") userId: Int? = null): Response<ApiResponse<List<Category>>>

    // Endpoint untuk mendapatkan kategori yang diikuti oleh user
    @GET("categories/followed_by_user.php")
    suspend fun getFollowedCategories(@Query("user_id") userId: Int): Response<ApiResponse<List<Category>>>

    // Endpoint untuk melakukan vote pada postingan, mengembalikan Post yang diperbarui
    @FormUrlEncoded
    @POST("posts/vote.php")
    suspend fun votePost(
        @Field("user_id") userId: Int,
        @Field("post_id") postId: Int,
        @Field("type") voteType: String // "up" atau "down"
    ): Response<ApiResponse<Post>>

    // Endpoint untuk menyimpan/unsave postingan, mengembalikan Post yang diperbarui
    @FormUrlEncoded
    @POST("posts/save_post.php")
    suspend fun savePost(
        @Field("user_id") userId: Int,
        @Field("post_id") postId: Int
    ): Response<ApiResponse<Post>>

    // Endpoint untuk melaporkan postingan
    @FormUrlEncoded
    @POST("posts/report_post.php")
    suspend fun reportPost(
        @Field("user_id") userId: Int,
        @Field("post_id") postId: Int,
        @Field("reason") reason: String
    ): Response<ApiResponse<String>>

    // Endpoint untuk mendapatkan detail postingan tunggal dan komentarnya
    @GET("posts/show.php")
    suspend fun getPostDetail(@Query("post_id") postId: Int, @Query("user_id") userId: Int): Response<ApiResponse<Post>>

    // Endpoint untuk menambahkan komentar
    @FormUrlEncoded
    @POST("comments/create.php")
    suspend fun addComment(
        @Field("user_id") userId: Int,
        @Field("post_id") postId: Int,
        @Field("content") content: String,
        @Field("parent_id") parentId: Int? = null
    ): Response<ApiResponse<Comment>>

    // Endpoint untuk soft delete komentar
    @FormUrlEncoded
    @POST("comments/soft_delete.php")
    suspend fun softDeleteComment(
        @Field("comment_id") commentId: Int,
        @Field("user_id") userId: Int
    ): Response<ApiResponse<String>>

    // Endpoint baru untuk mengikuti kategori
    @FormUrlEncoded
    @POST("user_category_followers/follow.php")
    suspend fun followCategory(
        @Field("user_id") userId: Int,
        @Field("category_id") categoryId: Int
    ): Response<ApiResponse<String>> // DIUBAH: Menggunakan ApiResponse<String> untuk pesan sukses

    // Endpoint baru untuk berhenti mengikuti kategori
    @FormUrlEncoded
    @POST("user_category_followers/unfollow.php")
    suspend fun unfollowCategory(
        @Field("user_id") userId: Int,
        @Field("category_id") categoryId: Int
    ): Response<ApiResponse<String>> // DIUBAH: Menggunakan ApiResponse<String> untuk pesan sukses

    // Endpoint untuk membuat postingan baru
    // DIUBAH: Kembali menggunakan @FormUrlEncoded untuk mengirim URL gambar sebagai String
    @FormUrlEncoded
    @POST("posts/create.php")
    suspend fun createPost(
        @Field("user_id") userId: Int,
        @Field("category_id") categoryId: Int,
        @Field("title") title: String,
        @Field("content") content: String,
        @Field("image") image: String? // Mengirim URL gambar sebagai String (bisa null)
    ): Response<ApiResponse<Post>>

    // Endpoint untuk mengupdate postingan
    // DIUBAH: Kembali menggunakan @FormUrlEncoded untuk mengirim URL gambar sebagai String
    @FormUrlEncoded
    @POST("posts/update.php")
    suspend fun updatePost(
        @Field("post_id") postId: Int,
        @Field("user_id") userId: Int,
        @Field("category_id") categoryId: Int,
        @Field("title") title: String,
        @Field("content") content: String,
        @Field("image") image: String? // Mengirim URL gambar sebagai String (bisa null)
    ): Response<ApiResponse<Post>>

    // Endpoint untuk soft delete postingan
    @FormUrlEncoded
    @POST("posts/soft_delete.php")
    suspend fun softDeletePost(
        @Field("user_id") userId: Int,
        @Field("post_id") postId: Int
    ): Response<ApiResponse<String>>

    @FormUrlEncoded // Menunjukkan bahwa data dikirim sebagai form-encoded
    @POST("categories/create.php") // Endpoint PHP yang sesuai
    suspend fun createCategory(
        @Field("name") name: String,
        @Field("slug") slug: String,
        @Field("description") description: String
    ): Response<ApiResponse<Category>>

    @GET("posts/search.php") // Ini adalah path relatif ke BASE_URL yang Anda tentukan di RetrofitClient
    suspend fun searchPosts(
        @Query("user_id") userId: Int, // Parameter query untuk user_id
        @Query("query") query: String // Parameter query untuk kata kunci pencarian
    ): Response<ApiResponse<List<Post>>>

    @GET("posts/saved_post.php") // Endpoint yang memanggil file PHP
    suspend fun getSavedPosts(@Query("user_id") userId: Int): Response<ApiResponse<List<Post>>>

    // DITAMBAHKAN: Endpoint untuk update profil pengguna (menggunakan FormUrlEncoded)
    @FormUrlEncoded // Menunjukkan bahwa data dikirim sebagai form-encoded
    @POST("user/update_profile.php") // Endpoint API PHP Anda untuk update profil
    suspend fun updateProfile(
        @Field("user_id") userId: String,
        @Field("fullName") fullName: String,
        @Field("username") username: String,
        @Field("email") email: String,
        @Field("bio") bio: String?, // Bio bisa null
        @Field("avatar_base64") avatarBase64: String?, // String Base64 avatar, bisa null
        @Field("currentAvatarUrl") currentAvatarUrl: String? // URL avatar saat ini, bisa null
    ): Response<UpdateProfileResponse>

    @FormUrlEncoded // Menunjukkan bahwa data dikirim sebagai form-encoded
    @POST("posts/upload_image.php") // Endpoint untuk unggah gambar
    suspend fun uploadImage(
        @Field("image_base64") imageBase64: String, // Mengirim gambar sebagai string Base64
        @Field("user_id") userId: String? // Opsional: Anda bisa menambahkan user_id jika dibutuhkan oleh API
    ): Response<ApiResponse<ImageUploadResponseData>>
}
