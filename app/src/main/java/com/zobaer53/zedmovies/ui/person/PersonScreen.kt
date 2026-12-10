package com.zobaer53.zedmovies.ui.person

import com.zobaer53.zedmovies.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.data.network.model.person.NetworkPerson
import com.zobaer53.zedmovies.data.network.model.person.NetworkPersonCredit
import com.zobaer53.zedmovies.data.network.util.buildImageUrl
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.smallcomponent.zedMoviesBackButton
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PersonRoute(
    onBackButtonClick: () -> Unit,
    onMediaClick: (MediaType.Details) -> Unit,
    viewModel: PersonViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(zedMoviesTheme.colors.primary)
            .statusBarsPadding()
    ) {
        when (val current = state) {
            PersonUiState.Loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = zedMoviesTheme.colors.accent
            )

            PersonUiState.Error -> Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.person_error), color = zedMoviesTheme.colors.textSecondary)
                Text(
                    modifier = Modifier.clickable(onClick = viewModel::load).padding(12.dp),
                    text = stringResource(R.string.retry),
                    color = zedMoviesTheme.colors.accent,
                    fontWeight = FontWeight.Bold
                )
            }

            is PersonUiState.Success -> PersonContent(current, onMediaClick)
        }
        zedMoviesBackButton(
            onClick = onBackButtonClick,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp)
        )
    }
}

@Composable
private fun PersonContent(state: PersonUiState.Success, onMediaClick: (MediaType.Details) -> Unit) {
    val person = state.person
    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 64.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .aspectRatio(0.68f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(zedMoviesTheme.colors.primaryVariant)
                ) {
                    person.profilePath?.let {
                        ZedMoviesNetworkImage(
                            modifier = Modifier.fillMaxSize(),
                            model = buildImageUrl(it),
                            contentDescription = person.name
                        )
                    }
                }
                Text(
                    text = person.name,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = zedMoviesTheme.colors.textPrimary
                )
            }
        }
        item { PersonalInfo(person) }
        val biography = person.biography?.trim().orEmpty()
        item {
            Section("Biografi") {
                if (biography.isBlank()) {
                    Text(
                        "Belum ada biografi untuk ${person.name}.",
                        style = zedMoviesTheme.typography.regular.h5,
                        color = zedMoviesTheme.colors.textSecondary
                    )
                } else {
                    var expanded by remember { mutableStateOf(false) }
                    Text(
                        text = biography,
                        style = zedMoviesTheme.typography.regular.h5,
                        color = zedMoviesTheme.colors.textPrimary,
                        maxLines = if (expanded) Int.MAX_VALUE else 6,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (biography.length > 280) {
                        Text(
                            modifier = Modifier.clickable { expanded = !expanded }.padding(vertical = 8.dp),
                            text = if (expanded) stringResource(R.string.person_less) else stringResource(R.string.person_more),
                            color = zedMoviesTheme.colors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        if (state.knownFor.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        text = stringResource(R.string.person_known_for_title),
                        style = zedMoviesTheme.typography.semiBold.h4,
                        color = zedMoviesTheme.colors.textPrimary
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.knownFor) { credit ->
                            Column(
                                modifier = Modifier
                                    .width(112.dp)
                                    .clickable { onMediaClick(credit.toDetails()) },
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.68f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(zedMoviesTheme.colors.primaryVariant)
                                ) {
                                    credit.posterPath?.let {
                                        ZedMoviesNetworkImage(
                                            modifier = Modifier.fillMaxSize(),
                                            model = buildImageUrl(it),
                                            contentDescription = credit.displayTitle()
                                        )
                                    }
                                }
                                Text(
                                    text = credit.displayTitle(),
                                    style = zedMoviesTheme.typography.medium.h6,
                                    color = zedMoviesTheme.colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        if (state.filmography.isNotEmpty()) {
            item {
                Text(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    text = stringResource(R.string.person_acted_in),
                    style = zedMoviesTheme.typography.semiBold.h4,
                    color = zedMoviesTheme.colors.textPrimary
                )
            }
            state.filmography.forEach { (year, credits) ->
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = year,
                            fontWeight = FontWeight.Bold,
                            color = zedMoviesTheme.colors.accent
                        )
                        credits.forEach { credit ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onMediaClick(credit.toDetails()) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = credit.displayTitle(),
                                    style = zedMoviesTheme.typography.semiBold.h5,
                                    color = zedMoviesTheme.colors.textPrimary
                                )
                                val role = credit.character?.takeIf { it.isNotBlank() }
                                val kind = if (credit.mediaType == "tv") "Serial TV" else "Film"
                                Text(
                                    text = if (role != null) "$kind • sebagai $role" else kind,
                                    style = zedMoviesTheme.typography.medium.h7,
                                    color = zedMoviesTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = zedMoviesTheme.typography.semiBold.h4,
            color = zedMoviesTheme.colors.textPrimary
        )
        content()
    }
}

@Composable
private fun PersonalInfo(person: NetworkPerson) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val locale = com.zobaer53.zedmovies.ui.AppLanguage.locale(context)
    val lKnownFor = stringResource(R.string.person_known_dept)
    val lGender = stringResource(R.string.person_gender)
    val lBorn = stringResource(R.string.person_birthday)
    val lDied = stringResource(R.string.person_deathday)
    val lPlace = stringResource(R.string.person_birthplace)
    val lAlso = stringResource(R.string.person_also_known)
    val gender = genderName(person.gender)
    val dept = person.knownForDepartment?.takeIf { it.isNotBlank() }?.let { departmentName(it) }
    val ageText = ageSuffix(person, stringResource(R.string.person_age, ageYears(person)))
    val rows = buildList {
        dept?.let { add(lKnownFor to it) }
        add(lGender to gender)
        formatDate(person.birthday, locale)?.let { add(lBorn to it + ageText) }
        formatDate(person.deathday, locale)?.let { add(lDied to it) }
        person.placeOfBirth?.takeIf { it.isNotBlank() }?.let { add(lPlace to it) }
        val others = person.alsoKnownAs.filter { it.isNotBlank() }.take(3)
        if (others.isNotEmpty()) add(lAlso to others.joinToString(", "))
    }
    Section(stringResource(R.string.person_info_title)) {
        rows.forEach { (label, value) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    modifier = Modifier.width(120.dp),
                    text = label,
                    style = zedMoviesTheme.typography.medium.h5,
                    color = zedMoviesTheme.colors.textSecondary
                )
                Text(
                    modifier = Modifier.weight(1f),
                    text = value,
                    style = zedMoviesTheme.typography.semiBold.h5,
                    color = zedMoviesTheme.colors.textPrimary
                )
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

private fun NetworkPersonCredit.displayTitle(): String =
    (if (mediaType == "tv") name else title)?.takeIf { it.isNotBlank() } ?: title ?: name ?: "-"

private fun NetworkPersonCredit.toDetails(): MediaType.Details =
    if (mediaType == "tv") MediaType.Details.TvShow(id) else MediaType.Details.Movie(id)

@Composable
private fun genderName(gender: Int?): String = stringResource(
    when (gender) {
        1 -> R.string.gender_female
        2 -> R.string.gender_male
        3 -> R.string.gender_nonbinary
        else -> R.string.gender_unknown
    }
)

@Composable
private fun departmentName(value: String): String = when (value) {
    "Acting" -> stringResource(R.string.dept_acting)
    "Directing" -> stringResource(R.string.dept_directing)
    "Writing" -> stringResource(R.string.dept_writing)
    "Production" -> stringResource(R.string.dept_production)
    "Sound" -> stringResource(R.string.dept_sound)
    "Camera" -> stringResource(R.string.dept_camera)
    "Editing" -> stringResource(R.string.dept_editing)
    "Art" -> stringResource(R.string.dept_art)
    "Crew" -> stringResource(R.string.dept_crew)
    else -> value
}

private fun formatDate(value: String?, locale: Locale): String? = try {
    if (value.isNullOrBlank()) null
    else LocalDate.parse(value).format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
} catch (e: Exception) {
    null
}

/** Umur dalam tahun, atau -1 kalau tanggal lahirnya gak ada/rusak. */
private fun ageYears(person: NetworkPerson): Int = try {
    val birth = LocalDate.parse(person.birthday)
    val end = if (person.deathday.isNullOrBlank()) LocalDate.now() else LocalDate.parse(person.deathday)
    Period.between(birth, end).years
} catch (e: Exception) {
    -1
}

private fun ageSuffix(person: NetworkPerson, text: String): String = if (ageYears(person) >= 0) " $text" else ""
