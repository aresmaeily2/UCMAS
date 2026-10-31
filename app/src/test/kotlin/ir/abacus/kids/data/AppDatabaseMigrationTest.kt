package ir.abacus.kids.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import ir.abacus.kids.data.local.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * آزمون واقعی مهاجرت Room از نسخه ۱ به ۲ (مطابق TSD بخش ۱۰: Unit → migration).
 *
 * روش: یک فایل پایگاه داده با اسکیمای نسخه ۱ دستی ساخته می‌شود (DDL دقیق
 * برگرفته از app/schemas/.../2.json بدون دو ستونی که MIGRATION_1_2 اضافه می‌کند)،
 * داده نمونه درج می‌شود، سپس Room با MIGRATION_1_2 باز می‌شود.
 * Room پس از مهاجرت، اسکیمای حاصل را با اسکیمای کامپایل‌شده نسخه ۲ سخت‌گیرانه
 * اعتبارسنجی می‌کند؛ هر ناهماهنگی باعث خطای «Migration didn't properly handle» می‌شود.
 *
 * نکته صداقتی: نسخه ۱ هرگز منتشر عمومی نشده؛ DDL نسخه ۱ بازسازی منطقی است
 * (= اسکیمای ۲ منهای دو ستون مهاجرت). خود مهاجرت واقعاً و کامل اجرا می‌شود.
 */
@RunWith(RobolectricTestRunner::class)
class AppDatabaseMigrationTest {

    private lateinit var db: AppDatabase

    // ---------- DDL نسخه ۱ (v2 منهای reduceMotion و currentSkillId) ----------

    private val v1ChildProfiles =
        "CREATE TABLE IF NOT EXISTS `child_profiles` (`id` TEXT NOT NULL, `guardianId` TEXT NOT NULL, " +
            "`nickname` TEXT NOT NULL, `ageBand` TEXT NOT NULL, `locale` TEXT NOT NULL, " +
            "`audioEnabled` INTEGER NOT NULL, `fontScale` REAL NOT NULL, `currentLessonId` TEXT NOT NULL, " +
            "`createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, `version` INTEGER NOT NULL, " +
            "PRIMARY KEY(`id`))"

    private val v1ConsentRecords =
        "CREATE TABLE IF NOT EXISTS `consent_records` (`id` TEXT NOT NULL, `guardianId` TEXT NOT NULL, " +
            "`profileId` TEXT NOT NULL, `policyVersion` TEXT NOT NULL, `status` TEXT NOT NULL, " +
            "`timestampEpochMs` INTEGER NOT NULL, PRIMARY KEY(`id`))"

    private val v1Attempts =
        "CREATE TABLE IF NOT EXISTS `attempts` (`id` TEXT NOT NULL, `profileId` TEXT NOT NULL, " +
            "`skillId` TEXT NOT NULL, `itemId` TEXT NOT NULL, `sessionId` TEXT NOT NULL, " +
            "`promptType` TEXT NOT NULL, `expectedNumber` INTEGER NOT NULL, `submittedNumber` INTEGER NOT NULL, " +
            "`isCorrect` INTEGER NOT NULL, `errorTypeCode` TEXT NOT NULL, `hintsUsedCount` INTEGER NOT NULL, " +
            "`responseTimeMs` INTEGER NOT NULL, `isDelayedReview` INTEGER NOT NULL, `occurredAtEpochMs` INTEGER NOT NULL, " +
            "PRIMARY KEY(`id`))"

    private val v1SkillMastery =
        "CREATE TABLE IF NOT EXISTS `skill_mastery` (`profileId` TEXT NOT NULL, `skillId` TEXT NOT NULL, " +
            "`status` TEXT NOT NULL, `independentSuccessCount` INTEGER NOT NULL, `totalAttemptCount` INTEGER NOT NULL, " +
            "`distinctSessionsCount` INTEGER NOT NULL, `reviewStageIndex` INTEGER NOT NULL, " +
            "`lastEvidenceAtEpochMs` INTEGER, `nextReviewDueAtEpochMs` INTEGER, `version` INTEGER NOT NULL, " +
            "PRIMARY KEY(`profileId`, `skillId`))"

    private val v1SyncOutbox =
        "CREATE TABLE IF NOT EXISTS `sync_outbox` (`id` TEXT NOT NULL, `idempotencyKey` TEXT NOT NULL, " +
            "`profileId` TEXT NOT NULL, `entityType` TEXT NOT NULL, `entityId` TEXT NOT NULL, " +
            "`operation` TEXT NOT NULL, `payloadJson` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
            "`status` TEXT NOT NULL, `retryCount` INTEGER NOT NULL, `createdAtEpochMs` INTEGER NOT NULL, " +
            "PRIMARY KEY(`id`))"

    @Test
    fun migration1To2PreservesDataAndAddsAccessibilityColumns() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration-1-2-test.db")
        dbFile.parentFile?.mkdirs()
        dbFile.delete()

        // ۱) ساخت پایگاه داده نسخه ۱ با SQL خام و درج داده واقعی نمونه
        val v1 = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        v1.execSQL(v1ChildProfiles)
        v1.execSQL(v1ConsentRecords)
        v1.execSQL(v1Attempts)
        v1.execSQL("CREATE INDEX IF NOT EXISTS `index_attempts_profileId` ON `attempts` (`profileId`)")
        v1.execSQL("CREATE INDEX IF NOT EXISTS `index_attempts_skillId` ON `attempts` (`skillId`)")
        v1.execSQL(v1SkillMastery)
        v1.execSQL(v1SyncOutbox)
        v1.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_outbox_idempotencyKey` ON `sync_outbox` (`idempotencyKey`)"
        )
        v1.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_outbox_status` ON `sync_outbox` (`status`)")
        v1.execSQL(
            "INSERT INTO child_profiles (id, guardianId, nickname, ageBand, locale, audioEnabled, " +
                "fontScale, currentLessonId, createdAtEpochMs, updatedAtEpochMs, version) VALUES " +
                "('child1', 'guardian1', 'آرش', 'AGE_7_9', 'fa', 1, 1.1, 'lesson_l0_v1', 1000, 2000, 1)"
        )
        v1.execSQL(
            "INSERT INTO attempts (id, profileId, skillId, itemId, sessionId, promptType, expectedNumber, " +
                "submittedNumber, isCorrect, errorTypeCode, hintsUsedCount, responseTimeMs, isDelayedReview, " +
                "occurredAtEpochMs) VALUES ('a1', 'child1', 'L0', 'ex_l0_1', 's1', 'BUILD_DIRECT', 3, 3, 1, " +
                "'NONE', 0, 2500, 0, 1500)"
        )
        v1.version = 1
        v1.close()

        // ۲) بازکردن با Room + مهاجرت‌های واقعی ۱→۲، ۲→۳ و ۳→۴ —
        //    Room پس از اجرای مهاجرت‌ها، اسکیمای نهایی را با نسخه ۴ اعتبارسنجی می‌کند.
        db = Room.databaseBuilder(context, AppDatabase::class.java, "migration-1-2-test.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        val dao = db.abacusDao()

        // ۳) داده پیش از مهاجرت باید سالم مانده باشد
        val migratedProfile = dao.getProfileById("child1")
        assertNotNull("پروفایل پس از مهاجرت باید موجود باشد", migratedProfile)
        assertEquals("child1", migratedProfile!!.id)
        assertEquals("آرش", migratedProfile.nickname)
        assertEquals("AGE_7_9", migratedProfile.ageBand)
        assertEquals(1.1f, migratedProfile.fontScale, 0.0001f)
        assertEquals("lesson_l0_v1", migratedProfile.currentLessonId)

        // ۴) ستون‌های تازه باید با مقادیر DEFAULT مهاجرت پر شده باشند
        assertEquals(false, migratedProfile.reduceMotion) // DEFAULT 0
        assertEquals("L0", migratedProfile.currentSkillId) // DEFAULT 'L0'
        assertEquals("wonder_garden", migratedProfile.themeId) // MIGRATION_2_3: DEFAULT تم پیش‌فرض برند

        // ۵) سایر جداول سالم مانده‌اند و با Room قابل کارند
        val attempts = dao.getAttemptsForSkill("child1", "L0")
        assertEquals(1, attempts.size)
        assertEquals(3L, attempts.first().expectedNumber)
    }

    @Test
    fun migration2To3AddsThemeColumnPreservingData() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration-2-3-test.db")
        dbFile.parentFile?.mkdirs()
        dbFile.delete()

        // ۱) ساخت پایگاه داده نسخه ۲ (اسکیمای ۲ + ستون‌های مهاجرت ۱→۲) و درج داده واقعی
        val v2 = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        v2.execSQL(
            "CREATE TABLE IF NOT EXISTS `child_profiles` (`id` TEXT NOT NULL, `guardianId` TEXT NOT NULL, " +
                "`nickname` TEXT NOT NULL, `ageBand` TEXT NOT NULL, `locale` TEXT NOT NULL, " +
                "`reduceMotion` INTEGER NOT NULL, `audioEnabled` INTEGER NOT NULL, `fontScale` REAL NOT NULL, " +
                "`currentLessonId` TEXT NOT NULL, `currentSkillId` TEXT NOT NULL, " +
                "`createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, `version` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
        v2.execSQL(v1ConsentRecords)
        v2.execSQL(v1Attempts)
        v2.execSQL("CREATE INDEX IF NOT EXISTS `index_attempts_profileId` ON `attempts` (`profileId`)")
        v2.execSQL("CREATE INDEX IF NOT EXISTS `index_attempts_skillId` ON `attempts` (`skillId`)")
        v2.execSQL(v1SkillMastery)
        v2.execSQL(v1SyncOutbox)
        v2.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_outbox_idempotencyKey` ON `sync_outbox` (`idempotencyKey`)"
        )
        v2.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_outbox_status` ON `sync_outbox` (`status`)")
        v2.execSQL(
            "INSERT INTO child_profiles (id, guardianId, nickname, ageBand, locale, reduceMotion, audioEnabled, " +
                "fontScale, currentLessonId, currentSkillId, createdAtEpochMs, updatedAtEpochMs, version) VALUES " +
                "('child2', 'guardian1', 'نازنین', 'AGE_4_6', 'fa', 1, 0, 1.25, 'lesson_l0_v1', 'L0', 3000, 4000, 2)"
        )
        v2.version = 2
        v2.close()

        // ۲) بازکردن با Room + مهاجرت واقعی MIGRATION_2_3 و ۳→۴ (نسخه فعلی اپ = ۴)
        db = Room.databaseBuilder(context, AppDatabase::class.java, "migration-2-3-test.db")
            .addMigrations(AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        val dao = db.abacusDao()

        // ۳) داده پیش از مهاجرت باید سالم مانده باشد و تم پیش‌فرض گرفته باشد
        val migrated = dao.getProfileById("child2")
        assertNotNull("پروفایل پس از مهاجرت ۲→۳ باید موجود باشد", migrated)
        assertEquals("نازنین", migrated!!.nickname)
        assertEquals(true, migrated.reduceMotion)
        assertEquals(false, migrated.audioEnabled)
        assertEquals("wonder_garden", migrated.themeId)

        // ۴) به‌روزرسانی تنظیمات با تم جدید باید کار کند (انتخاب تم کاربر)
        dao.upsertProfile(migrated.copy(themeId = "magical_universe", updatedAtEpochMs = 5000))
        assertEquals("magical_universe", dao.getProfileById("child2")?.themeId)
    }

    @Test
    fun migration3To4CreatesPhysicalPracticeSessionsPreservingData() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration-3-4-test.db")
        dbFile.parentFile?.mkdirs()
        dbFile.delete()

        // ۱) ساخت پایگاه داده نسخه ۳ (مانند نسخه ۲ به‌علاوه ستون themeId، بدون جدول تمرین فیزیکی)
        val v3 = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        v3.execSQL(
            "CREATE TABLE IF NOT EXISTS `child_profiles` (`id` TEXT NOT NULL, `guardianId` TEXT NOT NULL, " +
                "`nickname` TEXT NOT NULL, `ageBand` TEXT NOT NULL, `locale` TEXT NOT NULL, " +
                "`reduceMotion` INTEGER NOT NULL, `audioEnabled` INTEGER NOT NULL, `fontScale` REAL NOT NULL, " +
                "`currentLessonId` TEXT NOT NULL, `currentSkillId` TEXT NOT NULL, `themeId` TEXT NOT NULL, " +
                "`createdAtEpochMs` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, `version` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
        v3.execSQL(v1ConsentRecords)
        v3.execSQL(v1Attempts)
        v3.execSQL("CREATE INDEX IF NOT EXISTS `index_attempts_profileId` ON `attempts` (`profileId`)")
        v3.execSQL("CREATE INDEX IF NOT EXISTS `index_attempts_skillId` ON `attempts` (`skillId`)")
        v3.execSQL(v1SkillMastery)
        v3.execSQL(v1SyncOutbox)
        v3.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_outbox_idempotencyKey` ON `sync_outbox` (`idempotencyKey`)")
        v3.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_outbox_status` ON `sync_outbox` (`status`)")
        v3.execSQL(
            "INSERT INTO child_profiles (id, guardianId, nickname, ageBand, locale, reduceMotion, audioEnabled, " +
                "fontScale, currentLessonId, currentSkillId, themeId, createdAtEpochMs, updatedAtEpochMs, version) VALUES " +
                "('child3', 'guardian1', 'سهیل', 'AGE_7_9', 'fa', 0, 1, 1.1, 'lesson_l2_v1', 'L2', 'dreamy_sky', 6000, 7000, 3)"
        )
        v3.version = 3
        v3.close()

        // ۲) بازکردن با Room + مهاجرت واقعی ۳→۴ (نسخه فعلی اپ = ۴)
        db = Room.databaseBuilder(context, AppDatabase::class.java, "migration-3-4-test.db")
            .addMigrations(AppDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        val dao = db.abacusDao()

        // ۳) داده پیش از مهاجرت سالم مانده و جدول تمرین فیزیکی خالی ولی کارکردی است
        val migrated = dao.getProfileById("child3")
        assertNotNull("پروفایل پس از مهاجرت ۳→۴ باید موجود باشد", migrated)
        assertEquals("سهیل", migrated!!.nickname)
        assertEquals("dreamy_sky", migrated.themeId)
        assertEquals(0, dao.getRecentPhysicalSessions("child3").size)

        // ۴) ثبت جلسه تمرین فیزیکی روی اسکیمای مهاجرت‌شده باید کار کند
        dao.upsertPhysicalPracticeSession(
            ir.abacus.kids.data.local.PhysicalPracticeSessionEntity(
                id = "ps1", profileId = "child3", mode = "GUIDED", skillId = "L2",
                plannedQuestions = 10, answeredCount = 10, correctCount = 8,
                totalDurationMs = 240_000, timedBudgetMs = null,
                startedAtEpochMs = 8000, finishedAtEpochMs = 8040,
            )
        )
        val sessions = dao.getRecentPhysicalSessions("child3")
        assertEquals(1, sessions.size)
        assertEquals("GUIDED", sessions.first().mode)
        assertEquals(8, sessions.first().correctCount)
    }

    @After
    fun teardown() {
        if (::db.isInitialized) db.close()
    }
}
