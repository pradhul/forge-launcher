package com.pradhul.forge.news

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.pradhul.forge.news.ui.NewsApp
import com.pradhul.forge.news.ui.NewsSettingsScreen
import com.pradhul.forge.news.ui.NewsTheme
import com.pradhul.forge.news.ui.toCompose

/** Android entry points for :app. The module does not import launcher classes. */
object NewsEntry {
    fun repository(context: Context): NewsRepository = NewsRepository.get(context)

    fun schedule(context: Context) {
        NewsScheduler.sync(context)
    }

    @Composable
    fun Page(
        palette: NewsPalette,
        repo: NewsRepository,
        onClose: () -> Unit,
        backHandler: NewsBackHandler = NewsBackHandler()
    ) {
        NewsApp(palette = palette, repo = repo, onClose = onClose, backHandler = backHandler)
    }

    @Composable
    fun SettingsPage(
        palette: NewsPalette,
        repo: NewsRepository,
        onBack: () -> Unit
    ) {
        val settings by repo.settings.collectAsState()
        var addingFeed by remember { mutableStateOf(false) }
        BackHandler(enabled = addingFeed) { addingFeed = false }
        NewsTheme(palette) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.background.toCompose(), palette.backgroundEnd.toCompose())
                        )
                    )
                    .statusBarsPadding()
            ) {
                NewsSettingsScreen(
                    palette = palette,
                    settings = settings,
                    repo = repo,
                    onBack = onBack,
                    addingFeed = addingFeed,
                    onAddingFeed = { addingFeed = it }
                )
            }
        }
    }
}

object NewsThemeHolder {
    @Volatile
    var palette: NewsPalette = NewsPalette.FALLBACK
}
