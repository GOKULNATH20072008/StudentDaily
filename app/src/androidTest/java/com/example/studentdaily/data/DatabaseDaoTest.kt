package com.example.studentdaily.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.studentdaily.data.dao.AttendanceDao
import com.example.studentdaily.data.dao.ClassDao
import com.example.studentdaily.data.dao.ExpenseDao
import com.example.studentdaily.data.dao.MenuDao
import com.example.studentdaily.data.model.AttendanceEntity
import com.example.studentdaily.data.model.AttendanceStatus
import com.example.studentdaily.data.model.ClassEntity
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.data.model.ExpenseEntity
import com.example.studentdaily.data.model.MealType
import com.example.studentdaily.data.model.MenuEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class DatabaseDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var classDao: ClassDao
    private lateinit var attendanceDao: AttendanceDao
    private lateinit var expenseDao: ExpenseDao
    private lateinit var menuDao: MenuDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        classDao = db.classDao()
        attendanceDao = db.attendanceDao()
        expenseDao = db.expenseDao()
        menuDao = db.menuDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    fun insertAndGetClass() = runBlocking {
        val classEntity = ClassEntity(
            subjectName = "Mathematics",
            dayOfWeek = DayOfWeek.MON,
            startTime = "09:00",
            endTime = "10:00"
        )
        val id = classDao.insert(classEntity)
        val retrieved = classDao.getClassById(id)
        assertNotNull(retrieved)
        assertEquals("Mathematics", retrieved?.subjectName)
        assertEquals(DayOfWeek.MON, retrieved?.dayOfWeek)
    }

    @Test
    fun insertAndGetAttendance() = runBlocking {
        val classEntity = ClassEntity(
            subjectName = "Physics",
            dayOfWeek = DayOfWeek.TUE,
            startTime = "10:00",
            endTime = "11:00"
        )
        val classId = classDao.insert(classEntity)

        val attendance = AttendanceEntity(
            classId = classId,
            date = "2025-01-01",
            status = AttendanceStatus.PRESENT
        )
        attendanceDao.insert(attendance)

        val retrieved = attendanceDao.getAttendanceForClassOnDate(classId, "2025-01-01")
        assertNotNull(retrieved)
        assertEquals(AttendanceStatus.PRESENT, retrieved?.status)
    }

    @Test
    fun insertAndGetExpense() = runBlocking {
        val expense = ExpenseEntity(
            amount = 150.0,
            category = "Food",
            date = "2025-01-01",
            note = "Lunch"
        )
        expenseDao.insert(expense)

        val expenses = expenseDao.getExpensesForDate("2025-01-01").first()
        assertEquals(1, expenses.size)
        assertEquals(150.0, expenses[0].amount, 0.001)
        assertEquals("Food", expenses[0].category)
    }

    @Test
    fun insertAndGetMenu() = runBlocking {
        val menu = MenuEntity(
            dayOfWeek = DayOfWeek.MON,
            mealType = MealType.BREAKFAST,
            itemsText = "Pancakes"
        )
        menuDao.upsert(menu)

        val items = menuDao.getMenuForDay(DayOfWeek.MON).first()
        assertEquals(1, items.size)
        assertEquals("Pancakes", items[0].itemsText)
    }
}
