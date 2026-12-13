package com.capyreader.app.ui.settings.panels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.unit.dp
import com.capyreader.app.common.ImagePreview
import com.capyreader.app.common.InlineImageSize
import com.capyreader.app.preferences.AppPreferences
import com.capyreader.app.preferences.BadgeStyle
import com.capyreader.app.preferences.ReaderImageVisibility
import com.capyreader.app.preferences.ThemeMode
import com.capyreader.app.ui.articles.ArticleListFontScale
import com.jocmp.capy.Account
import kotlinx.coroutines.launch

class DisplaySettingsViewModel(
    val account: Account,
    val appPreferences: AppPreferences,
) : ViewModel() {
    var themeMode by mutableStateOf(appPreferences.themeMode.get())
        private set
    
    var appTheme by mutableStateOf(appPreferences.appTheme.get())
        private set
    
    var pureBlackDarkMode by mutableStateOf(appPreferences.pureBlackDarkMode.get())
        private set

    var accentColors by mutableStateOf(appPreferences.accentColors.get())
        private set

    private val _imagePreview = mutableStateOf(appPreferences.articleListOptions.imagePreview.get())

    private val _showSummary = mutableStateOf(appPreferences.articleListOptions.showSummary.get())

    var imageOnStart by mutableStateOf(appPreferences.articleListOptions.imageOnStart.get())
        private set

    var imageSize by mutableStateOf(
        InlineImageSize.resolve(
            stored = appPreferences.articleListOptions.imageSize.get(),
            imagePreview = appPreferences.articleListOptions.imagePreview.get(),
        )
    )
        private set

    private val _showFeedName = mutableStateOf(appPreferences.articleListOptions.showFeedName.get())

    private val _showFeedIcons =
        mutableStateOf(appPreferences.articleListOptions.showFeedIcons.get())

    private val _shortenTitles = mutableStateOf(appPreferences.articleListOptions.shortenTitles.get())

    var fontScale by mutableStateOf(appPreferences.articleListOptions.fontScale.get())
        private set

    var badgeStyle by mutableStateOf(appPreferences.badgeStyle.get())
        private set

    val imagePreview: ImagePreview
        get() = _imagePreview.value

    val showSummary: Boolean
        get() = _showSummary.value

    val showFeedName: Boolean
        get() = _showFeedName.value

    val showFeedIcons: Boolean
        get() = _showFeedIcons.value

    val shortenTitles: Boolean
        get() = _shortenTitles.value

    val pinArticleBars = appPreferences.readerOptions.pinToolbars

    val renderMath = appPreferences.readerOptions.renderMath

    var imageVisibility by mutableStateOf(appPreferences.readerOptions.imageVisibility.get())
        private set

    fun updateThemeMode(themeMode: ThemeMode) {
        appPreferences.themeMode.set(themeMode)
        this.themeMode = themeMode
    }

    fun updatePureBlackDarkMode(enable: Boolean) {
        appPreferences.pureBlackDarkMode.set(enable)
        this.pureBlackDarkMode = enable
    }

    fun updateAccentColors(enable: Boolean) {
        appPreferences.accentColors.set(enable)
        this.accentColors = enable
    }

    fun updateRenderMath(enabled: Boolean) {
        appPreferences.readerOptions.renderMath.set(enabled)
    }

    fun updatePinArticleBars(pinBars: Boolean) {
        appPreferences.readerOptions.pinToolbars.set(pinBars)
    }

    fun updateFontScale(fontScale: ArticleListFontScale) {
        appPreferences.articleListOptions.fontScale.set(fontScale)

        this.fontScale = fontScale
    }

    fun updateImagePreview(imagePreview: ImagePreview) {
        // Keep the size of a former small preview once the menu no longer offers it
        if (appPreferences.articleListOptions.imageSize.get() == InlineImageSize.UNSET && _imagePreview.value.showInline()) {
            appPreferences.articleListOptions.imageSize.set(imageSize.value.toInt())
        }

        appPreferences.articleListOptions.imagePreview.set(imagePreview)

        _imagePreview.value = imagePreview
    }

    var lineSpacing by mutableStateOf(appPreferences.articleListOptions.lineSpacing.get())
        private set

    fun updateLineSpacing(percent: Int) {
        appPreferences.articleListOptions.lineSpacing.set(percent)

        lineSpacing = percent
    }

    fun updateImageSize(size: Int) {
        appPreferences.articleListOptions.imageSize.set(size)

        imageSize = size.dp
    }

    fun updateImageOnStart(onStart: Boolean) {
        appPreferences.articleListOptions.imageOnStart.set(onStart)

        imageOnStart = onStart
    }

    fun updateSummary(show: Boolean) {
        appPreferences.articleListOptions.showSummary.set(show)

        _showSummary.value = show
    }

    fun updateImageVisibility(option: ReaderImageVisibility) {
        appPreferences.readerOptions.imageVisibility.set(option)

        this.imageVisibility = option
    }

    fun updateFeedIcons(show: Boolean) {
        appPreferences.articleListOptions.showFeedIcons.set(show)

        _showFeedIcons.value = show
    }

    fun updateFeedName(show: Boolean) {
        appPreferences.articleListOptions.showFeedName.set(show)

        _showFeedName.value = show
    }

    fun updateShortenTitles(shortenTitles: Boolean) {
        appPreferences.articleListOptions.shortenTitles.set(shortenTitles)

        _shortenTitles.value = shortenTitles
    }

    fun updateBadgeStyle(style: BadgeStyle) {
        appPreferences.badgeStyle.set(style)

        badgeStyle = style

        if (style == BadgeStyle.EXACT) {
            viewModelScope.launch {
                account.toggleAllUnreadBadges(enabled = true)
            }
        }
    }
}
