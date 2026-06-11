package com.example.ui

import android.annotation.SuppressLint
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Task
import com.example.data.TaskDatabase
import com.example.data.TaskRepository
import com.example.location.LocationUtils
import com.google.android.gms.location.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TaskViewModel(
    application: Application,
    private val repository: TaskRepository
) : AndroidViewModel(application) {

    private val context = application

    // Preset positions in Paris
    val presets = listOf(
        LocationPreset("Maison (Notre-Dame)", 48.8530, 2.3499, "ic_home"),
        LocationPreset("Bureau (Tour Eiffel)", 48.8584, 2.2945, "ic_work"),
        LocationPreset("Supermarché (Louvre)", 48.8606, 2.3376, "ic_shop"),
        LocationPreset("Salle de Sport (Opéra)", 48.8720, 2.3316, "ic_gym"),
        LocationPreset("Boutique (Champs-Élysées)", 48.8698, 2.3075, "ic_mall")
    )

    // Current location state (can be real or simulated)
    private val _currentLatitude = MutableStateFlow(48.8530) // Paris default
    val currentLatitude: StateFlow<Double> = _currentLatitude.asStateFlow()

    private val _currentLongitude = MutableStateFlow(2.3499)
    val currentLongitude: StateFlow<Double> = _currentLongitude.asStateFlow()

    // Mode toggles
    private val _isSimulatedMode = MutableStateFlow(true) // Enabled by default for easy demo
    val isSimulatedMode: StateFlow<Boolean> = _isSimulatedMode.asStateFlow()

    // Real Location Provider
    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(application)
    }
    private var locationCallback: LocationCallback? = null

    // Set of IDs of active tasks that have already triggered a notification in this zone session
    private val notifiedTaskIds = mutableSetOf<Int>()

    // Current top notification alert banner in the app
    private val _activeAlert = MutableStateFlow<String?>(null)
    val activeAlert: StateFlow<String?> = _activeAlert.asStateFlow()

    // List of tasks
    val tasks: StateFlow<List<Task>> = repository.allTasks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Derived states: distances to each task and "nearby" active tasks
    val taskDistanceMap: StateFlow<Map<Int, Float>> = combine(
        tasks,
        currentLatitude,
        currentLongitude
    ) { taskList, lat, lng ->
        taskList.associate { task ->
            val dist = LocationUtils.calculateDistance(lat, lng, task.latitude, task.longitude)
            task.id to dist
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    init {
        // Pre-populate DB with premium sample data if empty
        viewModelScope.launch {
            repository.allTasks.collect { list ->
                if (list.isEmpty()) {
                    prePopulateSampleTasks()
                }
            }
        }
        setupNotificationChannel()
        // If simulation mode is disabled, try starting real GPS monitoring (if permitted)
        if (!_isSimulatedMode.value) {
            startRealLocationUpdates()
        }

        // Periodically monitor distances to trigger reminders
        viewModelScope.launch {
            combine(tasks, taskDistanceMap) { taskList, distances ->
                taskList to distances
            }.collect { (taskList, distances) ->
                checkNearbyReminders(taskList, distances)
            }
        }
    }

    private suspend fun prePopulateSampleTasks() {
        Log.d("TaskViewModel", "Pre-populating default location-based tasks...")
        repository.insert(
            Task(
                title = "Acheter des fruits frais 🍎",
                description = "Prendre des pommes, oranges de saison et avocats mûrs.",
                locationName = "Supermarché (Louvre)",
                latitude = 48.8606,
                longitude = 2.3376,
                radiusMeters = 200.0
            )
        )
        repository.insert(
            Task(
                title = "Envoyer le rapport final 📂",
                description = "Téléverser le PDF de synthèse commerciale sur le serveur principal.",
                locationName = "Bureau (Tour Eiffel)",
                latitude = 48.8584,
                longitude = 2.2945,
                radiusMeters = 250.0
            )
        )
        repository.insert(
            Task(
                title = "Arroser les orchidées 🌸",
                description = "Donner un demi-verre d'eau de pluie par pot, sans boucher le drain.",
                locationName = "Maison (Notre-Dame)",
                latitude = 48.8530,
                longitude = 2.3499,
                radiusMeters = 150.0
            )
        )
        repository.insert(
            Task(
                title = "Faire une séance de cardio 🏃‍♂️",
                description = "Session de 45 minutes d'elliptique intensif avec étirements actifs.",
                locationName = "Salle de Sport (Opéra)",
                latitude = 48.8720,
                longitude = 2.3316,
                radiusMeters = 200.0
            )
        )
    }

    private fun checkNearbyReminders(taskList: List<Task>, distances: Map<Int, Float>) {
        val activeUncompleted = taskList.filter { !it.isCompleted }
        var showAlert = false
        var alertMessage = ""

        activeUncompleted.forEach { task ->
            val dist = distances[task.id] ?: Float.MAX_VALUE
            if (dist <= task.radiusMeters) {
                // If not already notified for this task
                if (!notifiedTaskIds.contains(task.id)) {
                    notifiedTaskIds.add(task.id)
                    triggerNotification(task)
                    showAlert = true
                    alertMessage = "📍 À proximité de ${task.locationName} : \"${task.title}\""
                }
            } else {
                // User moved out of the radius, reset notified tag to trigger again next time they return
                notifiedTaskIds.remove(task.id)
            }
        }

        if (showAlert) {
            _activeAlert.value = alertMessage
        }
    }

    fun clearAlertBanner() {
        _activeAlert.value = null
    }

    // Add or modify tasks
    fun addTask(title: String, desc: String, locName: String, lat: Double, lng: Double, radius: Double) {
        viewModelScope.launch {
            val task = Task(
                title = title,
                description = desc,
                locationName = locName,
                latitude = lat,
                longitude = lng,
                radiusMeters = radius
            )
            repository.insert(task)
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            val updated = task.copy(isCompleted = !task.isCompleted)
            repository.update(updated)
            // If completed, make sure we remove from notified IDs list
            if (updated.isCompleted) {
                notifiedTaskIds.remove(task.id)
            }
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.delete(task)
            notifiedTaskIds.remove(task.id)
        }
    }

    // SIMULATOR CONTROLS
    fun toggleSimulationMode(enabled: Boolean) {
        _isSimulatedMode.value = enabled
        if (enabled) {
            stopRealLocationUpdates()
        } else {
            startRealLocationUpdates()
        }
    }

    fun setSimulatedLocation(lat: Double, lng: Double) {
        if (_isSimulatedMode.value) {
            _currentLatitude.value = lat
            _currentLongitude.value = lng
        }
    }

    // REAL LOCATION CLIENT
    @SuppressLint("MissingPermission")
    fun startRealLocationUpdates() {
        if (hasLocationPermissions()) {
            val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .setMinUpdateIntervalMillis(2000)
                .build()

            locationCallback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val loc = result.lastLocation
                    if (loc != null && !_isSimulatedMode.value) {
                        _currentLatitude.value = loc.latitude
                        _currentLongitude.value = loc.longitude
                    }
                }
            }

            try {
                fusedLocationClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback!!,
                    Looper.getMainLooper()
                )
                // Also get direct last location
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null && !_isSimulatedMode.value) {
                        _currentLatitude.value = loc.latitude
                        _currentLongitude.value = loc.longitude
                    }
                }
            } catch (e: Exception) {
                Log.e("TaskViewModel", "Error requesting location updates: ${e.message}")
            }
        }
    }

    fun stopRealLocationUpdates() {
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
        locationCallback = null
    }

    private fun hasLocationPermissions(): Boolean {
        val fine = context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = context.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    // APP NOTIFICATIONS
    private val channelId = "geo_tasks_reminders"

    private fun setupNotificationChannel() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val name = "Rappels de Tâches Géo"
                val descriptionText = "Rappels en temps réel des tâches selon votre localisation"
                val importance = NotificationManager.IMPORTANCE_HIGH
                val channel = NotificationChannel(channelId, name, importance).apply {
                    description = descriptionText
                    enableVibration(true)
                }
                val notificationManager =
                    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.createNotificationChannel(channel)
            }
        } catch (e: Exception) {
            Log.e("TaskViewModel", "Error setting up notification channel", e)
        }
    }

    @SuppressLint("NotificationPermission")
    private fun triggerNotification(task: Task) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("📍 Tâche à proximité !")
            .setContentText("${task.title} - ${task.locationName}")
            .setStyle(NotificationCompat.BigTextStyle().bigText("${task.title}\n📍 ${task.locationName}\n${task.description}"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        try {
            notificationManager.notify(task.id, builder.build())
        } catch (e: Exception) {
            Log.e("TaskViewModel", "Error posting notification: ${e.message}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopRealLocationUpdates()
    }
}

data class LocationPreset(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val iconKey: String
)

class TaskViewModelFactory(
    private val application: Application,
    private val repository: TaskRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TaskViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
