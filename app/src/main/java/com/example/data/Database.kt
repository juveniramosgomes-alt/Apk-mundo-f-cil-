package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- 1. ENTITIES ---

@Entity(tableName = "user_sessions")
data class UserSessionEntity(
    @PrimaryKey val email: String,
    val name: String,
    val loginProvider: String, // "Google", "Facebook", "Email"
    val avatarColorHex: String,
    val isPremium: Boolean = false,
    val subscriptionPlan: String = "None" // "None", "Mensal", "Trimestral", "Anual"
)

@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val authorName: String,
    val authorEmail: String,
    val authorAvatarColorHex: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val hasLikedByUser: Boolean = false
)

@Entity(tableName = "favorite_items")
data class FavoriteItemEntity(
    @PrimaryKey val uniqueId: String, // e.g. "news_1", "course_3"
    val type: String, // "news", "course", "promotion", "money_tip"
    val title: String,
    val description: String,
    val extraData: String = ""
)

@Entity(tableName = "saved_scripts")
data class SavedScriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "tiktok_script", "blog_post", "image_prompt"
    val prompt: String,
    val title: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

// --- 2. DAOs ---

@Dao
interface UserDao {
    @Query("SELECT * FROM user_sessions LIMIT 1")
    fun getActiveSession(): Flow<UserSessionEntity?>

    @Query("SELECT * FROM user_sessions LIMIT 1")
    suspend fun getActiveSessionSync(): UserSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(session: UserSessionEntity)

    @Update
    suspend fun updateSession(session: UserSessionEntity)

    @Query("DELETE FROM user_sessions")
    suspend fun clearSession()
}

@Dao
interface PostDao {
    @Query("SELECT * FROM community_posts ORDER BY timestamp DESC")
    fun getAllPosts(): Flow<List<CommunityPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: CommunityPostEntity)

    @Update
    suspend fun updatePost(post: CommunityPostEntity)

    @Query("DELETE FROM community_posts WHERE id = :postId")
    suspend fun deletePost(postId: Int)

    @Query("DELETE FROM community_posts")
    suspend fun clearPosts()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorite_items")
    fun getAllFavorites(): Flow<List<FavoriteItemEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_items WHERE uniqueId = :id)")
    fun isFavorite(id: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(item: FavoriteItemEntity)

    @Query("DELETE FROM favorite_items WHERE uniqueId = :id")
    suspend fun removeFavorite(id: String)
}

@Dao
interface ScriptDao {
    @Query("SELECT * FROM saved_scripts ORDER BY timestamp DESC")
    fun getAllScripts(): Flow<List<SavedScriptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScript(script: SavedScriptEntity)

    @Query("DELETE FROM saved_scripts WHERE id = :id")
    suspend fun deleteScript(id: Int)
}

// --- 3. DATABASE ---

@Database(
    entities = [
        UserSessionEntity::class,
        CommunityPostEntity::class,
        FavoriteItemEntity::class,
        SavedScriptEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun postDao(): PostDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun scriptDao(): ScriptDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mundo_facil_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
