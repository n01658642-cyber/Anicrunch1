package com.anilili.ui.cinema

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anilili.data.AppGraph
import com.anilili.data.model.Media
import com.anilili.diagnostics.DiagnosticsLog
import com.anilili.errors.AnililiError
import com.anilili.errors.toFailure
import com.anilili.ui.UiState
import com.anilili.ui.rethrowIfCancellation
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CinemaData(
    val featured: Media?,
    val movies: List<Media>,
    val series: List<Media>,
    val webSeries: List<Media>,
    val topMovies: List<Media>,
    val trending: List<Media>,
)

class MoviesTvViewModel : ViewModel() {
    private val repo = AppGraph.repository

    private val _state = MutableStateFlow<UiState<CinemaData>>(UiState.Loading)
    val state = _state.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing = _refreshing.asStateFlow()

    init {
        load()
    }

    fun load(force: Boolean = false) {
        viewModelScope.launch {
            if (force && _state.value is UiState.Success) _refreshing.value = true
            else if (_state.value !is UiState.Success) _state.value = UiState.Loading
            runCatching {
                val movies = async { repo.movies(force = force).items }
                val series = async { repo.series(force = force).items }
                val web = async { repo.webSeries(force = force).items }
                val top = async { repo.topMovies(force = force).items }
                val trend = async { repo.trending(force = force).items }
                val m = movies.await()
                val s = series.await()
                val w = web.await()
                val t = top.await()
                val tr = trend.await()
                val featured = (m + s + tr).firstOrNull { !it.bannerImage.isNullOrBlank() }
                    ?: (m + s + tr).firstOrNull()
                CinemaData(
                    featured = featured,
                    movies = m,
                    series = s,
                    webSeries = w,
                    topMovies = t,
                    trending = tr,
                )
            }.onSuccess {
                DiagnosticsLog.event(
                    "Cinema loaded movies=${it.movies.size} series=${it.series.size} " +
                        "web=${it.webSeries.size} top=${it.topMovies.size}",
                )
                _state.value = UiState.Success(it)
            }.onFailure { err ->
                err.rethrowIfCancellation()
                DiagnosticsLog.throwable("Cinema load failed", err)
                if (_state.value !is UiState.Success) {
                    _state.value = UiState.Error(
                        err.toFailure(AnililiError.HOME_LOAD_FAILED, attributes = mapOf("cinema" to true)),
                    )
                }
            }
            _refreshing.value = false
        }
    }
}
