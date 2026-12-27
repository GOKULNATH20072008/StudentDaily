package com.example.studentdaily.data

import androidx.room.TypeConverter
import com.example.studentdaily.data.model.AccountType
import com.example.studentdaily.data.model.AttendanceStatus
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.data.model.MealType
import com.example.studentdaily.data.model.TxType
import com.example.studentdaily.data.model.BudgetPeriod
import com.example.studentdaily.data.model.RecurrenceFrequency
import com.example.studentdaily.data.model.PersonDirection

class AppTypeConverters {
    @TypeConverter
    fun fromDayOfWeek(value: DayOfWeek): String = value.name

    @TypeConverter
    fun toDayOfWeek(value: String): DayOfWeek = DayOfWeek.valueOf(value)

    @TypeConverter
    fun fromAttendanceStatus(value: AttendanceStatus): String = value.name

    @TypeConverter
    fun toAttendanceStatus(value: String): AttendanceStatus = AttendanceStatus.valueOf(value)

    @TypeConverter
    fun fromMealType(value: MealType): String = value.name

    @TypeConverter
    fun toMealType(value: String): MealType = MealType.valueOf(value)

    @TypeConverter
    fun fromAccountType(value: AccountType): String = value.name

    @TypeConverter
    fun toAccountType(value: String): AccountType = try {
        AccountType.valueOf(value)
    } catch (_: Exception) {
        AccountType.CASH
    }

    @TypeConverter
    fun fromTxType(value: TxType): String = value.name

    @TypeConverter
    fun toTxType(value: String): TxType = try {
        TxType.valueOf(value)
    } catch (_: Exception) {
        TxType.EXPENSE
    }

    @TypeConverter fun fromBudgetPeriod(value: BudgetPeriod): String = value.name
    @TypeConverter fun toBudgetPeriod(value: String): BudgetPeriod =
        runCatching { BudgetPeriod.valueOf(value) }.getOrDefault(BudgetPeriod.MONTHLY)

    @TypeConverter fun fromRecurrenceFrequency(value: RecurrenceFrequency): String = value.name
    @TypeConverter fun toRecurrenceFrequency(value: String): RecurrenceFrequency =
        runCatching { RecurrenceFrequency.valueOf(value) }.getOrDefault(RecurrenceFrequency.MONTHLY)

    @TypeConverter fun fromPersonDirection(value: PersonDirection): String = value.name
    @TypeConverter fun toPersonDirection(value: String): PersonDirection =
        runCatching { PersonDirection.valueOf(value) }.getOrDefault(PersonDirection.THEY_OWE)
}
