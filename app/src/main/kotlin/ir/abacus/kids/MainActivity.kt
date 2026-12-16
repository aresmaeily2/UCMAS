package ir.abacus.kids

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.abacus.kids.audio.LessonAudio
import ir.abacus.kids.data.local.ChildProfileEntity
import ir.abacus.kids.data.repository.LearningRepository
import ir.abacus.kids.domain.model.SkillMasteryState
import ir.abacus.kids.ui.design.MohrehMascot
import ir.abacus.kids.ui.design.MascotMood
import ir.abacus.kids.ui.home.HomeScreen
import ir.abacus.kids.ui.journey.AdventurePathScreen
import ir.abacus.kids.ui.lesson.LessonScreen
import ir.abacus.kids.ui.nav.AppNavViewModel
import ir.abacus.kids.ui.nav.AppScreen
import ir.abacus.kids.ui.lesson.LessonViewModel
import ir.abacus.kids.ui.onboarding.OnboardingScreen
import ir.abacus.kids.ui.parent.ParentDashboardScreen
import ir.abacus.kids.ui.parent.ParentGateScreen
import ir.abacus.kids.ui.physical.PhysicalPracticeRoute
import ir.abacus.kids.ui.physical.PhysicalPracticeViewModel
import ir.abacus.kids.ui.settings.SettingsScreen
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import ir.abacus.kids.ui.theme.UcmasMotion
import ir.abacus.kids.ui.theme.UcmasTheme
import ir.abacus.kids.ui.theme.themeById
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ناوبری ساده حالت‌محور برای MVP (ADR-11): صفحات اصلی اپ بدون وابستگی ناوبری اضافه.
 * همه مسیرها به داده واقعی Room وصل‌اند و هیچ صفحه ساختگی وجود ندارد.
 *
 * بازطراحی P0: تم فعال از پروفایل کودک خوانده می‌شود (انتخاب تم در تنظیمات)،
 * اسپلش برندشده «مهره» جای لودینگ خام را می‌گیرد و تنظیم کاهش حرکت کودک
 * به همه لایه‌های انیمیشنی (چرتکه/جشن/پس‌زمینه) به‌طور واقعی سیم‌کشی می‌شود.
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

/** internal (نه private) فقط تا آزمون تزریق خطای G33 بتواند ریشهٔ واقعی اپ را با repository خراب اجرا کند. */
@Composable
internal fun UcmasAppRoot(repository: LearningRepository) {
    val context = LocalContext.current
    val container = (context.applicationContext as UcmasApplication).container
    val scope = rememberCoroutineScope()

    var profile by remember { mutableStateOf<ChildProfileEntity?>(null) }
    var profileLoaded by remember { mutableStateOf(false) }
    // G33: خطای خواندن پایگاه‌داده دیگر کودک را به آنبوردینگ (و ساخت پروفایل تکراری) نمی‌فرستد؛
    // حالت خطا با «تلاش دوباره» نمایش داده می‌شود.
    var profileLoadFailed by remember { mutableStateOf(false) }
    var profileLoadAttempt by remember { mutableIntStateOf(0) }
    // B2a (GAP G38): صفحهٔ جاری در ViewModel اکتیویتی + SavedStateHandle — با چرخش/مرگ فرایند گم نمی‌شود.
    val nav: AppNavViewModel = viewModel()
    val screen = nav.screen

    // بارگذاری پروفایل فعال (تک‌پروفایلی MVP) — فاز ۶: هر خطای لود DB نباید اپ را در
    // صفحه خالی همیشگی نگه دارد (رفع crash-mode: خطا → آنبوردینگ، نه انجماد UI)
    LaunchedEffect(profileLoadAttempt) {
        val result = withContext(Dispatchers.IO) {
            ir.abacus.kids.ui.design.loadCatching { repository.getFirstProfile() }
        }
        when (result) {
            is ir.abacus.kids.ui.design.LoadState.Success -> {
                profile = result.value
                profileLoadFailed = false
            }
            is ir.abacus.kids.ui.design.LoadState.Failure -> {
                android.util.Log.e("UcmasMain", "getFirstProfile failed", result.cause)
                profileLoadFailed = true
            }
            ir.abacus.kids.ui.design.LoadState.Loading -> Unit
        }
        profileLoaded = true
    }

    // تم و مقیاس متن از پروفایل واقعی کودک؛ پیش از لود، تم پیش‌فرض برند
    // حالت کنتراست بالای والد (بر تم کودک مقدم؛ روشن/تیره بر اساس حالت سیستم)
    remember { ir.abacus.kids.ui.theme.HighContrastMode.init(context); true }
    val themeSpec = ir.abacus.kids.ui.theme.resolveThemeSpec(
        childThemeId = profile?.themeId,
        highContrast = ir.abacus.kids.ui.theme.HighContrastMode.enabled.value,
        systemDark = androidx.compose.foundation.isSystemInDarkTheme(),
    )
    val fontScale = profile?.fontScale ?: 1.0f

    // PHASE 4 (P0-VISUAL-TRANSFORMATION): گذر صفحه‌ها فقط وقتی حرکت دارد که
    // ۱) کودک «کاهش حرکت» نداشته باشد و ۲) مقیاس انیمیتور سیستم صفر نباشد
    // (دسترس‌پذیری سیستم‌سطح؛ بند ۱۰ مأموریت: Reduced Motion قربانی زیبایی نمی‌شود).
    val systemMotionScale = remember(profile?.reduceMotion) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }
    val animateScreenTransitions = !(profile?.reduceMotion ?: false) && systemMotionScale > 0f

    UcmasTheme(themeSpec = themeSpec, fontScale = fontScale) {
        AmbientRoot(reduceMotion = profile?.reduceMotion ?: false) {
            when {
                !profileLoaded -> BrandedSplash()

                profileLoadFailed -> androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    ir.abacus.kids.ui.design.UcmasErrorState(
                        message = stringResource(ir.abacus.kids.R.string.state_profile_load_error),
                        onRetry = {
                            profileLoaded = false
                            profileLoadAttempt += 1
                        },
                    )
                }

                profile == null -> OnboardingScreen { nickname, ageBand ->
                    scope.launch {
                        val created = withContext(Dispatchers.IO) {
                            repository.createProfile(nickname, ageBand.name, System.currentTimeMillis())
                        }
                        profile = created
                    }
                }

                else -> {
                // B2a: «بازگشت» سیستم در تنظیمات/مسیر/بخش والدین به خانه برمی‌گردد (پیش‌تر اپ بسته می‌شد).
                // درس و تمرین فیزیکی BackHandler درونی خود را دارند و این‌جا غیرفعال است.
                val backTarget = nav.systemBackTarget()
                BackHandler(enabled = backTarget != null) { backTarget?.let(nav::navigate) }
                ScreenCrossfade(
                    screen = screen,
                    animate = animateScreenTransitions,
                ) { currentScreen ->
                    when (currentScreen) {
                    AppScreen.Home -> profile?.let {
                        HomeScreen(
                            profile = it,
                            repository = repository,
                            onStartLesson = { nav.navigate(AppScreen.Lesson) },
                            onStartPhysicalPractice = { nav.navigate(AppScreen.PhysicalPractice) },
                            onOpenJourney = { nav.navigate(AppScreen.Journey) },
                            onOpenSettings = { nav.navigate(AppScreen.Settings) },
                            onOpenParentSection = { nav.navigate(AppScreen.ParentGate) },
                            onOpenStudio = { nav.navigate(AppScreen.Studio) },
                            onOpenFilms = { nav.navigate(AppScreen.Films) },
                            onOpenProgress = { nav.navigate(AppScreen.Progress) },
                        )
                    }

                    // دستور مالک b4826a3d بند ۲: بخش مستقل فیلم‌های آموزشی (آفلاین، راستی‌آزمایی SHA-256)
                    AppScreen.Films -> ir.abacus.kids.ui.films.FilmsScreen(
                        loadCatalog = { container.lessonMediaRepository.catalog() },
                        loadThumbnail = { path -> container.lessonMediaRepository.thumbnailBytes(path) },
                        resolve = { lessonId -> container.lessonMediaRepository.resolve(lessonId) },
                        onBack = { nav.navigate(AppScreen.Home) },
                        reduceMotion = profile?.reduceMotion ?: false,
                    )

                    // دستور مالک b4826a3d بند ۱: «پیشرفت من» از دادهٔ واقعی Room
                    AppScreen.Progress -> profile?.let {
                        ir.abacus.kids.ui.progress.ProgressScreen(
                            profile = it,
                            repository = repository,
                            onBack = { nav.navigate(AppScreen.Home) },
                        )
                    }

                    AppScreen.Studio -> ir.abacus.kids.ui.studio.AbacusStudioScreen(
                        reduceMotion = profile?.reduceMotion ?: false,
                        onBack = { nav.navigate(AppScreen.Home) },
                    )

                    AppScreen.Lesson -> profile?.let { child ->
                        val vm: LessonViewModel = viewModel(
                            key = child.id,
                            factory = LessonViewModel.Factory(child, repository, container.curriculumProvider),
                        )
                        // P0-R2 بند ۲: هر ورود به درس، نشست تازه و قطعی آغاز می‌کند
                        // (حتی اگر ViewModel بین ورودها دوباره استفاده شود)؛ پرچم
                        // rememberSaveable جلوی بازآغاز ناخواسته در recreate (چرخش/تغییر اندازه) را می‌گیرد.
                        val freshSessionStarted = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                        LaunchedEffect(child.id) {
                            if (!freshSessionStarted.value) {
                                freshSessionStarted.value = true
                                vm.beginFreshSession()
                            }
                        }
                        // FR-13: راهنمای صوتی واقعی روی گوینده سیستم؛ فقط با رضایت audioEnabled
                        val lessonAudio = remember { LessonAudio(context) { child.audioEnabled } }
                        DisposableEffect(Unit) {
                            onDispose { lessonAudio.release() }
                        }
                        LessonScreen(
                            viewModel = vm,
                            onExit = { nav.navigate(AppScreen.Home) },
                            fontScale = child.fontScale,
                            audio = lessonAudio,
                            reduceMotion = child.reduceMotion,
                            // WS4 (G35): ویدئوی آفلاین درس با راستی‌آزمایی SHA-256 (مانیفست رسانه)
                            videoResolver = { lessonId -> container.lessonMediaRepository.resolve(lessonId) },
                        )
                    }

                    // P0-R2 بخش B: تمرین با چرتکه فیزیکی — حالت مستقل با سؤال بزرگ،
                    // میز کار چرتکه واقعی و ورودی عددی؛ سابقه در Room ثبت می‌شود.
                    AppScreen.PhysicalPractice -> profile?.let { child ->
                        val vm: PhysicalPracticeViewModel = viewModel(
                            key = child.id,
                            factory = PhysicalPracticeViewModel.Factory(child, repository),
                        )
                        // P0-R2 بند ۲: ورود به تمرین فیزیکی همیشه از وضعیت آماده‌سازی شروع می‌شود
                        val freshStarted = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                        LaunchedEffect(child.id) {
                            if (!freshStarted.value) {
                                freshStarted.value = true
                                vm.resetToSetup()
                            }
                        }
                        val practiceAudio = remember { LessonAudio(context) { child.audioEnabled } }
                        DisposableEffect(Unit) {
                            onDispose { practiceAudio.release() }
                        }
                        PhysicalPracticeRoute(
                            viewModel = vm,
                            onExit = { nav.navigate(AppScreen.Home) },
                            audio = practiceAudio,
                            reduceMotion = child.reduceMotion,
                        )
                    }

                    // P0-R2 بخش A: مسیر ماجراجویی — نقشه ایستگاه‌ها با داده واقعی تسلط؛
                    // انتخاب ایستگاه، درس همان مهارت را باز می‌کند (skill جاری به‌روزرسانی می‌شود).
                    AppScreen.Journey -> profile?.let { child ->
                        var masteries by remember { mutableStateOf<List<SkillMasteryState>>(emptyList()) }
                        // G33: بارگذاری/خطا/تلاش دوباره به‌جای نقشهٔ خالیِ بی‌صدا هنگام خطای Room
                        var journeyLoad by remember { mutableStateOf<ir.abacus.kids.ui.design.LoadState<Unit>>(ir.abacus.kids.ui.design.LoadState.Loading) }
                        var journeyAttempt by remember { mutableIntStateOf(0) }
                        // P0-R2 بند ۶: نقشه از وضعیت واقعی و تازه‌ی Room خوانده می‌شود؛
                        // اگر موتور تطبیقی currentSkillId را جلو برده باشد، نقشه همان را نشان می‌دهد
                        // (پروفایل منجمدِ ابتدای اپ دیگر مبنای نقشه نیست).
                        var journeyProfile by remember { mutableStateOf(child) }
                        LaunchedEffect(child.id, journeyAttempt) {
                            journeyLoad = ir.abacus.kids.ui.design.LoadState.Loading
                            val result = withContext(Dispatchers.IO) {
                                ir.abacus.kids.ui.design.loadCatching {
                                    val p = repository.getProfile(child.id) ?: child
                                    p to repository.getMasteries(child.id)
                                }
                            }
                            journeyLoad = when (result) {
                                is ir.abacus.kids.ui.design.LoadState.Success -> {
                                    journeyProfile = result.value.first
                                    masteries = result.value.second
                                    ir.abacus.kids.ui.design.LoadState.Success(Unit)
                                }
                                is ir.abacus.kids.ui.design.LoadState.Failure -> {
                                    android.util.Log.e("UcmasMain", "journey load failed", result.cause)
                                    result
                                }
                                ir.abacus.kids.ui.design.LoadState.Loading -> ir.abacus.kids.ui.design.LoadState.Loading
                            }
                        }
                        when (journeyLoad) {
                        ir.abacus.kids.ui.design.LoadState.Loading -> ir.abacus.kids.ui.design.UcmasLoadingState(
                            message = stringResource(ir.abacus.kids.R.string.state_journey_loading),
                            modifier = Modifier.fillMaxSize(),
                            reduceMotion = child.reduceMotion,
                        )
                        is ir.abacus.kids.ui.design.LoadState.Failure -> ir.abacus.kids.ui.design.UcmasErrorState(
                            message = stringResource(ir.abacus.kids.R.string.state_journey_load_error),
                            onRetry = { journeyAttempt += 1 },
                            modifier = Modifier.fillMaxSize(),
                        )
                        is ir.abacus.kids.ui.design.LoadState.Success -> AdventurePathScreen(
                            profile = journeyProfile,
                            masteries = masteries,
                            onBack = { nav.navigate(AppScreen.Home) },
                            onStartSkill = { skillId ->
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        repository.updateProfileSettings(
                                            child.copy(currentSkillId = skillId),
                                            System.currentTimeMillis(),
                                        )
                                    }
                                    profile = withContext(Dispatchers.IO) {
                                        repository.getProfile(child.id)
                                    }
                                    nav.navigate(AppScreen.Lesson)
                                }
                            },
                            reduceMotion = child.reduceMotion,
                        )
                        }
                    }

                    AppScreen.Settings -> profile?.let {
                        SettingsScreen(
                            profile = it,
                            repository = repository,
                            onProfileUpdated = { updated -> profile = updated },
                            onBack = { nav.navigate(AppScreen.Home) },
                        )
                    }

                    AppScreen.ParentGate -> ParentGateScreen(
                        credentialStore = container.parentCredentialStore,
                        onUnlocked = { nav.onParentUnlocked() },
                        onCancel = { nav.navigate(AppScreen.Home) },
                    )

                    AppScreen.ParentDashboard -> profile?.let {
                        ParentDashboardScreen(
                            profile = it,
                            repository = repository,
                            onBack = { nav.navigate(AppScreen.Home) },
                            onProfileDeleted = {
                                profile = null
                                nav.navigate(AppScreen.Home)
                            },
                        )
                    }
                }
                }
                }
            }
        }
    }
}

/**
 * گذر صفحه‌های اصلی (PHASE 4 — Page Transitions): Crossfade استاندارد توکن‌محور؛
 * با کاهش حرکت (پروفایل یا سیستم) snap می‌شود تا هیچ حرکتی اجرا نشود.
 */
@Composable
private fun ScreenCrossfade(
    screen: AppScreen,
    animate: Boolean,
    content: @Composable (AppScreen) -> Unit,
) {
    Crossfade(
        targetState = screen,
        animationSpec = if (animate) UcmasMotion.standard() else androidx.compose.animation.core.snap(),
        label = "screenTransition",
    ) { currentScreen ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
            content(currentScreen)
        }
    }
}

/**
 * پس‌زمینه محیطی سراسری: گرادیان و عناصر تزئینی تم فعال زیر همه صفحه‌ها؛
 * با تنظیم کاهش حرکت کودک، نوسان عناصر شناور به‌طور کامل خاموش می‌شود.
 */
@Composable
private fun AmbientRoot(
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    ir.abacus.kids.ui.design.AmbientBackground(reduceMotion = reduceMotion) {
        content()
    }
}

/** اسپلش برندشده: ماسکات «مهره» + نام اپ — جای لودینگ پیش‌فرض سیستم */
@Composable
private fun BrandedSplash() {
    val spec = LocalUcmasSpec.current
    val context = androidx.compose.ui.platform.LocalContext.current
    // PHASE 4: نبض هاله اسپلش هم تابع مقیاس انیمیتور سیستم است — اگر کاربر
    // حرکت سیستم را خاموش کرده باشد، هاله ثابت می‌ماند (بند ۱۰ مأموریت)
    val systemMotionScale = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
    val breathe = if (systemMotionScale > 0f) {
        val transition = rememberInfiniteTransition(label = "splash")
        val value by transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(900), androidx.compose.animation.core.RepeatMode.Reverse),
            label = "breathe",
        )
        value
    } else {
        1.0f
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
            // هاله نبض پشت ماسکات — حس زنده بودن اپ هنگام بارگذاری
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = spec.primary.copy(alpha = 0.16f),
                    radius = size.minDimension * 0.22f * breathe,
                )
            }
            MohrehMascot(mood = MascotMood.HAPPY, size = 132.dp)
        }
        Spacer(modifier = Modifier.height(20.dp))
        androidx.compose.material3.Text(
            text = stringResource(ir.abacus.kids.R.string.app_name),
            style = androidx.compose.material3.MaterialTheme.typography.displaySmall,
            color = spec.textPrimary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        androidx.compose.material3.Text(
            text = stringResource(ir.abacus.kids.R.string.app_tagline),
            style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
            color = spec.textSecondary,
        )
    }
}
