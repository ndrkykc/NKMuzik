package com.nkapps.nkmuzik.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.nkapps.nkmuzik.R
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class CategoryItem(
    val title: String,
    val accentColor: Color
)

@Composable
fun CategoryCard(
    item: CategoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(52.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Accent Color Strip (Matching YouTube Music Category Card Design)
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(item.accentColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ExploreCategoriesScreen(
    onBack: () -> Unit,
    onSelectCategory: (String) -> Unit
) {
    val isEnglish = com.nkapps.nkmuzik.utils.LanguageManager.getLanguage() == "en"

    val moodsAndMoments = if (isEnglish) {
        listOf(
            CategoryItem("Workout", Color(0xFFFF6D00)),
            CategoryItem("Energy Boost", Color(0xFFFFD600)),
            CategoryItem("Gaming", Color(0xFF00E676)),
            CategoryItem("Relaxation", Color(0xFF2979FF)),
            CategoryItem("Hanukkah", Color(0xFF29B6F6)),
            CategoryItem("Feel Good", Color(0xFF76FF03)),
            CategoryItem("Sad", Color(0xFF651FFF)),
            CategoryItem("Commute", Color(0xFFFF9100)),
            CategoryItem("Focus", Color(0xFF00B0FF)),
            CategoryItem("Party", Color(0xFFD500F9)),
            CategoryItem("Romance", Color(0xFFFF1744)),
            CategoryItem("Sleep", Color(0xFF3F51B5))
        )
    } else {
        listOf(
            CategoryItem("Egzersiz", Color(0xFFFF6D00)),
            CategoryItem("Enerji patlaması", Color(0xFFFFD600)),
            CategoryItem("Gaming", Color(0xFF00E676)),
            CategoryItem("Gevşeme", Color(0xFF2979FF)),
            CategoryItem("Hanukkah", Color(0xFF29B6F6)),
            CategoryItem("Havam yerinde", Color(0xFF76FF03)),
            CategoryItem("Hüzünlü", Color(0xFF651FFF)),
            CategoryItem("İşe gidip gelme", Color(0xFFFF9100)),
            CategoryItem("Konsantrasyon", Color(0xFF00B0FF)),
            CategoryItem("Parti", Color(0xFFD500F9)),
            CategoryItem("Romantik", Color(0xFFFF1744)),
            CategoryItem("Uyku", Color(0xFF3F51B5))
        )
    }

    val genres = if (isEnglish) {
        listOf(
            CategoryItem("African", Color(0xFF00C853)),
            CategoryItem("Family", Color(0xFF00B8D4)),
            CategoryItem("Arabesque", Color(0xFFFF3D00)),
            CategoryItem("Arabic", Color(0xFFFFAB00)),
            CategoryItem("Folk & Traditional", Color(0xFF8D6E63)),
            CategoryItem("Pop", Color(0xFFEC407A)),
            CategoryItem("Rap & Hip-Hop", Color(0xFFFF6E40)),
            CategoryItem("Rock", Color(0xFF78909C)),
            CategoryItem("Jazz & Blues", Color(0xFFAB47BC)),
            CategoryItem("Classical", Color(0xFF5C6BC0)),
            CategoryItem("Electronic", Color(0xFF26A69A)),
            CategoryItem("Metal", Color(0xFF424242))
        )
    } else {
        listOf(
            CategoryItem("Afrika", Color(0xFF00C853)),
            CategoryItem("Aile", Color(0xFF00B8D4)),
            CategoryItem("Arabesk", Color(0xFFFF3D00)),
            CategoryItem("Arapça", Color(0xFFFFAB00)),
            CategoryItem("Türkü ve geleneksel", Color(0xFF8D6E63)),
            CategoryItem("Pop", Color(0xFFEC407A)),
            CategoryItem("Rap ve Hip-Hop", Color(0xFFFF6E40)),
            CategoryItem("Rock", Color(0xFF78909C)),
            CategoryItem("Caz ve Blues", Color(0xFFAB47BC)),
            CategoryItem("Klasik Müzik", Color(0xFF5C6BC0)),
            CategoryItem("Elektronik", Color(0xFF26A69A)),
            CategoryItem("Metal", Color(0xFF424242))
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Sticky Top Header Bar
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Geri",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = stringResource(R.string.explore_moods_and_genres),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Scrollable Category Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Section 1: Ruh halleri ve anlar
                Text(
                    text = stringResource(R.string.explore_moods_and_moments),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    moodsAndMoments.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CategoryCard(
                                item = pair[0],
                                onClick = { onSelectCategory(pair[0].title) },
                                modifier = Modifier.weight(1f)
                            )

                            if (pair.size > 1) {
                                CategoryCard(
                                    item = pair[1],
                                    onClick = { onSelectCategory(pair[1].title) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Section 2: Türler
                Text(
                    text = stringResource(R.string.explore_genres),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    genres.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CategoryCard(
                                item = pair[0],
                                onClick = { onSelectCategory(pair[0].title) },
                                modifier = Modifier.weight(1f)
                            )

                            if (pair.size > 1) {
                                CategoryCard(
                                    item = pair[1],
                                    onClick = { onSelectCategory(pair[1].title) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
