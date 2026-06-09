package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.data.network.GeminiClient
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppTab {
    HOME, SHORTS, IA_SUITE, COMMUNITY, PROFILE
}

enum class ActiveSection {
    HOME_ROOT, IA, MONEY, SOCIAL, HEALTH, COURSES, NEWS, PROMO, ENTERTAINMENT
}

// --- Data Models for courses, news, promos, and shorts ---

data class Course(
    val id: String,
    val title: String,
    val category: String,
    val lessonsCount: Int,
    val instructor: String,
    val rating: Float,
    val duration: String,
    val description: String,
    val lessons: List<String>,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val quizCorrectAnswer: Int
)

data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val category: String,
    val minutesRead: Int,
    val source: String,
    val content: String
)

data class PromoCoupon(
    val id: String,
    val brand: String,
    val discountText: String,
    val description: String,
    val code: String,
    val link: String,
    val expiresHours: Int
)

data class ShortVideo(
    val id: String,
    val authorName: String,
    val handle: String,
    val description: String,
    val hashtags: String,
    val likesCount: Int,
    val isLiked: Boolean = false,
    val musicName: String,
    val avatarColorHex: String,
    val visualThemeIndex: Int // custom design palette reference
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = AppRepository(db)

    // --- State Drivers ---
    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _activeSection = MutableStateFlow(ActiveSection.HOME_ROOT)
    val activeSection: StateFlow<ActiveSection> = _activeSection.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // --- Database-linked States (Reactive Streams) ---
    val activeSession: StateFlow<UserSessionEntity?> = repository.activeSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val communityPosts: StateFlow<List<CommunityPostEntity>> = repository.allPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<String>> = repository.allFavorites
        .map { list -> list.map { it.uniqueId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val allFavorites: StateFlow<List<FavoriteItemEntity>> = repository.allFavorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedScripts: StateFlow<List<SavedScriptEntity>> = repository.allScripts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Client-side Interactivity States ---
    
    // Auth Status message
    var authError = mutableStateOf<String?>(null)
    
    // Water Tracker
    var waterGlasses = mutableStateOf(0) // target is 10 (2.5L)
    
    // BMI state
    var heightInput = mutableStateOf("")
    var weightInput = mutableStateOf("")
    var bmiResultValue = mutableStateOf<Float?>(null)
    var bmiCategoryValue = mutableStateOf<String?>(null)

    // Money calculator
    var estimatedHours = mutableStateOf("")
    var selectedMethodIndex = mutableStateOf(0)
    var calculatedEarning = mutableStateOf<Double?>(null)

    // Enrolled Courses
    var enrolledCourseIds = mutableStateListOf<String>()
    var completedCourseIds = mutableStateListOf<String>()
    var activeCourseProgress = mutableStateOf<Map<String, Int>>(emptyMap()) // CourseId to lessonIndex

    // Entertainment lucky wheel state
    var isSpinning = mutableStateOf(false)
    var luckySpinMessage = mutableStateOf<String?>(null)
    var luckyCoinsCount = mutableStateOf(100) // start with 100 base coins

    // AI Generator states
    var aiTextResult = mutableStateOf("")
    var aiIsLoading = mutableStateOf(false)
    var aiGeneratorTypeSelected = mutableStateOf("instagram_post") // instagram_post, tiktok_script, business_idea
    var aiInputPrompt = mutableStateOf("")

    // Image Generator state (simulated but customized)
    var aiImageResultBytes = mutableStateOf<String?>(null) // holds simulated preview theme index
    var aiImageIsLoading = mutableStateOf(false)
    var aiImagePrompt = mutableStateOf("")

    // Notification list (mocked with reading state)
    val notifications = mutableStateListOf(
        Pair("Seja bem-vindo ao Mundo Fácil! 🎉", "Explore as áreas de Inteligência Artificial para gerar roteiros e posts do TikTok hoje mesmo."),
        Pair("Ganhe Dinheiro Online: Nova Dica", "Confira o método de afiliação e use a calculadora para estimar seus lucros de junho."),
        Pair("Plano Anual em Promoção! 🔥", "Assine o Mundo Fácil Premium com 50% de desconto e tenha recursos de IA ilimitados.")
    )

    // Interactive Shorts Database (local change)
    val shortsList = mutableStateListOf<ShortVideo>()

    init {
        // Seed database and short videos
        viewModelScope.launch {
            repository.seedSamplePostsIfEmpty()
        }

        // Initialize Shorts list
        shortsList.addAll(
            listOf(
                ShortVideo(
                    id = "v_1",
                    authorName = "Juliana R.",
                    handle = "@julianadigital",
                    description = "Como as ferramentas de IA facilitaram minha produção de conteúdo no TikTok! 🧠💡",
                    hashtags = "#marketingdigital #ia #afiliados #shortsvideo",
                    likesCount = 1432,
                    musicName = "Mundo Fácil Studio - Inspiração",
                    avatarColorHex = "#9C27B0",
                    visualThemeIndex = 0
                ),
                ShortVideo(
                    id = "v_2",
                    authorName = "Marcos Cruz",
                    handle = "@marcos_ganhos",
                    description = "Avaliando produtos online! Essa é uma das melhores maneiras de fazer renda extra do conforto de casa 📈💸",
                    hashtags = "#dinheiroonline #remoto #homeoffice #vendas",
                    likesCount = 892,
                    musicName = "Marcos Cruz - Sucesso",
                    avatarColorHex = "#4CAF50",
                    visualThemeIndex = 1
                ),
                ShortVideo(
                    id = "v_3",
                    authorName = "Dra. Paula",
                    handle = "@dra_paulamf",
                    description = "O poder de 10 minutos de meditação por dia. Siga esse ritmo comigo para respirar melhor!",
                    hashtags = "#saudequalidadedevida #zen #saude #meditar",
                    likesCount = 2105,
                    isLiked = true,
                    musicName = "Frequência de Cura 432Hz",
                    avatarColorHex = "#00BCD4",
                    visualThemeIndex = 2
                ),
                ShortVideo(
                    id = "v_4",
                    authorName = "Tech Bro",
                    handle = "@curiosidades_tech",
                    description = "Descobri o melhor super-app do mercado! Tem ferramentas inteligentes para praticamente TUDO. 👀🛡️",
                    hashtags = "#aplicativo #tecnologia #dicasuteis #mundofacil",
                    likesCount = 654,
                    musicName = "Som Original Curiosidades",
                    avatarColorHex = "#FF9800",
                    visualThemeIndex = 3
                )
            )
        )
    }

    // --- Tab Controllers ---
    fun setTab(tab: AppTab) {
        _currentTab.value = tab
        // Reset section when changing tab to keep flows clean
        _activeSection.value = ActiveSection.HOME_ROOT
    }

    fun setSection(section: ActiveSection) {
        _activeSection.value = section
        _searchQuery.value = "" // clear query on switch
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Authentication Flow ---
    fun login(name: String, email: String, provider: String) {
        viewModelScope.launch {
            try {
                // Generate color dynamically based on user letters
                val colors = listOf("#F44336", "#E91E63", "#9C27B0", "#673AB7", "#3F51B5", "#2196F3", "#009688", "#4CAF50", "#FF9800")
                val charIndex = if (name.isNotEmpty()) name[0].code % colors.size else 0
                val selectedColor = colors[charIndex]

                repository.loginUser(name, email, provider, selectedColor)
                authError.value = null
            } catch (e: Exception) {
                authError.value = "Falha ao realizar login: ${e.localizedMessage}"
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logoutUser()
            // Reset local training/enrolled properties
            enrolledCourseIds.clear()
            completedCourseIds.clear()
            activeCourseProgress.value = emptyMap()
            waterGlasses.value = 0
        }
    }

    // --- Subscription Billing Gateway Mock ---
    fun processPremiumPurchase(planName: String, price: String) {
        viewModelScope.launch {
            // Emulate backend receipt check & Google Play integration payload
            repository.updateSubscription(isPremium = true, plan = planName)
        }
    }

    fun cancelPremium() {
        viewModelScope.launch {
            repository.updateSubscription(isPremium = false, plan = "None")
        }
    }

    // --- Community Posts Actions ---
    fun createCommunityPost(content: String) {
        val session = activeSession.value ?: return
        if (content.trim().isEmpty()) return

        viewModelScope.launch {
            val newPost = CommunityPostEntity(
                authorName = session.name,
                authorEmail = session.email,
                authorAvatarColorHex = session.avatarColorHex,
                content = content,
                likesCount = 0,
                hasLikedByUser = false
            )
            repository.publishPost(newPost)
        }
    }

    fun toggleLikeCommunityPost(post: CommunityPostEntity) {
        viewModelScope.launch {
            val updated = post.copy(
                hasLikedByUser = !post.hasLikedByUser,
                likesCount = if (post.hasLikedByUser) post.likesCount - 1 else post.likesCount + 1
            )
            repository.updatePost(updated)
        }
    }

    fun deleteCommunityPost(post: CommunityPostEntity) {
        viewModelScope.launch {
            repository.deletePost(post.id)
        }
    }

    // --- Favorites Logic ---
    fun toggleFavorite(uniqueId: String, type: String, title: String, description: String, extraData: String = "") {
        viewModelScope.launch {
            val isFav = favoriteIds.value.contains(uniqueId)
            if (isFav) {
                repository.removeFavorite(uniqueId)
            } else {
                repository.addFavorite(
                    FavoriteItemEntity(
                        uniqueId = uniqueId,
                        type = type,
                        title = title,
                        description = description,
                        extraData = extraData
                    )
                )
            }
        }
    }

    // --- Short Videos Interactions ---
    fun toggleLikeShortVideo(video: ShortVideo) {
        val index = shortsList.indexOfFirst { it.id == video.id }
        if (index != -1) {
            val updated = video.copy(
                isLiked = !video.isLiked,
                likesCount = if (video.isLiked) video.likesCount - 1 else video.likesCount + 1
            )
            shortsList[index] = updated
        }
    }

    // --- Sub-sections Modules Methods ---

    // 1. Water Tracker
    fun addWaterGlass() {
        if (waterGlasses.value < 12) {
            waterGlasses.value += 1
        }
    }

    fun resetWaterGlasses() {
        waterGlasses.value = 0
    }

    // 2. BMI Calculation
    fun calculateBMI() {
        val h = heightInput.value.toFloatOrNull() ?: 0f
        val w = weightInput.value.toFloatOrNull() ?: 0f

        if (h > 0.5f && w > 5f) {
            // Convert to meters if input in cm
            val heightInMeters = if (h > 3f) h / 100f else h
            val bmi = w / (heightInMeters * heightInMeters)
            bmiResultValue.value = bmi

            bmiCategoryValue.value = when {
                bmi < 18.5f -> "Abaixo do peso (Aumente o consumo de nutrientes saudáveis)"
                bmi < 24.9f -> "Peso ideal 🌟 (Parabéns, continue mantendo sua rotina saudável!)"
                bmi < 29.9f -> "Sobrepeso (Atividades físicas regulares podem ajudar)"
                else -> "Obesidade (Recomendamos consultar um profissional de saúde)"
            }
        } else {
            bmiResultValue.value = null
            bmiCategoryValue.value = "Por favor, insira valores válidos!"
        }
    }

    // 3. Earnings Estimator
    fun calculateEarnings() {
        val hours = estimatedHours.value.toDoubleOrNull() ?: 0.0
        val rates = listOf(15.0, 35.0, 50.0) // Rates corresponding to Methods: Affiliates, TikTok, Digital services R$/hour
        val multiplier = rates.getOrElse(selectedMethodIndex.value) { 15.0 }
        
        if (hours > 0) {
            calculatedEarning.value = hours * multiplier * 30.0 // monthly calculation
        } else {
            calculatedEarning.value = null
        }
    }

    // 4. Lucky wheel mini-game
    fun spinLuckyWheel() {
        if (isSpinning.value) return
        isSpinning.value = true
        luckySpinMessage.value = null

        viewModelScope.launch {
            kotlinx.coroutines.delay(1000) // simulated rotation delay
            val outcomes = listOf(
                Pair("Ganhou 50 Moedas digitais! 🪙", 50),
                Pair("Desconto de 10% no Plano Premium! 🎟️", 0),
                Pair("Frase do dia: 'Inovação altera vidas' ✨", 0),
                Pair("Dica rápida: Roteiros curtos engajam mais à noite! 🌙", 0),
                Pair("Ganhou 150 Moedas digitais! 💎", 150),
                Pair("Cupom Bônus: 1 Mês Grátis Mensal! 🎁", 0)
            )
            val index = (outcomes.indices).random()
            val outcome = outcomes[index]
            
            luckyCoinsCount.value += outcome.second
            luckySpinMessage.value = outcome.first
            isSpinning.value = false
        }
    }

    // --- AI Generator using real Gemini API connection ---
    fun triggerTextGeneration(userPrompt: String) {
        if (userPrompt.trim().isEmpty()) return
        aiIsLoading.value = true
        aiTextResult.value = ""

        viewModelScope.launch {
            val systemGuide = when (aiGeneratorTypeSelected.value) {
                "instagram_post" -> "Você é o Mundo Fácil IA. Crie posts incríveis para redes sociais em Português do Brasil de forma chamativa, usando emojis e hashtags engajantes."
                "tiktok_script" -> "Você é o Mundo Fácil IA. Escreva roteiros virais completos em Português para vídeos curtos do TikTok, divididos em [CENA], [FALA] e [AÇÃO], com um gancho forte nos primeiros 3 segundos."
                "business_idea" -> "Você é o Mundo Fácil IA. Forneça ideias detalhadas e inovadoras de negócios digitais para ganhar dinheiro online com baixo investimento inicial."
                else -> "Você é o Mundo Fácil IA."
            }

            val text = GeminiClient.generateText(prompt = userPrompt, systemInstruction = systemGuide)
            aiTextResult.value = text
            aiIsLoading.value = false
        }
    }

    fun saveCurrentGeneratedScript() {
        if (aiTextResult.value.isEmpty()) return
        val title = when (aiGeneratorTypeSelected.value) {
            "instagram_post" -> "Post: " + aiInputPrompt.value.take(20) + "..."
            "tiktok_script" -> "Roteiro: " + aiInputPrompt.value.take(20) + "..."
            "business_idea" -> "Idéia: " + aiInputPrompt.value.take(20) + "..."
            else -> "Criação IA: " + aiInputPrompt.value.take(20)
        }

        viewModelScope.launch {
            val entity = SavedScriptEntity(
                type = aiGeneratorTypeSelected.value,
                prompt = aiInputPrompt.value,
                title = title,
                content = aiTextResult.value
            )
            repository.saveScript(entity)
            // Add favorite automatically so user sees it in bookmarks as well
            toggleFavorite(
                uniqueId = "script_${System.currentTimeMillis()}",
                type = "ai_script",
                title = title,
                description = aiTextResult.value.take(120) + "..."
            )
        }
    }

    fun deleteSavedScript(script: SavedScriptEntity) {
        viewModelScope.launch {
            repository.deleteScript(script.id)
        }
    }

    // Simulated high fidelity AI Image Generator
    fun triggerImageGeneration(userPrompt: String) {
        if (userPrompt.trim().isEmpty()) return
        aiImageIsLoading.value = true
        aiImageResultBytes.value = null

        viewModelScope.launch {
            // Emulate connection to Veo & Gemini Image generation pipelines
            kotlinx.coroutines.delay(2000)
            
            // Return one of the available design palettes (0 to 3) as simulated results
            aiImageResultBytes.value = (0..3).random().toString()
            aiImageIsLoading.value = false
        }
    }

    // Course Enrollment
    fun enrollInCourse(courseId: String) {
        if (!enrolledCourseIds.contains(courseId)) {
            enrolledCourseIds.add(courseId)
            val updatedProgress = activeCourseProgress.value.toMutableMap()
            updatedProgress[courseId] = 0
            activeCourseProgress.value = updatedProgress
        }
    }

    fun advanceCourseLesson(courseId: String, maxLessons: Int) {
        val current = activeCourseProgress.value[courseId] ?: 0
        val updatedProgress = activeCourseProgress.value.toMutableMap()
        if (current + 1 < maxLessons) {
            updatedProgress[courseId] = current + 1
            activeCourseProgress.value = updatedProgress
        } else {
            // Completed!
            if (!completedCourseIds.contains(courseId)) {
                completedCourseIds.add(courseId)
            }
        }
    }

    // Static collections accessors (filtered by search query for global search bar support)
    fun getFilteredCourses(): List<Course> {
        val query = searchQuery.value.lowercase()
        return staticCourses.filter { course ->
            course.title.lowercase().contains(query) || course.category.lowercase().contains(query) || course.description.lowercase().contains(query)
        }
    }

    fun getFilteredNews(): List<NewsArticle> {
        val query = searchQuery.value.lowercase()
        return staticNews.filter { article ->
            article.title.lowercase().contains(query) || article.summary.lowercase().contains(query) || article.content.lowercase().contains(query)
        }
    }

    fun getFilteredPromos(): List<PromoCoupon> {
        val query = searchQuery.value.lowercase()
        return staticPromos.filter { promo ->
            promo.brand.lowercase().contains(query) || promo.description.lowercase().contains(query) || promo.discountText.lowercase().contains(query)
        }
    }
}

// --- STATIC COLLECTIONS DECLARATIONS (PT-BR Rich Content) ---

val staticCourses = listOf(
    Course(
        id = "course_1",
        title = "Dominando o Algoritmo do TikTok",
        category = "Redes Sociais",
        lessonsCount = 4,
        instructor = "Gabi Rezende",
        rating = 4.9f,
        duration = "3h 40min",
        description = "Aprenda as dinâmicas secretas do 'For You' page, ganchos visuais e como viralizar consistentemente seus vídeos curtos em menos de um mês.",
        lessons = listOf(
            "Introdução ao Funil de Retenção de Vídeos Curtos",
            "Estruturando os 3 Ganchos de Entrada mais Fortes",
            "Músicas em Tendência e Tempo de Edição Perfeito",
            "Como ler as Metricas do TikTok Pro para crescer de graça"
        ),
        quizQuestion = "Qual é o fator principal avaliado pelo algoritmo para viralizar um vídeo curto?",
        quizOptions = listOf("O número de hashtags utilizadas", "A taxa de retenção/completude do vídeo", "O horário exato da publicação"),
        quizCorrectAnswer = 1
    ),
    Course(
        id = "course_2",
        title = "Ganhos Automáticos como Afiliado",
        category = "Ganhar Dinheiro",
        lessonsCount = 3,
        instructor = "Thiago G.",
        rating = 4.8f,
        duration = "2h 15min",
        description = "Passo a passo definitivo para encontrar produtos quentes nas plataformas de infoprodutos e vendê-los de forma orgânica pelo Instagram e WhatsApp.",
        lessons = listOf(
            "Escolhendo Produtos com Alta Conversão",
            "Criando Copys de Venda Irrecusáveis",
            "Roteiro de Atendimento no WhatsApp 1 a 1"
        ),
        quizQuestion = "Qual elemento é fundamental em uma boa Copy de vendas como afiliado?",
        quizOptions = listOf("Preço elevado para gerar status", "Foco total na dor/desejo do cliente em vez do produto", "Usar termos excessivamente formais"),
        quizCorrectAnswer = 1
    ),
    Course(
        id = "course_3",
        title = "Introdução aos Prompts de Inteligência Artificial",
        category = "IA Suite",
        lessonsCount = 3,
        instructor = "IA Mundo Fácil",
        rating = 4.7f,
        duration = "1h 50min",
        description = "Torne-se altamente produtivo aprendendo técnicas avançadas de engenharia de prompt para criar conteúdos, textos e materiais de design com inteligência artificial.",
        lessons = listOf(
            "A anatomia de um prompt perfeito",
            "Evitando Alucinações da IA com Regras de Contexto",
            "Engenharia reversa de textos populares"
        ),
        quizQuestion = "Qual informação NÃO ajuda a IA a gerar uma imagem ou texto melhor?",
        quizOptions = listOf("Definir o papel/profissão a ser simulado", "Deixar o prompt o mais vago e aberto possível", "Inserir restrições explícitas de escopo"),
        quizCorrectAnswer = 1
    )
)

val staticNews = listOf(
    NewsArticle(
        id = "news_1",
        title = "Faturamento no Mercado Digital atinge patamar histórico no Brasil",
        summary = "Estudos revelam que trabalhadores que usam ferramentas de IA na produção de conteúdo faturam até 3x mais que profissionais tradicionais.",
        category = "Negócios",
        minutesRead = 4,
        source = "Economia Hoje",
        content = "O comércio eletrônico e a venda de mercadorias online cresceram consideravelmente no Brasil ao longo dos últimos meses. Uma pesquisa recente aponta que microempreendedores digitais que automatizam parte do seu processo com escrita por inteligência artificial (IA) têm registrado faturamentos records. 'Criar roteiros para canais de corte e contas no TikTok que antes demoravam dias agora leva minutos', explica um analista financeiro."
    ),
    NewsArticle(
        id = "news_2",
        title = "Benefícios da Hidratação Diária para a Concentração",
        summary = "Neurocientistas constatam que manter o corpo hidratado correta e consistentemente reduz a fadiga cerebral e potencializa sua atenção.",
        category = "Saúde",
        minutesRead = 3,
        source = "Portal Viva Bem",
        content = "Beber água pode parecer um conselho básico, mas a ciência prova que a falta dela pode ser a vilã de baixas performances de produtividade. Estudos neurológicos identificaram que uma queda de apenas 2% na hidratação total do corpo resulta em perda temporária de memória recente e problemas severos de foco. Especialistas recomendam beber em média de 2,5 a 3 litros de água, divididos uniformemente ao longo do dia."
    ),
    NewsArticle(
        id = "news_3",
        title = "Nova geração do Gemini promete redefinir assistência mobile",
        summary = "Modelos inteligentes de IA tornam-se capazes de encadear tarefas complexas, poupando horas de rotina aos usuários de aplicativos.",
        category = "Tecnologia",
        minutesRead = 5,
        source = "TecMundo",
        content = "Os novos recursos anunciados para os ecossistemas do Gemini de inteligência artificial abrem espaço para um gerenciamento ativo de tarefas no celular sem precedentes. No aplicativo Mundo Fácil, por exemplo, a integração de IA permite de imediato criar roteiros virais e organizar planos de negócios com poucos toques, demonstrando como a inteligência computacional deixou de ser teórica para tornar-se uma assistente prática e diária."
    )
)

val staticPromos = listOf(
    PromoCoupon(
        id = "promo_1",
        brand = "HostGate",
        discountText = "60% de Desconto",
        description = "Hospedagem de Sites + Domínio Grátis para começar seu negócio ou blog online com o pé direito.",
        code = "MUNDOFACIL60",
        link = "https://www.hostgate.com",
        expiresHours = 24
    ),
    PromoCoupon(
        id = "promo_2",
        brand = "Canva Pro",
        discountText = "30 Dias de Teste Grátis",
        description = "Libere todas as ferramentas de design premium para elevar o nível criativo dos seus vídeos do TikTok.",
        code = "MUNDOFACILCANVA",
        link = "https://www.canva.com",
        expiresHours = 48
    ),
    PromoCoupon(
        id = "promo_3",
        brand = "Mundo Fácil IA Unlimited",
        discountText = "50% OFF vitalício",
        description = "Tenha acesso perpétuo e sem cotas ao gerador inteligente de imagens e robôs de escrita avançados do Mundo Fácil.",
        code = "SUPERSUPER50",
        link = "PremiumTab",
        expiresHours = 120
    )
)
