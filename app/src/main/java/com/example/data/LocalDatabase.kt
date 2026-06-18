package com.example.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.util.UUID

// ==========================================
// 1. Entities
// ==========================================

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val emoji: String,
    val colorHex: String,
    val isCustom: Boolean = false
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: String, // "Cash", "Debit Card", "Savings", "Credit Card"
    val startingBalance: Double,
    val currency: String, // e.g. "USD", "EUR", "GBP"
    val colorHex: String
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val amount: Double,
    val type: String, // "EXPENSE" or "INCOME"
    val categoryId: String,
    val accountId: String,
    val date: Long, // timestamp in millis
    val note: String = "",
    val isRecurring: Boolean = false,
    val recurringFrequency: String? = null, // "Daily", "Weekly", "Monthly", "Yearly"
    val isTransfer: Boolean = false,
    val transferTargetAccountId: String? = null // if isTransfer is true, where it goes
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val limitAmount: Double,
    val categoryIds: String // Comma-separated category IDs (e.g. "uuid1,uuid2,uuid3")
)

@Entity(tableName = "shortcuts")
data class ShortcutEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val label: String,
    val amount: Double,
    val categoryId: String,
    val accountId: String,
    val note: String = ""
)

// ==========================================
// 2. DAOs
// ==========================================

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories")
    fun getAllCategoriesFlow(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts")
    fun getAllAccountsFlow(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccountById(id: String)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactionsFlow(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets")
    fun getAllBudgetsFlow(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgets(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudgetById(id: String)
}

@Dao
interface ShortcutDao {
    @Query("SELECT * FROM shortcuts")
    fun getAllShortcutsFlow(): Flow<List<ShortcutEntity>>

    @Query("SELECT * FROM shortcuts")
    suspend fun getAllShortcuts(): List<ShortcutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcut(shortcut: ShortcutEntity)

    @Query("DELETE FROM shortcuts WHERE id = :id")
    suspend fun deleteShortcutById(id: String)
}

// ==========================================
// NEW ENTITIES (Daily Diary, Summaries, Goals)
// ==========================================

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String?,
    val content: String?,
    val dateMillis: Long,          // timestamp in millis
    val imageUris: String? = ""     // comma-separated local storage file paths
)

@Entity(tableName = "monthly_summaries")
data class MonthlySummaryEntity(
    @PrimaryKey val monthKey: String, // "YYYY-MM"
    val accomplishments: String = "",
    val wins: String = "",
    val lessons: String = "",
    val challenges: String = "",
    val improvements: String = "",
    val targetFinancial: String = "",
    val targetPersonal: String = "",
    val targetLearning: String = "",
    val targetHealth: String = "",
    val targetBusiness: String = "",
    val notes: String = ""
)

@Entity(tableName = "yearly_summaries")
data class YearlySummaryEntity(
    @PrimaryKey val yearKey: String, // "YYYY"
    val achievements: String = "",
    val lessons: String = "",
    val successes: String = "",
    val failures: String = "",
    val milestones: String = "",
    val businessActivities: String = "",
    val businessExpenses: Double = 0.0,
    val investments: Double = 0.0,
    val revenueRelatedNotes: String = "",
    val professionalGrowth: String = "",
    val currentYearGoals: String = "",
    val nextYearGoals: String = "",
    val longTermAspirations: String = ""
)


@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val type: String,               // "Monthly", "Yearly", "Long-Term"
    val priority: String = "Medium", // "High", "Medium", "Low"
    val status: String = "Active",   // "Active", "Archived", "Completed"
    val progress: Double = 0.0,      // 0 to 100 percentage
    val milestones: String = "",     // comma-separated or newline string
    val notes: String = "",
    val aiSuggestions: String? = null, // JSON/raw AI suggestions
    val createdAt: Long = System.currentTimeMillis(),
    val parentId: String? = null
)

@Entity(tableName = "feedback")
data class FeedbackEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dateKey: String, // "YYYY-MM-DD"
    val feedback: String,
    val recommendation: String? = null
)

// Backup Data Class for Export/Import
data class LifeOsBackup(
    val categories: List<CategoryEntity>,
    val accounts: List<AccountEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val shortcuts: List<ShortcutEntity>,
    val diaryEntries: List<DiaryEntryEntity>,
    val monthlySummaries: List<MonthlySummaryEntity>,
    val yearlySummaries: List<YearlySummaryEntity>,
    val goals: List<GoalEntity>,
    val feedback: List<FeedbackEntity>,
    val profile: Map<String, String>
)

// ==========================================
// NEW DAOS
// ==========================================

@Dao
interface DiaryEntryDao {
    @Query("SELECT * FROM diary_entries ORDER BY dateMillis DESC")
    fun getAllDiaryEntriesFlow(): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries")
    suspend fun getAllDiaryEntries(): List<DiaryEntryEntity>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiaryEntry(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteDiaryEntryById(id: String)
}

@Dao
interface MonthlySummaryDao {
    @Query("SELECT * FROM monthly_summaries")
    fun getAllMonthlySummariesFlow(): Flow<List<MonthlySummaryEntity>>

    @Query("SELECT * FROM monthly_summaries")
    suspend fun getAllMonthlySummaries(): List<MonthlySummaryEntity>

    @Query("SELECT * FROM monthly_summaries WHERE monthKey = :monthKey")
    suspend fun getMonthlySummaryByKey(monthKey: String): MonthlySummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMonthlySummary(summary: MonthlySummaryEntity)
}

@Dao
interface YearlySummaryDao {
    @Query("SELECT * FROM yearly_summaries")
    fun getAllYearlySummariesFlow(): Flow<List<YearlySummaryEntity>>

    @Query("SELECT * FROM yearly_summaries")
    suspend fun getAllYearlySummaries(): List<YearlySummaryEntity>

    @Query("SELECT * FROM yearly_summaries WHERE yearKey = :yearKey")
    suspend fun getYearlySummaryByKey(yearKey: String): YearlySummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertYearlySummary(summary: YearlySummaryEntity)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY createdAt DESC")
    fun getAllGoalsFlow(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals")
    suspend fun getAllGoals(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: String)
}

@Dao
interface FeedbackDao {
    @Query("SELECT * FROM feedback")
    fun getAllFeedbackFlow(): Flow<List<FeedbackEntity>>

    @Query("SELECT * FROM feedback")
    suspend fun getAllFeedback(): List<FeedbackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: FeedbackEntity)
}

// ==========================================
// 3. Database
// ==========================================

@Database(
    entities = [
        CategoryEntity::class,
        AccountEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        ShortcutEntity::class,
        DiaryEntryEntity::class,
        MonthlySummaryEntity::class,
        YearlySummaryEntity::class,
        GoalEntity::class,
        FeedbackEntity::class
    ],
    version = 6, // Increment version
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun shortcutDao(): ShortcutDao
    abstract fun diaryEntryDao(): DiaryEntryDao
    abstract fun monthlySummaryDao(): MonthlySummaryDao
    abstract fun yearlySummaryDao(): YearlySummaryDao
    abstract fun goalDao(): GoalDao
    abstract fun feedbackDao(): FeedbackDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "quanto_database"
                )
                .addCallback(DatabaseCallback(scope))
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDefaultData(database)
                }
            }
        }
    }
}

// ==========================================
// 4. Default Data Pre-population
// ==========================================

suspend fun populateDefaultData(db: AppDatabase) {
    // 1. Default Categories
    val defaultCategories = listOf(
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
    for (cat in defaultCategories) {
        db.categoryDao().insertCategory(cat)
    }

    // 2. Default Accounts
    val defaultAccounts = listOf(
        AccountEntity("a_debit", "Debit Card", "Debit Card", 0.0, "USD", "#3A86C8"),
        AccountEntity("a_cash", "Cash", "Cash", 0.0, "USD", "#06D6A0")
    )
    for (acc in defaultAccounts) {
        db.accountDao().insertAccount(acc)
    }

    // 3. Default Budgets (Empty for clean launch)
    val defaultBudgets = emptyList<BudgetEntity>()
    for (bud in defaultBudgets) {
        db.budgetDao().insertBudget(bud)
    }

    // 4. Prepopulate 2 months of historical transactions (Empty for clean launch)
    val sampleTransactions = emptyList<TransactionEntity>()
    for (trans in sampleTransactions) {
        db.transactionDao().insertTransaction(trans)
    }

    // 5. Default Shortcuts (Empty for clean launch)
    val defaultShortcuts = emptyList<ShortcutEntity>()
    for (sc in defaultShortcuts) {
        db.shortcutDao().insertShortcut(sc)
    }
}

// ==========================================
// 5. Repository
// ==========================================

class QuantoRepository(private val db: AppDatabase) {
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().getAllCategoriesFlow()
    val accounts: Flow<List<AccountEntity>> = db.accountDao().getAllAccountsFlow()
    val transactions: Flow<List<TransactionEntity>> = db.transactionDao().getAllTransactionsFlow()
    val budgets: Flow<List<BudgetEntity>> = db.budgetDao().getAllBudgetsFlow()
    val shortcuts: Flow<List<ShortcutEntity>> = db.shortcutDao().getAllShortcutsFlow()
    val diaryEntries: Flow<List<DiaryEntryEntity>> = db.diaryEntryDao().getAllDiaryEntriesFlow()
    val monthlySummaries: Flow<List<MonthlySummaryEntity>> = db.monthlySummaryDao().getAllMonthlySummariesFlow()
    val yearlySummaries: Flow<List<YearlySummaryEntity>> = db.yearlySummaryDao().getAllYearlySummariesFlow()
    val goals: Flow<List<GoalEntity>> = db.goalDao().getAllGoalsFlow()
    val feedback: Flow<List<FeedbackEntity>> = db.feedbackDao().getAllFeedbackFlow()

    suspend fun insertCategory(category: CategoryEntity) = db.categoryDao().insertCategory(category)
    suspend fun deleteCategory(id: String) = db.categoryDao().deleteCategoryById(id)

    suspend fun insertAccount(account: AccountEntity) = db.accountDao().insertAccount(account)
    suspend fun deleteAccount(id: String) = db.accountDao().deleteAccountById(id)

    suspend fun insertTransaction(transaction: TransactionEntity) = db.transactionDao().insertTransaction(transaction)
    suspend fun deleteTransaction(id: String) = db.transactionDao().deleteTransactionById(id)

    suspend fun insertBudget(budget: BudgetEntity) = db.budgetDao().insertBudget(budget)
    suspend fun deleteBudget(id: String) = db.budgetDao().deleteBudgetById(id)

    suspend fun insertShortcut(shortcut: ShortcutEntity) = db.shortcutDao().insertShortcut(shortcut)
    suspend fun deleteShortcut(id: String) = db.shortcutDao().deleteShortcutById(id)

    suspend fun insertFeedback(feedback: FeedbackEntity) = db.feedbackDao().insertFeedback(feedback)

    // Diary Entries
    suspend fun insertDiaryEntry(entry: DiaryEntryEntity) = db.diaryEntryDao().insertDiaryEntry(entry)
    suspend fun deleteDiaryEntry(id: String) = db.diaryEntryDao().deleteDiaryEntryById(id)

    // Monthly Summaries
    suspend fun insertMonthlySummary(summary: MonthlySummaryEntity) = db.monthlySummaryDao().insertMonthlySummary(summary)
    suspend fun getMonthlySummaryByKey(key: String) = db.monthlySummaryDao().getMonthlySummaryByKey(key)

    // Yearly Summaries
    suspend fun insertYearlySummary(summary: YearlySummaryEntity) = db.yearlySummaryDao().insertYearlySummary(summary)
    suspend fun getYearlySummaryByKey(key: String) = db.yearlySummaryDao().getYearlySummaryByKey(key)

    // Goals
    suspend fun insertGoal(goal: GoalEntity) = db.goalDao().insertGoal(goal)
    suspend fun deleteGoal(id: String) = db.goalDao().deleteGoalById(id)

    suspend fun loadAllCategoriesRaw() = db.categoryDao().getAllCategories()
    suspend fun loadAllAccountsRaw() = db.accountDao().getAllAccounts()
    suspend fun loadAllTransactionsRaw() = db.transactionDao().getAllTransactions()
    suspend fun loadAllBudgetsRaw() = db.budgetDao().getAllBudgets()
    
    suspend fun loadAllShortcutsRaw() = db.shortcutDao().getAllShortcuts()
    
    suspend fun loadAllDiaryEntriesRaw() = db.diaryEntryDao().getAllDiaryEntries() 
    suspend fun loadAllMonthlySummariesRaw() = db.monthlySummaryDao().getAllMonthlySummaries()
    suspend fun loadAllYearlySummariesRaw() = db.yearlySummaryDao().getAllYearlySummaries()
    suspend fun loadAllGoalsRaw() = db.goalDao().getAllGoals()
    suspend fun loadAllFeedbackRaw() = db.feedbackDao().getAllFeedback()
}
