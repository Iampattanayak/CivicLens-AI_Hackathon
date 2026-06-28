package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.*

class CivicViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "CivicViewModel"
    private val database = CivicDatabase.getDatabase(application, viewModelScope)
    private val repository = CivicRepository(database.issueDao(), database.userStatsDao())

    // --- Authentication States ---
    data class AppUser(
        val email: String,
        val name: String,
        val role: String, // "citizen", "admin", "worker"
        val department: String? = null // relevant for workers
    )

    val currentUserId = MutableStateFlow("local_user")
    var isUserLoggedIn by mutableStateOf(false)
    var authError by mutableStateOf<String?>(null)

    // Role-based state properties
    var currentUserRole by mutableStateOf("citizen") // "citizen", "admin", "worker"
    var currentUserName by mutableStateOf("Priya Patel")
    var currentUserDepartment by mutableStateOf<String?>(null)

    // Preseeded credentials for user satisfaction & quick demo testing
    private val appUsers = mutableMapOf<String, Pair<String, AppUser>>().apply {
        put("priya@civic.org", Pair("password123", AppUser("priya@civic.org", "Priya Patel", "citizen")))
        put("admin@civic.org", Pair("admin123", AppUser("admin@civic.org", "Director Clara", "admin")))
        put("dave@civic.org", Pair("worker123", AppUser("dave@civic.org", "Dave Kowalski", "worker", "Roads & Transport")))
        put("maria@civic.org", Pair("worker123", AppUser("maria@civic.org", "Maria Santos", "worker", "Water & Sanitation")))
        put("sam@civic.org", Pair("worker123", AppUser("sam@civic.org", "Sam Wilson", "worker", "Electrical Grid")))
    }

    fun getAvailableWorkers(): List<AppUser> {
        return appUsers.values.map { it.second }.filter { it.role == "worker" }
    }

    // --- State Flows ---
    val issues: StateFlow<List<Issue>> = repository.allIssues
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val userStats: StateFlow<UserStats> = currentUserId
        .flatMapLatest { userId ->
            repository.getUserStatsFlow(userId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserStats()
        )

    fun loginUser(email: String, word: String): Boolean {
        authError = null
        if (email.isBlank() || word.isBlank()) {
            authError = "Please fill in all fields"
            return false
        }
        if (!email.contains("@")) {
            authError = "Please enter a valid email"
            return false
        }
        val userPair = appUsers[email.lowercase()]
        if (userPair == null) {
            authError = "User not found. Try signing up!"
            return false
        }
        if (userPair.first != word) {
            authError = "Incorrect password"
            return false
        }
        
        val user = userPair.second
        viewModelScope.launch {
            val userId = if (email.lowercase() == "priya@civic.org") "local_user" else email.lowercase()
            currentUserId.value = userId
            currentUserRole = user.role
            currentUserName = user.name
            currentUserDepartment = user.department
            isUserLoggedIn = true
        }
        return true
    }

    fun signupUser(name: String, email: String, word: String, role: String, department: String? = null): Boolean {
        authError = null
        if (name.isBlank() || email.isBlank() || word.isBlank()) {
            authError = "Please fill in all fields"
            return false
        }
        if (!email.contains("@")) {
            authError = "Please enter a valid email"
            return false
        }
        if (word.length < 6) {
            authError = "Password must be at least 6 characters"
            return false
        }
        if (appUsers.containsKey(email.lowercase())) {
            authError = "Email already registered"
            return false
        }

        val newUser = AppUser(email.lowercase(), name, role, department)
        appUsers[email.lowercase()] = Pair(word, newUser)

        viewModelScope.launch {
            val newStats = UserStats(
                userId = email.lowercase(),
                name = name,
                points = if (role == "citizen") 100 else 0, // Welcome points
                level = 1,
                streak = 1,
                trustScore = 70,
                reportsCount = 0,
                verificationsCount = 0
            )
            repository.updateUserStats(newStats)
            currentUserId.value = email.lowercase()
            currentUserRole = role
            currentUserName = name
            currentUserDepartment = department
            isUserLoggedIn = true
        }
        return true
    }

    fun logoutUser() {
        isUserLoggedIn = false
        currentUserId.value = "local_user"
        currentUserRole = "citizen"
        currentUserName = "Priya Patel"
        currentUserDepartment = null
    }

    fun assignIssue(issueId: String, workerId: String) {
        viewModelScope.launch {
            repository.getIssueById(issueId)?.let { issue ->
                val updated = issue.copy(
                    status = "in_progress",
                    assignedWorkerId = workerId
                )
                repository.updateIssue(updated)
            }
        }
    }

    fun completeIssueByWorker(issueId: String, notes: String, simulatedAfterImage: String? = null) {
        viewModelScope.launch {
            repository.getIssueById(issueId)?.let { issue ->
                val updated = issue.copy(
                    status = "resolved",
                    workerNotes = notes,
                    afterImageUrl = simulatedAfterImage ?: "dumping_after",
                    resolvedAt = System.currentTimeMillis()
                )
                repository.updateIssue(updated)
                // Award points to the worker!
                repository.addPoints(currentUserId.value, 150)
            }
        }
    }

    // --- Citizen Reporting States ---
    var reportDescription by mutableStateOf("")
    val voiceInputManager = VoiceInputManager(application).apply {
        onTextUpdated = { text ->
            reportDescription = text
        }
    }
    var selectedCategoryHint by mutableStateOf("Potholes")
    var capturedPhoto by mutableStateOf<Bitmap?>(null)
    var simulatedPhotoName by mutableStateOf<String?>(null)
    
    var isTriageLoading by mutableStateOf(false)
    var triagedResult by mutableStateOf<TriageResult?>(null)

    // --- Deduplication States ---
    var duplicateTargetIssue by mutableStateOf<Issue?>(null)
    var duplicateDistanceMeters by mutableStateOf(0.0)

    // --- Admin & Resolution States ---
    var resolvingIssue by mutableStateOf<Issue?>(null)
    var afterPhoto by mutableStateOf<Bitmap?>(null)
    var simulatedAfterPhotoName by mutableStateOf<String?>(null)
    
    var isResolutionLoading by mutableStateOf(false)
    var resolutionVerificationResult by mutableStateOf<BeforeAfterResult?>(null)

    // --- Predictive Analytics States ---
    var predictionsList by mutableStateOf<List<PredictionResult>>(emptyList())
    var isPredictiveLoading by mutableStateOf(false)
    var predictionDataModelSource by mutableStateOf("Winter precipitation surge +cast iron infrastructure logs")

    init {
        // Run predictive analysis once to seed the heatmap on startup
        refreshPredictions()
    }

    // --- UI Methods ---

    fun selectSimulatedPhoto(name: String, bitmap: Bitmap) {
        capturedPhoto = bitmap
        simulatedPhotoName = name
    }

    fun selectSimulatedAfterPhoto(name: String, bitmap: Bitmap) {
        afterPhoto = bitmap
        simulatedAfterPhotoName = name
    }

    /**
     * Submit Report details to Gemini for Auto-Triage analysis.
     */
    fun analyzeAndTriage() {
        if (reportDescription.isBlank() && capturedPhoto == null) return
        
        viewModelScope.launch {
            isTriageLoading = true
            triagedResult = null
            duplicateTargetIssue = null
            
            try {
                val result = GeminiClient.autoTriageIssue(
                    description = reportDescription,
                    bitmap = capturedPhoto,
                    categoryHint = selectedCategoryHint
                )
                triagedResult = result
                
                // Immediately check if this report is a spatial duplicate (Anti-Spam feature)
                checkForSpatialDuplicates(result.category)
            } catch (e: Exception) {
                Log.e(TAG, "Triage failed: ${e.message}")
            } finally {
                isTriageLoading = false
            }
        }
    }

    /**
     * AI Anti-Spam: Find issues of the same type within 50 meters
     * Using Haversine formula on current active open reports.
     */
    private fun checkForSpatialDuplicates(triageCategory: String) {
        val currentIssues = issues.value
        // Hardcode a simulation location for our report (close to our pre-seeded cluster)
        val userLat = 37.7749 + 0.0010
        val userLng = -122.4194 - 0.0006

        for (issue in currentIssues) {
            // Check only open/active issues of the same category
            if (issue.status != "resolved" && issue.category.equals(triageCategory, ignoreCase = true)) {
                val distance = calculateDistance(userLat, userLng, issue.latitude, issue.longitude)
                if (distance <= 50.0) { // 50 meter threshold
                    duplicateTargetIssue = issue
                    duplicateDistanceMeters = distance
                    Log.d(TAG, "Spatial duplicate found! ID: ${issue.id}, Distance: ${distance}m")
                    break
                }
            }
        }
    }

    /**
     * Merge current report into existing Super Ticket to prevent spam.
     */
    fun mergeAsVerification() {
        val target = duplicateTargetIssue ?: return
        viewModelScope.launch {
            val updated = target.copy(
                verificationsCount = target.verificationsCount + 1,
                status = "verified" // elevate to verified status with community consensus
            )
            repository.updateIssue(updated)
            repository.incrementVerifications(currentUserId.value) // Awards points and increments stat
            
            // Clear report flow state
            resetReportFlow()
        }
    }

    /**
     * Submit as a brand new issue, bypassing spatial warnings.
     */
    fun submitAsNewIssue() {
        val triage = triagedResult ?: return
        viewModelScope.launch {
            val newId = "issue_user_${System.currentTimeMillis()}"
            // Coordinates around downtown SF area with slight offset
            val userLat = 37.7749 + 0.0010
            val userLng = -122.4194 - 0.0006
            
            val newIssue = Issue(
                id = newId,
                reporterName = userStats.value.name,
                latitude = userLat,
                longitude = userLng,
                locationAddress = "982 Mission St, San Francisco, CA",
                imageUrl = simulatedPhotoName ?: "pothole_before",
                status = "reported",
                category = triage.category,
                severity = triage.severity,
                urgency = triage.urgency,
                department = triage.department,
                summary = triage.summary,
                verificationsCount = 1,
                createdAt = System.currentTimeMillis()
            )
            
            repository.insertIssue(newIssue)
            repository.addPoints(currentUserId.value, 50) // 50 points for submitting a new verified issue
            
            resetReportFlow()
        }
    }

    fun verifyIssueDirectly(issue: Issue) {
        viewModelScope.launch {
            val updated = issue.copy(
                verificationsCount = issue.verificationsCount + 1,
                status = "verified"
            )
            repository.updateIssue(updated)
            repository.incrementVerifications(currentUserId.value)
        }
    }

    fun startResolutionFlow(issue: Issue) {
        resolvingIssue = issue
        afterPhoto = null
        simulatedAfterPhotoName = null
        resolutionVerificationResult = null
    }

    /**
     * AI Proof-of-Resolution: Compare before vs after photo, then update issue state.
     */
    fun verifyAndResolveIssue(beforeBitmap: Bitmap?, afterBitmap: Bitmap?) {
        val issue = resolvingIssue ?: return
        viewModelScope.launch {
            isResolutionLoading = true
            resolutionVerificationResult = null
            
            try {
                val result = GeminiClient.verifyResolution(
                    category = issue.category,
                    beforeBitmap = beforeBitmap,
                    afterBitmap = afterBitmap
                )
                resolutionVerificationResult = result
                
                if (result.resolved) {
                    // Update database
                    val updated = issue.copy(
                        status = "resolved",
                        afterImageUrl = simulatedAfterPhotoName ?: "dumping_after",
                        resolvedAt = System.currentTimeMillis()
                    )
                    repository.updateIssue(updated)
                    repository.addPoints(currentUserId.value, 100) // 100 points for successful municipal repair verification!
                }
            } catch (e: Exception) {
                Log.e(TAG, "Proof of resolution failed: ${e.message}")
            } finally {
                isResolutionLoading = false
            }
        }
    }

    /**
     * Generate or refresh the predictive risk decay heatmap.
     */
    fun refreshPredictions() {
        viewModelScope.launch {
            isPredictiveLoading = true
            try {
                val baseLat = 37.7749
                val baseLng = -122.4194
                val results = GeminiClient.generatePredictiveHeatmap(
                    historicalDataSummary = predictionDataModelSource,
                    baseLat = baseLat,
                    baseLng = baseLng
                )
                predictionsList = results
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load predictions: ${e.message}")
            } finally {
                isPredictiveLoading = false
            }
        }
    }

    fun resetReportFlow() {
        reportDescription = ""
        selectedCategoryHint = "Potholes"
        capturedPhoto = null
        simulatedPhotoName = null
        triagedResult = null
        duplicateTargetIssue = null
    }

    // --- Helper Formulas ---

    // Calculate distance in meters using Haversine formula
    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}

class CivicViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CivicViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CivicViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
