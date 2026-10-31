package ir.abacus.kids.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.serialization.Serializable

/**
 * موجودیت‌های Room با کمینه‌سازی داده کودک (PRIV-01 / FR-12):
 * بدون نام واقعی، بدون تاریخ تولد دقیق، بدون متن آزاد کودک.
 *
 * CR-12 (بحرانی، کشف‌شده در فاز ۳): همه موجودیت‌ها و بسته خروجی باید @Serializable باشند؛
 * بدون این انوتیشن کد کامپایل می‌شد ولی json.encodeToString در runtime خطای
 * SerializationException می‌داد → ثبت تلاش/ساخت پروفایل/خروجی روی دستگاه کرش می‌کرد.
 * آزمون‌های LearningRepositoryPrivacyTest این باگ را کشف کردند.
 */

@Serializable
@Entity(tableName = "child_profiles")
data class ChildProfileEntity(
    @PrimaryKey val id: String,
    val guardianId: String,
    val nickname: String, // نام مستعار اختیاری، بدون نیاز به نام خانوادگی یا کد ملی
    val ageBand: String,
    val locale: String = "fa",
    val reduceMotion: Boolean = false,
    val audioEnabled: Boolean = true,
    val fontScale: Float = 1.1f,
    val currentLessonId: String = "lesson_l0_v1",
    val currentSkillId: String = "L0",
    val themeId: String = "wonder_garden", // بازطراحی P0: انتخاب تم توسط کاربر (بند ۴ مأموریت)
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val version: Int = 1,
)

@Serializable
@Entity(tableName = "consent_records")
data class ConsentRecordEntity(
    @PrimaryKey val id: String,
    val guardianId: String,
    val profileId: String,
    val policyVersion: String,
    val status: String, // "GRANTED" | "REVOKED"
    val timestampEpochMs: Long,
)

@Serializable
@Entity(
    tableName = "attempts",
    indices = [Index("profileId"), Index("skillId")],
)
data class AttemptEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val skillId: String,
    val itemId: String,
    val sessionId: String,
    val promptType: String,
    val expectedNumber: Long,
    val submittedNumber: Long,
    val isCorrect: Boolean,
    val errorTypeCode: String,
    val hintsUsedCount: Int,
    val responseTimeMs: Long,
    val isDelayedReview: Boolean,
    val occurredAtEpochMs: Long,
)

@Serializable
@Entity(
    tableName = "skill_mastery",
    primaryKeys = ["profileId", "skillId"],
)
data class SkillMasteryEntity(
    val profileId: String,
    val skillId: String,
    val status: String,
    val independentSuccessCount: Int,
    val totalAttemptCount: Int,
    val distinctSessionsCount: Int,
    val reviewStageIndex: Int,
    val lastEvidenceAtEpochMs: Long?,
    val nextReviewDueAtEpochMs: Long?,
    val version: Int = 1,
)

@Serializable
@Entity(
    tableName = "physical_practice_sessions",
    indices = [Index("profileId")],
)
data class PhysicalPracticeSessionEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val mode: String, // GUIDED | FREE | CHAINED | TIMED
    val skillId: String,
    val plannedQuestions: Int,
    val answeredCount: Int,
    val correctCount: Int,
    val totalDurationMs: Long,
    val timedBudgetMs: Long?, // فقط شیوه زمان‌دار؛ در سایر شیوه‌ها null
    val startedAtEpochMs: Long,
    val finishedAtEpochMs: Long?,
    val version: Int = 1,
)

@Serializable
@Entity(
    tableName = "sync_outbox",
    indices = [Index(value = ["idempotencyKey"], unique = true), Index("status")],
)
data class SyncOperationEntity(
    @PrimaryKey val id: String,
    val idempotencyKey: String,
    val profileId: String,
    val entityType: String, // "ATTEMPT", "MASTERY", "CONSENT", "PROFILE_DELETE"
    val entityId: String,
    val operation: String, // "UPSERT", "DELETE"
    val payloadJson: String,
    val version: Int,
    val status: String, // "PENDING", "SYNCED", "DEAD_LETTER"
    val retryCount: Int = 0,
    val createdAtEpochMs: Long,
)

@Dao
interface AbacusDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ChildProfileEntity)

    @Query("SELECT * FROM child_profiles WHERE guardianId = :guardianId ORDER BY createdAtEpochMs ASC LIMIT 1")
    suspend fun getFirstProfile(guardianId: String): ChildProfileEntity?

    @Query("SELECT * FROM child_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): ChildProfileEntity?

    @Query("SELECT * FROM child_profiles WHERE guardianId = :guardianId")
    fun observeProfilesForGuardian(guardianId: String): kotlinx.coroutines.flow.Flow<List<ChildProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsent(consent: ConsentRecordEntity)

    @Query("SELECT * FROM consent_records WHERE profileId = :profileId ORDER BY timestampEpochMs DESC LIMIT 1")
    suspend fun getLatestConsent(profileId: String): ConsentRecordEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAttemptIdempotent(attempt: AttemptEntity): Long

    @Query("SELECT * FROM attempts WHERE profileId = :profileId AND skillId = :skillId ORDER BY occurredAtEpochMs ASC")
    suspend fun getAttemptsForSkill(profileId: String, skillId: String): List<AttemptEntity>

    @Query("SELECT * FROM attempts WHERE profileId = :profileId AND sessionId = :sessionId ORDER BY occurredAtEpochMs ASC")
    suspend fun getAttemptsForSession(profileId: String, sessionId: String): List<AttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhysicalPracticeSession(session: PhysicalPracticeSessionEntity)

    @Query("SELECT * FROM physical_practice_sessions WHERE profileId = :profileId ORDER BY startedAtEpochMs DESC LIMIT :limit")
    suspend fun getRecentPhysicalSessions(profileId: String, limit: Int = 20): List<PhysicalPracticeSessionEntity>

    @Query("SELECT * FROM physical_practice_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getPhysicalPracticeSession(sessionId: String): PhysicalPracticeSessionEntity?

    @Query("SELECT * FROM attempts WHERE profileId = :profileId ORDER BY occurredAtEpochMs DESC")
    suspend fun getAllAttemptsForProfile(profileId: String): List<AttemptEntity>

    @Query("SELECT COUNT(*) FROM attempts WHERE profileId = :profileId")
    suspend fun countAttemptsForProfile(profileId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkillMastery(mastery: SkillMasteryEntity)

    @Query("SELECT * FROM skill_mastery WHERE profileId = :profileId")
    suspend fun getMasteriesForProfile(profileId: String): List<SkillMasteryEntity>

    @Query("SELECT * FROM skill_mastery WHERE profileId = :profileId")
    fun observeMasteriesForProfile(profileId: String): kotlinx.coroutines.flow.Flow<List<SkillMasteryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun enqueueSyncOperation(op: SyncOperationEntity): Long

    @Query("SELECT * FROM sync_outbox WHERE status = 'PENDING' ORDER BY createdAtEpochMs ASC LIMIT :limit")
    suspend fun getPendingSyncOperations(limit: Int = 50): List<SyncOperationEntity>

    /** شمارش مستقیم در SQL (CR-03): صف نباید برای شمارش در حافظه بارگذاری شود */
    @Query("SELECT COUNT(*) FROM sync_outbox WHERE status = 'PENDING'")
    suspend fun countPendingSyncOperations(): Int

    @Query("UPDATE sync_outbox SET status = :newStatus, retryCount = :retryCount WHERE id = :id")
    suspend fun updateSyncOperationStatus(id: String, newStatus: String, retryCount: Int)

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE idempotencyKey = :key")
    suspend fun countOutboxByKey(key: String): Int

    // حذف کامل داده‌های کودک طبق درخواست والد (FR-12)
    @Query("DELETE FROM attempts WHERE profileId = :profileId")
    suspend fun deleteAttemptsForProfile(profileId: String)

    @Query("DELETE FROM physical_practice_sessions WHERE profileId = :profileId")
    suspend fun deletePhysicalSessionsForProfile(profileId: String)

    @Query("DELETE FROM skill_mastery WHERE profileId = :profileId")
    suspend fun deleteMasteryForProfile(profileId: String)

    @Query("DELETE FROM consent_records WHERE profileId = :profileId")
    suspend fun deleteConsentsForProfile(profileId: String)

    /**
     * حذف صف این پروفایل به‌جز سنگ‌قبر حذف (CR-04):
     * عملیات PROFILE_DELETE باید برای رسیدن به سرور آینده (حق فراموشی) حفظ شود؛
     * حذف هرگز نباید «بی‌صدا» از صف خارج شود (FR-10).
     */
    @Query("DELETE FROM sync_outbox WHERE profileId = :profileId AND entityType != 'PROFILE_DELETE'")
    suspend fun deleteOutboxForProfile(profileId: String)

    @Query("DELETE FROM child_profiles WHERE id = :profileId")
    suspend fun deleteProfileRecord(profileId: String)

    @Transaction
    suspend fun deleteEntireChildProfileData(profileId: String) {
        deleteAttemptsForProfile(profileId)
        deleteMasteryForProfile(profileId)
        deleteConsentsForProfile(profileId)
        deletePhysicalSessionsForProfile(profileId)
        deleteOutboxForProfile(profileId)
        deleteProfileRecord(profileId)
    }
}

/**
 * بسته خروجی کامل داده کودک برای والد (FR-12) — JSON نسخه‌بندی‌شده.
 * P0-R2: جلسات تمرین فیزیکی هم خروجی گرفته می‌شوند (پیش‌فرض خالی برای سازگاری بک‌سازده).
 */
@Serializable
data class ChildDataExportBundle(
    val exportedAtEpochMs: Long,
    val profile: ChildProfileEntity,
    val latestConsent: ConsentRecordEntity?,
    val masteries: List<SkillMasteryEntity>,
    val attempts: List<AttemptEntity>,
    val physicalPracticeSessions: List<PhysicalPracticeSessionEntity> = emptyList(),
)

@Database(
    entities = [
        ChildProfileEntity::class,
        ConsentRecordEntity::class,
        AttemptEntity::class,
        SkillMasteryEntity::class,
        SyncOperationEntity::class,
        PhysicalPracticeSessionEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun abacusDao(): AbacusDao

    companion object {
        /**
         * مهاجرت ۱ به ۲: افزودن ستون‌های تنظیمات دسترس‌پذیری و مهارت جاری.
         * نسخه ۱ هرگز به‌صورت عمومی منتشر نشده است؛ این مهاجرت برای ایمنی
         * نصب‌های داخلی اولیه نگه داشته می‌شود.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE child_profiles ADD COLUMN reduceMotion INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE child_profiles ADD COLUMN currentSkillId TEXT NOT NULL DEFAULT 'L0'")
            }
        }

        /**
         * مهاجرت ۲ به ۳ (بازطراحی P0): افزودن ستون انتخاب تم کاربر.
         * مقدار پیش‌فرض = تم پیش‌فرض برند (Wonder Garden).
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE child_profiles ADD COLUMN themeId TEXT NOT NULL DEFAULT 'wonder_garden'")
            }
        }

        /**
         * مهاجرت ۳ به ۴ (P0-R2): جدول جلسات تمرین با چرتکه فیزیکی.
         * سابقه پاسخ‌ها/خطاهای کودک در تمرین فیزیکی با همان جدول attempts ثبت می‌شود
         * (promptType = PHYS_) و این جدول فقط متادیتای جلسه را نگه می‌دارد.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `physical_practice_sessions` (
                        `id` TEXT NOT NULL,
                        `profileId` TEXT NOT NULL,
                        `mode` TEXT NOT NULL,
                        `skillId` TEXT NOT NULL,
                        `plannedQuestions` INTEGER NOT NULL,
                        `answeredCount` INTEGER NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `totalDurationMs` INTEGER NOT NULL,
                        `timedBudgetMs` INTEGER,
                        `startedAtEpochMs` INTEGER NOT NULL,
                        `finishedAtEpochMs` INTEGER,
                        `version` INTEGER NOT NULL DEFAULT 1,
                        PRIMARY KEY(`id`)
                    )""",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_physical_practice_sessions_profileId` ON `physical_practice_sessions` (`profileId`)")
            }
        }
    }
}
