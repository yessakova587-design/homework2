package com.example.gifapp.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.gifapp.R
import com.example.gifapp.data.GifItem
import com.example.gifapp.notification.GifNotifier

/** За сколько элементов до конца списка начинаем грузить следующую страницу. */
private const val LOAD_MORE_THRESHOLD = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GifScreen(viewModel: GifViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onGifClick = rememberNotifyOnClick()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text(stringResource(R.string.app_name)) })
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Выбираем, что показать, в зависимости от состояния
            when {
                state.isInitialLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )

                state.initialError -> ErrorStub(
                    onRetry = viewModel::loadInitial,
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> GifGrid(
                    state = state,
                    onLoadMore = viewModel::loadNextPage,
                    onRetryPagination = viewModel::retryPagination,
                    onGifClick = onGifClick
                )
            }
        }
    }
}

/** Сетка в стиле Pinterest: карточки разной высоты, число колонок зависит от ширины экрана. */
@Composable
private fun GifGrid(
    state: GifUiState,
    onLoadMore: () -> Unit,
    onRetryPagination: () -> Unit,
    onGifClick: (Int) -> Unit
) {
    // rememberLazyStaggeredGridState сам сохраняет позицию прокрутки при повороте
    val gridState = rememberLazyStaggeredGridState()

    // true, когда пользователь долистал почти до конца
    val shouldLoadMore by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index
                ?: return@derivedStateOf false
            lastVisible >= info.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(shouldLoadMore, state.items.size) {
        if (shouldLoadMore) onLoadMore()
    }

    val spacing = dimensionResource(R.dimen.grid_spacing)

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(dimensionResource(R.dimen.grid_min_cell_width)),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacing),
        verticalItemSpacing = spacing,
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        itemsIndexed(state.items, key = { _, item -> item.id }) { index, item ->
            val position = index + 1 // порядковый номер для человека: с 1, а не с 0
            GifCard(item = item, position = position, onClick = { onGifClick(position) })
        }

        if (state.isPaginating) {
            item(key = "pagination_loader", span = StaggeredGridItemSpan.FullLine) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(dimensionResource(R.dimen.pagination_padding)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        if (state.paginationError) {
            item(key = "pagination_error", span = StaggeredGridItemSpan.FullLine) {
                ErrorStub(onRetry = onRetryPagination, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Одна карточка. aspectRatio сохраняет пропорции оригинала при любой ширине. */
@Composable
private fun GifCard(item: GifItem, position: Int, onClick: () -> Unit) {
    val request = ImageRequest.Builder(LocalContext.current)
        .data(item.url)
        .crossfade(true)
        .build()

    AsyncImage(
        model = request,
        contentDescription = stringResource(R.string.gif_content_description, position),
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(item.aspectRatio)
            .clip(RoundedCornerShape(dimensionResource(R.dimen.card_corner)))
            .background(MaterialTheme.colorScheme.surfaceVariant) // «пустышка» пока грузится
            .clickable(onClick = onClick)
    )
}

/** Заглушка ошибки с кнопкой повтора. Используется и по центру, и внизу списка. */
@Composable
private fun ErrorStub(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(dimensionResource(R.dimen.error_padding)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.error_spacing))
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            modifier = Modifier.size(dimensionResource(R.dimen.error_icon_size)),
            tint = MaterialTheme.colorScheme.error
        )
        Text(
            text = stringResource(R.string.error_title),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
        Button(onClick = onRetry) {
            Text(stringResource(R.string.error_retry))
        }
    }
}

/**
 * Возвращает функцию «покажи уведомление для картинки №N».
 * Если на Android 13+ разрешения ещё нет — сначала просит его у пользователя.
 */
@Composable
private fun rememberNotifyOnClick(): (Int) -> Unit {
    val context = LocalContext.current
    var pendingPosition by remember { mutableStateOf<Int?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val position = pendingPosition
        pendingPosition = null
        if (granted && position != null) GifNotifier.show(context, position)
    }

    return { position ->
        if (GifNotifier.hasPermission(context)) {
            GifNotifier.show(context, position)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingPosition = position
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
