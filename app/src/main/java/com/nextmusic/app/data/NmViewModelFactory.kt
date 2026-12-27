package com.nextmusic.app.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.nextmusic.app.ui.viewmodel.*

/** Creates ViewModels wired with the [AppContainer]. */
class NmViewModelFactory(
    private val app: android.app.Application,
    private val container: AppContainer,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(app, container) as T
            modelClass.isAssignableFrom(SearchViewModel::class.java) ->
                SearchViewModel(app, container) as T
            modelClass.isAssignableFrom(LibraryViewModel::class.java) ->
                LibraryViewModel(app, container) as T
            modelClass.isAssignableFrom(RadioViewModel::class.java) ->
                RadioViewModel(app, container) as T
            modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                ProfileViewModel(app, container) as T
            modelClass.isAssignableFrom(PlayerViewModel::class.java) ->
                PlayerViewModel(app, container) as T
            modelClass.isAssignableFrom(ImportViewModel::class.java) ->
                ImportViewModel(app, container) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
