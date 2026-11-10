package ir.abacus.kids.ui.physical

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.abacus.kids.data.local.AppDatabase
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.data.repository.RepositoryJson
import ir.abacus.kids.data.sync.SyncManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * قفل رفتاری کی‌پد تمرین فیزیکی — P1-BLOCK-01 (ریشه‌یابی run #199/#201/#205).
 *
 * باگ ریشه‌ای: «صفر ابتدای عدد معنا ندارد» ورود پاسخ «۰» را ناممکن می‌کرد؛ با بازنویسی
 * بانک تمرین (14dd54a) نخستین سؤال قطعی تمرین هدایت‌شده L0 پاسخ درستِ ۰ دارد
 * («همه مهره‌ها را جمع کن تا صفر شود» ⇒ ۰) و فیلد خالی می‌ماند؛ submitTypedAnswer روی
 * رشته خالی بی‌صدا return می‌کرد و هیچ بازخوردی نمایش داده نمی‌شد (شکست a01/a02).
 * این آزمون‌ها رفتار صحیح را قفل می‌کنند.
 */
@RunWith(AndroidJUnit4::class)
class PhysicalPracticeTypedAnswerTest {

    private lateinit var db: AppDatabase
    private lateinit var vm: PhysicalPracticeViewModel

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.abacusDao()
        val repository = LearningRepository(dao, SyncManager(dao), RepositoryJson.create())
        val profile = runBlocking { repository.createProfile("آزمون کی‌پد", "۷ تا ۹ سال", 0L) }
        vm = PhysicalPracticeViewModel(profile, repository)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `lone zero is enterable as a real answer`() {
        vm.appendDigit(0)
        assertEquals("0", vm.state.value.typedAnswer)
    }

    @Test
    fun `digit after lone zero replaces it — no leading zeros like 05`() {
        vm.appendDigit(0)
        vm.appendDigit(5)
        assertEquals("5", vm.state.value.typedAnswer)
    }

    @Test
    fun `double zero stays single zero`() {
        vm.appendDigit(0)
        vm.appendDigit(0)
        assertEquals("0", vm.state.value.typedAnswer)
    }

    @Test
    fun `normal accumulation is unchanged`() {
        vm.appendDigit(2)
        vm.appendDigit(7)
        vm.appendDigit(1)
        assertEquals("271", vm.state.value.typedAnswer)
    }

    @Test
    fun `zero after digits appends normally (10, 100)`() {
        vm.appendDigit(1)
        vm.appendDigit(0)
        assertEquals("10", vm.state.value.typedAnswer)
        vm.appendDigit(0)
        assertEquals("100", vm.state.value.typedAnswer)
    }

    @Test
    fun `six digit cap is preserved`() {
        repeat(8) { vm.appendDigit(9) }
        assertEquals("999999", vm.state.value.typedAnswer)
    }
}
