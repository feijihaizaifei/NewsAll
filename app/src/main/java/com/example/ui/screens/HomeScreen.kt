package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.db.BookmarkEntity
import com.example.data.db.HotSearchEntity
import com.example.ui.NewsNowViewModel
import com.example.ui.theme.NewsNowPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: NewsNowViewModel,
    modifier: Modifier = Modifier
) {
    val currentSource by viewModel.currentSource.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val feeds by viewModel.feeds.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()

    // 0: Hotlist, 1: Bookmarks
    var currentTab by remember { mutableStateOf(0) }
    var activeUrlForWebView by remember { mutableStateOf<String?>(null) }
    var activeTitleForWebView by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Error message display
    LaunchedEffect(errorMessage) {
        errorMessage?.let { msg ->
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = msg,
                    duration = SnackbarDuration.Short
                )
                viewModel.clearErrorMessage()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(NewsNowPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Logo",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "NewsNow",
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshFeed(force = true) },
                        modifier = Modifier.testTag("refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "刷新"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                tonalElevation = 6.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.TrendingUp, contentDescription = "今日热榜") },
                    label = { Text("今日热榜", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NewsNowPrimary,
                        selectedTextColor = NewsNowPrimary,
                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.Bookmarks, contentDescription = "我的收藏") },
                    label = { Text("我的收藏", fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NewsNowPrimary,
                        selectedTextColor = NewsNowPrimary,
                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (currentTab == 0) {
                    // Hotlist search and category switches
                    SearchAndCategoryBar(
                        currentSource = currentSource,
                        searchQuery = searchQuery,
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onSourceChange = { viewModel.selectSource(it) }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    if (isRefreshing && feeds.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = NewsNowPrimary)
                        }
                    } else {
                        HotFeedList(
                            feeds = feeds,
                            onItemClick = { title, url ->
                                activeUrlForWebView = url
                                activeTitleForWebView = title
                            },
                            onBookmarkToggle = { viewModel.toggleBookmark(it) },
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel.refreshFeed(force = true) }
                        )
                    }
                } else {
                    // Bookmarked items view
                    BookmarkView(
                        bookmarks = bookmarks,
                        onItemClick = { title, url ->
                            activeUrlForWebView = url
                            activeTitleForWebView = title
                        },
                        onDeleteBookmark = {
                            viewModel.toggleBookmark(
                                HotSearchEntity(
                                    source = it.source,
                                    rankIndex = 0,
                                    title = it.title,
                                    hot = it.hot,
                                    url = it.url
                                )
                            )
                        }
                    )
                }
            }

            // Built-in Overlay WebView Screen for uninterrupted experience (Adapt to phones)
            AnimatedVisibility(
                visible = activeUrlForWebView != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                activeUrlForWebView?.let { url ->
                    InAppWebViewScreen(
                        url = url,
                        title = activeTitleForWebView,
                        onClose = { activeUrlForWebView = null }
                    )
                }
            }
        }
    }
}

@Composable
fun SearchAndCategoryBar(
    currentSource: String,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSourceChange: (String) -> Unit
) {
    val context = LocalContext.current
    val sources = listOf(
        SourceMeta("wbHot", "微博热搜", Icons.Default.TrendingUp),
        SourceMeta("zhihuHot", "知乎热榜", Icons.Default.Lightbulb),
        SourceMeta("baiduHot", "百度热搜", Icons.Default.Search),
        SourceMeta("biliHot", "B站热榜", Icons.Default.PlayArrow),
        SourceMeta("douyinHot", "抖音热搜", Icons.Default.Audiotrack),
        SourceMeta("toutiao", "今日头条", Icons.Default.Newspaper)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        // Aesthetic Compact Search Outline
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("搜索当前榜单新闻...", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = Color.Gray)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("search_field"),
            shape = RoundedCornerShape(26.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NewsNowPrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Horizontal Category Tab Items
        LazyRowScrollableTabs(
            currentSource = currentSource,
            sources = sources,
            onSourceChange = onSourceChange
        )
    }
}

@Composable
fun LazyRowScrollableTabs(
    currentSource: String,
    sources: List<SourceMeta>,
    onSourceChange: (String) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            reverseLayout = false
        ) {
            // Wait, standard lazyrow is better here! Let's build a clean Row with horizontal scroll modifier!
        }

        // Row with horizontal scroll is extremely fast and perfect
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 12.dp)
        ) {
            items(sources) { source ->
                val isSelected = currentSource == source.code
                val containerColor = if (isSelected) NewsNowPrimary else MaterialTheme.colorScheme.surface
                val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(containerColor)
                        .clickable { onSourceChange(source.code) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = source.icon,
                        contentDescription = source.label,
                        tint = if (isSelected) Color.White else NewsNowPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = source.label,
                        color = contentColor,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun HotFeedList(
    feeds: List<HotSearchEntity>,
    onItemClick: (String, String) -> Unit,
    onBookmarkToggle: (HotSearchEntity) -> Unit,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    if (feeds.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Newspaper,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = Color.Gray.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("暂无榜单数据，请下拉刷新或检查网络", color = Color.Gray)
            }
        }
    } else {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(feeds) { feedItem ->
                HotSearchCard(
                    item = feedItem,
                    onClick = onItemClick,
                    onBookmarkToggle = onBookmarkToggle
                )
            }
        }
    }
}

@Composable
fun HotSearchCard(
    item: HotSearchEntity,
    onClick: (String, String) -> Unit,
    onBookmarkToggle: (HotSearchEntity) -> Unit
) {
    // Elegant rankings styling: Top 3 has special highlights
    val isTop3 = item.rankIndex <= 3
    val rankBadgeBrush = when (item.rankIndex) {
        1 -> Brush.linearGradient(colors = listOf(Color(0xFFFFD700), Color(0xFFFFA500))) // Gold
        2 -> Brush.linearGradient(colors = listOf(Color(0xFFC0C0C0), Color(0xFF9E9E9E))) // Silver
        3 -> Brush.linearGradient(colors = listOf(Color(0xFFCD7F32), Color(0xFF8B4513))) // Bronze
        else -> null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feed_card_${item.rankIndex}")
            .clickable { onClick(item.title, item.url) },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank indicator
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .then(
                        if (rankBadgeBrush != null) Modifier.background(rankBadgeBrush)
                        else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.rankIndex.toString(),
                    color = if (isTop3) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Text block
            Column(
                modifier = Modifier
                    .weight(1f)
            ) {
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Hotness indicator
                    if (!item.hot.isNullOrEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = "热度",
                                tint = NewsNowPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = item.hot,
                                fontSize = 11.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Source label
                    Text(
                        text = getSourceLabel(item.source),
                        fontSize = 11.sp,
                        color = NewsNowPrimary.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Quick bookmark button
            IconButton(
                onClick = { onBookmarkToggle(item) },
                modifier = Modifier.testTag("bookmark_btn_${item.rankIndex}")
            ) {
                Icon(
                    imageVector = Icons.Default.Bookmark, // High reliability default icon
                    contentDescription = "收藏",
                    tint = NewsNowPrimary
                )
            }
        }
    }
}

@Composable
fun BookmarkView(
    bookmarks: List<BookmarkEntity>,
    onItemClick: (String, String) -> Unit,
    onDeleteBookmark: (BookmarkEntity) -> Unit
) {
    if (bookmarks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = Color.Gray.copy(alpha = 0.4f)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "你还没有收藏任何文章哦",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "在热榜卡片中点击收藏按钮即可保存在这里",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(bookmarks) { bookmark ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onItemClick(bookmark.title, bookmark.url) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bookmark.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = getSourceLabel(bookmark.source),
                                    fontSize = 11.sp,
                                    color = NewsNowPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!bookmark.hot.isNullOrEmpty()) {
                                    Text(
                                        text = "热度 - ${bookmark.hot}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { onDeleteBookmark(bookmark) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "取消收藏",
                                tint = Color.Gray
                            )
                        }
                    }
                }
            }
        }
    }
}

// Full Overlay WebView Screen (Slide in animation)
@Composable
fun InAppWebViewScreen(
    url: String,
    title: String,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var isWebLoading by remember { mutableStateOf(true) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Web Header Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = NewsNowPrimary)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface
                )
                // Sharing action
                IconButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, title)
                        putExtra(Intent.EXTRA_TEXT, "$title \n $url")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "分享自 NewsNow"))
                }) {
                    Icon(Icons.Default.Share, contentDescription = "分享", tint = NewsNowPrimary)
                }
                // Open in External browser
                IconButton(onClick = {
                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    context.startActivity(browserIntent)
                }) {
                    Icon(Icons.Default.Language, contentDescription = "浏览器打开", tint = NewsNowPrimary)
                }
            }

            // Web Loading Progress indicator
            if (isWebLoading) {
                LinearProgressIndicator(
                    color = NewsNowPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Standard Android WebView rendering safely
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                isWebLoading = false
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                if (newProgress >= 100) {
                                    isWebLoading = false
                                }
                            }
                        }
                        loadUrl(url)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

// Helper models & labels
fun getSourceLabel(source: String): String {
    return when (source) {
        "wbHot" -> "微博热搜"
        "zhihuHot" -> "知乎热榜"
        "baiduHot" -> "百度热搜"
        "biliHot" -> "B站热榜"
        "douyinHot" -> "抖音热搜"
        "toutiao" -> "今日头条"
        else -> "热门头条"
    }
}

data class SourceMeta(
    val code: String,
    val label: String,
    val icon: ImageVector
)
