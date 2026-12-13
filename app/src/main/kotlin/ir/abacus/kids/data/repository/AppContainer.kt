package ir.abacus.kids.data.repository

import android.content.Context
import ir.abacus.kids.data.local.AppDatabase
import ir.abacus.kids.data.sync.SyncManager
import kotlinx.serialization.json.Json

/**
 * ظرف وابستگی‌های ساده دستی برای MVP (ADR-08):
 * Hilt/Koin طبق 02-TSD «تصمیم تیم» بود؛ برای کاهش پیچیدگی MVP از ظرف دستی استفاده شد.
 */
class AppContainer(context: Context) {

    val json: Json = RepositoryJson.create()

    val database: AppDatabase by lazy {
        androidx.room.Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "ucmas_abacus.db",
        )
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
            .build()
    }

    val syncManager: SyncManager by lazy { SyncManager(database.abacusDao()) }

    val learningRepository: LearningRepository by lazy {
        LearningRepository(database.abacusDao(), syncManager, json)
    }

    val curriculumProvider: CurriculumProvider by lazy {
        CurriculumProvider(context.applicationContext, json)
    }

    /** WS4 (G35/G36): ویدئوی آفلاین درس‌ها از روی مانیفست رسانه (docs/MEDIA-MANIFEST.md). */
    val lessonMediaRepository: ir.abacus.kids.media.LessonMediaRepository by lazy {
        ir.abacus.kids.media.LessonMediaRepository(context.applicationContext)
    }

    val parentCredentialStore: ParentCredentialStore by lazy {
        ParentCredentialStore(context.applicationContext)
    }
}
