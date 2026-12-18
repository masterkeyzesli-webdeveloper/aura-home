package com.esli.aurahome

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.esli.aurahome.data.AppCatalog
import com.esli.aurahome.data.DockApp
import com.esli.aurahome.data.DockSlot
import com.esli.aurahome.data.LauncherRepository
import com.esli.aurahome.data.Prefs
import com.esli.aurahome.weather.WeatherRepository
import com.esli.aurahome.weather.WeatherStore
import com.esli.aurahome.weather.WeatherUiState
import com.esli.aurahome.weather.currentLocation
import com.esli.aurahome.weather.hasLocationPermission
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val prefs = Prefs(app)
    private val repository = LauncherRepository(app)
    private val weatherRepository = WeatherRepository(app)

    private val _catalog = MutableStateFlow<AppCatalog?>(null)
    val catalog = _catalog.asStateFlow()

    private val _usage = MutableStateFlow<Map<String, Int>>(emptyMap())
    val usage = _usage.asStateFlow()

    private val _weather = MutableStateFlow(WeatherUiState())
    val weather = _weather.asStateFlow()

    private var weatherJob: Job? = null

    init {
        publishUsage()
        refresh()
        refreshWeather(force = false)
    }

    fun refresh() {
        viewModelScope.launch {
            val loaded = runCatching { repository.loadCatalog() }.getOrElse {
                AppCatalog(
                    allApps = emptyList(),
                    dockApps = DockSlot.entries.associateWith { DockApp(it, null, null) }
                )
            }
            _catalog.value = loaded
        }
    }

    fun recordLaunch(packageName: String) {
        prefs.recordLaunch(packageName)
        publishUsage()
    }

    private fun publishUsage() {
        _usage.value = prefs.launchCounts().entries
            .sortedByDescending { it.value }
            .associate { it.key to it.value }
    }

    /** Called when the launcher comes back to the foreground. Refreshes weather only when needed. */
    fun onResume() {
        refreshWeather(force = false)
    }

    fun refreshWeather(force: Boolean) {
        val cached = WeatherStore.load(app) ?: _weather.value.data
        val hasPermission = hasLocationPermission(app)

        if (!hasPermission) {
            weatherJob?.cancel()
            _weather.value = WeatherUiState(
                data = cached,
                loading = false,
                needsPermission = true,
                error = null
            )
            return
        }

        val fresh = cached != null && System.currentTimeMillis() - cached.fetchedAt < 30 * 60 * 1000L
        if (!force && fresh) {
            _weather.value = WeatherUiState(
                data = cached,
                loading = false,
                needsPermission = false,
                error = null
            )
            return
        }

        if (weatherJob?.isActive == true && !force) return
        weatherJob?.cancel()

        _weather.value = WeatherUiState(
            data = cached,
            loading = true,
            needsPermission = false,
            error = null
        )

        weatherJob = viewModelScope.launch {
            val location = currentLocation(app)
            if (location == null) {
                _weather.value = WeatherUiState(
                    data = cached,
                    loading = false,
                    needsPermission = false,
                    error = if (cached == null) "Location unavailable" else null
                )
                return@launch
            }

            val fetched = weatherRepository.fetch(location.latitude, location.longitude)
            if (fetched != null) {
                WeatherStore.save(app, fetched)
                _weather.value = WeatherUiState(
                    data = fetched,
                    loading = false,
                    needsPermission = false,
                    error = null
                )
            } else {
                _weather.value = WeatherUiState(
                    data = cached,
                    loading = false,
                    needsPermission = false,
                    error = if (cached == null) "No connection" else null
                )
            }
        }
    }
}
