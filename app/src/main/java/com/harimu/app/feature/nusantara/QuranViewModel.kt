package com.harimu.app.feature.nusantara

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.AppContainer
import com.harimu.app.core.nusantara.QuranRepository
import com.harimu.app.core.nusantara.QuranSurah
import com.harimu.app.core.nusantara.QuranSurahDetail
import com.harimu.app.core.nusantara.QuranTranslationEdition
import com.harimu.app.core.nusantara.filterSurahs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuranUiState(
    val surahs: List<QuranSurah> = emptyList(),
    val query: String = "",
    val detail: QuranSurahDetail? = null,
    val isLoading: Boolean = false,
    val isLoadingDetail: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    /** True ketika data yang tampil berasal dari pemuatan sebelumnya dan pembaruan gagal. */
    val isStale: Boolean = false,
    val fetchedAtMillis: Long? = null,
    val detailFetchedAtMillis: Long? = null,
    /** Provider yang terakhir berhasil melayani (E-05, C-06 §3) — penanda sumber di UI. */
    val sourceProviderId: String? = null,
    /** Daftar edisi terjemahan kurasi (B-03); kosong sampai dimuat dari katalog. */
    val translationEditions: List<QuranTranslationEdition> = emptyList(),
    val isLoadingEditions: Boolean = false,
    val editionsError: String? = null,
    /** Edisi yang sedang dipakai untuk detail; null berarti edisi bawaan. */
    val selectedEdition: QuranTranslationEdition? = null
) {
    val visible: List<QuranSurah> get() = surahs.filterSurahs(query)
}

class QuranViewModel(private val repository: QuranRepository) : ViewModel() {

    private val _state = MutableStateFlow(QuranUiState())
    val state: StateFlow<QuranUiState> = _state.asStateFlow()

    private var listJob: Job? = null
    private var detailJob: Job? = null

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
    }

    fun load(isEnglish: Boolean) {
        listJob?.cancel()
        listJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val result = withContext(Dispatchers.IO) { repository.surahs() }
            _state.update { current ->
                result.fold(
                    onSuccess = {
                        current.copy(
                            isLoading = false,
                            surahs = it,
                            loaded = true,
                            error = null,
                            isStale = false,
                            fetchedAtMillis = System.currentTimeMillis(),
                            sourceProviderId = repository.lastSourceProviderId
                        )
                    },
                    onFailure = {
                        current.copy(
                            isLoading = false,
                            error = it.toNusantaraMessage(isEnglish),
                            isStale = current.surahs.isNotEmpty()
                        )
                    }
                )
            }
        }
    }

    fun openSurah(number: Int, isEnglish: Boolean) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingDetail = true, error = null) }
            val result = withContext(Dispatchers.IO) { repository.surah(number) }
            _state.update { current ->
                result.fold(
                    onSuccess = {
                        current.copy(
                            isLoadingDetail = false,
                            detail = it,
                            error = null,
                            isStale = false,
                            detailFetchedAtMillis = System.currentTimeMillis(),
                            sourceProviderId = repository.lastSourceProviderId
                        )
                    },
                    onFailure = {
                        current.copy(
                            isLoadingDetail = false,
                            error = it.toNusantaraMessage(isEnglish),
                            isStale =
                            current.detail != null
                        )
                    }
                )
            }
        }
    }

    fun closeSurah() {
        detailJob?.cancel()
        _state.update {
            it.copy(
                detail = null,
                isLoadingDetail = false,
                error = null,
                isStale = false,
                selectedEdition = null
            )
        }
    }

    /** Muat daftar edisi terjemahan (B-03) — sekali saja; indeks di-cache STATIC. */
    fun loadEditions(isEnglish: Boolean) {
        val current = _state.value
        if (current.translationEditions.isNotEmpty() || current.isLoadingEditions) return
        viewModelScope.launch {
            _state.update { it.copy(isLoadingEditions = true, editionsError = null) }
            val result = withContext(Dispatchers.IO) { repository.translationEditions() }
            _state.update { state ->
                result.fold(
                    onSuccess = {
                        state.copy(isLoadingEditions = false, translationEditions = it, editionsError = null)
                    },
                    onFailure = {
                        state.copy(
                            isLoadingEditions = false,
                            editionsError = it.toNusantaraMessage(isEnglish)
                        )
                    }
                )
            }
        }
    }

    /**
     * Pilih edisi terjemahan untuk surah yang sedang dibuka (B-03).
     * `null` berarti kembali ke edisi bawaan. Detail dimuat ulang dari
     * katalog edisi (jalur fallback jsDelivr).
     */
    fun selectEdition(edition: QuranTranslationEdition?, isEnglish: Boolean) {
        val number = _state.value.detail?.surah?.number ?: return
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingDetail = true, error = null) }
            val result = withContext(Dispatchers.IO) {
                if (edition == null) repository.surah(number) else repository.surahWithEdition(number, edition)
            }
            _state.update { current ->
                result.fold(
                    onSuccess = {
                        current.copy(
                            isLoadingDetail = false,
                            detail = it,
                            error = null,
                            isStale = false,
                            detailFetchedAtMillis = System.currentTimeMillis(),
                            sourceProviderId = repository.lastSourceProviderId,
                            selectedEdition = edition
                        )
                    },
                    onFailure = {
                        current.copy(
                            isLoadingDetail = false,
                            error = it.toNusantaraMessage(isEnglish),
                            isStale = current.detail != null
                        )
                    }
                )
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = QuranViewModel(container.quran) as T
    }
}
