package com.birthease.app.ui.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.birthease.app.data.repository.FeatureAccessRepository
import com.birthease.app.data.repository.ProfileRepository
import com.birthease.app.data.seed.ExerciseSeedData
import com.birthease.app.domain.model.Exercise
import com.birthease.app.domain.model.ExerciseCategory
import com.birthease.app.i18n.LocalStrings
import com.birthease.app.i18n.LocalizationRepository
import com.birthease.app.i18n.localized
import com.birthease.app.ui.components.PremiumBadge
import com.birthease.app.ui.components.SectionCard
import com.birthease.app.ui.theme.Dimens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import org.koin.compose.viewmodel.koinViewModel

data class LibraryItem(val exercise: Exercise, val unlocked: Boolean, val favorite: Boolean)

data class LibraryState(
    val selectedCategory: ExerciseCategory? = null,
    val favoritesOnly: Boolean = false,
    val items: List<LibraryItem> = emptyList(),
)

class LibraryViewModel(
    profiles: ProfileRepository,
    access: FeatureAccessRepository,
    localization: LocalizationRepository,
) : ViewModel() {
    private val category = MutableStateFlow<ExerciseCategory?>(null)
    private val favoritesOnly = MutableStateFlow(false)

    val state: StateFlow<LibraryState> =
        combine(category, favoritesOnly, profiles.profile, access.access, localization.strings) { cat, favOnly, profile, accessState, strings ->
            LibraryState(
                selectedCategory = cat,
                favoritesOnly = favOnly,
                items = ExerciseSeedData.all
                    .filter { cat == null || it.category == cat }
                    .filter { !favOnly || it.id in profile.favoriteExerciseIds }
                    .map { LibraryItem(it.localized(strings), accessState.canUse(it), it.id in profile.favoriteExerciseIds) }
                    // Free items first so something is always one tap away.
                    .sortedByDescending { it.unlocked },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryState())

    fun selectCategory(value: ExerciseCategory?) {
        category.value = value
    }

    fun toggleFavoritesOnly() {
        favoritesOnly.value = !favoritesOnly.value
    }
}

@Composable
fun LibraryScreen(
    onOpenExercise: (String) -> Unit,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.CardSpacing),
    ) {
        item {
            Text(s.libraryTitle, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.selectedCategory == null && !state.favoritesOnly,
                    onClick = {
                        viewModel.selectCategory(null)
                        if (state.favoritesOnly) viewModel.toggleFavoritesOnly()
                    },
                    label = { Text(s.all) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = state.favoritesOnly,
                    onClick = viewModel::toggleFavoritesOnly,
                    label = { Text(s.favorites) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                ExerciseCategory.entries.forEach { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { viewModel.selectCategory(category) },
                        label = { Text(s.category(category)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            state.selectedCategory?.let {
                Spacer(Modifier.height(8.dp))
                Text(s.categoryDescription(it), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (state.items.isEmpty()) {
            item {
                Text(
                    s.noFavorites,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }
        items(state.items, key = { it.exercise.id }) { item ->
            SectionCard(onClick = { onOpenExercise(item.exercise.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.exercise.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(
                                s.category(item.exercise.category),
                                s.exerciseDuration(item.exercise.totalDurationSeconds),
                                s.withPartner.takeIf { item.exercise.requiresPartner },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(item.exercise.summary, style = MaterialTheme.typography.bodyMedium)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (item.favorite) {
                            Icon(Icons.Filled.Favorite, contentDescription = s.favorite, tint = MaterialTheme.colorScheme.primary)
                        }
                        if (!item.unlocked) PremiumBadge()
                    }
                }
            }
        }
    }
}
