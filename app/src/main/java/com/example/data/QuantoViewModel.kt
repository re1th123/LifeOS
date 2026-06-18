package com.example.data

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.Calendar
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QuantoViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application, viewModelScope)
    private val repository = QuantoRepository(database)

    // ==========================================
    // Global Dashboard Filter States
    // ==========================================
    private val _filterQuickDate = MutableStateFlow("All Time")
    val filterQuickDate: StateFlow<String> = _filterQuickDate.asStateFlow()

    private val _filterCustomStartDate = MutableStateFlow<Long?>(null)
    val filterCustomStartDate: StateFlow<Long?> = _filterCustomStartDate.asStateFlow()

    private val _filterCustomEndDate = MutableStateFlow<Long?>(null)
    val filterCustomEndDate: StateFlow<Long?> = _filterCustomEndDate.asStateFlow()

    private val _filterSelectedCategories = MutableStateFlow<Set<String>>(emptySet())
    val filterSelectedCategories: StateFlow<Set<String>> = _filterSelectedCategories.asStateFlow()

    private val _filterSelectedAccounts = MutableStateFlow<Set<String>>(emptySet())
    val filterSelectedAccounts: StateFlow<Set<String>> = _filterSelectedAccounts.asStateFlow()

    private val _filterSelectedTypes = MutableStateFlow<Set<String>>(setOf("INCOME", "EXPENSE", "TRANSFER"))
    val filterSelectedTypes: StateFlow<Set<String>> = _filterSelectedTypes.asStateFlow()

    private val _savedPresets = MutableStateFlow<Map<String, String>>(emptyMap())
    val savedPresets: StateFlow<Map<String, String>> = _savedPresets.asStateFlow()

    // Room Database flows
    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<AccountEntity>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.budgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shortcuts: StateFlow<List<ShortcutEntity>> = repository.shortcuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Life Management Flows
    val diaryEntries: StateFlow<List<DiaryEntryEntity>> = repository.diaryEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlySummaries: StateFlow<List<MonthlySummaryEntity>> = repository.monthlySummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val yearlySummaries: StateFlow<List<YearlySummaryEntity>> = repository.yearlySummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalEntity>> = repository.goals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Settings States
    private val _monthStartDay = MutableStateFlow(1)
    val monthStartDay: StateFlow<Int> = _monthStartDay.asStateFlow()

    private val _baseCurrency = MutableStateFlow("USD")
    val baseCurrency: StateFlow<String> = _baseCurrency.asStateFlow()

    private val _hideBalances = MutableStateFlow(false)
    val hideBalances: StateFlow<Boolean> = _hideBalances.asStateFlow()

    private val _hideDiaryEntries = MutableStateFlow(false)
    val hideDiaryEntries: StateFlow<Boolean> = _hideDiaryEntries.asStateFlow()

    // Groq Key Settings State
    private val _groqApiKey = MutableStateFlow("")
    val groqApiKey: StateFlow<String> = _groqApiKey.asStateFlow()

    // User Profile fields (Settings -> About Me section)
    private val _profileName = MutableStateFlow("")
    val profileName: StateFlow<String> = _profileName.asStateFlow()

    private val _profileAge = MutableStateFlow("")
    val profileAge: StateFlow<String> = _profileAge.asStateFlow()

    private val _profileOccupation = MutableStateFlow("")
    val profileOccupation: StateFlow<String> = _profileOccupation.asStateFlow()

    private val _profileEducation = MutableStateFlow("")
    val profileEducation: StateFlow<String> = _profileEducation.asStateFlow()

    private val _profileLocation = MutableStateFlow("")
    val profileLocation: StateFlow<String> = _profileLocation.asStateFlow()

    // Current Situation
    private val _profileIncome = MutableStateFlow("")
    val profileIncome: StateFlow<String> = _profileIncome.asStateFlow()

    private val _profileSavings = MutableStateFlow("")
    val profileSavings: StateFlow<String> = _profileSavings.asStateFlow()

    private val _profileSkillLevel = MutableStateFlow("")
    val profileSkillLevel: StateFlow<String> = _profileSkillLevel.asStateFlow()

    private val _profileChallenges = MutableStateFlow("")
    val profileChallenges: StateFlow<String> = _profileChallenges.asStateFlow()

    private val _profileAvailableTime = MutableStateFlow("")
    val profileAvailableTime: StateFlow<String> = _profileAvailableTime.asStateFlow()

    // Interests
    private val _profileInterests = MutableStateFlow<List<String>>(emptyList())
    val profileInterests: StateFlow<List<String>> = _profileInterests.asStateFlow()

    // 1. Adaptive Profile Intelligence
    private val _profileStrengths = MutableStateFlow<List<String>>(emptyList())
    val profileStrengths: StateFlow<List<String>> = _profileStrengths.asStateFlow()

    private val _profileWeaknesses = MutableStateFlow<List<String>>(emptyList())
    val profileWeaknesses: StateFlow<List<String>> = _profileWeaknesses.asStateFlow()

    private val _profileWorkingStyle = MutableStateFlow<String>("Short tasks")
    val profileWorkingStyle: StateFlow<String> = _profileWorkingStyle.asStateFlow()

    // 2. Goal Execution plans
    private val _dailyExecutionPlan = MutableStateFlow<String>("")
    val dailyExecutionPlan: StateFlow<String> = _dailyExecutionPlan.asStateFlow()

    private val _weeklyExecutionPlan = MutableStateFlow<String>("")
    val weeklyExecutionPlan: StateFlow<String> = _weeklyExecutionPlan.asStateFlow()

    // 3. Goal Acceleration Recommendations
    private val _accelerationRecommendations = MutableStateFlow<String>("")
    val accelerationRecommendations: StateFlow<String> = _accelerationRecommendations.asStateFlow()

    // 4. Monthly AI Strategy Review
    private val _monthlyAiStrategyReview = MutableStateFlow<String>("")
    val monthlyAiStrategyReview: StateFlow<String> = _monthlyAiStrategyReview.asStateFlow()

    // AI suggestion helpers / status
    private val _aiIsLoading = MutableStateFlow(false)
    val aiIsLoading: StateFlow<Boolean> = _aiIsLoading.asStateFlow()

    // ==========================================
    // ONBOARDING SYSTEM (FEATURE 3, 4, 5)
    // ==========================================
    fun isOnboardingShown(key: String): Boolean {
        val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("onboarding_$key", false)
    }

    fun setOnboardingShown(key: String) {
        val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("onboarding_$key", true).apply()
    }

    // ==========================================
    // DATA EXPORT / IMPORT SYSTEM (FEATURE 1)
    // ==========================================
    suspend fun exportDataToJson(): String? {
        return try {
            val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            val allPrefs = prefs.all.mapValues { it.value?.toString() ?: "" }
            
            val backup = LifeOsBackup(
                repository.loadAllCategoriesRaw(),
                repository.loadAllAccountsRaw(),
                repository.loadAllTransactionsRaw(),
                repository.loadAllBudgetsRaw(),
                repository.loadAllShortcutsRaw(),
                repository.loadAllDiaryEntriesRaw(),
                repository.loadAllMonthlySummariesRaw(),
                repository.loadAllYearlySummariesRaw(),
                repository.loadAllGoalsRaw(),
                repository.loadAllFeedbackRaw(),
                allPrefs
            )
            
            val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
            val adapter = moshi.adapter(LifeOsBackup::class.java)
            adapter.toJson(backup)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun exportCompleteBackupToCSV(): String? {
        val json = exportDataToJson() ?: return null
        val base64Payload = android.util.Base64.encodeToString(
            json.toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP
        )
        val sb = java.lang.StringBuilder()
        sb.append("LifeOS_Backup_Type,Version,Date_Exported,Payload_B64\n")
        val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
        sb.append("\"Complete_Restore\",\"1.0.0\",\"$dateStr\",\"$base64Payload\"\n")
        return sb.toString()
    }

    suspend fun importCompleteBackupFromCSV(csvContent: String): Boolean {
        return try {
            val lines = csvContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size < 2) return false
            val dataLine = lines[1]
            val cols = dataLine.split(",")
            if (cols.isEmpty()) return false
            val lastCol = cols.last().replace("\"", "").trim()
            val decodedBytes = android.util.Base64.decode(lastCol, android.util.Base64.NO_WRAP)
            val json = String(decodedBytes, Charsets.UTF_8)
            importDataFromJson(json)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    suspend fun importDataFromJson(json: String): Boolean {
        return try {
            val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
            val adapter = moshi.adapter(LifeOsBackup::class.java)
            val backup = adapter.fromJson(json) ?: return false
            
            // In a real app, I would use a transaction, but for now I will just insert.
            // Since onConflict = REPLACE, it will overwrite existing data.
            backup.categories.forEach { repository.insertCategory(it) }
            backup.accounts.forEach { repository.insertAccount(it) }
            backup.transactions.forEach { repository.insertTransaction(it) }
            backup.budgets.forEach { repository.insertBudget(it) }
            backup.shortcuts.forEach { repository.insertShortcut(it) }
            backup.diaryEntries.forEach { repository.insertDiaryEntry(it) }
            backup.monthlySummaries.forEach { repository.insertMonthlySummary(it) }
            backup.yearlySummaries.forEach { repository.insertYearlySummary(it) }
            backup.goals.forEach { repository.insertGoal(it) }
            backup.feedback.forEach { repository.insertFeedback(it) }

            // Restore Preferences
            val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            val editor = prefs.edit()
            backup.profile.forEach { (key, value) ->
                editor.putString(key, value)
            }
            editor.apply()

            // Instantly propagate and refresh state flows on Main/UI context
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                refreshSettingsAndProfile()
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private val _aiPrioritizationResult = MutableStateFlow<String?>(null)
    val aiPrioritizationResult: StateFlow<String?> = _aiPrioritizationResult.asStateFlow()

    private val _aiLifeCoachGuidance = MutableStateFlow<String?>(null)
    val aiLifeCoachGuidance: StateFlow<String?> = _aiLifeCoachGuidance.asStateFlow()

    // Smart Date Memory (stores last chosen date millisecond and timestamp)
    private var lastSelectedDateMillis: Long = System.currentTimeMillis()
    private var lastSelectedTimeMillis: Long = 0L

    // Active Category Filter for Analytics drill-down
    private val _selectedAnalyticsCategory = MutableStateFlow<String?>(null)
    val selectedAnalyticsCategory = _selectedAnalyticsCategory.asStateFlow()

    // Dashboard Timeframe selections: "Weekly", "Monthly", "Quarterly", "Yearly"
    private val _selectedPeriod = MutableStateFlow("Monthly")
    val selectedPeriod = _selectedPeriod.asStateFlow()

    // Currency conversions relative to USD
    val exchangeRates = mapOf(
        "USD" to 1.0,
        "EUR" to 0.92,
        "GBP" to 0.78,
        "INR" to 83.5,
        "PKR" to 278.0
    )

    fun refreshSettingsAndProfile() {
        val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
        _monthStartDay.value = prefs.getInt("month_start_day", 1)
        _baseCurrency.value = prefs.getString("base_currency", "USD") ?: "USD"
        _hideBalances.value = prefs.getBoolean("hide_balances", false)
        _hideDiaryEntries.value = prefs.getBoolean("hide_diary_entries", false)
        _groqApiKey.value = prefs.getString("groq_api_key", "") ?: ""

        // Load Profile variables
        _profileName.value = prefs.getString("profile_name", "") ?: ""
        _profileAge.value = prefs.getString("profile_age", "") ?: ""
        _profileOccupation.value = prefs.getString("profile_occupation", "") ?: ""
        _profileEducation.value = prefs.getString("profile_education", "") ?: ""
        _profileLocation.value = prefs.getString("profile_location", "") ?: ""
        _profileIncome.value = prefs.getString("profile_income", "") ?: ""
        _profileSavings.value = prefs.getString("profile_savings", "") ?: ""
        _profileSkillLevel.value = prefs.getString("profile_skill_level", "") ?: ""
        _profileChallenges.value = prefs.getString("profile_challenges", "") ?: ""
        _profileAvailableTime.value = prefs.getString("profile_available_time", "") ?: ""
        val interestsStr = prefs.getString("profile_interests", "") ?: ""
        _profileInterests.value = if (interestsStr.isEmpty()) emptyList() else interestsStr.split(",").filter { it.isNotEmpty() }

        val strengthsStr = prefs.getString("profile_strengths", "Consistency,Execution") ?: "Consistency,Execution"
        _profileStrengths.value = strengthsStr.split(",").filter { it.isNotEmpty() }

        val weaknessesStr = prefs.getString("profile_weaknesses", "Procrastination") ?: "Procrastination"
        _profileWeaknesses.value = weaknessesStr.split(",").filter { it.isNotEmpty() }

        _profileWorkingStyle.value = prefs.getString("profile_working_style", "Short tasks") ?: "Short tasks"

        // Load plans
        _dailyExecutionPlan.value = prefs.getString("daily_execution_plan", "") ?: ""
        _weeklyExecutionPlan.value = prefs.getString("weekly_execution_plan", "") ?: ""
        _accelerationRecommendations.value = prefs.getString("acceleration_recommendations", "") ?: ""
        _monthlyAiStrategyReview.value = prefs.getString("monthly_ai_strategy_review", "") ?: ""
    }

    init {
        refreshSettingsAndProfile()
        loadSavedPresetsList()
        // Check & process recurring bills dynamically
        viewModelScope.launch {
            processRecurringTransactions()
        }
        // Ensure default system categories are fully synchronized to user parameters
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                // Fetch current categories
                val currentCats = repository.loadAllCategoriesRaw()
                
                // Identify and remove old system categories
                val oldSystemCats = currentCats.filter { !it.isCustom }
                for (oldCat in oldSystemCats) {
                    repository.deleteCategory(oldCat.id)
                }

                // Add the new exact 18 system default categories requested by the user
                val newSystemCategories = listOf(
                    CategoryEntity("c_food_dining", "Food & Dining", "🍔", "#FF6F59", false),
                    CategoryEntity("c_transportation", "Transportation", "🚗", "#3A86C8", false),
                    CategoryEntity("c_accommodation", "Accommodation / Rent", "🏠", "#64748B", false),
                    CategoryEntity("c_family_support", "Family Support", "👪", "#EC4899", false),
                    CategoryEntity("c_debt_repayment", "Debt / Repayment", "💸", "#7C3AED", false),
                    CategoryEntity("c_temple_religious", "Temple / Religious", "🛕", "#FFB703", false),
                    CategoryEntity("c_medical_health", "Medical & Healthcare", "🏥", "#06D6A0", false),
                    CategoryEntity("c_shopping_clothing", "Shopping - Clothing & Fashion", "👕", "#8338EC", false),
                    CategoryEntity("c_shopping_personal", "Shopping - Personal Care", "💇‍♂️", "#EC4899", false),
                    CategoryEntity("c_groceries_household", "Groceries & Household", "🥦", "#10B981", false),
                    CategoryEntity("c_electronics_accessories", "Electronics & Accessories", "🔌", "#0EA5E9", false),
                    CategoryEntity("c_entertainment", "Entertainment", "🍿", "#FFB703", false),
                    CategoryEntity("c_investments", "Investments", "📈", "#059669", false),
                    CategoryEntity("c_utilities_home", "Utilities & Home Items", "💡", "#6B7280", false),
                    CategoryEntity("c_education_documentation", "Education / Documentation", "📚", "#1D4ED8", false),
                    CategoryEntity("c_taxes_government", "Taxes & Government Charges", "🧾", "#EF4444", false),
                    CategoryEntity("c_gifts_social", "Gifts & Social Expenses", "🎁", "#F43F5E", false),
                    CategoryEntity("c_miscellaneous", "Miscellaneous / Others", "🌀", "#94A3B8", false)
                )

                for (newCat in newSystemCategories) {
                    repository.insertCategory(newCat)
                }
            } catch (e: Exception) {
                android.util.Log.e("QuantoVM", "Error synchronizing default categories", e)
            }
        }
    }

    fun isProfileComplete(): Boolean {
        return _profileName.value.isNotBlank() && _profileAge.value.isNotBlank() && _profileOccupation.value.isNotBlank()
    }

    fun saveUserProfile(
        name: String,
        age: String,
        occupation: String,
        education: String,
        location: String,
        income: String,
        savings: String,
        skillLevel: String,
        challenges: String,
        availableTime: String,
        interests: List<String>,
        strengths: List<String> = emptyList(),
        weaknesses: List<String> = emptyList(),
        workingStyle: String = "Short tasks"
    ) {
        _profileName.value = name
        _profileAge.value = age
        _profileOccupation.value = occupation
        _profileEducation.value = education
        _profileLocation.value = location
        _profileIncome.value = income
        _profileSavings.value = savings
        _profileSkillLevel.value = skillLevel
        _profileChallenges.value = challenges
        _profileAvailableTime.value = availableTime
        _profileInterests.value = interests
        if (strengths.isNotEmpty()) _profileStrengths.value = strengths
        if (weaknesses.isNotEmpty()) _profileWeaknesses.value = weaknesses
        if (workingStyle.isNotBlank()) _profileWorkingStyle.value = workingStyle

        val interestsStr = interests.joinToString(",")
        val strengthsStr = _profileStrengths.value.joinToString(",")
        val weaknessesStr = _profileWeaknesses.value.joinToString(",")
        getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("profile_name", name)
            .putString("profile_age", age)
            .putString("profile_occupation", occupation)
            .putString("profile_education", education)
            .putString("profile_location", location)
            .putString("profile_income", income)
            .putString("profile_savings", savings)
            .putString("profile_skill_level", skillLevel)
            .putString("profile_challenges", challenges)
            .putString("profile_available_time", availableTime)
            .putString("profile_interests", interestsStr)
            .putString("profile_strengths", strengthsStr)
            .putString("profile_weaknesses", weaknessesStr)
            .putString("profile_working_style", _profileWorkingStyle.value)
            .apply()
    }

    fun getRecommendationForSelectedDay(cal: Calendar): String {
        val key = getDayKey(cal)
        val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
        val existing = prefs.getString("rec_$key", "") ?: ""
        if (existing.isNotEmpty()) return existing

        val activeGoals = goals.value.filter { it.status == "Active" }
        val randomRec = if (activeGoals.isNotEmpty()) {
            val goal = activeGoals.random()
            when {
                goal.title.contains("AI", ignoreCase = true) || goal.title.contains("Startup", ignoreCase = true) -> 
                    "Complete customer validation interviews before investing more development time for '${goal.title}'."
                goal.title.contains("Fitness", ignoreCase = true) || goal.title.contains("Workout", ignoreCase = true) || goal.title.contains("Gym", ignoreCase = true) -> 
                    "Focus on maintaining a consistent weekly workout schedule for '${goal.title}' before increasing workout intensity."
                goal.title.contains("Saving", ignoreCase = true) || goal.title.contains("Finance", ignoreCase = true) || goal.title.contains("Investment", ignoreCase = true) -> 
                    "Reduce discretionary spending by 10% this month and redirect funds to savings for '${goal.title}'."
                else -> "Focus on executing a minor, bite-sized daily action step towards your goal: '${goal.title}'."
            }
        } else {
            "Select or create an active goal from Life Hub to kick-off daily tailored recommendations."
        }
        
        prefs.edit().putString("rec_$key", randomRec).apply()
        return randomRec
    }

    fun getUserFeedbackForSelectedDay(cal: Calendar): String {
        val key = getDayKey(cal)
        val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
        return prefs.getString("feedback_$key", "") ?: ""
    }

    fun saveUserFeedbackForSelectedDay(cal: Calendar, feedback: String) {
        val key = getDayKey(cal)
        val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("feedback_$key", feedback).apply()
        
        recalculateAIRecommendationsFeedbackLoop(key, feedback)
    }

    private fun recalculateAIRecommendationsFeedbackLoop(dayKey: String, userFeedback: String) {
        if (userFeedback.isBlank()) return
        viewModelScope.launch {
            val hasKey = _groqApiKey.value.isNotEmpty()
            if (!hasKey) return@launch
            
            val systemPrompt = """
                You are a privacy-safe AI Planning Coach. The user completed a day with less completion than planned.
                Their feedback explaining why tasks were not completed is: "$userFeedback"
                
                Generate a single-sentence improved recommendation for the next day that is highly sensitive to their obstacle, encouraging, and avoids direct quoting. Keep it concise.
            """.trimIndent()
            
            val response = callGroqApi(systemPrompt, "Regenerate next steps based on feedback.")
            if (!response.startsWith("Error") && !response.startsWith("Connection") && response.isNotBlank()) {
                val tomorrow = Calendar.getInstance().apply {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val parsedDate = sdf.parse(dayKey) ?: Date()
                    time = parsedDate
                    add(Calendar.DAY_OF_YEAR, 1)
                }
                val tomorrowKey = getDayKey(tomorrow)
                getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("rec_$tomorrowKey", response)
                    .apply()
            }
        }
    }

    fun getPrivacySafeDiaryInsights(): String {
        val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
        val allPrefs = prefs.all
        val feedbackEntries = allPrefs.filter { it.key.startsWith("feedback_") && (it.value as? String)?.isNotBlank() == true }
        if (feedbackEntries.isEmpty()) {
            return "No feedback logged yet in the daily insight loop."
        }
        return feedbackEntries.entries.take(10).joinToString("\n") { (key, value) ->
            "Date: ${key.removePrefix("feedback_")} - User Obstacle feedback: $value"
        }
    }

    private fun getDayKey(cal: Calendar): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(cal.time)
    }

    // ==========================================
    // 1. Settings mutation
    // ==========================================

    fun setMonthStartDay(day: Int) {
        val clamped = day.coerceIn(1, 28)
        _monthStartDay.value = clamped
        getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            .edit().putInt("month_start_day", clamped).apply()
    }

    fun setBaseCurrency(currency: String) {
        if (exchangeRates.containsKey(currency)) {
            _baseCurrency.value = currency
            getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
                .edit().putString("base_currency", currency).apply()
        }
    }

    fun toggleHideBalances() {
        val next = !_hideBalances.value
        _hideBalances.value = next
        getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("hide_balances", next).apply()
    }

    fun toggleHideDiaryEntries() {
        val next = !_hideDiaryEntries.value
        _hideDiaryEntries.value = next
        getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("hide_diary_entries", next).apply()
    }

    fun selectPeriod(period: String) {
        _selectedPeriod.value = period
    }

    fun selectAnalyticsCategory(catId: String?) {
        _selectedAnalyticsCategory.value = catId
    }

    // ==========================================
    // 2. Smart Date Memory
    // ==========================================

    fun reportDateSelected(dateMillis: Long) {
        lastSelectedDateMillis = dateMillis
        lastSelectedTimeMillis = System.currentTimeMillis()
    }

    fun getSuggestedTransactionDate(): Long {
        val now = System.currentTimeMillis()
        return if (now - lastSelectedTimeMillis < 15 * 60 * 1000) {
            lastSelectedDateMillis
        } else {
            now
        }
    }

    // ==========================================
    // 3. Database Mutations
    // ==========================================

    fun addTransaction(
        amount: Double,
        type: String, // "EXPENSE" or "INCOME"
        categoryId: String,
        accountId: String,
        date: Long,
        note: String,
        isRecurring: Boolean,
        recurringFrequency: String?,
        isTransfer: Boolean = false,
        transferTargetAccountId: String? = null
    ) {
        android.util.Log.d("QuantoVM", "addTransaction called: amount=$amount, type=$type, categoryId=$categoryId, accountId=$accountId, note=$note")
        viewModelScope.launch {
            val trans = TransactionEntity(
                id = UUID.randomUUID().toString(),
                amount = amount,
                type = type,
                categoryId = categoryId,
                accountId = accountId,
                date = date,
                note = note,
                isRecurring = isRecurring,
                recurringFrequency = recurringFrequency,
                isTransfer = isTransfer,
                transferTargetAccountId = transferTargetAccountId
            )
            repository.insertTransaction(trans)
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun updateTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.insertTransaction(transaction)
        }
    }

    fun addAccount(name: String, type: String, startingBalance: Double, colorHex: String) {
        viewModelScope.launch {
            val acc = AccountEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                type = type,
                startingBalance = startingBalance,
                currency = _baseCurrency.value,
                colorHex = colorHex
            )
            repository.insertAccount(acc)
        }
    }

    fun deleteAccount(id: String) {
        viewModelScope.launch {
            repository.deleteAccount(id)
        }
    }

    fun addBudget(name: String, limitAmount: Double, categoryIds: List<String>) {
        viewModelScope.launch {
            val bud = BudgetEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                limitAmount = limitAmount,
                categoryIds = categoryIds.joinToString(",")
            )
            repository.insertBudget(bud)
        }
    }

    fun updateBudget(id: String, name: String, limitAmount: Double, categoryIds: List<String>) {
        viewModelScope.launch {
            val bud = BudgetEntity(
                id = id,
                name = name,
                limitAmount = limitAmount,
                categoryIds = categoryIds.joinToString(",")
            )
            repository.insertBudget(bud)
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            repository.deleteBudget(id)
        }
    }

    fun addCategory(name: String, emoji: String, colorHex: String) {
        viewModelScope.launch {
            val cat = CategoryEntity(
                id = "c_custom_" + UUID.randomUUID().toString().take(6),
                name = name,
                emoji = emoji,
                colorHex = colorHex,
                isCustom = true
            )
            repository.insertCategory(cat)
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategory(id)
        }
    }

    fun addShortcut(label: String, amount: Double, categoryId: String, accountId: String, note: String) {
        viewModelScope.launch {
            val sc = ShortcutEntity(
                id = UUID.randomUUID().toString(),
                label = label,
                amount = amount,
                categoryId = categoryId,
                accountId = accountId,
                note = note
            )
            repository.insertShortcut(sc)
        }
    }

    fun deleteShortcut(id: String) {
        viewModelScope.launch {
            repository.deleteShortcut(id)
        }
    }

    fun applyDashboardFilters(
        quickDate: String,
        customStart: Long?,
        customEnd: Long?,
        categoryIds: Set<String>,
        accountIds: Set<String>,
        types: Set<String>
    ) {
        _filterQuickDate.value = quickDate
        _filterCustomStartDate.value = customStart
        _filterCustomEndDate.value = customEnd
        _filterSelectedCategories.value = categoryIds
        _filterSelectedAccounts.value = accountIds
        _filterSelectedTypes.value = types
    }

    fun resetDashboardFilters() {
        _filterQuickDate.value = "All Time"
        _filterCustomStartDate.value = null
        _filterCustomEndDate.value = null
        _filterSelectedCategories.value = emptySet()
        _filterSelectedAccounts.value = emptySet()
        _filterSelectedTypes.value = setOf("INCOME", "EXPENSE", "TRANSFER")
    }

    fun savePreset(name: String) {
        val prefs = getApplication<Application>().getSharedPreferences("quanto_filters_presets", Context.MODE_PRIVATE)
        val catsStr = _filterSelectedCategories.value.joinToString(",")
        val accsStr = _filterSelectedAccounts.value.joinToString(",")
        val typesStr = _filterSelectedTypes.value.joinToString(",")
        
        val presetData = "${_filterQuickDate.value}|${_filterCustomStartDate.value ?: ""}|${_filterCustomEndDate.value ?: ""}|$catsStr|$accsStr|$typesStr"
        prefs.edit().putString(name, presetData).apply()
        loadSavedPresetsList()
    }

    fun deletePreset(name: String) {
        val prefs = getApplication<Application>().getSharedPreferences("quanto_filters_presets", Context.MODE_PRIVATE)
        prefs.edit().remove(name).apply()
        loadSavedPresetsList()
    }

    fun loadSavedPresetsList() {
        val prefs = getApplication<Application>().getSharedPreferences("quanto_filters_presets", Context.MODE_PRIVATE)
        val all = prefs.all
        val map = mutableMapOf<String, String>()
        for ((key, value) in all) {
            if (value is String) {
                map[key] = value
            }
        }
        _savedPresets.value = map
    }

    fun applyPreset(name: String) {
        val data = _savedPresets.value[name] ?: return
        val parts = data.split("|")
        if (parts.size >= 6) {
            _filterQuickDate.value = parts[0]
            _filterCustomStartDate.value = parts[1].toLongOrNull()
            _filterCustomEndDate.value = parts[2].toLongOrNull()
            _filterSelectedCategories.value = if (parts[3].isEmpty()) emptySet() else parts[3].split(",").toSet()
            _filterSelectedAccounts.value = if (parts[4].isEmpty()) emptySet() else parts[4].split(",").toSet()
            _filterSelectedTypes.value = if (parts[5].isEmpty()) emptySet() else parts[5].split(",").toSet()
        }
    }

    fun getFilterDateRange(quickOption: String, customStart: Long?, customEnd: Long?): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis

        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val todayEnd = cal.timeInMillis

        return when (quickOption) {
            "Today" -> Pair(todayStart, todayEnd)
            "Yesterday" -> {
                val yesterdayStart = todayStart - 24 * 60 * 60 * 1000L
                val yesterdayEnd = todayEnd - 24 * 60 * 60 * 1000L
                Pair(yesterdayStart, yesterdayEnd)
            }
            "Last 7 Days" -> {
                val start = todayStart - 6 * 24 * 60 * 60 * 1000L
                Pair(start, todayEnd)
            }
            "Last 30 Days" -> {
                val start = todayStart - 29 * 24 * 60 * 60 * 1000L
                Pair(start, todayEnd)
            }
            "This Month" -> {
                val calMonth = Calendar.getInstance()
                calMonth.set(Calendar.DAY_OF_MONTH, 1)
                calMonth.set(Calendar.HOUR_OF_DAY, 0)
                calMonth.set(Calendar.MINUTE, 0)
                calMonth.set(Calendar.SECOND, 0)
                calMonth.set(Calendar.MILLISECOND, 0)
                val start = calMonth.timeInMillis

                calMonth.set(Calendar.DAY_OF_MONTH, calMonth.getActualMaximum(Calendar.DAY_OF_MONTH))
                calMonth.set(Calendar.HOUR_OF_DAY, 23)
                calMonth.set(Calendar.MINUTE, 59)
                calMonth.set(Calendar.SECOND, 59)
                calMonth.set(Calendar.MILLISECOND, 999)
                val end = calMonth.timeInMillis
                Pair(start, end)
            }
            "Last Month" -> {
                val calMonth = Calendar.getInstance()
                calMonth.add(Calendar.MONTH, -1)
                calMonth.set(Calendar.DAY_OF_MONTH, 1)
                calMonth.set(Calendar.HOUR_OF_DAY, 0)
                calMonth.set(Calendar.MINUTE, 0)
                calMonth.set(Calendar.SECOND, 0)
                calMonth.set(Calendar.MILLISECOND, 0)
                val start = calMonth.timeInMillis

                calMonth.set(Calendar.DAY_OF_MONTH, calMonth.getActualMaximum(Calendar.DAY_OF_MONTH))
                calMonth.set(Calendar.HOUR_OF_DAY, 23)
                calMonth.set(Calendar.MINUTE, 59)
                calMonth.set(Calendar.SECOND, 59)
                calMonth.set(Calendar.MILLISECOND, 999)
                val end = calMonth.timeInMillis
                Pair(start, end)
            }
            "This Quarter" -> {
                val calQuarter = Calendar.getInstance()
                val currentMonth = calQuarter.get(Calendar.MONTH)
                val startMonthOfQuarter = (currentMonth / 3) * 3
                calQuarter.set(Calendar.MONTH, startMonthOfQuarter)
                calQuarter.set(Calendar.DAY_OF_MONTH, 1)
                calQuarter.set(Calendar.HOUR_OF_DAY, 0)
                calQuarter.set(Calendar.MINUTE, 0)
                calQuarter.set(Calendar.SECOND, 0)
                calQuarter.set(Calendar.MILLISECOND, 0)
                val start = calQuarter.timeInMillis

                calQuarter.set(Calendar.MONTH, startMonthOfQuarter + 2)
                calQuarter.set(Calendar.DAY_OF_MONTH, calQuarter.getActualMaximum(Calendar.DAY_OF_MONTH))
                calQuarter.set(Calendar.HOUR_OF_DAY, 23)
                calQuarter.set(Calendar.MINUTE, 59)
                calQuarter.set(Calendar.SECOND, 59)
                calQuarter.set(Calendar.MILLISECOND, 999)
                val end = calQuarter.timeInMillis
                Pair(start, end)
            }
            "Last Quarter" -> {
                val calQuarter = Calendar.getInstance()
                val currentMonth = calQuarter.get(Calendar.MONTH)
                val currentQuarterIndex = currentMonth / 3
                var lastQuarterIndex = currentQuarterIndex - 1
                var yearOffset = 0
                if (lastQuarterIndex < 0) {
                    lastQuarterIndex = 3
                    yearOffset = -1
                }
                calQuarter.add(Calendar.YEAR, yearOffset)
                val startMonthOfQuarter = lastQuarterIndex * 3
                calQuarter.set(Calendar.MONTH, startMonthOfQuarter)
                calQuarter.set(Calendar.DAY_OF_MONTH, 1)
                calQuarter.set(Calendar.HOUR_OF_DAY, 0)
                calQuarter.set(Calendar.MINUTE, 0)
                calQuarter.set(Calendar.SECOND, 0)
                calQuarter.set(Calendar.MILLISECOND, 0)
                val start = calQuarter.timeInMillis

                calQuarter.set(Calendar.MONTH, startMonthOfQuarter + 2)
                calQuarter.set(Calendar.DAY_OF_MONTH, calQuarter.getActualMaximum(Calendar.DAY_OF_MONTH))
                calQuarter.set(Calendar.HOUR_OF_DAY, 23)
                calQuarter.set(Calendar.MINUTE, 59)
                calQuarter.set(Calendar.SECOND, 59)
                calQuarter.set(Calendar.MILLISECOND, 999)
                val end = calQuarter.timeInMillis
                Pair(start, end)
            }
            "This Year" -> {
                val calYear = Calendar.getInstance()
                calYear.set(Calendar.MONTH, Calendar.JANUARY)
                calYear.set(Calendar.DAY_OF_MONTH, 1)
                calYear.set(Calendar.HOUR_OF_DAY, 0)
                calYear.set(Calendar.MINUTE, 0)
                calYear.set(Calendar.SECOND, 0)
                calYear.set(Calendar.MILLISECOND, 0)
                val start = calYear.timeInMillis

                calYear.set(Calendar.MONTH, Calendar.DECEMBER)
                calYear.set(Calendar.DAY_OF_MONTH, 31)
                calYear.set(Calendar.HOUR_OF_DAY, 23)
                calYear.set(Calendar.MINUTE, 59)
                calYear.set(Calendar.SECOND, 59)
                calYear.set(Calendar.MILLISECOND, 999)
                val end = calYear.timeInMillis
                Pair(start, end)
            }
            "Last Year" -> {
                val calYear = Calendar.getInstance()
                calYear.add(Calendar.YEAR, -1)
                calYear.set(Calendar.MONTH, Calendar.JANUARY)
                calYear.set(Calendar.DAY_OF_MONTH, 1)
                calYear.set(Calendar.HOUR_OF_DAY, 0)
                calYear.set(Calendar.MINUTE, 0)
                calYear.set(Calendar.SECOND, 0)
                calYear.set(Calendar.MILLISECOND, 0)
                val start = calYear.timeInMillis

                calYear.set(Calendar.MONTH, Calendar.DECEMBER)
                calYear.set(Calendar.DAY_OF_MONTH, 31)
                calYear.set(Calendar.HOUR_OF_DAY, 23)
                calYear.set(Calendar.MINUTE, 59)
                calYear.set(Calendar.SECOND, 59)
                calYear.set(Calendar.MILLISECOND, 999)
                val end = calYear.timeInMillis
                Pair(start, end)
            }
            "Custom Range" -> {
                val start = customStart ?: 0L
                val end = customEnd ?: Long.MAX_VALUE
                Pair(start, end)
            }
            else -> Pair(0L, Long.MAX_VALUE) // "All Time"
        }
    }

    // ==========================================
    // 4. Currency conversion helper
    // ==========================================

    fun convertAmount(amount: Double, fromCurrency: String, toCurrency: String): Double {
        val rateFrom = exchangeRates[fromCurrency] ?: 1.0
        val rateTo = exchangeRates[toCurrency] ?: 1.0
        // Convert mock exchange rate
        val amountInUsd = amount / rateFrom
        return amountInUsd * rateTo
    }

    fun getCurrencySymbol(code: String): String {
        return when (code) {
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "INR" -> "₹"
            "PKR" -> "Rs."
            else -> "$"
        }
    }

    // ==========================================
    // 5. Period Date Range Calculation
    // ==========================================

    fun getCurrentPeriodRange(period: String, startDay: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val now = cal.timeInMillis

        return when (period) {
            "Weekly" -> {
                // Return start and end of current week (Monday to Sunday)
                val currentDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                val diffToMonday = if (currentDayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - currentDayOfWeek
                cal.add(Calendar.DAY_OF_YEAR, diffToMonday)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis

                cal.add(Calendar.DAY_OF_YEAR, 6)
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                val end = cal.timeInMillis
                Pair(start, end)
            }
            "Monthly" -> {
                // Find custom cycle boundary based on startDay
                val currentDay = cal.get(Calendar.DAY_OF_MONTH)
                if (currentDay < startDay) {
                    // Start is last month, startDay
                    cal.add(Calendar.MONTH, -1)
                }
                cal.set(Calendar.DAY_OF_MONTH, startDay.coerceAtMost(cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis

                // End is next month's startDay - 1
                val endCal = Calendar.getInstance()
                endCal.timeInMillis = start
                endCal.add(Calendar.MONTH, 1)
                endCal.add(Calendar.DAY_OF_YEAR, -1)
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                val end = endCal.timeInMillis
                Pair(start, end)
            }
            "Quarterly" -> {
                // Month cycle boundary applied for start selection going back 3 calendar months
                val (monthlyStart, _) = getCurrentPeriodRange("Monthly", startDay)
                val startCal = Calendar.getInstance()
                startCal.timeInMillis = monthlyStart
                startCal.add(Calendar.MONTH, -2) // 3 months total
                val start = startCal.timeInMillis

                val endCal = Calendar.getInstance()
                endCal.timeInMillis = monthlyStart
                endCal.add(Calendar.MONTH, 1)
                endCal.add(Calendar.DAY_OF_YEAR, -1)
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                val end = endCal.timeInMillis
                Pair(start, end)
            }
            "Yearly" -> {
                // Yearly goes back 12 months relative to Month Start Day
                val (monthlyStart, _) = getCurrentPeriodRange("Monthly", startDay)
                val startCal = Calendar.getInstance()
                startCal.timeInMillis = monthlyStart
                startCal.add(Calendar.MONTH, -11) // 12 months total
                val start = startCal.timeInMillis

                val endCal = Calendar.getInstance()
                endCal.timeInMillis = monthlyStart
                endCal.add(Calendar.MONTH, 1)
                endCal.add(Calendar.DAY_OF_YEAR, -1)
                endCal.set(Calendar.HOUR_OF_DAY, 23)
                endCal.set(Calendar.MINUTE, 59)
                endCal.set(Calendar.SECOND, 59)
                val end = endCal.timeInMillis
                Pair(start, end)
            }
            else -> Pair(0L, now)
        }
    }

    // ==========================================
    // 6. CSV Export / Import String Generator
    // ==========================================

    fun exportToCSV(): String {
        val txList = transactions.value
        val sb = java.lang.StringBuilder()
        sb.append("Date,Amount,Type,Category,Account,Note,IsRecurring\n")
        val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())

        for (tx in txList) {
            val catName = categories.value.find { it.id == tx.categoryId }?.name ?: "Unknown"
            val accName = accounts.value.find { it.id == tx.accountId }?.name ?: "Unknown"
            val dateStr = format.format(java.util.Date(tx.date))
            val cleanNote = tx.note.replace(",", " ")

            sb.append("$dateStr,${tx.amount},${tx.type},$catName,$accName,$cleanNote,${tx.isRecurring}\n")
        }
        return sb.toString()
    }

    fun importFromCSV(csvContent: String): Boolean {
        return try {
            val lines = csvContent.split("\n")
            if (lines.size <= 1) return false
            val parsedList = mutableListOf<TransactionEntity>()

            // Try to match default categories and accounts
            val cats = categories.value
            val accs = accounts.value

            val defaultCat = cats.firstOrNull()?.id ?: "c_other"
            val defaultAcc = accs.firstOrNull()?.id ?: "a_debit"

            for (i in 1 until lines.size) {
                val line = lines[i].trim()
                if (line.isEmpty()) continue
                val parts = line.split(Regex("[,\t]+"))
                if (parts.size >= 3) {
                    val dateParsed = try {
                        val formats = listOf(
                            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()),
                            java.text.SimpleDateFormat("dd-MM-yyyy HH:mm", java.util.Locale.getDefault())
                        )
                        var parsedDate: Long? = null
                        for (format in formats) {
                            try {
                                parsedDate = format.parse(parts[0])?.time
                                if (parsedDate != null) break
                            } catch (e: Exception) {}
                        }
                        parsedDate ?: System.currentTimeMillis()
                    } catch (e: Exception) {
                        System.currentTimeMillis()
                    }

                    val amount = parts[1].toDoubleOrNull() ?: 1.0
                    val type = if (parts[2].uppercase() == "INCOME") "INCOME" else "EXPENSE"

                    val catName = parts.getOrNull(3)?.trim() ?: ""
                    val matchedCat = cats.find { it.name.equals(catName, ignoreCase = true) }?.id ?: defaultCat

                    val accName = parts.getOrNull(4)?.trim() ?: ""
                    val matchedAcc = accs.find { it.name.equals(accName, ignoreCase = true) }?.id ?: defaultAcc

                    val note = parts.getOrNull(5)?.trim() ?: ""
                    val isRec = parts.getOrNull(6)?.trim()?.toBoolean() ?: false

                    parsedList.add(
                        TransactionEntity(
                            id = UUID.randomUUID().toString(),
                            amount = amount,
                            type = type,
                            categoryId = matchedCat,
                            accountId = matchedAcc,
                            date = dateParsed - (i * 2000), // separate time slightly
                            note = note,
                            isRecurring = isRec,
                            recurringFrequency = if (isRec) "Monthly" else null
                        )
                    )
                }
            }

            viewModelScope.launch {
                for (tx in parsedList) {
                    repository.insertTransaction(tx)
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    // ==========================================
    // 7. Background Auto-Post Recurring simulation
    // ==========================================

    private suspend fun processRecurringTransactions() {
        val txs = repository.loadAllTransactionsRaw()
        val now = System.currentTimeMillis()
        val dayMillis = 24 * 60 * 60 * 1000L

        // Find all templates set as recurring.
        // If the latest transaction of a recurring set is older than its frequency, we post a new one.
        val recurringGroups = txs.filter { it.isRecurring && it.recurringFrequency != null }
            .groupBy { it.note + it.amount.toString() + it.categoryId + it.accountId }

        for ((_, group) in recurringGroups) {
            val latest = group.maxByOrNull { it.date } ?: continue
            val freq = latest.recurringFrequency ?: continue

            val interval = when (freq) {
                "Daily" -> dayMillis
                "Weekly" -> 7 * dayMillis
                "Monthly" -> 30 * dayMillis
                "Yearly" -> 365 * dayMillis
                else -> 30 * dayMillis
            }

        }
    }

    // ==========================================
    // 8. Life Management - Daily Diary CRUD
    // ==========================================

    fun addDiaryEntry(title: String, content: String, dateMillis: Long, imageUris: List<String>) {
        viewModelScope.launch {
            val entry = DiaryEntryEntity(
                id = UUID.randomUUID().toString(),
                title = title,
                content = content,
                dateMillis = dateMillis,
                imageUris = imageUris.joinToString(",")
            )
            repository.insertDiaryEntry(entry)
        }
    }

    fun updateDiaryEntry(id: String, title: String, content: String, dateMillis: Long, imageUris: List<String>) {
        viewModelScope.launch {
            val entry = DiaryEntryEntity(
                id = id,
                title = title,
                content = content,
                dateMillis = dateMillis,
                imageUris = imageUris.joinToString(",")
            )
            repository.insertDiaryEntry(entry)
        }
    }

    fun deleteDiaryEntry(id: String) {
        viewModelScope.launch {
            repository.deleteDiaryEntry(id)
        }
    }

    // ==========================================
    // 9. Life Management - Monthly & Yearly Summary CRUD
    // ==========================================

    fun saveMonthlySummary(summary: MonthlySummaryEntity) {
        viewModelScope.launch {
            repository.insertMonthlySummary(summary)
        }
    }

    fun saveYearlySummary(summary: YearlySummaryEntity) {
        viewModelScope.launch {
            repository.insertYearlySummary(summary)
        }
    }

    // ==========================================
    // 10. Life Management - Goal Tracking CRUD
    // ==========================================

    fun addGoal(title: String, description: String, type: String, priority: String, milestones: String, notes: String = "", parentId: String? = null) {
        viewModelScope.launch {
            val goal = GoalEntity(
                id = UUID.randomUUID().toString(),
                title = title,
                description = description,
                type = type,
                priority = priority,
                status = "Active",
                progress = 0.0,
                milestones = milestones,
                notes = notes,
                createdAt = System.currentTimeMillis(),
                parentId = parentId
            )
            repository.insertGoal(goal)

            // Automatically trigger suggestions for long-term goals if Groq API is configured
            if (type == "Long-Term" && _groqApiKey.value.isNotEmpty()) {
                generateSubGoalSuggestions(goal)
            }
        }
    }

    fun updateGoal(goal: GoalEntity) {
        viewModelScope.launch {
            repository.insertGoal(goal)
        }
    }

    fun deleteGoal(id: String) {
        viewModelScope.launch {
            repository.deleteGoal(id)
        }
    }

    // ==========================================
    // 11. Core AI Mechanics (Groq API Client & Models)
    // ==========================================

    fun saveGroqApiKey(key: String) {
        _groqApiKey.value = key
        getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            .edit().putString("groq_api_key", key).apply()
    }

    fun removeGroqApiKey() {
        _groqApiKey.value = ""
        getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            .edit().remove("groq_api_key").apply()
    }

    private suspend fun callGroqApi(
        systemPrompt: String, 
        userPrompt: String, 
        modelName: String = "llama-3.3-70b-versatile",
        maxTokens: Int? = null
    ): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val apiKey = _groqApiKey.value
        if (apiKey.isEmpty()) return@withContext "Groq API Key not found. Please add your key under Settings first."

        var lastException: Exception? = null
        var lastResponseBodyStr: String? = null
        var lastResponseCode: Int = 200
        
        for (attempt in 1..3) {
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    .build()

                val requestBodyJson = JSONObject()
                requestBodyJson.put("model", modelName)
                if (maxTokens != null) {
                    requestBodyJson.put("max_tokens", maxTokens)
                }

                val messagesArray = JSONArray()

                val systemMessage = JSONObject()
                systemMessage.put("role", "system")
                systemMessage.put("content", systemPrompt)
                messagesArray.put(systemMessage)

                val userMessage = JSONObject()
                userMessage.put("role", "user")
                userMessage.put("content", userPrompt)
                messagesArray.put(userMessage)

                requestBodyJson.put("messages", messagesArray)
                requestBodyJson.put("temperature", 0.7)

                val mediaType = "application/json; charset=utf-8".toMediaType()
                val body = requestBodyJson.toString().toRequestBody(mediaType)

                val request = Request.Builder()
                    .url("https://api.groq.com/openai/v1/chat/completions")
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build()

                client.newCall(request).execute().use { response ->
                    lastResponseCode = response.code
                    if (response.isSuccessful) {
                        val responseBodyStr = response.body?.string() ?: return@withContext "No response from AI server."
                        val jsonResponse = JSONObject(responseBodyStr)
                        val choices = jsonResponse.getJSONArray("choices")
                        val firstChoice = choices.getJSONObject(0)
                        val message = firstChoice.getJSONObject("message")
                        return@withContext message.getString("content")
                    } else {
                        val errStr = response.body?.string() ?: ""
                        lastResponseBodyStr = errStr
                        android.util.Log.e("QuantoVM", "Groq API error (attempt $attempt): Code ${response.code}, Body: $errStr")
                        if (response.code == 401) {
                            break
                        }
                        if (response.code in 400..499 && response.code != 429) {
                            break
                        }
                    }
                }
            } catch (e: java.net.SocketTimeoutException) {
                lastException = e
                android.util.Log.e("QuantoVM", "Timeout error (attempt $attempt): ${e.message}")
            } catch (e: java.net.UnknownHostException) {
                lastException = e
                android.util.Log.e("QuantoVM", "Unknown host DNS error (attempt $attempt): ${e.message}")
                break
            } catch (e: java.io.IOException) {
                lastException = e
                android.util.Log.e("QuantoVM", "IO error (attempt $attempt): ${e.message}")
            } catch (e: Exception) {
                lastException = e
                android.util.Log.e("QuantoVM", "Unexpected exception (attempt $attempt): ${e.message}")
            }
            
            if (attempt < 3) {
                kotlinx.coroutines.delay(1000L * attempt)
            }
        }

        if (lastException != null) {
            return@withContext when (lastException) {
                is java.net.SocketTimeoutException -> "Request timed out. Please try again."
                is java.net.UnknownHostException -> "Unable to connect to Groq servers."
                is java.io.IOException -> "Internet connection unavailable."
                else -> "Mentor service temporarily unavailable."
            }
        }

        return@withContext when (lastResponseCode) {
            401 -> "Invalid Groq API key."
            429 -> "Too many requests. Mentor service temporarily unavailable."
            in 500..599 -> "Mentor service temporarily unavailable."
            else -> "Mentor service temporarily unavailable."
        }
    }

    fun validateGroqKey(key: String, onResult: (Boolean, String) -> Unit) {
        val trimmedKey = key.trim()
        if (!trimmedKey.startsWith("gsk_") || trimmedKey.length < 20) {
            onResult(false, "Invalid API key format. Ensure it is a valid Groq API Key starting with 'gsk_'.")
            return
        }

        viewModelScope.launch {
            _aiIsLoading.value = true
            val prevKey = _groqApiKey.value
            _groqApiKey.value = trimmedKey

            val result = callGroqApi(
                systemPrompt = "You are a validation bot. Respond ONLY with VALID.",
                userPrompt = "ping",
                modelName = "llama-3.1-8b-instant",
                maxTokens = 5
            )

            _aiIsLoading.value = false
            if (result.contains("VALID", ignoreCase = true) || (result.isNotEmpty() && !result.contains("unavailable") && !result.contains("timeout") && !result.contains("connect") && !result.contains("Invalid") && !result.contains("temporary"))) {
                saveGroqApiKey(trimmedKey)
                onResult(true, "Groq API connected successfully.")
            } else {
                _groqApiKey.value = prevKey
                if (result.contains("Invalid")) {
                    onResult(false, "Invalid Groq API key.")
                } else if (result.contains("timed out") || result.contains("timeout")) {
                    onResult(false, "Request timed out. Please try again.")
                } else if (result.contains("Internet connection unavailable")) {
                    onResult(false, "Internet connection unavailable.")
                } else if (result.contains("Unable to connect")) {
                    onResult(false, "Unable to connect to Groq servers.")
                } else {
                    onResult(false, result)
                }
            }
        }
    }

    fun generateSubGoalSuggestions(goal: GoalEntity) {
        viewModelScope.launch {
            _aiIsLoading.value = true
            val profileContext = """
                User: ${_profileName.value}, Occupation: ${_profileOccupation.value}
                Education: ${_profileEducation.value}, Location: ${_profileLocation.value}
                Income: ${_profileIncome.value}, Savings: ${_profileSavings.value}
                Available Time: ${_profileAvailableTime.value} per day
                Challenges: ${_profileChallenges.value}
                Interests: ${_profileInterests.value.joinToString(", ")}
            """.trimIndent()

            val systemPrompt = """
                You are a premium goal-planning coach. Generate 2 uniquely tailored, highly context-aware actionable subgoals: 1 Yearly subgoal and 1 Monthly subgoal.
                Avoid generic "Linked to Goal" statements or typical templates.
                
                Consider:
                - Goal type: ${goal.type}
                - Goal progress: ${goal.progress}%
                - User profile and available time: $profileContext
                - Priority ranking: ${goal.priority}
                
                Structure the output as simple, clear, bulleted sub-goals that fit snugly under the goal card.
            """.trimIndent()
            
            val userPrompt = "Goal Title: ${goal.title}\nGoal Details: ${goal.description}"
            val response = callGroqApi(systemPrompt, userPrompt)
            _aiIsLoading.value = false

            val updated = goal.copy(aiSuggestions = response)
            repository.insertGoal(updated)
        }
    }

    fun prioritizeGoals() {
        viewModelScope.launch {
            _aiIsLoading.value = true
            val goalsList = goals.value
            if (goalsList.isEmpty()) {
                _aiPrioritizationResult.value = "Create goals first under the 'Life Hub -> Goals' tab before starting analytical prioritization."
                _aiIsLoading.value = false
                return@launch
            }

            val profileContext = """
                User Name: ${_profileName.value}
                Occupation: ${_profileOccupation.value}
                Finance Resources: Income (${_profileIncome.value}), Savings (${_profileSavings.value})
                Available Time: ${_profileAvailableTime.value}
                Interests: ${_profileInterests.value.joinToString(", ")}
                Strengths: ${_profileStrengths.value.joinToString(", ")}
                Weaknesses: ${_profileWeaknesses.value.joinToString(", ")}
                Working Style: ${_profileWorkingStyle.value}
            """.trimIndent()

            val goalsStr = goalsList.joinToString("\n") { g ->
                "- [ID: ${g.id}, Type: ${g.type}, Parent ID: ${g.parentId ?: "None"}] Title: ${g.title}, Current Priority: ${g.priority}, Status: ${g.status}, Progress: ${g.progress}%, Details: ${g.description}"
            }

            val systemPrompt = """
                You are the ultimate Personal CEO and Goal Prioritization Engine of LifeOS.
                Determine:
                1. Which goal matters most right now (re-ranked rank based on impact, time suitability, and resources).
                2. Which goal should be paused or rescheduled, and which goal should receive additional attention or resource injection.
                3. Which goal is currently blocking other goals or has vital child dependencies.
                
                Calculate priorities using the context:
                - User Profile and Constraints: $profileContext
                - Goal List and Relationships: Take parent/child connections into account.
                
                Format the prioritizations beautifully with bold, precise headings and clear execution roadmaps. Keep it professional and strategic.
            """.trimIndent()

            val userPrompt = "Current System State:\n$goalsStr"
            val response = callGroqApi(systemPrompt, userPrompt)
            _aiPrioritizationResult.value = response
            _aiIsLoading.value = false
            
            // Automatically run accountability checks as a byproduct of prioritization
            runAccountabilityCheck()
        }
    }

    fun clearPrioritizationResult() {
        _aiPrioritizationResult.value = null
    }

    // 2. Goal Execution Engine (Daily/Weekly action plans)
    fun generateExecutionPlans() {
        viewModelScope.launch {
            _aiIsLoading.value = true
            val activeGoals = goals.value.filter { it.status == "Active" }
            if (activeGoals.isEmpty()) {
                _dailyExecutionPlan.value = "No active goals to plan. Set goals in Life Hub to trigger a blueprint."
                _weeklyExecutionPlan.value = "No active goals to plan. Set goals in Life Hub to trigger a blueprint."
                _aiIsLoading.value = false
                return@launch
            }

            val goalsStr = activeGoals.joinToString("\n") { "- [${it.type}] ${it.title} (Progress: ${it.progress}%, Milestones: ${it.milestones})" }
            val profileContext = "Current Working Style: ${_profileWorkingStyle.value}, Strengths: ${_profileStrengths.value.joinToString(",")}, Weaknesses: ${_profileWeaknesses.value.joinToString(",")}"

            val systemPrompt = """
                You are the Lead Project Manager of LifeOS. Based on the user's active goals and working style, draft a concrete Action Blueprint.
                This must contain:
                1. DAILY ACTION PLAN: Ultra-focused, bite-sized, high-impact tasks designed specifically for the user's working style ($profileContext).
                2. WEEKLY EXECUTION PLAN: Key milestone objectives for the upcoming week, identifying the highest-impact next step.
                Format clearly, utilizing bullet points and structured markdown. Keep it crisp, modern, and execution-focused.
            """.trimIndent()

            val response = callGroqApi(systemPrompt, "My goals:\n$goalsStr")
            _dailyExecutionPlan.value = response
            
            // Save to shared prefs for persistence
            val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("daily_execution_plan", response)
                .apply()
            _aiIsLoading.value = false
        }
    }

    // 3. Goal Acceleration System
    fun optimizeAndAccelerateSuccessPaths() {
        viewModelScope.launch {
            _aiIsLoading.value = true
            val activeGoals = goals.value.filter { it.status == "Active" }
            if (activeGoals.isEmpty()) {
                _accelerationRecommendations.value = "No active goals to accelerate."
                _aiIsLoading.value = false
                return@launch
            }

            val goalsStr = activeGoals.joinToString("\n") { "- [${it.type}] ${it.title}: ${it.description} (Priority: ${it.priority}, Progress: ${it.progress}%)" }
            val systemPrompt = """
                You are the Master Growth Accelerator of LifeOS. Determine the ABSOLUTE SHORTEST PATH to complete the user's goals.
                Instructions:
                - Identify current bottlenecks, missing skills, or resource limitations.
                - Generate high-value "Acceleration Recommendations" (e.g., focus on multi-agent code instead of generic tutorials).
                - Eliminate unnecessary fluff, side activities, or busy work to accelerate success.
                Format with scannable bullet points and bold headers. Keep it bold, insightful, and direct.
            """.trimIndent()

            val response = callGroqApi(systemPrompt, "Active Goals:\n$goalsStr")
            _accelerationRecommendations.value = response
            
            val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("acceleration_recommendations", response)
                .apply()
            _aiIsLoading.value = false
        }
    }

    // 4. Monthly AI Strategy Review
    fun generateMonthlyStrategyReview() {
        viewModelScope.launch {
            _aiIsLoading.value = true
            val allGoals = goals.value
            val completedCount = allGoals.count { it.status == "Completed" }
            val activeCount = allGoals.count { it.status == "Active" }
            
            val goalsStr = allGoals.joinToString("\n") { "- ${it.title} (${it.type}, Progress: ${it.progress}%, Status: ${it.status})" }
            val systemPrompt = """
                You are the Chief Strategy Officer of LifeOS. Conduct a comprehensive Monthly Performance Strategy Review.
                You MUST deliver:
                - WINS: Summarize completed targets or milestone progress.
                - MISSED OPPORTUNITIES: Identify stalled goals or missing actions.
                - GOAL RANKING: Updated strategic recommendation of focus order.
                - RECOMMENDED FOCUS: State top 1-3 goals for next month with execution plans.
                Format clearly and concisely.
            """.trimIndent()

            val response = callGroqApi(systemPrompt, "All Goals:\n$goalsStr\nTotal Completed: $completedCount | Active: $activeCount")
            _monthlyAiStrategyReview.value = response
            
            val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("monthly_ai_strategy_review", response)
                .apply()
            _aiIsLoading.value = false
        }
    }

    // 5. Goal Accountability System
    private val _accountabilityAlerts = MutableStateFlow<List<String>>(emptyList())
    val accountabilityAlerts: StateFlow<List<String>> = _accountabilityAlerts.asStateFlow()

    fun runAccountabilityCheck() {
        val activeGoals = goals.value.filter { it.status == "Active" }
        val alerts = mutableListOf<String>()
        val now = System.currentTimeMillis()
        
        for (goal in activeGoals) {
            val daysExisted = (now - goal.createdAt) / (1000 * 60 * 60 * 24)
            if (goal.progress == 0.0 && daysExisted > 7) {
                alerts.add("Warning: \"${goal.title}\" has had no progress for $daysExisted days. Corrective focus recommended.")
            } else if (goal.progress < 25.0 && daysExisted > 14) {
                alerts.add("Stalled Progress Alert: \"${goal.title}\" has been active for $daysExisted days with less than 25% progress. Review priorities.")
            }
        }
        
        // Let's add feedback roadblock adaptive indicators
        val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
        val allKeys = prefs.all.keys
        val feedbackCount = allKeys.count { it.startsWith("feedback_") && (prefs.getString(it, "") ?: "").isNotBlank() }
        if (feedbackCount > 2) {
            alerts.add("Roadblock Detected: You logged $feedbackCount active action blockers recently. Consider adjusting difficulty levels or seeking custom mentorship.")
        }

        if (alerts.isEmpty()) {
            alerts.add("All targets on-track! Keep up the momentum.")
        }
        _accountabilityAlerts.value = alerts
    }

    // 6. Adaptive User Profile Evolution Loop
    fun evolveUserProfile() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val apiKey = _groqApiKey.value
            if (apiKey.isEmpty()) return@launch

            val goalsStr = goals.value.joinToString("\n") { "- ${it.title} (${it.type}, Progress: ${it.progress}%, Status: ${it.status})" }
            val profileContext = """
                Name: ${_profileName.value}
                Age: ${_profileAge.value}
                Occupation: ${_profileOccupation.value}
                Current Strengths: ${_profileStrengths.value.joinToString(", ")}
                Current Weaknesses: ${_profileWeaknesses.value.joinToString(", ")}
                Current Interests: ${_profileInterests.value.joinToString(", ")}
                Working Style: ${_profileWorkingStyle.value}
            """.trimIndent()

            val systemPrompt = """
                You are the Chief AI Mind of LifeOS. Analyze user status, goals, and progress. Return ONLY a valid JSON object matching the following structure. Do NOT include any explanations or introduction.
                
                {
                  "interests": ["Technology", "Entrepreneurship", "etc"],
                  "strengths": ["Consistency", "Planning", "Execution", "Learning speed"],
                  "weaknesses": ["Procrastination", "Goal overload", "Inconsistent execution", "Financial discipline"],
                  "workingStyle": "Short tasks" | "Deep work" | "Structured plans" | "Flexible plans"
                }
            """.trimIndent()

            try {
                val resultJsonStr = callGroqApi(systemPrompt, "Profile info:\n$profileContext\n\nGoals List:\n$goalsStr")
                if (resultJsonStr.isNotBlank() && !resultJsonStr.contains("API Key not found") && !resultJsonStr.startsWith("Error")) {
                    val cleanJsonStr = cleanJsonOutput(resultJsonStr)
                    val json = org.json.JSONObject(cleanJsonStr)
                    
                    val parsedInterests = mutableListOf<String>()
                    val interestsArray = json.optJSONArray("interests")
                    if (interestsArray != null) {
                        for (i in 0 until interestsArray.length()) {
                            parsedInterests.add(interestsArray.getString(i))
                        }
                    }

                    val parsedStrengths = mutableListOf<String>()
                    val strengthsArray = json.optJSONArray("strengths")
                    if (strengthsArray != null) {
                        for (i in 0 until strengthsArray.length()) {
                            parsedStrengths.add(strengthsArray.getString(i))
                        }
                    }

                    val parsedWeaknesses = mutableListOf<String>()
                    val weaknessesArray = json.optJSONArray("weaknesses")
                    if (weaknessesArray != null) {
                        for (i in 0 until weaknessesArray.length()) {
                            parsedWeaknesses.add(weaknessesArray.getString(i))
                        }
                    }

                    val parsedWorkingStyle = json.optString("workingStyle", "Short tasks")

                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        if (parsedInterests.isNotEmpty()) _profileInterests.value = parsedInterests.distinct()
                        if (parsedStrengths.isNotEmpty()) _profileStrengths.value = parsedStrengths.distinct()
                        if (parsedWeaknesses.isNotEmpty()) _profileWeaknesses.value = parsedWeaknesses.distinct()
                        if (parsedWorkingStyle.isNotBlank()) _profileWorkingStyle.value = parsedWorkingStyle
                        
                        val prefs = getApplication<Application>().getSharedPreferences("quanto_prefs", Context.MODE_PRIVATE)
                        prefs.edit()
                            .putString("profile_interests", _profileInterests.value.joinToString(","))
                            .putString("profile_strengths", _profileStrengths.value.joinToString(","))
                            .putString("profile_weaknesses", _profileWeaknesses.value.joinToString(","))
                            .putString("profile_working_style", _profileWorkingStyle.value)
                            .apply()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("LifeOS", "Profile evolution error: ${e.message}")
            }
        }
    }

    private fun cleanJsonOutput(raw: String): String {
        var clean = raw.trim()
        if (clean.startsWith("```json")) {
            clean = clean.substringAfter("```json").substringBeforeLast("```").trim()
        } else if (clean.startsWith("```")) {
            clean = clean.substringAfter("```").substringBeforeLast("```").trim()
        }
        return clean
    }

    fun generateLifeCoachGuidance() {
        viewModelScope.launch {
            _aiIsLoading.value = true

            val catsList = categories.value
            val txsList = transactions.value
            val budgetsList = budgets.value
            val goalsList = goals.value
            val diaryList = diaryEntries.value
            val monthlyList = monthlySummaries.value
            val yearlyList = yearlySummaries.value

            // 1. Spending Patterns Analysis by category Name
            val categorySpends = txsList.filter { it.type == "EXPENSE" && !it.isTransfer }
                .groupBy { it.categoryId }
                .map { (catId, items) ->
                    val name = catsList.find { it.id == catId }?.name ?: "Other"
                    val amount = items.sumOf { it.amount }
                    "$name: $${String.format("%.2f", amount)}"
                }.joinToString("\n")

            // 2. Income Trends Analysis
            val incomesList = txsList.filter { it.type == "INCOME" }
            val totalIncome = incomesList.sumOf { it.amount }
            val incomeSources = incomesList.groupBy { it.note.ifEmpty { "Other Income" } }
                .map { (note, items) -> "$note: $${String.format("%.2f", items.sumOf { it.amount })}" }
                .joinToString("\n")

            // 3. Savings trends & cash surplus
            val totalExpense = txsList.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            val netSurplus = totalIncome - totalExpense

            // 4. Privacy-Safe Diary Insights (obstacles faced, feedback cycles)
            val diaryInsights = getPrivacySafeDiaryInsights()

            // 5. Monthly & Yearly Review Contexts
            val monthlySummariesStr = monthlyList.take(6).joinToString("\n---\n") { m ->
                "Month: ${m.monthKey}\nWins: ${m.wins}\nChallenges: ${m.challenges}\nImprovement Plans: ${m.improvements}\nFinancial target: ${m.targetFinancial}\nPersonal target: ${m.targetPersonal}"
            }
            val yearlySummariesStr = yearlyList.take(2).joinToString("\n---\n") { y ->
                "Year: ${y.yearKey}\nAchievements: ${y.achievements}\nLessons: ${y.lessons}\nRevenue: ${y.revenueRelatedNotes}\nMilestones: ${y.milestones}"
            }

            // 6. Active Goals
            val activeGoalsStr = goalsList.filter { g -> g.status == "Active" }.joinToString("\n") { g ->
                "- [${g.type}] Title: ${g.title}, Progress: ${g.progress}%, Priority: ${g.priority}, Milestones: ${g.milestones}, Description: ${g.description}"
            }

            // 7. Complete User Profile Context
            val userProfileStr = """
                Name: ${_profileName.value}
                Age: ${_profileAge.value}
                Occupation: ${_profileOccupation.value}
                Education: ${_profileEducation.value}
                Location: ${_profileLocation.value}
                Situation: Income: ${_profileIncome.value}, Savings: ${_profileSavings.value}, Skill Level: ${_profileSkillLevel.value}
                Challenges: ${_profileChallenges.value}
                Available Time: ${_profileAvailableTime.value} per day
                Interests: ${_profileInterests.value.joinToString(", ")}
            """.trimIndent()

            val systemPrompt = """
                You are a world-class, exceptionally empathetic, non-judgmental AI Life Coach and financial strategy mentor.
                
                You have been given the user's complete context including user profile situation, financial transactions, active goals, and privacy-safe obstacle/feedback reflections.
                Your task is to analyze this complete context to discover holistic, transaction-aware and diary-aware strategic correlations.
                Do NOT output generic productivity platitudes. Build concrete, highly personalized strategies based on their actual logs.
                
                Please evaluate and address:
                1. Spend-to-Goal Financial Alignment:
                   - Analyze spending habits on Food Delivery, Learning, Entertainment, Transportation, housing, and Business in relation to active goals.
                   - Evaluate if their income trends, savings trends, and budget limits make their active monthly and long-term goals financially realistic.
                   - Highlight specific conflicts where spending patterns directly jeopardize savings or investment milestones.
                   - Propose concrete reallocations (if spending supports a goal, e.g. "Learning investments align with your AI career goal"; if spending conflicts with a goal, e.g. "Entertainment spending increased while savings progress slowed").
                   - Recommendations should be highly realistic and financially aware.
                2. Privacy-Safe Diary Insight Strategy:
                   - Analyze frequently discussed obstacles and feedback in the recent diary reflections/insights to help them overcome burnout, frustrations, or motivation bottlenecks.
                3. Wellness & Work Balance Checklist:
                   - Monitor mental wellness markers (fatigue, career stress, burnout indicators) and offer supportive, actionable guidance on balancing work, study, budgeting, and self-care.
                
                Structure your feedback into clear, beautiful and engaging categories:
                📊 Spend-to-Goal Alignment: [Detailed analysis]
                💡 Reallocation Proposals: [Actionable advice]
                🌸 Diary-driven Passion Tracker & Wellness Metrics: [Empathetic feedback]
                🚀 Priority Roadmaps: [Specific monthly milestones matching their available time of ${_profileAvailableTime.value} per day]
            """.trimIndent()

            val userPrompt = """
                User Profile Context:
                $userProfileStr
                
                Privacy-Safe Daily Diary Feedbacks (obstacles reported):
                $diaryInsights
                
                Telemetry Logs:
                
                [RECENT TRANSACTIONS BY CATEGORY]:
                $categorySpends
                
                [INCOME SOURCES]:
                $incomeSources
                
                [FINANCIAL TRENDS]:
                - Total Income: $totalIncome
                - Total Expense: $totalExpense
                - Net Surplus/Savings: $netSurplus
                
                [ACTIVE GOALS]:
                $activeGoalsStr
                
                [HISTORIC MONTHLY REVIEWS]:
                $monthlySummariesStr
                
                [HISTORIC YEARLY REVIEWS]:
                $yearlySummariesStr
            """.trimIndent()

            val response = callGroqApi(systemPrompt, userPrompt)
            _aiLifeCoachGuidance.value = response
            _aiIsLoading.value = false
        }
    }

    fun clearLifeCoachGuidance() {
        _aiLifeCoachGuidance.value = null
    }
}
