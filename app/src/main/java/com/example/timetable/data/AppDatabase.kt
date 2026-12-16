package com.example.timetable.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.util.Log

@Database(
    entities = [Course::class, Period::class, SemesterSettings::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun courseDao(): CourseDao

    abstract fun settingsDao(): SettingsDao

    companion object {
        private const val DATABASE_NAME = "timetable.db"
        private const val TAG = "AppDatabase"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(DatabaseCallback)
                    .build()
                    .also { instance = it }
            }

        private val DatabaseCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                insertDefaults(db)
            }
        }

        /**
         * 版本 1 -> 2：
         * - 旧课程保存的是开始/结束分钟数，新版本改为节次；迁移时把旧时间映射到最近的默认节次，
         *   周次先设为 1-16，教师留空，其余字段（名称、星期、地点、提醒开关、提前分钟数、id）原样保留。
         * - 新增 periods（第 1~12 节作息时间）和 semester_settings（学期与第一周日期）两张表。
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `periods` (" +
                        "`number` INTEGER NOT NULL, " +
                        "`startMinute` INTEGER NOT NULL, " +
                        "`endMinute` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`number`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `semester_settings` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`firstWeekMondayEpochDay` INTEGER NOT NULL, " +
                        "`totalWeeks` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )

                insertDefaults(db)
                migrateCourses(db)
            }
        }

        private fun insertDefaults(db: SupportSQLiteDatabase) {
            DefaultSchedule.PERIODS.forEach { period ->
                db.execSQL(
                    "INSERT OR REPLACE INTO `periods` (`number`, `startMinute`, `endMinute`) VALUES (?, ?, ?)",
                    arrayOf(period.number, period.startMinute, period.endMinute),
                )
            }
            val semester = DefaultSchedule.defaultSemester()
            db.execSQL(
                "INSERT OR REPLACE INTO `semester_settings` " +
                    "(`id`, `name`, `firstWeekMondayEpochDay`, `totalWeeks`) VALUES (?, ?, ?, ?)",
                arrayOf<Any>(
                    1,
                    semester.name,
                    semester.firstWeekMondayEpochDay,
                    semester.totalWeeks,
                ),
            )
        }

        private fun migrateCourses(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `courses_new` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`teacher` TEXT NOT NULL, " +
                    "`dayOfWeek` INTEGER NOT NULL, " +
                    "`startPeriod` INTEGER NOT NULL, " +
                    "`endPeriod` INTEGER NOT NULL, " +
                    "`weeksText` TEXT NOT NULL, " +
                    "`weeksMask` INTEGER NOT NULL, " +
                    "`location` TEXT NOT NULL, " +
                    "`reminderEnabled` INTEGER NOT NULL, " +
                    "`reminderMinutesBefore` INTEGER NOT NULL)",
            )

            val cursor = db.query(
                "SELECT `id`, `name`, `dayOfWeek`, `startMinute`, `endMinute`, `location`, " +
                    "`reminderEnabled`, `reminderMinutesBefore` FROM `courses`",
            )
            try {
                val idIndex = cursor.getColumnIndexOrThrow("id")
                val nameIndex = cursor.getColumnIndexOrThrow("name")
                val dayIndex = cursor.getColumnIndexOrThrow("dayOfWeek")
                val startIndex = cursor.getColumnIndexOrThrow("startMinute")
                val endIndex = cursor.getColumnIndexOrThrow("endMinute")
                val locationIndex = cursor.getColumnIndexOrThrow("location")
                val enabledIndex = cursor.getColumnIndexOrThrow("reminderEnabled")
                val minutesIndex = cursor.getColumnIndexOrThrow("reminderMinutesBefore")
                val weeksMask = DefaultSchedule.defaultWeeksMask()

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    val startMinute = cursor.getInt(startIndex)
                    val endMinute = cursor.getInt(endIndex)
                    val startPeriod = DefaultSchedule.nearestStartPeriod(startMinute)
                    val endPeriod = maxOf(startPeriod, DefaultSchedule.nearestEndPeriod(endMinute))
                    Log.d(
                        TAG,
                        "migrate course id=$id time=$startMinute-$endMinute -> periods=$startPeriod-$endPeriod",
                    )
                    db.execSQL(
                        "INSERT INTO `courses_new` (`id`, `name`, `teacher`, `dayOfWeek`, " +
                            "`startPeriod`, `endPeriod`, `weeksText`, `weeksMask`, `location`, " +
                            "`reminderEnabled`, `reminderMinutesBefore`) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        arrayOf<Any>(
                            id,
                            cursor.getString(nameIndex),
                            "",
                            cursor.getInt(dayIndex),
                            startPeriod,
                            endPeriod,
                            DefaultSchedule.DEFAULT_WEEKS_TEXT,
                            weeksMask,
                            cursor.getString(locationIndex),
                            cursor.getInt(enabledIndex),
                            cursor.getInt(minutesIndex),
                        ),
                    )
                }
            } finally {
                cursor.close()
            }

            db.execSQL("DROP TABLE IF EXISTS `courses`")
            db.execSQL("ALTER TABLE `courses_new` RENAME TO `courses`")
        }
    }
}
