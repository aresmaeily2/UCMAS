package ir.abacus.kids.data

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * اطمینان از وجود فایل واحد محتوای آموزشی در assets اپ (OFF-01 / CUR-02).
 * اعتبارسنجی کامل ساختار و کلید پاسخ‌ها در core-domain انجام می‌شود؛
 * این تست فقط وجود و مسیر درست فایل در بسته اپ را تضمین می‌کند.
 */
class CurriculumAssetPresenceTest {

    @Test
    fun curriculumAssetFileExistsInsideAppAssets() {
        val file = File("src/main/assets/curriculum/mvp_curriculum_v1.json")
        assertTrue("فایل محتوای آموزشی در assets اپ وجود ندارد", file.exists())
        val text = file.readText()
        assertTrue("schemaVersion در فایل نیست", text.contains("\"schemaVersion\""))
        assertTrue("درس‌ها خالی‌اند", text.contains("\"lessons\""))
    }
}
