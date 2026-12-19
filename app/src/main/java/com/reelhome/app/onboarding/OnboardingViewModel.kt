package com.reelhome.app.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reelhome.app.core.model.Genres
import com.reelhome.app.core.model.Person
import com.reelhome.app.core.model.Title
import com.reelhome.app.data.catalog.CatalogRepository
import com.reelhome.app.data.preferences.StepIds
import com.reelhome.app.data.preferences.TasteProfile
import com.reelhome.app.data.preferences.UserPreferencesRepository
import com.reelhome.app.core.model.MediaType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val mode: String = OnboardingSteps.MODE_FULL,
    val steps: List<OnboardingStep> = emptyList(),
    val index: Int = 0,
    val answers: Map<String, List<String>> = emptyMap(),
    val snapshots: Map<String, Title> = emptyMap(),
    val personNames: Map<String, String> = emptyMap(),
    val titles: List<Title> = emptyList(),
    val actors: List<Person> = emptyList(),
    val actorsLoading: Boolean = true,
    val directorsLoading: Boolean = true,
    val directors: List<Person> = emptyList(),
    val loading: Boolean = true,
    val loadError: String? = null,
    val ready: Boolean = false,
    val isDemo: Boolean = false
) {
    val step: OnboardingStep? get() = steps.getOrNull(index)
    val selected: List<String> get() = step?.let { answers[it.id] }.orEmpty()
    val peopleLoading get() = if (step?.source == "directors") directorsLoading else actorsLoading
    val people get() = if (step?.source == "directors") directors else actors
    val cardTitles: List<Title> get() {
        if (step?.kind != StepKind.COMPARISON) return titles
        val target = if (step?.id == StepIds.MORE_TITLES) MediaType.TV else MediaType.MOVIE
        val pool = titles.filter { it.type == target }.distinctBy { it.key }
        val previous = answers[StepIds.COMPARE_1].orEmpty()
        val genres = Genres.expand(answers[StepIds.GENRES].orEmpty().mapNotNull { it.toIntOrNull() })
        val choices = if (step?.id == StepIds.COMPARE_2) {
            (pool.drop(4) + pool.take(4)).filterNot { it.key in previous }
                .sortedByDescending { t -> t.genreIds.any { it in genres } }
        } else pool
        return (pool.filter { it.key in selected }.take(1).filter { it !in choices.take(4) } + choices)
            .distinctBy { it.key }.take(4)
    }
    val catalogueMissing: Boolean get() = when (step?.kind) {
        StepKind.PERSON_GRID -> !peopleLoading && people.size < (step?.min ?: 1)
        StepKind.POSTER_GRID, StepKind.COMPARISON -> !loading && cardTitles.size < (step?.min ?: 1)
        else -> false
    }
    val canContinue: Boolean get() = ready && (catalogueMissing || step?.let { selected.size >= it.min } == true)
    val chapter: Int get() = step?.let { OnboardingSteps.chapter(it.id) } ?: 0
    val chapterProgress: Float get() {
        val count = steps.count { OnboardingSteps.chapter(it.id) == chapter }
        val position = steps.take(index + 1).count { OnboardingSteps.chapter(it.id) == chapter }
        return position.toFloat() / count.coerceAtLeast(1)
    }
}

/**
 * Runs the data-driven quiz: selection rules, back/skip, ticket selections,
 * and saving after every change so a half-finished quiz resumes later.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogRepository,
    private val preferences: UserPreferencesRepository,
) : ViewModel() {

    private val editing = savedStateHandle.get<Boolean>("edit") ?: false
    private val mode: String = savedStateHandle.get<String>("mode") ?: OnboardingSteps.MODE_FULL

    private val _state = MutableStateFlow(
        OnboardingUiState(mode = mode, steps = OnboardingSteps.forMode(mode), isDemo = catalog.isDemo)
    )
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = preferences.currentTasteProfile()
            val progress = preferences.quizProgress.first()
            val steps = _state.value.steps
            val resumeIndex = if (progress.mode == mode && !editing) {
                steps.indexOfFirst { it.id == progress.stepId }.coerceAtLeast(0)
            } else 0
            val restored = profile.answers.toMutableMap()
            for (step in steps) {
                val values = restored[step.id] ?: continue
                val valid = values.filter { id -> step.options.isEmpty() || step.options.any { it.id == id } }
                restored[step.id] = valid.distinct().take(step.max)
            }
            _state.update {
                it.copy(
                    ready = true,
                    index = resumeIndex,
                    answers = restored,
                    snapshots = profile.favouriteTitles.associateBy { t -> t.key },
                    personNames = profile.personNames
                )
            }
        }
        loadCatalog()
    }

    fun loadCatalog() {
        _state.update { it.copy(loading = true, actorsLoading = true, directorsLoading = true, loadError = null) }
        viewModelScope.launch {
            val titles = async { runCatching { withTimeout(12_000) { catalog.onboardingTitles() } } }
            val actors = async { if (mode == OnboardingSteps.MODE_FULL) runCatching { withTimeout(12_000) { catalog.popularActors().distinctBy { it.id } } } else Result.success(emptyList<Person>()) }
            val directors = async { if (mode == OnboardingSteps.MODE_FULL) runCatching { withTimeout(18_000) { catalog.popularDirectors().distinctBy { it.id } } } else Result.success(emptyList<Person>()) }
            val t = titles.await()
            _state.update { it.copy(titles = t.getOrDefault(emptyList()), loading = false, loadError = t.exceptionOrNull()?.message) }
            val a = actors.await()
            _state.update { it.copy(actors = a.getOrDefault(emptyList()), actorsLoading = false) }
            val d = directors.await()
            val error = listOf(t, a, d).firstNotNullOfOrNull { it.exceptionOrNull() }
            _state.update {
                it.copy(
                    loading = false,
                    directorsLoading = false,
                    titles = t.getOrDefault(emptyList()),
                    actors = a.getOrDefault(emptyList()),
                    directors = d.getOrDefault(emptyList()),
                    loadError = error?.let { e -> e.message ?: "Couldn't load titles. Check your connection." }
                )
            }
        }
    }

    // --------------------------------------------------------------- selection

    fun toggleOption(optionId: String) {
        val step = _state.value.step ?: return
        _state.update { s ->
            val current = s.answers[step.id].orEmpty()
            val updated = when {
                optionId in current -> current - optionId
                step.single -> listOf(optionId)
                current.size >= step.max -> current
                else -> current + optionId
            }
            s.copy(answers = s.answers + (step.id to updated))
        }
        persist()
    }

    fun toggleTitle(title: Title) {
        val step = _state.value.step ?: return
        _state.update { s ->
            val current = s.answers[step.id].orEmpty()
            val selected = title.key in current
            s.copy(
                answers = s.answers + (step.id to if (selected) current - title.key else current + title.key),
                snapshots = if (selected) s.snapshots else s.snapshots + (title.key to title)
            )
        }
        persist()
    }

    fun togglePerson(person: Person) {
        val step = _state.value.step ?: return
        _state.update { s ->
            val id = person.id.toString()
            val current = s.answers[step.id].orEmpty()
            s.copy(
                answers = s.answers + (step.id to if (id in current) current - id else current + id),
                personNames = s.personNames + (id to person.name)
            )
        }
        persist()
    }

    fun choose(title: Title) {
        val step = _state.value.step ?: return
        if (step.kind != StepKind.COMPARISON) return
        _state.update { s ->
            s.copy(
                answers = s.answers + (step.id to listOf(title.key)),
                snapshots = s.snapshots + (title.key to title)
            )
        }
        persist()
    }

    fun next(onFinished: () -> Unit) {
        val s = _state.value
        if (s.index >= s.steps.lastIndex) {
            viewModelScope.launch {
                saveProfile(s, if (editing) null else StepIds.PROFILE)
                onFinished()
            }
        } else {
            _state.update { it.copy(index = it.index + 1) }
            persist()
        }
    }

    /** Returns false when already on the first step, so the screen can leave. */
    fun back(): Boolean {
        if (_state.value.index == 0) return false
        _state.update { it.copy(index = it.index - 1) }
        persist()
        return true
    }

    private fun persist() {
        val s = _state.value
        viewModelScope.launch {
            saveProfile(s, s.step?.id)
        }
    }

    private suspend fun saveProfile(s: OnboardingUiState, stepId: String?) {
        val favouriteKeys = (s.answers[StepIds.MOVIES].orEmpty() + s.answers[StepIds.MORE_TITLES].orEmpty() +
            s.answers[StepIds.COMPARE_1].orEmpty() + s.answers[StepIds.COMPARE_2].orEmpty()).toSet()
        preferences.saveTasteProfile(
            TasteProfile(
                answers = s.answers,
                favouriteTitles = favouriteKeys.mapNotNull { s.snapshots[it] },
                personNames = s.personNames
            ), if (stepId == null) null else mode, s.index, stepId
        )
    }
}
