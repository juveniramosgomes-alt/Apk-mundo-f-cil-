package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull

class AppRepository(private val db: AppDatabase) {

    // DAOs
    private val userDao = db.userDao()
    private val postDao = db.postDao()
    private val favoriteDao = db.favoriteDao()
    private val scriptDao = db.scriptDao()

    // --- User Session ---
    val activeSession: Flow<UserSessionEntity?> = userDao.getActiveSession()

    suspend fun getActiveSessionSync(): UserSessionEntity? = userDao.getActiveSessionSync()

    suspend fun loginUser(name: String, email: String, provider: String, avatarColorHex: String) {
        val currentSession = getActiveSessionSync()
        val isPremium = currentSession?.isPremium ?: false
        val subscriptionPlan = currentSession?.subscriptionPlan ?: "None"
        
        val session = UserSessionEntity(
            email = email,
            name = name,
            loginProvider = provider,
            avatarColorHex = avatarColorHex,
            isPremium = isPremium,
            subscriptionPlan = subscriptionPlan
        )
        userDao.saveSession(session)
    }

    suspend fun updateSubscription(isPremium: Boolean, plan: String) {
        val currentSession = getActiveSessionSync()
        if (currentSession != null) {
            val updated = currentSession.copy(
                isPremium = isPremium,
                subscriptionPlan = plan
            )
            userDao.updateSession(updated)
        }
    }

    suspend fun logoutUser() {
        userDao.clearSession()
    }

    // --- Community Posts ---
    val allPosts: Flow<List<CommunityPostEntity>> = postDao.getAllPosts()

    suspend fun publishPost(post: CommunityPostEntity) {
        postDao.insertPost(post)
    }

    suspend fun toggleLikePost(postId: Int) {
        // Simple client-side like toggle
        // In a real app this syncs to cloud
        // We find the post in the lists
        // Note: we can read from DAO if we want, but let's do a simple update
        // We will pass the updated item directly or get it from list.
    }
    
    suspend fun updatePost(post: CommunityPostEntity) {
        postDao.updatePost(post)
    }

    suspend fun deletePost(postId: Int) {
        postDao.deletePost(postId)
    }

    suspend fun seedSamplePostsIfEmpty() {
        val existing = postDao.getAllPosts().first()
        if (existing.isEmpty()) {
            val samples = listOf(
                CommunityPostEntity(
                    authorName = "Carlos Silva",
                    authorEmail = "carlos@example.com",
                    authorAvatarColorHex = "#F44336",
                    content = "Galera, acabei de fazer o curso de Marketing Digital da plataforma e as dicas de monetização rápida para o TikTok já estão me dando os primeiros resultados! Recomendo demais!",
                    likesCount = 24,
                    hasLikedByUser = false
                ),
                CommunityPostEntity(
                    authorName = "Mariana Costa",
                    authorEmail = "mariana@example.com",
                    authorAvatarColorHex = "#E91E63",
                    content = "O gerador de roteiros por inteligência artificial é incrível! Consegui criar 5 roteiros para vídeos curtos em menos de 10 minutos. O engajamento do meu perfil bombou de ontem para hoje. 🚀🤩",
                    likesCount = 45,
                    hasLikedByUser = false
                ),
                CommunityPostEntity(
                    authorName = "Alexandre Santos",
                    authorEmail = "alexandre@example.com",
                    authorAvatarColorHex = "#2196F3",
                    content = "Dica crucial de saúde: não esqueçam de beber água pessoal! Usei o Water Tracker da área de saúde aqui e percebi que estava bebendo metade do necessário. Corpo hidratado é mente afiada!",
                    likesCount = 12,
                    hasLikedByUser = false
                )
            )
            for (p in samples) {
                postDao.insertPost(p)
            }
        }
    }

    // --- Favorites ---
    val allFavorites: Flow<List<FavoriteItemEntity>> = favoriteDao.getAllFavorites()

    fun isFavorite(id: String): Flow<Boolean> = favoriteDao.isFavorite(id)

    suspend fun addFavorite(item: FavoriteItemEntity) {
        favoriteDao.addFavorite(item)
    }

    suspend fun removeFavorite(id: String) {
        favoriteDao.removeFavorite(id)
    }

    // --- Saved Scripts ---
    val allScripts: Flow<List<SavedScriptEntity>> = scriptDao.getAllScripts()

    suspend fun saveScript(script: SavedScriptEntity) {
        scriptDao.insertScript(script)
    }

    suspend fun deleteScript(id: Int) {
        scriptDao.deleteScript(id)
    }
}
