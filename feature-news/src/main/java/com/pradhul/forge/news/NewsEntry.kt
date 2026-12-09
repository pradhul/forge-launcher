package com.pradhul.forge.news

import android.content.Context
import androidx.compose.runtime.Composable
import com.pradhul.forge.news.ui.NewsApp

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
}

object NewsThemeHolder {
    @Volatile
    var palette: NewsPalette = NewsPalette.FALLBACK
}
