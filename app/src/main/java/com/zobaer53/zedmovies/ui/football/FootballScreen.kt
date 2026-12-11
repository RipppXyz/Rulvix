package com.zobaer53.zedmovies.ui.football

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination
import com.zobaer53.zedmovies.ui.component.LocalBottomBarPadding
import com.zobaer53.zedmovies.ui.component.RulvixHeader
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

object FootballDestination : zedMoviesNavigationDestination {
    override val route = "football_route"
    override val destination = "football_destination"
}

fun NavGraphBuilder.footballGraph(onSearchClick: () -> Unit, onBellClick: () -> Unit) =
    composable(route = FootballDestination.route) { FootballRoute(onSearchClick, onBellClick) }

private val Leagues = listOf(
    "idn.1" to "Liga 1", "eng.1" to "Premier League", "esp.1" to "LaLiga", "ita.1" to "Serie A",
    "ger.1" to "Bundesliga", "fra.1" to "Ligue 1", "uefa.champions" to "UCL", "uefa.europa" to "UEL"
)

private data class Match(val time: Date, val home: String, val away: String, val score: String, val state: String, val status: String)
private data class Rank(val pos: Int, val team: String, val played: String, val diff: String, val points: String)
private data class Board(val matches: List<Match>, val table: List<Rank>)

private val client = OkHttpClient()

private fun get(url: String): JSONObject =
    client.newCall(Request.Builder().url(url).build()).execute().use {
        check(it.isSuccessful)
        JSONObject(it.body!!.string())
    }

private fun load(league: String): Board {
    val day = SimpleDateFormat("yyyyMMdd", Locale.US)
    fun offset(d: Int) = day.format(Calendar.getInstance().apply { add(Calendar.DATE, d) }.time)
    val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    val events = get("https://site.api.espn.com/apis/site/v2/sports/soccer/$league/scoreboard?dates=${offset(-14)}-${offset(30)}&limit=200")
        .getJSONArray("events")
    val matches = (0 until events.length()).mapNotNull { i ->
        runCatching {
            val e = events.getJSONObject(i)
            val teams = e.getJSONArray("competitions").getJSONObject(0).getJSONArray("competitors")
            val sides = (0 until teams.length()).map { teams.getJSONObject(it) }
            val h = sides.first { it.getString("homeAway") == "home" }
            val a = sides.first { it.getString("homeAway") == "away" }
            val type = e.getJSONObject("status").getJSONObject("type")
            Match(
                iso.parse(e.getString("date"))!!,
                h.getJSONObject("team").getString("displayName"),
                a.getJSONObject("team").getString("displayName"),
                "${h.optString("score")} - ${a.optString("score")}",
                type.getString("state"), type.optString("shortDetail")
            )
        }.getOrNull()
    }
    // Klasemen gagal (mis. fase gugur) tidak boleh menghilangkan jadwal.
    val table = runCatching {
        val rows = get("https://site.api.espn.com/apis/v2/sports/soccer/$league/standings")
            .getJSONArray("children").getJSONObject(0).getJSONObject("standings").getJSONArray("entries")
        (0 until rows.length()).map { i ->
            val r = rows.getJSONObject(i)
            val s = r.getJSONArray("stats")
            val stat = (0 until s.length()).associate { s.getJSONObject(it).optString("name") to s.getJSONObject(it).optString("displayValue") }
            Rank(stat["rank"]?.toIntOrNull() ?: (i + 1), r.getJSONObject("team").getString("displayName"),
                stat["gamesPlayed"].orEmpty(), stat["pointDifferential"].orEmpty(), stat["points"].orEmpty())
        }.sortedBy { it.pos }
    }.getOrDefault(emptyList())
    return Board(matches, table)
}

@Composable
internal fun FootballRoute(onSearchClick: () -> Unit, onBellClick: () -> Unit) {
    var league by remember { mutableStateOf(Leagues[0].first) }
    var tab by remember { mutableIntStateOf(0) }
    var retry by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<Result<Board>?>(null) }
    LaunchedEffect(league, retry) {
        result = null
        while (true) {
            val fresh = withContext(Dispatchers.IO) { runCatching { load(league) } }
            if (fresh.isSuccess || result == null) result = fresh
            delay(60_000)
        }
    }
    val indo = Locale.getDefault().language in listOf("in", "id")
    val colors = zedMoviesTheme.colors
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    ) {
        RulvixHeader(onSearchClick = onSearchClick, onBellClick = onBellClick)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Leagues) { (id, name) -> FilterChip(selected = id == league, onClick = { league = id }, label = { Text(name) }) }
        }
        TabRow(selectedTabIndex = tab, containerColor = colors.primary, contentColor = colors.accent) {
            (if (indo) listOf("Jadwal", "Hasil", "Klasemen") else listOf("Fixtures", "Results", "Table")).forEachIndexed { i, t ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) })
            }
        }
        Crossfade(targetState = tab to result, label = "football") { (page, res) ->
            val board = res?.getOrNull()
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    res == null -> CircularProgressIndicator(color = colors.accent)
                    board == null -> TextButton(onClick = { retry++ }) { Text(if (indo) "Gagal memuat. Coba lagi" else "Failed to load. Retry") }
                    (page == 2 && board.table.isEmpty()) || (page != 2 && board.matches.none { (it.state == "post") == (page == 1) }) ->
                        Text(if (indo) "Belum ada data" else "No data yet", color = colors.textSecondary)
                    else -> LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 12.dp + LocalBottomBarPadding.current),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (page == 2) {
                            item { Line("#", if (indo) "Tim" else "Team", if (indo) "Main" else "P", if (indo) "SG" else "GD", "Pts") }
                            items(board.table) { Line("${it.pos}", it.team, it.played, it.diff, it.points) }
                        } else {
                            val list = board.matches.filter { (it.state == "post") == (page == 1) }
                                .sortedBy { if (page == 1) -it.time.time else it.time.time }
                            items(list) { MatchCard(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchCard(m: Match) {
    val colors = zedMoviesTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.primaryVariant).padding(14.dp)) {
        Text(
            SimpleDateFormat("EEE, d MMM \u2022 HH:mm", Locale.getDefault()).format(m.time) +
                if (m.state == "in") "  \u25CF LIVE ${m.status}" else "",
            color = if (m.state == "in") colors.accent else colors.textSecondary
        )
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(m.home, Modifier.weight(1f), color = colors.textPrimary)
            Text(if (m.state == "pre") "vs" else m.score, Modifier.padding(horizontal = 12.dp), color = colors.textPrimary)
            Text(m.away, Modifier.weight(1f), color = colors.textPrimary, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun Line(pos: String, team: String, p: String, gd: String, pts: String) {
    val c = zedMoviesTheme.colors.textPrimary
    Row(Modifier.fillMaxWidth()) {
        Text(pos, Modifier.width(28.dp), color = c)
        Text(team, Modifier.weight(1f), color = c, maxLines = 1)
        listOf(p, gd, pts).forEach { Text(it, Modifier.width(44.dp), color = c, textAlign = TextAlign.End) }
    }
}
