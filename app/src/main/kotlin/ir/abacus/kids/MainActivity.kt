package ir.abacus.kids

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.abacus.kids.audio.LessonAudio
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.ui.home.HomeScreen
import ir.abacus.kids.ui.lesson.LessonScreen
import ir.abacus.kids.ui.lesson.LessonViewModel
import ir.abacus.kids.ui.onboarding.OnboardingScreen
import ir.abacus.kids.ui.parent.ParentDashboardScreen
import ir.abacus.kids.ui.parent.ParentGateScreen
import ir.abacus.kids.ui.settings.SettingsScreen
import ir.abacus.kids.ui.theme.UcmasTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ناوبری ساده حالت‌محور برای MVP (ADR-11): صفحات اصلی اپ بدون وابستگی ناوبری اضافه.
 * همه مسیرها به داده واقعی Room وصل‌اند و هیچ صفحه ساختگی وجود ندارد.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as UcmasApplication).container
        setContent {
            UcmasTheme {
                UcmasAppRoot(repository = container.learningRepository)
            }
        }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data object Lesson : Screen
    data object Settings : Screen
    data object ParentGate : Screen
    data object ParentDashboard : Screen
}

@Composable
private fun UcmasAppRoot(repository: LearningRepository) {
    val context = LocalContext.current
    val container = (context.applicationContext as UcmasApplication).container
    val scope = rememberCoroutineScope()

    var profile by remember { mutableStateOf<ChildProfileEntity?>(null) }
    var profileLoaded by remember { mutableStateOf(false) }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }

    // بارگذاری پروفایل فعال (تک‌پروفایلی MVP) — فاز ۶: هر خطای لود DB نباید اپ را در
    // صفحه خالی همیشگی نگه دارد (رفع crash-mode: خطا → آنبوردینگ، نه انجماد UI)
    LaunchedEffect(Unit) {
        profile = withContext(Dispatchers.IO) {
            runCatching { repository.getFirstProfile() }.onFailure { e ->
                android.util.Log.e("UcmasMain", "getFirstProfile failed", e)
            }.getOrNull()
        }
        profileLoaded = true
    }

    when {
        !profileLoaded -> Unit // لودینگ اولیه کوتاه

        profile == null -> OnboardingScreen { nickname, ageBand ->
            scope.launch {
                val created = withContext(Dispatchers.IO) {
                    repository.createProfile(nickname, ageBand.name, System.currentTimeMillis())
                }
                profile = created
            }
        }

        else -> when (screen) {
            Screen.Home -> profile?.let {
                HomeScreen(
                    profile = it,
                    onStartLesson = { screen = Screen.Lesson },
                    onOpenSettings = { screen = Screen.Settings },
                    onOpenParentSection = { screen = Screen.ParentGate },
                )
            }

            Screen.Lesson -> profile?.let { child ->
                val vm: LessonViewModel = viewModel(
                    key = child.id,
                    factory = LessonViewModel.Factory(child, repository, container.curriculumProvider),
                )
                // FR-13: راهنمای صوتی واقعی روی گوینده سیستم؛ فقط با رضایت audioEnabled
                val lessonAudio = remember { LessonAudio(context) { child.audioEnabled } }
                DisposableEffect(Unit) {
                    onDispose { lessonAudio.release() }
                }
                LessonScreen(
                    viewModel = vm,
                    onExit = { screen = Screen.Home },
                    fontScale = child.fontScale,
                    audio = lessonAudio,
                )
            }

            Screen.Settings -> profile?.let {
                SettingsScreen(
                    profile = it,
                    repository = repository,
                    onBack = { screen = Screen.Home },
                )
            }

            Screen.ParentGate -> ParentGateScreen(
                credentialStore = container.parentCredentialStore,
                onUnlocked = { screen = Screen.ParentDashboard },
                onCancel = { screen = Screen.Home },
            )

            Screen.ParentDashboard -> profile?.let {
                ParentDashboardScreen(
                    profile = it,
                    repository = repository,
                    onBack = { screen = Screen.Home },
                    onProfileDeleted = {
                        profile = null
                        screen = Screen.Home
                    },
                )
            }
        }
    }
}
