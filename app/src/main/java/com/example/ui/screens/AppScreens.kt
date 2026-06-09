package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.*
import kotlinx.coroutines.launch

// --- MAIN LAYOUT ENTRYPOINT ---

@Composable
fun MainAppContainer(viewModel: MainViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val activeSection by viewModel.activeSection.collectAsStateWithLifecycle()
    val session by viewModel.activeSession.collectAsStateWithLifecycle()
    
    // Dialog state for notifications panel
    var showNotifDialog by remember { mutableStateOf(false) }
    // Dialog state for subscriptions plans
    var showPremiumPlans by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            MundoBottomNavBar(
                currentTab = currentTab,
                onTabSelected = { viewModel.setTab(it) }
            )
        },
        containerColor = DarkBg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Screen router
            Crossfade(
                targetState = Pair(currentTab, activeSection),
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "ScreenNavigator"
            ) { state ->
                val tab = state.first
                val section = state.second

                if (tab == AppTab.HOME && section != ActiveSection.HOME_ROOT) {
                    // Display detail module
                    SectionDetailModule(
                        section = section,
                        viewModel = viewModel,
                        onBack = { viewModel.setSection(ActiveSection.HOME_ROOT) },
                        onOpenPremium = { showPremiumPlans = true }
                    )
                } else {
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            viewModel = viewModel,
                            onSectionSelected = { viewModel.setSection(it) },
                            onOpenNotifications = { showNotifDialog = true },
                            onOpenPremium = { showPremiumPlans = true }
                        )
                        AppTab.SHORTS -> ShortsScreen(viewModel = viewModel)
                        AppTab.IA_SUITE -> AISuiteScreen(viewModel = viewModel)
                        AppTab.COMMUNITY -> CommunityScreen(viewModel = viewModel)
                        AppTab.PROFILE -> ProfileScreen(
                            viewModel = viewModel,
                            onOpenPremium = { showPremiumPlans = true }
                        )
                    }
                }
            }

            // Global modal dialogs
            if (showNotifDialog) {
                NotificationsDialog(
                    notifications = viewModel.notifications,
                    onDismiss = { showNotifDialog = false }
                )
            }

            if (showPremiumPlans) {
                PremiumSubscriptionSheet(
                    viewModel = viewModel,
                    session = session,
                    onDismiss = { showPremiumPlans = false }
                )
            }
        }
    }
}

// --- BOTTOM APP NAVIGATION ---

@Composable
fun MundoBottomNavBar(
    currentTab: AppTab,
    onTabSelected: (AppTab) -> Unit
) {
    NavigationBar(
        containerColor = CardSlate,
        tonalElevation = 8.dp,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        val items = listOf(
            Triple(AppTab.HOME, "Início", Icons.Filled.Home),
            Triple(AppTab.SHORTS, "Vídeos", Icons.Filled.PlayArrow),
            Triple(AppTab.IA_SUITE, "Portal IA", Icons.Filled.Star),
            Triple(AppTab.COMMUNITY, "Comunidade", Icons.Filled.Person),
            Triple(AppTab.PROFILE, "Perfil", Icons.Filled.Person)
        )
        
        items.forEach { (tab, label, icon) ->
            val isSelected = currentTab == tab
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (isSelected) SolidPrimary else TextGray
                    )
                },
                label = {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) TextWhite else TextGray
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color(0xFF1E293B)
                ),
                modifier = Modifier.testTag("nav_btn_${tab.name.lowercase()}")
            )
        }
    }
}

// --- HOME MODULE SCREEN ---

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onSectionSelected: (ActiveSection) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPremium: () -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val session by viewModel.activeSession.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Welcoming & Header
        HomeHeader(
            userName = session?.name ?: "Visitante",
            isPremium = session?.isPremium ?: false,
            onOpenNotifications = onOpenNotifications,
            onOpenPremium = onOpenPremium
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Clean Modern Search Bar
        SearchBarWidget(
            query = searchQuery,
            onQueryChanged = { viewModel.setSearchQuery(it) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // If search inquiry is active, display dynamic search outcomes, else normal Home content
        if (searchQuery.isNotEmpty()) {
            SearchResultsContent(
                query = searchQuery,
                viewModel = viewModel,
                onSectionSelected = onSectionSelected
            )
        } else {
            // Normal Dashboard Panels
            TrendingGridWidget(onTrendSelected = { query ->
                viewModel.setSearchQuery(query)
            })

            Spacer(modifier = Modifier.height(20.dp))

            // Premium Promos Banner
            PremiumMarketingBanner(
                isPremium = session?.isPremium ?: false,
                onOpenPremium = onOpenPremium
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Section labels
            Text(
                text = "Áreas Temáticas",
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // The 8 Core Modular Cards Grid
            ThemeGridList(onSectionSelected = onSectionSelected)
        }
    }
}

@Composable
fun HomeHeader(
    userName: String,
    isPremium: Boolean,
    onOpenNotifications: () -> Unit,
    onOpenPremium: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Mundo Fácil",
                    color = TextWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (isPremium) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                brush = Brush.horizontalGradient(listOf(SolidPrimary, SolidSecondary)),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PREMIUM",
                            color = DarkBg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
            Text(
                text = "Olá, $userName! Simplifique seu dia.",
                color = TextGray,
                fontSize = 13.sp
            )
        }

        Row {
            // Premium banner trigger if not subscribed
            if (!isPremium) {
                IconButton(
                    onClick = onOpenPremium,
                    modifier = Modifier
                        .background(Color(0xFF251A3B), CircleShape)
                        .size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Upgrade plans",
                        tint = AccentPink,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .background(Color(0xFF1E293B), CircleShape)
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = "Notificação",
                    tint = SolidPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun SearchBarWidget(
    query: String,
    onQueryChanged: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChanged,
        placeholder = { Text("Pesquise por cursos, notícias ou ferramentas...", color = TextGray) },
        leadingIcon = { Icon(Icons.Filled.Search, "Pesquisa", tint = TextGray) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChanged("") }) {
                    Icon(Icons.Filled.Clear, "Limpar", tint = TextGray)
                }
            }
        },
        maxLines = 1,
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextWhite,
            unfocusedTextColor = TextWhite,
            focusedBorderColor = SolidPrimary,
            unfocusedBorderColor = CardSlate,
            focusedContainerColor = CardSlate,
            unfocusedContainerColor = CardSlate
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_search_bar")
    )
}

@Composable
fun TrendingGridWidget(onTrendSelected: (String) -> Unit) {
    val trends = listOf(
        "🔥 Monetização TikTok",
        "🧠 Hacks de IA",
        "💸 Renda Extra",
        "🧘‍♂️ Hábitos Zen",
        "🎯 Vendas Orgânicas"
    )

    Column {
        Text(
            text = "Mais Procurados",
            color = TextWhite,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(trends) { trend ->
                Box(
                    modifier = Modifier
                        .background(CardSlate, RoundedCornerShape(12.dp))
                        .clickable { onTrendSelected(trend.substring(2)) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = trend,
                        color = TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun PremiumMarketingBanner(
    isPremium: Boolean,
    onOpenPremium: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = Brush.linearGradient(
                    listOf(
                        Color(0xFF1E1B4B),
                        Color(0xFF311042),
                        Color(0xFF3B0764)
                    )
                )
            )
            .clickable { onOpenPremium() }
            .padding(16.dp)
    ) {
        Column {
            Text(
                text = "MUNDO FÁCIL PRO",
                color = SolidPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            )
            Text(
                text = if (isPremium) "Sua assinatura ativa ilimitada! 🌟" else "Ganhe Redação & Imagens por IA Sem Limites!",
                color = TextWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Text(
                text = if (isPremium) "Aproveite as ferramentas e os geradores inteligentes sem propagandas ou cotas." else "Assine agora a por apenas R$9,90/mês para desbloquear roteiros rápidos virais no TikTok.",
                color = TextGray,
                fontSize = 12.sp
            )
            
            if (!isPremium) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .background(SolidPrimary, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Conhecer Planos",
                        color = DarkBg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowForward,
                        contentDescription = "Next",
                        tint = DarkBg,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeGridList(onSectionSelected: (ActiveSection) -> Unit) {
    val items = listOf(
        Triple(ActiveSection.IA, "Inteligência Artificial", Icons.Filled.Star),
        Triple(ActiveSection.MONEY, "Ganhar Dinheiro", Icons.Filled.ShoppingCart),
        Triple(ActiveSection.SOCIAL, "Redes & TikTok", Icons.Filled.Share),
        Triple(ActiveSection.HEALTH, "Saúde & Bem-estar", Icons.Filled.Favorite),
        Triple(ActiveSection.COURSES, "Cursos Online", Icons.Filled.List),
        Triple(ActiveSection.NEWS, "Notícias Rápidas", Icons.Filled.List),
        Triple(ActiveSection.PROMO, "Cupons Promo", Icons.Filled.Star),
        Triple(ActiveSection.ENTERTAINMENT, "Entretenimento", Icons.Filled.Refresh)
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val rows = items.chunked(2)
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { (section, title, icon) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CardSlate)
                            .clickable { onSectionSelected(section) }
                            .padding(16.dp)
                            .testTag("section_card_${section.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        brush = Brush.radialGradient(
                                            listOf(
                                                Color(0xFF334155),
                                                Color(0xFF0F172A)
                                            )
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = when (section) {
                                        ActiveSection.IA -> SolidPrimary
                                        ActiveSection.MONEY -> SuccessGreen
                                        ActiveSection.SOCIAL -> AccentPink
                                        ActiveSection.HEALTH -> Color.Cyan
                                        ActiveSection.COURSES -> SolidSecondary
                                        ActiveSection.NEWS -> TextGray
                                        ActiveSection.PROMO -> Color.Red
                                        else -> Color.Yellow
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = title,
                                color = TextWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- SEARCH RESULTS SUB-VIEW ---

@Composable
fun SearchResultsContent(
    query: String,
    viewModel: MainViewModel,
    onSectionSelected: (ActiveSection) -> Unit
) {
    val courses = viewModel.getFilteredCourses()
    val news = viewModel.getFilteredNews()
    val promos = viewModel.getFilteredPromos()

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Resultados para '$query'",
                color = SolidPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${courses.size + news.size + promos.size} encontrados",
                color = TextGray,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (courses.isEmpty() && news.isEmpty() && promos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.Search,
                        "Nenhum resultado",
                        tint = TextGray,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Nenhum conteúdo localizado.",
                        color = TextWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Tente termos mais simples, como 'TikTok' ou 'IA'.",
                        color = TextGray,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.heightIn(max = 500.dp)
            ) {
                if (courses.isNotEmpty()) {
                    item {
                        Text("Cursos", color = SolidSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    items(courses) { course ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardSlate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSectionSelected(ActiveSection.COURSES) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.List, "Curso", tint = SolidSecondary, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(course.title, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Instrutor: " + course.instructor, color = TextGray, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                if (news.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Notícias", color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    items(news) { paper ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardSlate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSectionSelected(ActiveSection.NEWS) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.List, "News", tint = TextWhite, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(paper.title, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(paper.summary, color = TextGray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                if (promos.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Promoções", color = Color.Red, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    items(promos) { coupon ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardSlate),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSectionSelected(ActiveSection.PROMO) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Star, "Promo", tint = Color.Red, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(coupon.brand + " - " + coupon.discountText, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(coupon.description, color = TextGray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SUB-SECTIONS DETAIL SCREENS ROUTER ---

@Composable
fun SectionDetailModule(
    section: ActiveSection,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenPremium: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Module Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .background(CardSlate, CircleShape)
                    .size(36.dp)
            ) {
                Icon(Icons.Filled.ArrowBack, "Voltar", tint = TextWhite, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            val titleText = when (section) {
                ActiveSection.IA -> "Portal Inteligência Artificial"
                ActiveSection.MONEY -> "Ganhar Dinheiro Registrado"
                ActiveSection.SOCIAL -> "Segredos do TikTok & Redes"
                ActiveSection.HEALTH -> "Espaço Saúde & Bem-estar"
                ActiveSection.COURSES -> "Cursos Rápidos Qualificados"
                ActiveSection.NEWS -> "Notícias Rápidas Globais"
                ActiveSection.PROMO -> "Cupons de Desconto & Ofertas"
                ActiveSection.ENTERTAINMENT -> "Divertimento & Mini-Jogos"
                else -> ""
            }
            Text(
                text = titleText,
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Modular Content View implementation
        when (section) {
            ActiveSection.IA -> IASectionContent(viewModel = viewModel, onOpenPremium = onOpenPremium)
            ActiveSection.MONEY -> MoneySectionContent(viewModel = viewModel)
            ActiveSection.SOCIAL -> SocialSectionContent(viewModel = viewModel)
            ActiveSection.HEALTH -> HealthSectionContent(viewModel = viewModel)
            ActiveSection.COURSES -> CoursesSectionContent(viewModel = viewModel)
            ActiveSection.NEWS -> NewsSectionContent(viewModel = viewModel)
            ActiveSection.PROMO -> PromoSectionContent(viewModel = viewModel)
            ActiveSection.ENTERTAINMENT -> EntertainmentSectionContent(viewModel = viewModel)
            else -> {}
        }
    }
}

// --- MODULE CONTENT: IA SECTION ---

@Composable
fun IASectionContent(viewModel: MainViewModel, onOpenPremium: () -> Unit) {
    var tabSelected by remember { mutableStateOf("text") } // text, image, history
    val savedScripts by viewModel.savedScripts.collectAsStateWithLifecycle()
    val session by viewModel.activeSession.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        // Internal Tabs Selector
        TabRow(
            selectedTabIndex = if (tabSelected == "text") 0 else if (tabSelected == "image") 1 else 2,
            containerColor = CardSlate,
            contentColor = SolidPrimary
        ) {
            Tab(selected = tabSelected == "text", onClick = { tabSelected = "text" }) {
                Text("Redação IA", color = TextWhite, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
            }
            Tab(selected = tabSelected == "image", onClick = { tabSelected = "image" }) {
                Text("Gerador Arte", color = TextWhite, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
            }
            Tab(selected = tabSelected == "history", onClick = { tabSelected = "history" }) {
                Text("Meus Roteiros", color = TextWhite, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (tabSelected) {
            "text" -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text(
                            "Gerador Cósmico de Textos & Scripts",
                            color = SolidPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            "Nossa inteligência artificial cria copys e roteiros para suas redes sociais instantaneamente.",
                            color = TextGray,
                            fontSize = 12.sp
                        )
                    }

                    item {
                        // Options Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val formats = listOf(
                                "instagram_post" to "Instagram 📸",
                                "tiktok_script" to "Roteiro TikTok 🎬",
                                "business_idea" to "Ideia Negócio 💰"
                            )

                            formats.forEach { (type, label) ->
                                val isChosen = viewModel.aiGeneratorTypeSelected.value == type
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(
                                            width = 1.dp,
                                            color = if (isChosen) SolidPrimary else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .background(CardSlate, RoundedCornerShape(12.dp))
                                        .clickable { viewModel.aiGeneratorTypeSelected.value = type }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        color = if (isChosen) SolidPrimary else TextWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = viewModel.aiInputPrompt.value,
                            onValueChange = { viewModel.aiInputPrompt.value = it },
                            placeholder = { Text("Descreva o que preencher (Ex: 'Dicas de emagrecimento rápido' ou 'Ideia de brechó online')", color = TextGray, fontSize = 12.sp) },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = SolidPrimary,
                                unfocusedBorderColor = CardSlate,
                                focusedContainerColor = CardSlate,
                                unfocusedContainerColor = CardSlate
                            )
                        )
                    }

                    item {
                        Button(
                            onClick = { 
                                if (session?.isPremium == false && savedScripts.size >= 2) {
                                    onOpenPremium()
                                } else {
                                    viewModel.triggerTextGeneration(viewModel.aiInputPrompt.value)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolidPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_ia_btn")
                        ) {
                            if (viewModel.aiIsLoading.value) {
                                CircularProgressIndicator(color = DarkBg, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Filled.Star, "Gerar", tint = DarkBg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (session?.isPremium == false && savedScripts.size >= 2) "Opções Esgotadas (Assine Premium)" else "Criar conteúdo com IA",
                                    color = DarkBg,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    if (viewModel.aiTextResult.value.isNotEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CardSlate, RoundedCornerShape(12.dp))
                                    .padding(16.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Resultado Gerado 🚀", color = SolidPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        IconButton(onClick = { viewModel.saveCurrentGeneratedScript() }) {
                                            Icon(Icons.Filled.Share, "Save Script", tint = SolidSecondary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        viewModel.aiTextResult.value,
                                        color = TextWhite,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "image" -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text(
                            "Gerador de Imagens por IA",
                            color = SolidSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            "Digite uma descrição e nossa rede neural gerará artes e ilustrações premium em alta resolução.",
                            color = TextGray,
                            fontSize = 12.sp
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = viewModel.aiImagePrompt.value,
                            onValueChange = { viewModel.aiImagePrompt.value = it },
                            placeholder = { Text("Ex: 'Um robô cibernético tomando café no pôr do sol em Marte, estilo cyberpunk'", color = TextGray, fontSize = 12.sp) },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = SolidSecondary,
                                unfocusedBorderColor = CardSlate,
                                focusedContainerColor = CardSlate,
                                unfocusedContainerColor = CardSlate
                            )
                        )
                    }

                    item {
                        Button(
                            onClick = { 
                                if (session?.isPremium == false) {
                                    onOpenPremium()
                                } else {
                                    viewModel.triggerImageGeneration(viewModel.aiImagePrompt.value)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolidSecondary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (viewModel.aiImageIsLoading.value) {
                                CircularProgressIndicator(color = DarkBg, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Filled.Star, "Build", tint = DarkBg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (session?.isPremium == false) "Recurso Exclusivo Premium ⭐" else "Gerar Imagem de Redes",
                                    color = DarkBg,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    if (viewModel.aiImageResultBytes.value != null) {
                        item {
                            // Beautiful graphic generator output card
                            val seedIndex = viewModel.aiImageResultBytes.value!!.toIntOrNull() ?: 0
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .drawBehind {
                                        val palette = listOf(
                                            Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF6366F1))),
                                            Brush.linearGradient(listOf(Color(0xFF2E1065), Color(0xFF3F6212))),
                                            Brush.radialGradient(listOf(Color(0xFFE11D48), Color(0xFF4C0519))),
                                            Brush.sweepGradient(listOf(Color(0xFF1E293B), Color(0xFF0D9488)))
                                        )
                                        drawRect(brush = palette.getOrElse(seedIndex) { palette[0] })
                                        
                                        // Draw beautiful artistic overlay circles
                                        drawCircle(
                                            color = Color.White.copy(alpha = 0.15f),
                                            radius = size.minDimension / 3,
                                            center = Offset(size.width / 2, size.height / 2)
                                        )
                                        drawCircle(
                                            color = SolidPrimary.copy(alpha = 0.1f),
                                            radius = size.minDimension / 4,
                                            center = Offset(size.width * 0.35f, size.height * 0.45f)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                ) {
                                    Icon(Icons.Filled.Star, "IA generated", tint = SolidPrimary, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "[ARTE INTELIGENTE MUNDO FÁCIL #$seedIndex]",
                                        color = TextWhite,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = viewModel.aiImagePrompt.value,
                                        color = TextGray,
                                        fontSize = 10.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(220.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "history" -> {
                if (savedScripts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Nenhum roteiro salvo ainda. Genere na aba 'Redação IA'!", color = TextGray, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(savedScripts) { script ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CardSlate)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(script.title, color = SolidPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        IconButton(onClick = { viewModel.deleteSavedScript(script) }) {
                                            Icon(Icons.Filled.Delete, "Deletar", tint = Color.Red, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text("Solicitação: " + script.prompt, color = TextGray, fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(script.content, color = TextWhite, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- MODULE CONTENT: MONEY SECTION ---

@Composable
fun MoneySectionContent(viewModel: MainViewModel) {
    val context = LocalContext.current
    
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF065F46), Color(0xFF047857))))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Guia do Empreendedorismo Digital 💸", color = TextWhite, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Text(
                        "Descubra as táticas mais viáveis recomendadas por especialistas para iniciar seu faturamento online e use o simulador para projetar rendas mensais.",
                        color = Color(0xFFA7F3D0),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Methods list
        item {
            Text("Estratégias Quentes para 2026", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        items(listOf(
            Triple("Afiliação Recomendada", "Ganhe divulgando infoprodutos quentes em grupos de descontos e redes orgânicas.", "R$ 15-30 / hora"),
            Triple("Vídeos Canal Dark TikTok", "Monte canais de cortes ou curiosidade usando nossa IA sem precisar aparecer.", "R$ 35-70 / hora"),
            Triple("Prestação Serviços Digitais", "Use redatores de IA para vender copys e roteiros para negócios de Instagram.", "R$ 50-100 / hora")
        )) { (name, details, reward) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, color = SuccessGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(reward, color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(details, color = TextGray, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        // Interactive Profit Calculator
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A), RoundedCornerShape(16.dp))
                    .border(1.dp, CardSlate, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Simulador Realístico Mundo Fácil", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Quantas horas diárias você pretende dedicar?", color = TextGray, fontSize = 11.sp)
                    
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = viewModel.estimatedHours.value,
                        onValueChange = { viewModel.estimatedHours.value = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = { Text("Ex: 4", color = TextGray) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = SuccessGreen,
                            unfocusedBorderColor = CardSlate
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Selecione qual método de atuação:", color = TextWhite, fontSize = 12.sp)
                    val choices = listOf("Afiliação", "Linha TikTok", "Serviços Digitais")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        choices.forEachIndexed { i, label ->
                            val isSelected = viewModel.selectedMethodIndex.value == i
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                        .background(
                                            color = if (isSelected) SuccessGreen else CardSlate,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.selectedMethodIndex.value = i }
                                        .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, color = if (isSelected) DarkBg else TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { viewModel.calculateEarnings() },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Calcular Projeção Mensal", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    if (viewModel.calculatedEarning.value != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SuccessGreen.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("PROJEÇÃO ESTIMADA: R$ %.2f / mês".format(viewModel.calculatedEarning.value), color = SuccessGreen, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                Text("Aproximadamente R$ %.2f por dia dedicado.".format(viewModel.calculatedEarning.value!! / 30f), color = TextGray, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- MODULE CONTENT: SOCIAL & TIKTOK ---

@Composable
fun SocialSectionContent(viewModel: MainViewModel) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFE11D48), Color(0xFFBE123C))))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Super Manual da Virada de Redes 🎬", color = TextWhite, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text("Confira ganchos e hashtags de alta conversão atualizados para elevar os números das contas no TikTok, Instagram Reels e YouTube Shorts.", color = Color(0xFFFECDD3), fontSize = 11.sp)
                }
            }
        }

        item {
            Text("Dicas Rápidas de Growth", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        items(listOf(
            "Regra dos 3 Segundos" to "Vídeos curtos dependem crucialmente de prender a atenção celular imediata. Comece com elementos visuais de choque ou polêmicas.",
            "Legendas Altas em Destaque" to "Cerca de 60% das pessoas assistem shorts com áudio silencioso. Use sempre legendas coloridas automáticas com fontes grossas.",
            "Hashtags de Ampla Escala" to "Em vez de colocar 20 tags genéricas, use apenas de 3 a 5 tags específicas em relação ao seu micro-nicho."
        )) { (title, content) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(title, color = AccentPink, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(content, color = TextWhite, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.setTab(AppTab.SHORTS) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPink),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PlayArrow, "Vídeos", tint = TextWhite)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Visitar Área de Vídeos Curtos", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

// --- MODULE CONTENT: HEALTH & ZEN SECTION ---

@Composable
fun HealthSectionContent(viewModel: MainViewModel) {
    val coroutineScope = rememberCoroutineScope()
    var isZenBreathing by remember { mutableStateOf(false) }
    
    // Scale motion for yoga/breath pulse
    val scaleAnim = remember { Animatable(1f) }
    
    LaunchedEffect(isZenBreathing) {
        if (isZenBreathing) {
            while (isZenBreathing) {
                scaleAnim.animateTo(1.4f, animationSpec = tween(4000, easing = LinearEasing))
                scaleAnim.animateTo(1.0f, animationSpec = tween(4000, easing = LinearEasing))
            }
        } else {
            scaleAnim.snapTo(1.0f)
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF0F766E), Color(0xFF0D9488))))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Favorite, "Fit", tint = Color.Cyan, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("Espaço de Micro-Hábitos Saudáveis 🧘‍♂️", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Simples trackers e práticas de bem-estar para apoiar o autocontrole diário sem estresse.", color = Color(0xFFCCFBF1), fontSize = 12.sp)
                    }
                }
            }
        }

        // 1. Interactive Water Tracker
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Water Tracker (Alvo: 10 Copos - 2.5L)", color = Color.Cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Simple Linear Bar
                    val percentage = viewModel.waterGlasses.value / 10f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .background(Color(0xFF1E293B), CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(percentage.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(Color.Cyan, CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Consumido: " + viewModel.waterGlasses.value + "/10", color = TextWhite, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { viewModel.addWaterGlass() },
                                modifier = Modifier
                                    .background(Color.Cyan, CircleShape)
                                    .size(28.dp)
                            ) {
                                Icon(Icons.Filled.Add, "+", tint = DarkBg, modifier = Modifier.size(14.dp))
                            }
                            IconButton(
                                onClick = { viewModel.resetWaterGlasses() },
                                modifier = Modifier
                                    .background(CardSlate, CircleShape)
                                    .border(1.dp, TextGray, CircleShape)
                                    .size(28.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, "Reset", tint = TextWhite, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }
        }

        // 2. Interactive BMI Calculator
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Cálculo de IMC Clínico", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = viewModel.heightInput.value,
                            onValueChange = { viewModel.heightInput.value = it },
                            placeholder = { Text("Altura (Ex: 1.75)", color = TextGray) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = Color.Cyan
                            )
                        )
                        OutlinedTextField(
                            value = viewModel.weightInput.value,
                            onValueChange = { viewModel.weightInput.value = it },
                            placeholder = { Text("Peso (Ex: 72)", color = TextGray) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = Color.Cyan
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { viewModel.calculateBMI() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Cyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Calcular Meu IMC", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    if (viewModel.bmiResultValue.value != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Cyan.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text("IMC: %.1f".format(viewModel.bmiResultValue.value), color = Color.Cyan, fontWeight = FontWeight.Black, fontSize = 14.sp)
                                Text(viewModel.bmiCategoryValue.value ?: "", color = TextWhite, fontSize = 10.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }

        // 3. Relax Breath guide
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Ciclo Respiratório Zen (Reduzir Ansiedade)", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Acompanhe o círculo para coordenar a respiração lenta.", color = TextGray, fontSize = 11.sp, textAlign = TextAlign.Center)

                    Spacer(modifier = Modifier.height(20.dp))

                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .drawBehind {
                                drawCircle(
                                    color = if (isZenBreathing) Color.Cyan.copy(alpha = 0.2f) else CardSlate,
                                    radius = (size.minDimension / 2) * scaleAnim.value
                                )
                                drawCircle(
                                    color = Color.Cyan,
                                    radius = size.minDimension / 2.5f,
                                    style = Stroke(width = 4f)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (!isZenBreathing) "Parado" else if (scaleAnim.value > 1.2f) "EXPIRA" else "INSPIRA",
                            color = TextWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { isZenBreathing = !isZenBreathing },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isZenBreathing) Color.Transparent else Color.Cyan),
                        border = if (isZenBreathing) BorderStroke(1.dp, Color.Cyan) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (isZenBreathing) "Parar Treinamento" else "Iniciar Respiração",
                            color = if (isZenBreathing) Color.Cyan else DarkBg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

// --- MODULE CONTENT: COURSES SECTION ---

@Composable
fun CoursesSectionContent(viewModel: MainViewModel) {
    val activeCourses = viewModel.getFilteredCourses()
    var selectedCourse by remember { mutableStateOf<Course?>(null) }
    
    // Quiz interactive answers
    var chosenQuizOption by remember { mutableStateOf<Int?>(null) }
    var quizResultMessage by remember { mutableStateOf<String?>(null) }

    if (selectedCourse != null) {
        val course = selectedCourse!!
        val isEnrolled = viewModel.enrolledCourseIds.contains(course.id)
        val isCompleted = viewModel.completedCourseIds.contains(course.id)
        val lessonIndex = viewModel.activeCourseProgress.value[course.id] ?: 0

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedCourse = null; quizResultMessage = null; chosenQuizOption = null }) {
                        Icon(Icons.Filled.ArrowBack, "Back Courses", tint = TextWhite)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(course.title, color = SolidSecondary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (!isEnrolled) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = CardSlate)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Aulas: " + course.lessonsCount + " • Duração: " + course.duration, color = TextGray, fontSize = 12.sp)
                            Text(course.description, color = TextWhite, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                            Button(
                                onClick = { viewModel.enrollInCourse(course.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = SolidSecondary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Matricular-se Gratuitamente", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else {
                item {
                    // Display current lesson card
                    val currentLesson = course.lessons.getOrNull(lessonIndex) ?: ""
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CardSlate, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Column {
                            Text("AULA ${lessonIndex + 1} DE ${course.lessonsCount}", color = SolidSecondary, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            Text(currentLesson, color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
                            Text(
                                "Nesta aula, os tutores do Mundo Fácil guiam você por um cenário prático. Aplique este ensinamento em suas publicações digitais para converter visualizações em engajamento proativo.",
                                color = TextGray,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.advanceCourseLesson(course.id, course.lessonsCount) },
                                colors = ButtonDefaults.buttonColors(containerColor = SolidPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (lessonIndex + 1 < course.lessonsCount) "Avançar Próxima Aula" else "Finalizar & Ir para o Quiz", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                if (isCompleted) {
                    item {
                        // Display Quiz to obtain Certificate
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF221A30), RoundedCornerShape(16.dp))
                                .border(1.dp, SolidSecondary, RoundedCornerShape(16.dp))
                                .padding(16.dp)
                        ) {
                            Column {
                                Text("PROVA DE CERTIFICAÇÃO 🎓", color = SolidSecondary, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                Text(course.quizQuestion, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))

                                course.quizOptions.forEachIndexed { i, opt ->
                                    val isPicked = chosenQuizOption == i
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .background(if (isPicked) Color(0xFF3B245E) else CardSlate, RoundedCornerShape(8.dp))
                                            .clickable { chosenQuizOption = i }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = isPicked, onClick = { chosenQuizOption = i })
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(opt, color = TextWhite, fontSize = 11.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        if (chosenQuizOption == course.quizCorrectAnswer) {
                                            quizResultMessage = "CORRETO! Você provou domínio e emitiu seu certificado."
                                        } else {
                                            quizResultMessage = "Incorreto. Revise suas aulas e tente novamente!"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SolidSecondary),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Validar Resposta", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }

                                if (quizResultMessage != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        quizResultMessage!!,
                                        color = if (chosenQuizOption == course.quizCorrectAnswer) SuccessGreen else Color.Red,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    
                                    // Generate beautiful fake Certificate image block
                                    if (chosenQuizOption == course.quizCorrectAnswer) {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        CertificateWidget(courseTitle = course.title)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(activeCourses) { course ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSlate),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedCourse = course }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFF2E1A47), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(course.category, color = SolidSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, "Rating", tint = Color.Yellow, modifier = Modifier.size(14.dp))
                                Text(course.rating.toString(), color = TextWhite, fontSize = 11.sp, modifier = Modifier.padding(start = 2.dp))
                            }
                        }
                        Text(course.title, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(vertical = 4.dp))
                        Text(course.description, color = TextGray, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Aulas: " + course.lessonsCount + " • " + course.duration, color = TextGray, fontSize = 11.sp)
                            Text("Acessar curso", color = SolidSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CertificateWidget(courseTitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, SolidPrimary, RoundedCornerShape(12.dp))
            .background(Color(0xFF0C0F15))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Star, "Seal", tint = Color.Yellow, modifier = Modifier.size(44.dp))
            Text("CERTIFICADO DE EXCELÊNCIA", color = TextWhite, fontWeight = FontWeight.Black, fontSize = 14.sp)
            Text("MUNDO FÁCIL CURSOS", color = TextGray, fontSize = 9.sp, letterSpacing = 2.sp)
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text("O presente atesta que o usuário concluiu com aproveitamento e provou total domínio de conhecimentos em:", color = TextGray, fontSize = 10.sp, textAlign = TextAlign.Center)
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(courseTitle, color = SolidPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
            
            Spacer(modifier = Modifier.height(10.dp))
            
            Text("Emitido eletronicamente em 2026 • Seguro via Chave Digital", color = TextGray, fontSize = 8.sp)
        }
    }
}

// --- MODULE CONTENT: NEWS SECTION ---

@Composable
fun NewsSectionContent(viewModel: MainViewModel) {
    val papers = viewModel.getFilteredNews()
    var readingArticle by remember { mutableStateOf<NewsArticle?>(null) }

    if (readingArticle != null) {
        val article = readingArticle!!
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { readingArticle = null }) {
                        Icon(Icons.Filled.ArrowBack, "Back", tint = TextWhite)
                    }
                    Text("Voltar ao Feed", color = TextWhite, fontSize = 12.sp)
                }
            }
            item {
                Text(article.title, color = TextWhite, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text(article.source + " • " + article.minutesRead + " min de leitura", color = TextGray, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(article.content, color = TextWhite, fontSize = 13.sp, lineHeight = 20.sp)
                
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        viewModel.toggleFavorite("news_" + article.id, "news", article.title, article.summary)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CardSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Favorite, "Fav", tint = SolidPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Favoritar Notícia", color = TextWhite, fontSize = 12.sp)
                }
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(papers) { paper ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSlate),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { readingArticle = paper }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(paper.category, color = SolidPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(paper.source, color = TextGray, fontSize = 10.sp)
                        }
                        Text(paper.title, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(vertical = 4.dp))
                        Text(paper.summary, color = TextGray, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

// --- MODULE CONTENT: PROMOTIONS SECTION ---

@Composable
fun PromoSectionContent(viewModel: MainViewModel) {
    val promptsList = viewModel.getFilteredPromos()
    val context = LocalContext.current

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(promptsList) { coupon ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(coupon.brand, color = SolidPrimary, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        Box(
                            modifier = Modifier
                                .background(Color.Red.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(coupon.discountText, color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(coupon.description, color = TextWhite, fontSize = 11.sp, modifier = Modifier.padding(vertical = 6.dp))
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkBg, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CÓDIGO: " + coupon.code, color = SuccessGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Button(
                            onClick = {
                                Toast.makeText(context, "Cupom ${coupon.code} Copiado!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CardSlate),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Copiar", color = TextWhite, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

// --- MODULE CONTENT: ENTERTAINMENT (ROULETTE WHEEL) ---

@Composable
fun EntertainmentSectionContent(viewModel: MainViewModel) {
    val coinCount = viewModel.luckyCoinsCount.value
    val isSpinning = viewModel.isSpinning.value
    val spinResult = viewModel.luckySpinMessage.value
    
    // Rotation animate transition
    var targetRotation by remember { mutableStateOf(0f) }
    val rotationAnim by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = if (isSpinning) tween(1000, easing = LinearOutSlowInEasing) else snap()
    )

    LaunchedEffect(isSpinning) {
        if (isSpinning) {
            targetRotation += 720f + (30..330).random()
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Moedas Ativas Mundo Fácil 🪙", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("$coinCount MF", color = Color.Yellow, fontWeight = FontWeight.Black, fontSize = 15.sp)
                }
            }
        }

        item {
            Text("Roleta da Sorte Diária", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("Gire a roleta para conquistar moedas adicionais, vouchers infantis ou frases intelectuais.", color = TextGray, fontSize = 11.sp)
        }

        item {
            // Wheels Canvas Custom graphic
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .drawBehind {
                        rotate(rotationAnim) {
                            // Slice color circles
                            drawArc(
                                color = Color(0xFFF43F5E),
                                startAngle = 0f,
                                sweepAngle = 90f,
                                useCenter = true
                            )
                            drawArc(
                                color = Color(0xFF3B82F6),
                                startAngle = 90f,
                                sweepAngle = 90f,
                                useCenter = true
                            )
                            drawArc(
                                color = Color(0xFF10B981),
                                startAngle = 180f,
                                sweepAngle = 90f,
                                useCenter = true
                            )
                            drawArc(
                                color = Color(0xFFF59E0B),
                                startAngle = 270f,
                                sweepAngle = 90f,
                                useCenter = true
                            )

                            // Inner circle visual borders
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.2f),
                                radius = size.minDimension / 2.5f
                            )
                        }

                        // Static center indicator
                        drawCircle(
                            color = Color.White,
                            radius = size.minDimension / 12f
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                // Little indicator pin
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(Color.Red, CircleShape)
                )
            }
        }

        item {
            Button(
                onClick = { viewModel.spinLuckyWheel() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Yellow),
                enabled = !isSpinning,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isSpinning) "Girando..." else "GIRAR ROLETA (Grátis)", color = DarkBg, fontWeight = FontWeight.Black, fontSize = 12.sp)
            }
        }

        if (spinResult != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardSlate, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(spinResult, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

// --- TAB MODULE: SHORTS (VERTICAL CARDS SWIPING FEED) ---

@Composable
fun ShortsScreen(viewModel: MainViewModel) {
    val listState = rememberLazyListState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Vertical Swiping Feed list simulation
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
        ) {
            items(viewModel.shortsList) { video ->
                Box(
                    modifier = Modifier
                        .fillParentMaxSize()
                        .background(Color.DarkGray)
                        .drawBehind {
                            // Beautiful colorful generator visual palette
                            val colorsList = listOf(
                                Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF311042))),
                                Brush.radialGradient(listOf(Color(0xFF0F172A), Color(0xFF14532D))),
                                Brush.linearGradient(listOf(Color(0xFF0C0A09), Color(0xFF1E1B4B))),
                                Brush.radialGradient(listOf(Color(0xFF4527A0), Color(0xFF00E5FF)))
                            )
                            drawRect(brush = colorsList.getOrElse(video.visualThemeIndex) { colorsList[0] })
                        }
                ) {
                    // Interface Overlays (Left/Bottom details, Right Action items)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                            .width(260.dp)
                    ) {
                        Text(video.authorName, color = TextWhite, fontWeight = FontWeight.Black, fontSize = 15.sp)
                        Text(video.handle, color = SolidPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(video.description, color = TextWhite, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
                        Text(video.hashtags, color = TextGray, fontSize = 11.sp)
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PlayArrow, "Music", tint = TextWhite, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(video.musicName, color = TextWhite, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Right column action icons (Likes, Comments, Share, Favorite)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Avatar block with color
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(video.avatarColorHex))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(video.authorName.take(1), color = TextWhite, fontWeight = FontWeight.Bold)
                        }

                        // Like visual button
                        IconButton(onClick = { viewModel.toggleLikeShortVideo(video) }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Like",
                                    tint = if (video.isLiked) AccentPink else TextWhite,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(video.likesCount.toString(), color = TextWhite, fontSize = 11.sp)
                            }
                        }

                        // Simulated share
                        val context = LocalContext.current
                        IconButton(onClick = {
                            val sendIntent: Intent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, "${video.authorName} publicou no Mundo Fácil: ${video.description}")
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Compartilhar via"))
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.Share, "Share", tint = TextWhite, modifier = Modifier.size(26.dp))
                                Text("Compartilhar", color = TextWhite, fontSize = 10.sp)
                            }
                        }

                        // Favorite flag
                        IconButton(onClick = {
                            viewModel.toggleFavorite(video.id, "short_video", video.authorName, video.description)
                        }) {
                            Icon(Icons.Filled.Star, "Fav", tint = SolidPrimary, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }
    }
}

// --- TAB MODULE: IA PORTAL WRITER SUITE (GEMINI) ----

@Composable
fun AISuiteScreen(viewModel: MainViewModel) {
    IASectionContent(viewModel = viewModel, onOpenPremium = {})
}

// --- TAB MODULE: COMMUNITY ---

@Composable
fun CommunityScreen(viewModel: MainViewModel) {
    val posts by viewModel.communityPosts.collectAsStateWithLifecycle()
    val session by viewModel.activeSession.collectAsStateWithLifecycle()
    var postDraft by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            Text("Comunidade Mundo Fácil 👥", color = TextWhite, fontWeight = FontWeight.Black, fontSize = 18.sp)
            Text("Conecte-se com outros usuários que estão economizando e faturando online.", color = TextGray, fontSize = 12.sp)
        }

        if (session != null) {
            // Interactive drafting card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSlate),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(session!!.avatarColorHex))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(session!!.name.take(1), color = TextWhite, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(session!!.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = postDraft,
                            onValueChange = { postDraft = it },
                            placeholder = { Text("Diga algo para o grupo (Dicas, dúvidas, vitórias)...", color = TextGray, fontSize = 12.sp) },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = SolidPrimary,
                                unfocusedBorderColor = DarkBg,
                                focusedContainerColor = DarkBg,
                                unfocusedContainerColor = DarkBg
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                if (postDraft.trim().isNotEmpty()) {
                                    viewModel.createCommunityPost(postDraft)
                                    postDraft = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolidPrimary),
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("community_post_btn")
                        ) {
                            Text("Publicar", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardSlate, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Faça login na aba 'Perfil' para participar da nossa Comunidade!", color = TextGray, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
        }

        // List posts
        items(posts) { post ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSlate)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(post.authorAvatarColorHex))),
                                contentAlignment = Alignment.Center
                            ) {
                                        Text(post.authorName.take(1), color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(post.authorName, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Há poucos instantes", color = TextGray, fontSize = 9.sp)
                            }
                        }
                        
                        if (session?.email == post.authorEmail) {
                            IconButton(onClick = { viewModel.deleteCommunityPost(post) }) {
                                Icon(Icons.Filled.Delete, "Delete Post", tint = Color.Red, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(post.content, color = TextWhite, fontSize = 12.sp, lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.toggleLikeCommunityPost(post) }) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "Like",
                                tint = if (post.hasLikedByUser) AccentPink else TextGray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(post.likesCount.toString(), color = TextWhite, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

// --- TAB MODULE: USER PROFILE SCREEN ---

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    onOpenPremium: () -> Unit
) {
    val session by viewModel.activeSession.collectAsStateWithLifecycle()
    val favorites by viewModel.allFavorites.collectAsStateWithLifecycle()
    
    // Form fields for Email sign in dialog/view when not logged
    var loginEmail by remember { mutableStateOf("") }
    var loginPass by remember { mutableStateOf("") }
    var loginName by remember { mutableStateOf("") }

    if (session == null) {
        // Authenticate form
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            Icon(Icons.Filled.Lock, "Lock", tint = SolidPrimary, modifier = Modifier.size(48.dp))
            Text("Acesse todo o Mundo Fácil", color = TextWhite, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text("Entre rápido para salvar favoritos, participar da comunidade e desbloquear robôs inteligentes.", color = TextGray, fontSize = 12.sp, textAlign = TextAlign.Center)

            OutlinedTextField(
                value = loginName,
                onValueChange = { loginName = it },
                placeholder = { Text("Nome Completo", color = TextGray) },
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    focusedBorderColor = SolidPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = loginEmail,
                onValueChange = { loginEmail = it },
                placeholder = { Text("Seu E-mail", color = TextGray) },
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    focusedBorderColor = SolidPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = loginPass,
                onValueChange = { loginPass = it },
                visualTransformation = PasswordVisualTransformation(),
                placeholder = { Text("Senha", color = TextGray) },
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite,
                    focusedBorderColor = SolidPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            )

            // Dynamic error
            if (viewModel.authError.value != null) {
                Text(viewModel.authError.value!!, color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    if (loginEmail.contains("@") && loginName.isNotEmpty()) {
                        viewModel.login(loginName, loginEmail, "Email")
                    } else {
                        viewModel.authError.value = "Por favor preencha nome e e-mail válidos!"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SolidPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_login")
            ) {
                Text("Entrar com E-mail", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            // Google & Facebook quick login triggers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.login("Felipe Google", "felipe@google.com", "Google") },
                    colors = ButtonDefaults.buttonColors(containerColor = CardSlate),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Símula Google", color = TextWhite, fontSize = 11.sp)
                }
                Button(
                    onClick = { viewModel.login("Carla Facebook", "carla@facebook.com", "Facebook") },
                    colors = ButtonDefaults.buttonColors(containerColor = CardSlate),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Símula Facebook", color = TextWhite, fontSize = 11.sp)
                }
            }
        }
    } else {
        val user = session!!
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(user.avatarColorHex))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(user.name.take(1), color = TextWhite, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(user.name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(user.email, color = TextGray, fontSize = 12.sp)
                        }
                    }

                    IconButton(
                        onClick = { viewModel.logout() },
                        modifier = Modifier.background(CardSlate, CircleShape)
                    ) {
                        Icon(Icons.Filled.ExitToApp, "Log out", tint = Color.Red, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Membership badge
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            brush = if (user.isPremium) {
                                Brush.horizontalGradient(listOf(SolidPrimary, SolidSecondary))
                            } else {
                                Brush.horizontalGradient(listOf(CardSlate, CardSlate))
                            }
                        )
                        .padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = if (user.isPremium) "ASSINATURA PRO ATIVA 🌟" else "ASSINATURA GRATUITA",
                            color = if (user.isPremium) DarkBg else TextWhite,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (user.isPremium) "Plano: " + user.subscriptionPlan else "Desbloqueie todos os geradores sem limites.",
                            color = if (user.isPremium) DarkBg.copy(alpha = 0.8f) else TextGray,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!user.isPremium) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onOpenPremium,
                                colors = ButtonDefaults.buttonColors(containerColor = SolidPrimary)
                            ) {
                                Text("Ver Planos Premium", color = DarkBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Renovação garantida pela Google Play Store • R$ 9,90/mês",
                                color = DarkBg.copy(alpha = 0.7f),
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }

            // Bookmark list (Favorites list)
            item {
                Text("Meus Favoritos (" + favorites.size + ")", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            if (favorites.isEmpty()) {
                item {
                    Text("Nenhum item adicionado aos favoritos ainda.", color = TextGray, fontSize = 12.sp)
                }
            } else {
                items(favorites) { fav ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardSlate)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFF222938), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(fav.type.uppercase(), color = SolidPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(fav.title, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                                Text(fav.description, color = TextGray, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { viewModel.toggleFavorite(fav.uniqueId, fav.type, fav.title, fav.description) }) {
                                Icon(Icons.Filled.Favorite, "Rem", tint = AccentPink, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- GLOBAL DIALOG: NOTIFICATIONS ---

@Composable
fun NotificationsDialog(
    notifications: List<Pair<String, String>>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .width(320.dp)
                .background(CardSlate, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notificações Mundo Fácil 🔔", color = TextWhite, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Filled.Close, "Close", tint = TextWhite)
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 280.dp)
                ) {
                    items(notifications) { (title, description) ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkBg)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(title, color = SolidPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(description, color = TextGray, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- GLOBAL BOTTOM SHEET: PREMIUM SUBSCRIPTION & checkout MOCK ---

@Composable
fun PremiumSubscriptionSheet(
    viewModel: MainViewModel,
    session: UserSessionEntity?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isCheckingOut by remember { mutableStateOf(false) }
    var checkoutDone by remember { mutableStateOf(false) }
    var selectedPlanPlan by remember { mutableStateOf("Mensal") }
    var selectedPricePrice by remember { mutableStateOf("R$ 9,90") }

    val plans = listOf(
        Triple("Mensal", "R$ 9,90", "Perfeito para novos produtores do TikTok."),
        Triple("Trimestral", "R$ 24,90", "Melhor relação custo-benefício para estudantes."),
        Triple("Anual", "R$ 79,90", "Economize 50% e garanta bônus ilimitados de IA.")
    )

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .width(340.dp)
                .background(CardSlate, RoundedCornerShape(20.dp))
                .border(2.dp, SolidPrimary, RoundedCornerShape(20.dp))
                .padding(20.dp)
        ) {
            if (!isCheckingOut && !checkoutDone) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Torne-se PRO ⭐", color = SolidPrimary, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, "Fechar", tint = TextWhite)
                        }
                    }

                    Text("Desbloqueie ferramentas de escrita ilimitadas, criação de designs por redes neurais e evite cotas.", color = TextGray, fontSize = 11.sp)

                    plans.forEach { (name, price, sub) ->
                        val isPicked = selectedPlanPlan == name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isPicked) 2.dp else 1.dp,
                                    color = if (isPicked) SolidPrimary else CardSlate,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .background(DarkBg, RoundedCornerShape(12.dp))
                                .clickable { selectedPlanPlan = name; selectedPricePrice = price }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(sub, color = TextGray, fontSize = 10.sp)
                            }
                            Text(price, color = SolidPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                    }

                    Button(
                        onClick = {
                            if (session == null) {
                                Toast.makeText(context, "Por favor, realize login primeiro!", Toast.LENGTH_LONG).show()
                            } else {
                                isCheckingOut = true
                                scope.launch {
                                    kotlinx.coroutines.delay(2000) // simulated checkout duration
                                    viewModel.processPremiumPurchase(selectedPlanPlan, selectedPricePrice)
                                    isCheckingOut = false
                                    checkoutDone = true
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SolidPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_premium_btn")
                    ) {
                        Text("Simular Compra com o Google Play Store", color = DarkBg, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    }
                }
            } else if (isCheckingOut) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = SolidPrimary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Conectando seguro com Google Play Store...", color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Validando chaves de pagamento e emissores...", color = TextGray, fontSize = 9.sp)
                }
            } else if (checkoutDone) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, "Done", tint = SuccessGreen, modifier = Modifier.size(52.dp))
                    Text("Assinatura Ativa com Sucesso! 🎉", color = TextWhite, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, textAlign = TextAlign.Center)
                    Text("Seu plano Mundo Fácil PRO ($selectedPlanPlan) está liberado sem limites. Obrigado por apoiar nossa plataforma!", color = TextGray, fontSize = 11.sp, textAlign = TextAlign.Center)
                    
                    Button(
                        onClick = { onDismiss() },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Começar a Usar Todo o PRO", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
