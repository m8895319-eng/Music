package com.nextmusic.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.nextmusic.app.data.AppContainer

open class NmViewModel(
    application: Application,
    protected val container: AppContainer,
) : AndroidViewModel(application) {

    protected val repository get() = container.repository
    protected val settings get() = container.settingsStore
    protected val playback get() = container.playback
}
