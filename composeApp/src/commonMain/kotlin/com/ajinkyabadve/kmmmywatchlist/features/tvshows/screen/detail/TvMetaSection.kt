package com.ajinkyabadve.kmmmywatchlist.features.tvshows.screen.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajinkyabadve.kmmmywatchlist.core.ui.mouseHorizontalScroll
import com.ajinkyabadve.kmmmywatchlist.features.movies.screen.detail.formatFullReleaseDate
import com.ajinkyabadve.kmmmywatchlist.features.tvshows.model.TvDetail
import com.ajinkyabadve.kmmmywatchlist.openUrl
import mywatchlist.composeapp.generated.resources.Res
import mywatchlist.composeapp.generated.resources.section_genres
import mywatchlist.composeapp.generated.resources.section_keywords
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TvMetaSection(detail: TvDetail) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 16.dp),
    ) {
        // The title lives in TvHeroSection now, over the backdrop - same as the movie screen.

        // Info details row. Content rating and season/episode counts are deliberately absent:
        // the hero already states all three.
        FlowRow(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (detail.firstAirDate.isNotEmpty()) {
                val fullDate = formatFullReleaseDate(detail.firstAirDate)
                SuggestionChip(
                    onClick = {},
                    label = { Text(fullDate) },
                )
            }

            // Only when the hero is not already saying it: the ongoing badge covers returning shows,
            // so repeating it here would leave "Returning Series" on screen twice. Ended and
            // cancelled shows get no badge, and this is the only place that fact appears.
            detail.status?.takeIf { it.isNotEmpty() && !detail.isOngoing }?.let {
                SuggestionChip(
                    onClick = {},
                    label = { Text(it) },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Genres Section
        detail.genres?.let { genreList ->
            if (genreList.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.section_genres),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                val genresRowState = rememberLazyListState()
                LazyRow(
                    state = genresRowState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().mouseHorizontalScroll(genresRowState),
                ) {
                    items(genreList) { genre ->
                        AssistChip(
                            onClick = {},
                            label = { Text(genre.name, fontSize = 12.sp) },
                            colors =
                                AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                        )
                    }
                }
            }
        }

        // Keywords Section
        detail.keywords?.keywords?.let { keywordList ->
            if (keywordList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.section_keywords),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                val keywordsRowState = rememberLazyListState()
                LazyRow(
                    state = keywordsRowState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().mouseHorizontalScroll(keywordsRowState),
                ) {
                    items(keywordList.take(10)) { keyword ->
                        SuggestionChip(
                            onClick = {},
                            label = { Text(keyword.name, fontSize = 11.sp) },
                            border =
                                BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                ),
                        )
                    }
                }
            }
        }

        // Networks Section
        detail.networks?.let { networkList ->
            if (networkList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Networks",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = networkList.joinToString(", ") { it.name },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Rating Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Rating",
                tint = Color(0xFFFFD700),
            )
            Text(
                text = "${(detail.voteAverage * 10).toInt() / 10.0} / 10",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }

        TvExternalLinks(detail = detail)
    }
}

// External links as Material 3 assist chips, same pattern as the movie/person screens.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvExternalLinks(detail: TvDetail) {
    val ids = detail.externalIds
    val links =
        buildList {
            ids?.imdbId?.let { add("IMDb" to "https://www.imdb.com/title/$it/") }
            ids?.instagramId?.let { add("Instagram" to "https://www.instagram.com/$it/") }
            ids?.twitterId?.let { add("X" to "https://x.com/$it") }
            ids?.facebookId?.let { add("Facebook" to "https://www.facebook.com/$it") }
        }
    if (links.isEmpty()) return
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        links.forEach { (label, url) ->
            AssistChip(
                onClick = { openUrl(url) },
                label = { Text(label) },
            )
        }
    }
}
