package com.example.studentdaily.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.studentdaily.ClassReminderManager
import com.example.studentdaily.data.AppDatabase
import com.example.studentdaily.data.dao.ClassDao
import com.example.studentdaily.data.dao.SettingsDao
import com.example.studentdaily.data.model.NotificationSettingsEntity
import com.example.studentdaily.MealReminderManager
import com.example.studentdaily.PlannerReminderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val database: AppDatabase,
    private val settingsDao: SettingsDao,
    private val classDao: ClassDao,
    application: Application
) : AndroidViewModel(application) {
    private val reminderManager = ClassReminderManager(application)
    private val plannerReminderManager = PlannerReminderManager(application)
    private val mealReminderManager = MealReminderManager(application)
    private val prefs = application.getSharedPreferences("student_daily_prefs", android.content.Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _themeStyle = MutableStateFlow(prefs.getString("theme_style", "CLASSIC") ?: "CLASSIC")
    val themeStyle: StateFlow<String> = _themeStyle.asStateFlow()

    private val _amoledMode = MutableStateFlow(prefs.getBoolean("amoled_mode", false))
    val amoledMode: StateFlow<Boolean> = _amoledMode.asStateFlow()

    fun updateThemeMode(mode: String) {
        val normalized = if (mode in setOf("SYSTEM", "LIGHT", "DARK")) mode else "SYSTEM"
        _themeMode.value = normalized
        prefs.edit().putString("theme_mode", normalized).apply()
    }

    fun updateThemeStyle(style: String) {
        val normalized = if (style in setOf("CLASSIC", "NOIR", "DYNAMIC")) style else "CLASSIC"
        _themeStyle.value = normalized
        prefs.edit().putString("theme_style", normalized).apply()
    }

    fun updateAmoledMode(enabled: Boolean) {
        _amoledMode.value = enabled
        prefs.edit().putBoolean("amoled_mode", enabled).apply()
    }

    private val _showUpcomingCard = MutableStateFlow(prefs.getBoolean("dash_show_upcoming", true))
    val showUpcomingCard: StateFlow<Boolean> = _showUpcomingCard.asStateFlow()

    private val _showMessCard = MutableStateFlow(prefs.getBoolean("dash_show_mess", true))
    val showMessCard: StateFlow<Boolean> = _showMessCard.asStateFlow()

    private val _showExpensesCard = MutableStateFlow(prefs.getBoolean("dash_show_expenses", true))
    val showExpensesCard: StateFlow<Boolean> = _showExpensesCard.asStateFlow()

    private val _showTodayClassesCard = MutableStateFlow(prefs.getBoolean("dash_show_classes", true))
    val showTodayClassesCard: StateFlow<Boolean> = _showTodayClassesCard.asStateFlow()

    private val _showQuickActionsCard = MutableStateFlow(prefs.getBoolean("dash_show_quick_actions", true))
    val showQuickActionsCard: StateFlow<Boolean> = _showQuickActionsCard.asStateFlow()

    fun setShowUpcomingCard(show: Boolean) {
        _showUpcomingCard.value = show
        prefs.edit().putBoolean("dash_show_upcoming", show).apply()
    }

    fun setShowMessCard(show: Boolean) {
        _showMessCard.value = show
        prefs.edit().putBoolean("dash_show_mess", show).apply()
    }

    fun setShowExpensesCard(show: Boolean) {
        _showExpensesCard.value = show
        prefs.edit().putBoolean("dash_show_expenses", show).apply()
    }

    fun setShowTodayClassesCard(show: Boolean) {
        _showTodayClassesCard.value = show
        prefs.edit().putBoolean("dash_show_classes", show).apply()
    }

    fun setShowQuickActionsCard(show: Boolean) {
        _showQuickActionsCard.value = show
        prefs.edit().putBoolean("dash_show_quick_actions", show).apply()
    }

    val settings: StateFlow<NotificationSettingsEntity?> = settingsDao.getSettings()
        .onEach { 
            if (it == null) {
                viewModelScope.launch {
                    settingsDao.upsertSettings(NotificationSettingsEntity())
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun updateSettings(newSettings: NotificationSettingsEntity) {
        viewModelScope.launch {
            val oldSettings = settingsDao.getSettingsSync()
            settingsDao.upsertSettings(newSettings)
            
            // If class notification settings changed, reschedule all alarms
            if (oldSettings?.classRemindersEnabled != newSettings.classRemindersEnabled ||
                oldSettings?.reminderMinutesBefore != newSettings.reminderMinutesBefore ||
                oldSettings?.notifyClassStart != newSettings.notifyClassStart ||
                oldSettings?.notifyClassEnd != newSettings.notifyClassEnd) {
                
                val allClasses = classDao.getAllClasses().first()
                allClasses.forEach { 
                    reminderManager.scheduleClassAlarms(it, newSettings)
                }
            }
        }
    }

    fun resetAllData(
        onComplete: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                // 1. Cancel all alarms
                val allClasses = classDao.getAllClasses().first()
                allClasses.forEach {
                    reminderManager.cancelAllClassAlarms(it)
                }
                val allTasks = database.taskDao().getAllTasks().first()
                allTasks.forEach { plannerReminderManager.cancelTask(it.id) }
                val allExams = database.examDao().getAllExams().first()
                allExams.forEach { plannerReminderManager.cancelExam(it.id) }
                com.example.studentdaily.data.model.MealType.entries.forEach { meal ->
                    val setting = mealReminderManager.timeFor(meal)
                    mealReminderManager.update(meal, false, setting)
                }

                // 2. Atomically clear all tables and restore default settings in a single transaction
                //    so settings Flow never emits null and MainActivity doesn't tear down NavHost.
                withContext(Dispatchers.IO) {
                    database.withTransaction {
                        database.attendanceDao().deleteAll()
                        database.classDao().deleteAll()
                        database.menuDao().deleteAll()
                        database.expenseDao().deleteAll()
                        database.expenseAlertDao().clearAll()
                        database.taskDao().deleteAll()
                        database.examDao().deleteAll()
                        database.academicDao().deleteAll()
                        database.expenseCategoryDao().deleteAll()
                        database.transactionDao().deleteAll()
                        database.accountDao().deleteAll()
                        database.categoryBudgetDao().deleteAll()
                        database.recurringTransactionDao().deleteAll()
                        database.personEntryDao().deleteAll()
                        database.personDao().deleteAll()
                        database.savingsGoalDao().deleteAll()
                        database.accountDao().insert(
                            com.example.studentdaily.data.model.AccountEntity(
                                id = 1L,
                                name = "Cash",
                                type = com.example.studentdaily.data.model.AccountType.CASH,
                                openingBalancePaise = 0L
                            )
                        )
                        settingsDao.upsertSettings(NotificationSettingsEntity())
                    }
                }

                withContext(Dispatchers.Main) {
                    onComplete()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Failed to reset app data.")
                }
            }
        }
    }
}
