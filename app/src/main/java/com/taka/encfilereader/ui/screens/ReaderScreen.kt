package com.taka.encfilereader.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavOptions
import androidx.navigation.navOptions
import coil3.compose.SubcomposeAsyncImage
import com.taka.encfilereader.ui.components.Content
import com.taka.encfilereader.ui.components.OpenDialog
import com.taka.encfilereader.ui.components.PreviewItem
import com.taka.encfilereader.ui.states.FileUiState
import com.taka.encfilereader.ui.views.HistoryViewModel
import com.taka.encfilereader.ui.views.ReaderViewModel
import com.taka.encfilereader.util.formatTimestamp
import kotlinx.coroutines.launch
import kotlin.math.round

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    manifestIndex: Int,
    fileIndex: Int,
    historyViewModel: HistoryViewModel,
    onNavigate: (route: String, navOptions: NavOptions?)-> Unit
){
    val uiState by viewModel.uiState.collectAsState()

    var isUiVisible by remember { mutableStateOf(true) }
    var isShowMenu by remember { mutableStateOf(false) }
    var sliderValue by remember(uiState.position) { mutableFloatStateOf(uiState.position.toFloat()) }
    var isPreviewActive by remember { mutableStateOf(false) }
    var originalPosition by remember { mutableFloatStateOf(uiState.position.toFloat()) }
    val pagerState = rememberPagerState(
        initialPage = uiState.position,
        pageCount = { uiState.pageCount }
    )
    var selectedFileState by remember { mutableStateOf<FileUiState?>(null) }
    val isLastPage = pagerState.currentPage == (uiState.pageCount - 1)
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val histories by historyViewModel.histories.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.initialize(manifestIndex,fileIndex)
        historyViewModel.loadHistories()
    }

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) historyViewModel.loadHistories()
    }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != uiState.position) {
            viewModel.setPosition(manifestIndex, fileIndex, pagerState.currentPage)
        }
    }

    LaunchedEffect(uiState.position) {
        sliderValue = uiState.position.toFloat()
        if (pagerState.currentPage != uiState.position) {
            pagerState.scrollToPage(uiState.position)
        }

        viewModel.loadPage(manifestIndex, fileIndex, uiState.position)
        viewModel.loadPage(manifestIndex, fileIndex, uiState.position - 1)
        viewModel.loadPage(manifestIndex, fileIndex, uiState.position + 1)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AnimatedVisibility(
                visible = isUiVisible,
                enter = slideInVertically(initialOffsetY = { -it }),
                exit = slideOutVertically(targetOffsetY = { -it })
            ) {
                CenterAlignedTopAppBar(
                    title = { Text(uiState.title ?: "") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    if (drawerState.isOpen) {
                                        drawerState.close()
                                    } else {
                                        drawerState.open()
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = null
                            )
                        }
                    },
                    actions = {
                        Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                            IconButton(onClick = { isShowMenu = !isShowMenu }) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = null
                                )
                            }

                            DropdownMenu(
                                expanded = isShowMenu,
                                onDismissRequest = { isShowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("設定") },
                                    onClick = {
                                        isShowMenu = false

                                        onNavigate("setting", null)
                                    }
                                )
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier
                        .fillMaxWidth(fraction = 0.7f)
                        .padding(innerPadding),
                    windowInsets = WindowInsets(0, 0, 0, 0)
                ){
                    Text(
                        text = "履歴",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium
                    )

                    HorizontalDivider()

                    if (histories.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(48.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 4.dp
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(2.dp)
                        ){
                            items(histories) { item ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(3.dp)
                                        .clickable {
                                            coroutineScope.launch { drawerState.close() }

                                            onNavigate("manifestList",
                                                navOptions {
                                                    popUpTo(0) { inclusive = true }
                                                }
                                            )

                                            onNavigate("fileList/${item.manifestIndex}", null)

                                            onNavigate("reader/${item.manifestIndex}/${item.fileIndex}",null)
                                        },
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Row {
                                        SubcomposeAsyncImage(
                                            model = item.imageData,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .width(80.dp)
                                                .aspectRatio(4f / 5f),
                                            contentScale = ContentScale.Crop,
                                            error = {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.padding(16.dp)
                                                    )
                                                }
                                            },
                                            loading = {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.padding(16.dp)
                                                    )
                                                }
                                            }
                                        )

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.dirName,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = 8.dp,
                                                        end = 8.dp,
                                                        top = 4.dp,
                                                        bottom = 0.dp
                                                    ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Text(
                                                text = item.fileName,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = 8.dp,
                                                        end = 8.dp,
                                                        top = 4.dp,
                                                        bottom = 0.dp
                                                    ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Text(
                                                text = "${item.position + 1}/${item.contentCount} ${
                                                    round(
                                                        ((item.position + 1).toFloat() / item.contentCount.toFloat()) * 100
                                                    ).toInt()
                                                }％",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = 8.dp,
                                                        end = 8.dp,
                                                        top = 0.dp,
                                                        bottom = 4.dp
                                                    ),
                                                textAlign = TextAlign.Right,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Text(
                                                text = formatTimestamp(item.timestamp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = 8.dp,
                                                        end = 8.dp,
                                                        top = 0.dp,
                                                        bottom = 4.dp
                                                    ),
                                                textAlign = TextAlign.Right,
                                                style = MaterialTheme.typography.bodySmall,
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
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        beyondViewportPageCount = 5
                    ) { pageIndex ->
                        val imageBytes = uiState.loadedImages[pageIndex]

                        Box(
                            modifier = Modifier
                                .fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (imageBytes != null) {
                                Content(
                                    imageData = imageBytes,
                                    onTap = { isUiVisible = !isUiVisible }
                                )
                            } else {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }

                if (isPreviewActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {
                                sliderValue = originalPosition
                                isPreviewActive = false
                            }
                    )
                }

                AnimatedVisibility(
                    visible = isUiVisible,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    enter = slideInVertically(initialOffsetY = { it }),
                    exit = slideOutVertically(targetOffsetY = { it })
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0f)),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val position = sliderValue.toInt() + 1
                        val pageCount = uiState.pageCount

                        if (isPreviewActive) {
                            val targetIndex = sliderValue.toInt()
                            val previewImage = uiState.loadedImages[targetIndex]

                            LaunchedEffect(targetIndex) {
                                if (previewImage == null) {
                                    viewModel.loadPage(manifestIndex, fileIndex, targetIndex)
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .padding(bottom = 8.dp)
                                    .size(width = 120.dp, height = 160.dp)
                                    .clickable {
                                        viewModel.setPosition(
                                            manifestIndex,
                                            fileIndex,
                                            sliderValue.toInt()
                                        )
                                        isPreviewActive = false
                                    },
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (previewImage != null) {
                                        PreviewItem(imageData = previewImage)
                                    } else {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                    }
                                }
                            }
                        }

                        Text(
                            text = "$position/$pageCount ${round((position.toFloat() / pageCount.toFloat()) * 100).toInt()}％",
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            style = MaterialTheme.typography.bodyMedium
                        )

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Slider(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.Gray,
                                    activeTrackColor = Color.Gray,
                                    inactiveTrackColor = Color.LightGray,
                                    activeTickColor = Color.Transparent,
                                    inactiveTickColor = Color.Transparent
                                ),
                                thumb = {
                                    SliderDefaults.Thumb(
                                        interactionSource = remember { MutableInteractionSource() },
                                        thumbSize = DpSize(20.dp, 20.dp),
                                        colors = SliderDefaults.colors(thumbColor = Color.Gray)
                                    )
                                },
                                value = sliderValue,
                                onValueChange = { newValue ->
                                    if (!isPreviewActive) {
                                        originalPosition = uiState.position.toFloat()
                                        isPreviewActive = true
                                    }

                                    sliderValue = newValue
                                },
                                valueRange = 0f..(uiState.pageCount - 1).coerceAtLeast(0).toFloat()
                            )
                        }
                    }
                }

                if (isLastPage && uiState.pageCount > 0&&viewModel.isExistNextFile(manifestIndex, fileIndex)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier
                                .padding(32.dp)
                                .clickable {
                                    val nextFileIndex = fileIndex + 1

                                    coroutineScope.launch {
                                        val positionHistory = historyViewModel.getPositionHistory(manifestIndex, nextFileIndex)
                                        val imageData = viewModel.getContentData(manifestIndex, nextFileIndex, positionHistory ?: 0)
                                        val fileData = viewModel.getFileData(manifestIndex, nextFileIndex)

                                        if (positionHistory != null&&fileData != null) {
                                            selectedFileState = FileUiState(
                                                manifestIndex = manifestIndex,
                                                fileIndex = nextFileIndex,
                                                fileName = fileData.originalFileName,
                                                fileSize = fileData.size,
                                                contentCount = fileData.contentCount,
                                                positionHistory = positionHistory,
                                                imageData = imageData
                                            )
                                        } else {
                                            onNavigate("manifestList",
                                                navOptions {
                                                    popUpTo(0) { inclusive = true }
                                                }
                                            )

                                            onNavigate("fileList/${manifestIndex}", null)

                                            onNavigate("reader/${manifestIndex}/${nextFileIndex}", null)
                                        }
                                    }
                                },
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                        ) {
                            Text(
                                text = "次へ進む",
                                modifier = Modifier.padding(24.dp),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                }

                if (selectedFileState != null) {
                    OpenDialog(
                        fileUiState = selectedFileState!!,
                        onContinue = {
                            selectedFileState?.let { data ->
                                val targetManifestIndex = data.manifestIndex
                                val targetFileIndex = data.fileIndex
                                selectedFileState = null

                                onNavigate("manifestList",
                                    navOptions {
                                        popUpTo(0) { inclusive = true }
                                    }
                                )
                                onNavigate("fileList/${targetManifestIndex}", null)
                                onNavigate("reader/${targetManifestIndex}/${targetFileIndex}", null)
                            }
                        },
                        onBegin = {
                            selectedFileState?.let { data ->
                                val targetManifestIndex = data.manifestIndex
                                val targetFileIndex = data.fileIndex
                                selectedFileState = null

                                coroutineScope.launch {
                                    viewModel.resetHistory(targetManifestIndex, targetFileIndex)
                                }

                                onNavigate("manifestList",
                                    navOptions {
                                        popUpTo(0) { inclusive = true }
                                    }
                                )

                                onNavigate("fileList/${targetManifestIndex}", null)

                                onNavigate("reader/${targetManifestIndex}/${targetFileIndex}", null)
                            }
                        },
                        onCancel = {
                            selectedFileState = null
                        }
                    )
                }
            }
        }
    }
}