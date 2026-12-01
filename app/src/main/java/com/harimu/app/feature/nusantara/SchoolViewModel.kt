package com.harimu.app.feature.nusantara

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.harimu.app.AppContainer
import com.harimu.app.core.nusantara.School
import com.harimu.app.core.nusantara.SchoolPage
import com.harimu.app.core.nusantara.SchoolRepository
import com.harimu.app.core.nusantara.SchoolStatus
import com.harimu.app.core.nusantara.statusKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SchoolUiState(
    val query: String = "",
    val schools: List<School> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val searched: Boolean = false,
    val error: String? = null,
    /** True ketika data yang tampil berasal dari pemuatan sebelumnya dan pembaruan gagal. */
    val isStale: Boolean = false,
    val fetchedAtMillis: Long? = null,
    /** Filter client-side B-09 (R-07): null = semua status, "" = semua jenjang. */
    val statusFilter: SchoolStatus? = null,
    val formFilter: String = ""
) {
    /** Sekolah yang tampil setelah filter client-side atas halaman yang sudah dimuat. */
    val visibleSchools: List<School>
        get() = schools.filter { school ->
            (statusFilter == null || school.statusKind() == statusFilter) &&
                (formFilter.isBlank() || school.form.equals(formFilter, ignoreCase = true))
        }

    /** Jenjang yang ada di data yang sudah dimuat (untuk chip filter). */
    val availableForms: List<String>
        get() = schools.map { it.form }.filter { it.isNotBlank() }.distinct().sorted()
}

/** Pencarian sekolah per nama; halaman berikutnya ditambahkan ke daftar yang sama. */
class SchoolViewModel(private val repository: SchoolRepository) : ViewModel() {

    private val _state = MutableStateFlow(SchoolUiState())
    val state: StateFlow<SchoolUiState> = _state.asStateFlow()

    private var job: Job? = null

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
    }

    fun search(isEnglish: Boolean) {
        val query = _state.value.query.trim()
        if (query.length < MIN_QUERY_LENGTH) {
            // R-06: umpan balik eksplisit, bukan diam-diam tidak melakukan apa-apa.
            _state.update {
                it.copy(
                    isLoading = false,
                    searched = true,
                    error = if (isEnglish) {
                        "Enter at least 3 characters"
                    } else {
                        "Masukkan minimal 3 karakter"
                    }
                )
            }
            return
        }
        job?.cancel()
        job = viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    isLoadingMore = false,
                    error = null,
                    searched = true,
                    // Pencarian baru = kumpulan data baru; filter lama direset.
                    statusFilter = null,
                    formFilter = ""
                )
            }
            val result = withContext(Dispatchers.IO) { repository.search(query, page = 1) }
            apply(result, isEnglish) { current, page ->
                current.copy(
                    schools = page.schools,
                    page = page.page,
                    total = page.total,
                    hasMore = page.hasMore,
                    fetchedAtMillis = System.currentTimeMillis()
                )
            }
        }
    }

    fun setStatusFilter(status: SchoolStatus?) {
        _state.update { it.copy(statusFilter = status) }
    }

    fun setFormFilter(form: String) {
        _state.update { it.copy(formFilter = form) }
    }

    fun loadMore(isEnglish: Boolean) {
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true, error = null) }
            val result = withContext(Dispatchers.IO) {
                repository.search(current.query.trim(), page = current.page + 1)
            }
            apply(result, isEnglish) { state, page ->
                state.copy(
                    schools = (state.schools + page.schools)
                        .distinctBy { school -> school.npsn.ifBlank { school.name } },
                    page = page.page,
                    total = page.total,
                    hasMore = page.hasMore,
                    fetchedAtMillis = System.currentTimeMillis()
                )
            }
        }
    }

    private fun apply(
        result: Result<SchoolPage>,
        isEnglish: Boolean,
        onSuccess: (SchoolUiState, SchoolPage) -> SchoolUiState
    ) {
        _state.update { current ->
            result.fold(
                onSuccess = { page ->
                    onSuccess(
                        current,
                        page
                    ).copy(isLoading = false, isLoadingMore = false, error = null, isStale = false)
                },
                onFailure = {
                    current.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = it.toNusantaraMessage(isEnglish),
                        isStale = current.schools.isNotEmpty()
                    )
                }
            )
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SchoolViewModel(container.schools) as T
    }

    companion object {
        const val MIN_QUERY_LENGTH = 3
    }
}
