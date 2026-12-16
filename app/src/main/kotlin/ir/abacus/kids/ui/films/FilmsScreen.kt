package ir.abacus.kids.ui.films

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ir.abacus.kids.R
import ir.abacus.kids.media.FilmCatalog
import ir.abacus.kids.media.FilmItem
import ir.abacus.kids.media.VideoResolution
import ir.abacus.kids.ui.abacus.toPersianDigits
import ir.abacus.kids.ui.design.UcmasCard
import ir.abacus.kids.ui.design.UcmasDimens
import ir.abacus.kids.ui.design.UcmasEmptyState
import ir.abacus.kids.ui.design.UcmasErrorState
import ir.abacus.kids.ui.design.UcmasIconButton
import ir.abacus.kids.ui.design.UcmasIcons
import ir.abacus.kids.ui.design.UcmasLoadingState
import ir.abacus.kids.ui.theme.LocalUcmasSpec
import ir.abacus.kids.ui.video.LessonVideoScreen
import ir.abacus.kids.ui.video.VideoIcons

const val FILMS_LIST_TEST_TAG = "films_list"
fun filmCardTestTag(lessonId: String) = "film_card_$lessonId"

/**
 * بخش مستقل «فیلم‌های آموزشی» (دستور مالک b4826a3d بند ۲): دسترسی مستقیم به فیلم همهٔ درس‌ها
 * بدون ورود به درس. فهرست از مانیفست رسانهٔ همراه بسته خوانده می‌شود و پخش هر فیلم همان پخش‌کنندهٔ
 * آفلاین درس است (راستی‌آزمایی SHA-256، زیرنویس فارسی، بدون اینترنت).
 */
@Composable
fun FilmsScreen(
    loadCatalog: suspend () -> FilmCatalog,
    loadThumbnail: suspend (String) -> ByteArray?,
    resolve: suspend (String) -> VideoResolution,
    onBack: () -> Unit,
    reduceMotion: Boolean = false,
) {
    val spec = LocalUcmasSpec.current
    var catalog by remember { mutableStateOf<FilmCatalog?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    // فیلم باز با چرخش صفحه حفظ می‌شود
    var openLessonId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(attempt) {
        failed = false
        catalog = null
        val result = runCatching { loadCatalog() }
        result.onSuccess { catalog = it }.onFailure {
            android.util.Log.e("FilmsScreen", "catalog load failed", it)
            failed = true
        }
    }

    val films = (catalog as? FilmCatalog.Films)?.items.orEmpty()
    val open = openLessonId?.let { id -> films.firstOrNull { it.lessonId == id } }
    if (open != null) {
        LessonVideoScreen(
            lessonId = open.lessonId,
            lessonTitleFa = open.titleFa,
            resolve = resolve,
            onClose = { openLessonId = null },
        )
        return
    }
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag(FILMS_LIST_TEST_TAG),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.films_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = spec.textPrimary,
                )
                Text(
                    text = stringResource(R.string.films_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = spec.textSecondary,
                )
            }
            UcmasIconButton(
                icon = UcmasIcons.Close,
                contentDescription = stringResource(R.string.films_back_cd),
                onClick = onBack,
                tint = spec.textSecondary,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        when {
            failed -> UcmasErrorState(
                message = stringResource(R.string.films_load_error),
                onRetry = { attempt += 1 },
            )
            catalog == null -> UcmasLoadingState(
                message = stringResource(R.string.films_loading),
                reduceMotion = reduceMotion,
            )
            catalog is FilmCatalog.Invalid -> UcmasErrorState(
                message = stringResource(R.string.films_load_error),
                onRetry = { attempt += 1 },
            )
            films.isEmpty() -> UcmasEmptyState(
                message = stringResource(R.string.films_empty),
                hint = stringResource(R.string.state_empty_hint),
                icon = UcmasIcons.Book,
            )
            else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                films.forEachIndexed { index, film ->
                    FilmCard(
                        number = index + 1,
                        film = film,
                        loadThumbnail = loadThumbnail,
                        onPlay = { openLessonId = film.lessonId },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun FilmCard(
    number: Int,
    film: FilmItem,
    loadThumbnail: suspend (String) -> ByteArray?,
    onPlay: () -> Unit,
) {
    val spec = LocalUcmasSpec.current
    var thumb by remember(film.thumbnailPath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(film.thumbnailPath) {
        val path = film.thumbnailPath ?: return@LaunchedEffect
        val bytes = runCatching { loadThumbnail(path) }.getOrNull() ?: return@LaunchedEffect
        thumb = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
    }
    val minutes = (film.durationMs / 60_000L).toInt()
    val seconds = ((film.durationMs / 1_000L) % 60L).toInt()
    val duration = stringResource(
        R.string.films_duration,
        minutes.toPersianDigits(),
        seconds.toString().padStart(2, '0').toPersianDigits(),
    )
    val title = stringResource(R.string.films_item_title, number.toPersianDigits(), film.titleFa)
    UcmasCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(filmCardTestTag(film.lessonId))
            .clip(RoundedCornerShape(UcmasDimens.radiusXl))
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.films_play_label), onClick = onPlay),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(128.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(UcmasDimens.radiusSm))
                    .background(spec.primarySoft),
            ) {
                thumb?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .background(spec.primary.copy(alpha = 0.85f), CircleShape),
                ) {
                    Icon(
                        imageVector = VideoIcons.Play,
                        contentDescription = null,
                        tint = spec.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = spec.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = duration,
                    style = MaterialTheme.typography.bodySmall,
                    color = spec.textSecondary,
                )
            }
        }
    }
}
