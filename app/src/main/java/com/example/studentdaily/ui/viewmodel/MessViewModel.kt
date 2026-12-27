package com.example.studentdaily.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentdaily.data.AppClock
import com.example.studentdaily.data.dao.MenuDao
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.data.model.MealType
import com.example.studentdaily.data.model.MenuEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.time.LocalTime
import java.time.format.DateTimeParseException
import com.example.studentdaily.MealReminderManager

data class MealReminderSetting(val enabled: Boolean, val time: String)

class MessViewModel(private val menuDao: MenuDao, context: Context) : ViewModel() {
    private val mealReminderManager = MealReminderManager(context)
    private val _mealReminderSettings = kotlinx.coroutines.flow.MutableStateFlow(
        MealType.entries.associateWith { meal ->
            MealReminderSetting(mealReminderManager.isEnabled(meal), mealReminderManager.timeFor(meal))
        }
    )
    val mealReminderSettings: StateFlow<Map<MealType, MealReminderSetting>> = _mealReminderSettings

    init {
        mealReminderManager.scheduleAll()
    }

    fun setMealReminder(meal: MealType, setting: MealReminderSetting): Boolean {
        try {
            LocalTime.parse(setting.time)
        } catch (_: DateTimeParseException) {
            return false
        }
        mealReminderManager.update(meal, setting.enabled, setting.time)
        _mealReminderSettings.value = _mealReminderSettings.value + (meal to setting)
        return true
    }

    private fun dayOfWeekFor(date: LocalDate): DayOfWeek {
        val name = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
        return try {
            DayOfWeek.valueOf(name)
        } catch (e: Exception) {
            DayOfWeek.MON
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val todayMenu: StateFlow<List<MenuEntity>> = AppClock.currentDate
        .flatMapLatest { date -> menuDao.getMenuForDay(dayOfWeekFor(date)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMenu: StateFlow<List<MenuEntity>> = menuDao.getAllMenu()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateMenu(menu: MenuEntity) {
        viewModelScope.launch {
            menuDao.upsert(menu)
        }
    }

    fun deleteMenu(menu: MenuEntity) {
        viewModelScope.launch {
            menuDao.delete(menu)
        }
    }

    fun saveMenu(dayOfWeek: DayOfWeek, mealType: MealType, itemsText: String) {
        viewModelScope.launch {
            val existingDishes = menuDao.getMenusForDayAndMealSync(dayOfWeek, mealType)
                .map { it.itemsText.trim().lowercase(Locale.ROOT) }
                .toMutableSet()

            // Split by lines to allow adding multiple dishes at once, deduplicating case-insensitively
            val dishesToInsert = itemsText.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .filter { existingDishes.add(it.lowercase(Locale.ROOT)) }
                .map { dish ->
                    MenuEntity(
                        dayOfWeek = dayOfWeek,
                        mealType = mealType,
                        itemsText = dish
                    )
                }

            if (dishesToInsert.isNotEmpty()) {
                menuDao.upsertAll(dishesToInsert)
            }
        }
    }

    fun replaceFullWeekMenu(menus: List<Triple<DayOfWeek, MealType, String>>) {
        viewModelScope.launch {
            val seenKeys = mutableSetOf<Triple<DayOfWeek, MealType, String>>()
            val entities = mutableListOf<MenuEntity>()
            menus.forEach { (day, type, text) ->
                text.lines()
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .forEach { dish ->
                        val dedupeKey = Triple(day, type, dish.lowercase(Locale.ROOT))
                        if (seenKeys.add(dedupeKey)) {
                            entities.add(MenuEntity(dayOfWeek = day, mealType = type, itemsText = dish))
                        }
                    }
            }
            menuDao.replaceAll(entities)
        }
    }
}
