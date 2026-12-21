package com.capyreader.app.ui.articles.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.capyreader.app.common.shareArticle
import com.capyreader.app.ui.articles.FullContentLoadingIcon
import com.jocmp.capy.Article
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.capyreader.app.R
import com.capyreader.app.ui.articles.DeletePageDialog
import com.capyreader.app.ui.articles.LocalArticleActions
import com.capyreader.app.ui.articles.LocalLabelsActions
import com.capyreader.app.ui.components.ToolbarTooltip
import com.capyreader.app.ui.fixtures.PreviewKoinApplication
import com.capyreader.app.ui.components.LocalSnackbarHost
import kotlinx.coroutines.launch

private val sizeSpec = spring<IntSize>(stiffness = 700f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleTopBar(
    show: Boolean,
    isScrolled: Boolean,
    articleId: String,
    canDeletePage: Boolean = false,
    canSaveExternally: Boolean = false,
    onDeletePage: () -> Unit = {},
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    canSummarize: Boolean = false,
    onToggleSummary: () -> Unit = {},
    summaryRemaining: Int? = null,
    article: Article? = null,
    showReadToggle: Boolean = false,
    onToggleRead: () -> Unit = {},
    onToggleStar: () -> Unit = {},
    onToggleExtractContent: () -> Unit = {},
    readingProgress: () -> Float = { 0f },
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val progressColor = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.surface
    val labelsActions = LocalLabelsActions.current
    val (isStyleSheetOpen, setStyleSheetOpen) = rememberSaveable { mutableStateOf(false) }
    val (isDeletePageDialogOpen, setDeletePageDialogOpen) = rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(1f),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.drawBehind { drawRect(containerColor) }) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
            )
            AnimatedVisibility(
                visible = show,
                enter = expandVertically(
                    expandFrom = Alignment.Bottom,
                    animationSpec = sizeSpec
                ),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Bottom,
                    animationSpec = sizeSpec
                ),
            ) {
                TopAppBar(
                    navigationIcon = {
                        ArticleNavigationIcon(
                            isFullscreen = isFullscreen,
                            onToggleFullscreen = onToggleFullscreen,
                            onClose = onClose,
                        )
                    },
                    title = {},
                    actions = {
                        if (canSaveExternally) {
                            val articleActions = LocalArticleActions.current
                            val snackbar = LocalSnackbarHost.current
                            val scope = rememberCoroutineScope()
                            val savedMessage = stringResource(R.string.article_actions_save_externally_success)
                            val failedMessage = stringResource(R.string.article_actions_save_externally_failure)

                            ToolbarTooltip(
                                message = stringResource(R.string.article_actions_save_externally)
                            ) {
                                IconButton(onClick = {
                                    articleActions.saveExternally(articleId) { result ->
                                        scope.launch {
                                            snackbar.showSnackbar(
                                                if (result.isSuccess) savedMessage else failedMessage
                                            )
                                        }
                                    }
                                }) {
                                    Icon(
                                        Icons.Outlined.Save,
                                        contentDescription = stringResource(R.string.article_actions_save_externally),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        if (canDeletePage) {
                            ToolbarTooltip(
                                message = stringResource(R.string.article_actions_delete_page)
                            ) {
                                IconButton(
                                    onClick = { setDeletePageDialogOpen(true) },
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.article_actions_delete_page),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        if (labelsActions.showLabels) {
                            ToolbarTooltip(
                                message = stringResource(R.string.freshrss_article_actions_label)
                            ) {
                                IconButton(
                                    onClick = { labelsActions.openSheet(articleId) },
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.Label,
                                        contentDescription = stringResource(R.string.freshrss_article_actions_label),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        if (article != null) {
                            if (showReadToggle) {
                                ToolbarTooltip(
                                    message = stringResource(R.string.article_view_mark_as_read)
                                ) {
                                    IconButton(onClick = onToggleRead) {
                                        Icon(
                                            if (article.read) Icons.Outlined.FiberManualRecord else Icons.Rounded.FiberManualRecord,
                                            contentDescription = stringResource(R.string.article_view_mark_as_read),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                            ToolbarTooltip(
                                message = stringResource(R.string.article_view_star)
                            ) {
                                IconButton(onClick = onToggleStar) {
                                    Icon(
                                        if (article.starred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = stringResource(R.string.article_view_star),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            ToolbarTooltip(
                                message = stringResource(R.string.extract_full_content)
                            ) {
                                IconButton(onClick = onToggleExtractContent) {
                                    if (article.fullContent == Article.FullContentState.LOADING) {
                                        FullContentLoadingIcon()
                                    } else {
                                        Icon(
                                            painterResource(id = topBarExtractIcon(article.fullContent)),
                                            contentDescription = stringResource(R.string.extract_full_content),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                            ToolbarTooltip(
                                message = stringResource(R.string.article_share)
                            ) {
                                IconButton(onClick = { context.shareArticle(article = article) }) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.article_share),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        ToolbarTooltip(
                            message = stringResource(R.string.ai_summary_title)
                        ) {
                            IconButton(
                                onClick = onToggleSummary,
                                enabled = canSummarize,
                            ) {
                                SummaryIcon(remaining = summaryRemaining)
                            }
                        }
                        ToolbarTooltip(
                            message = stringResource(R.string.article_style_options)
                        ) {
                            IconButton(
                                onClick = { setStyleSheetOpen(true) },
                            ) {
                                Icon(
                                    Icons.Outlined.FormatSize,
                                    contentDescription = stringResource(R.string.article_style_options),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    },
                    windowInsets = WindowInsets(0.dp),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
                )
            }
            if (isScrolled) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    thickness = 0.5f.dp,
                )
            }
            // Capy Reader B: reading progress, kept visible under the status bar
            // when the toolbar hides
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ReadingProgressHeight)
                    .drawBehind {
                        val progress = readingProgress().coerceIn(0f, 1f)

                        if (progress > 0f) {
                            drawRect(
                                color = progressColor,
                                size = Size(size.width * progress, size.height),
                            )
                        }
                    }
            )
        }
    }

    if (isStyleSheetOpen) {
        ModalBottomSheet(onDismissRequest = { setStyleSheetOpen(false) }) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
            ) {
                ArticleStylePicker()
            }
        }
    }

    if (isDeletePageDialogOpen) {
        DeletePageDialog(
            onConfirm = {
                setDeletePageDialogOpen(false)
                onDeletePage()
            },
            onDismissRequest = { setDeletePageDialogOpen(false) }
        )
    }
}

private val ReadingProgressHeight = 2.dp

// Capy Reader B: sparkles with the number of summaries left today
@Composable
private fun SummaryIcon(remaining: Int?) {
    val icon = @Composable {
        Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = stringResource(R.string.ai_summary_title),
            modifier = Modifier.size(24.dp)
        )
    }

    if (remaining == null) {
        icon()
        return
    }

    BadgedBox(
        badge = {
            Badge(
                containerColor = if (remaining > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            ) {
                Text(remaining.toString())
            }
        }
    ) {
        icon()
    }
}

@Composable
private fun topBarExtractIcon(fullContentState: Article.FullContentState) = when (fullContentState) {
    Article.FullContentState.LOADED -> R.drawable.icon_article_filled
    Article.FullContentState.ERROR -> R.drawable.icon_article_error
    else -> R.drawable.icon_article_empty
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun ArticleTopBarPreview() {
    PreviewKoinApplication {
        ArticleTopBar(
            show = true,
            isScrolled = false,
            articleId = "",
            onClose = {}
        )
    }
}
