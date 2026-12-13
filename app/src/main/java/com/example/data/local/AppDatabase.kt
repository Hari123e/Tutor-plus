package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BatchEntity::class,
        StudentEntity::class,
        AttendanceEntity::class,
        SessionLogEntity::class,
        HomeworkSubmissionEntity::class,
        FeeRecordEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun batchDao(): BatchDao
    abstract fun studentDao(): StudentDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun sessionLogDao(): SessionLogDao
    abstract fun homeworkSubmissionDao(): HomeworkSubmissionDao
    abstract fun feeDao(): FeeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE session_logs ADD COLUMN homeworkImageBase64 TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE session_logs ADD COLUMN homeworkImageOriginalKb INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE session_logs ADD COLUMN homeworkImageCompressedKb INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE session_logs ADD COLUMN homeworkImageCleared INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `homework_submissions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sessionLogId` INTEGER NOT NULL,
                        `studentId` INTEGER NOT NULL,
                        `answerText` TEXT NOT NULL,
                        `answerImageBase64` TEXT NOT NULL,
                        `imageOriginalKb` INTEGER NOT NULL,
                        `imageCompressedKb` INTEGER NOT NULL,
                        `isChecked` INTEGER NOT NULL,
                        `tutorRemark` TEXT NOT NULL,
                        `imageCleared` INTEGER NOT NULL,
                        `submittedAt` INTEGER NOT NULL,
                        `checkedAt` INTEGER,
                        FOREIGN KEY(`sessionLogId`) REFERENCES `session_logs`(`id`) ON DELETE CASCADE,
                        FOREIGN KEY(`studentId`) REFERENCES `students`(`id`) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_homework_submissions_sessionLogId` ON `homework_submissions` (`sessionLogId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_homework_submissions_studentId` ON `homework_submissions` (`studentId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_homework_submissions_sessionLogId_studentId` ON `homework_submissions` (`sessionLogId`, `studentId`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE batches ADD COLUMN billingMode TEXT NOT NULL DEFAULT 'MONTHLY'")
                db.execSQL("ALTER TABLE batches ADD COLUMN perClassRate REAL NOT NULL DEFAULT 200.0")
                db.execSQL("ALTER TABLE students ADD COLUMN billingMode TEXT NOT NULL DEFAULT 'INHERIT'")
                db.execSQL("ALTER TABLE students ADD COLUMN perClassRate REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE session_logs ADD COLUMN homeworkImagesJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE homework_submissions ADD COLUMN answerImagesJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE homework_submissions ADD COLUMN reviewStatus TEXT NOT NULL DEFAULT 'SUBMITTED'")
                db.execSQL("ALTER TABLE fee_records ADD COLUMN billingMode TEXT NOT NULL DEFAULT 'MONTHLY'")
                db.execSQL("ALTER TABLE fee_records ADD COLUMN attendedClasses INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE fee_records ADD COLUMN ratePerClass REAL NOT NULL DEFAULT 0.0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tutor_pulse_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
