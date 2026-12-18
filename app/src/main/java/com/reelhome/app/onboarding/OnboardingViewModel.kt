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
import com.reelhome.app.notifications.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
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
    val directors: List<Person> = emptyList(),
    val loading: Boolean = true,
    val loadError: String? = null,
    val comparisonRound: Int = 0,
    val isDemo: Boolean = false
) {
    val step: OnboardingStep? get() = steps.getOrNull(index)
    val selected: List<String> get() = step?.let { answers[it.id] }.orEmpty()
    val canContinue: Boolean get() = step?.let { selected.size >= it.min } ?: false
    val progress: Float get() = if (steps.isEmpty()) 0f else (index + 1f) / (steps.size + 1f)
}

/**
 * Runs the data-driven quiz: selection rules, back/skip, comparison rounds,
 * and saving after every change so a half-finished quiz resumes later.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalog: CatalogRepository,
    private val preferences: UserPreferencesRepository,
    private val notifications: NotificationScheduler
) : ViewModel() {

    private val mode: String = savedStateHandle.get<String>("mode") ?: OnboardingSteps.MODE_FULL

    private val _state = MutableStateFlow(
        OnboardingUiState(mode = mode, steps = OnboardingSteps.forMode(mode), isDemo = catalog.isDemo)
    )
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = preferences.currentTasteProfile()
            val progress = preferences.quizProgress.first()
            val resumeIndex = if (progress.mode == mode) progress.stepIndex.coerceIn(0, _state.value.steps.lastIndex) else 0
            _state.update {
                it.copy(
                    index = resumeIndex,
                    answers = profile.answers,
                    snapshots = profile.favouriteTitles.associateBy { t -> t.key },
                    personNames = profile.personNames
                )
            }
        }
        loadCatalog()
    }

    fun loadCatalog() {
        _state.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            val titles = async { runCatching { catalog.onboardingTitles() } }
            val actors = async { runCatching { catalog.popularActors() } }
            val directors = async { runCatching { catalog.popularDirectors() } }
            val t = titles.await()
            val a = actors.await()
            val d = directors.await()
            val error = listOf(t, a, d).firstNotNullOfOrNull { it.exceptionOrNull() }
            _state.update {
                it.copy(
                    loading = false,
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

    /** A comparison pick counts as a favourite title and moves to the next round. */
    fun choose(title: Title) {
        val step = _state.value.step ?: return
        _state.update { s ->
            val current = s.answers[step.id].orEmpty()
            s.copy(
                answers = s.answers + (step.id to (current + title.key).distinct()),
                snapshots = s.snapshots + (title.key to title),
                comparisonRound = s.comparisonRound + 1
            )
        }
        persist()
        if (_state.value.comparisonRound >= comparisonPairs().size.coerceAtMost(OnboardingSteps.COMPARISON_ROUNDS)) {
            next {}
        }
    }

    // -------------------------------------------------------------- navigation

    fun next(onFinished: () -> Unit) {
        val s = _state.value
        if (s.index >= s.steps.lastIndex) {
            viewModelScope.launch {
                saveProfile()
                preferences.saveQuizProgress(null, 0)
                onFinished()
            }
        } else {
            _state.update { it.copy(index = it.index + 1, comparisonRound = 0) }
            persist()
        }
    }

    /** Returns false when already on the first step, so the screen can leave. */
    fun back(): Boolean {
        if (_state.value.index == 0) return false
        _state.update { it.copy(index = it.index - 1, comparisonRound = 0) }
        persist()
        return true
    }

    fun skip(onFinished: () -> Unit) = next(onFinished)

    /** Called after the notifications step, once Android has answered the permission prompt. */
    fun applyNotificationChoice(permissionGranted: Boolean) {
        val wantsAlerts = _state.value.answers[StepIds.NOTIFICATIONS].orEmpty().isNotEmpty()
        viewModelScope.launch {
            val enabled = wantsAlerts && permissionGranted
            preferences.setNotificationsEnabled(enabled)
            if (enabled) notifications.schedule() else notifications.cancel()
        }
    }

    // ------------------------------------------------------- dynamic content

    /** Titles for the current poster grid. "More titles" is personalised. */
    fun gridTitles(): List<Title> {
        val s = _state.value
        val step = s.step ?: return emptyList()
        if (step.id != StepIds.MORE_TITLES) return s.titles
        val genres = Genres.expand(s.answers[StepIds.GENRES].orEmpty().mapNotNull { it.toIntOrNull() })
        val languages = s.answers[StepIds.LANGUAGES].orEmpty().toSet()
        val alreadyPicked = s.answers[StepIds.MOVIES].orEmpty().toSet()
        val candidates = s.titles.filter { it.key !in alreadyPicked }
        val matching = candidates.filter { t ->
            (genres.isEmpty() || t.genreIds.any { it in genres }) || (t.language in languages)
        }
        return (matching + candidates).distinctBy { it.key }.take(18)
    }

    fun people(): List<Person> {
        val s = _state.value
        return if (s.step?.source == "directors") s.directors else s.actors
    }

    /** Pairs for comparison steps; the second one leans on chosen genres. */
    fun comparisonPairs(): List<Pair<Title, Title>> {
        val s = _state.value
        val step = s.step ?: return emptyList()
        val pool = if (step.id == StepIds.COMPARE_2) {
            val genres = Genres.expand(s.answers[StepIds.GENRES].orEmpty().mapNotNull { it.toIntOrNull() })
            val preferred = s.titles.filter { t -> t.genreIds.any { it in genres } }
            (preferred + s.titles).distinctBy { it.key }.drop(6)
        } else {
            s.titles
        }
        return pool.chunked(2).filter { it.size == 2 }.map { it[0] to it[1] }.take(OnboardingSteps.COMPARISON_ROUNDS)
    }

    // ----------------------------------------------------------------- saving

    private fun persist() {
        val s = _state.value
        viewModelScope.launch {
            saveProfile()
            preferences.saveQuizProgress(mode, s.index)
        }
    }

    private suspend fun saveProfile() {
        val s = _state.value
        val favouriteKeys = (s.answers[StepIds.MOVIES].orEmpty() + s.answers[StepIds.MORE_TITLES].orEmpty() +
            s.answers[StepIds.COMPARE_1].orEmpty() + s.answers[StepIds.COMPARE_2].orEmpty()).toSet()
        preferences.saveTasteProfile(
            TasteProfile(
                answers = s.answers,
                favouriteTitles = favouriteKeys.mapNotNull { s.snapshots[it] },
                personNames = s.personNames
            )
        )
    }
}
