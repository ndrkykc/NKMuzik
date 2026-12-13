package com.nkapps.nkmuzik.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onCheckForUpdates: () -> Unit
) {
    val isDarkTheme = MaterialTheme.colorScheme.background == DeepNightBlue

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.statusBarsPadding(),
                windowInsets = WindowInsets(0.dp)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.check_for_updates),
                        color = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            textDecoration = TextDecoration.Underline
                        ),
                        modifier = Modifier.clickable { onCheckForUpdates() }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // ÜST MÜKEMMEL BAŞLIK (HyperOS Stili - Sabit/Sticky)
            Text(
                text = "NK Music",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.app_build_info, com.nkapps.nkmuzik.BuildConfig.VERSION_NAME, com.nkapps.nkmuzik.BuildConfig.VERSION_CODE),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(16.dp))

            // ORTA ALAN: NELER YENİ? (Kaydırılabilir İçerik)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.whats_new_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(14.dp))

                val isEnglish = com.nkapps.nkmuzik.utils.LanguageManager.getLanguage() == "en"

                val changelogItems = if (isEnglish) {
                    listOf(
                        ChangelogItemData(
                            icon = Icons.Rounded.Tune,
                            title = "🎛️ Easy & Professional Modes",
                            description = "Added simplified Easy Mode and advanced Professional Mode options."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.PhonelinkSetup,
                            title = "🌐 Dynamic Online Home",
                            description = "Introduced an Online Home Screen that dynamically updates based on your listening habits and chosen artists."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.ViewAgenda,
                            title = "📱 Bottom Navigation Bar",
                            description = "Added flexible bottom navigation bar layout options."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.OndemandVideo,
                            title = "🎬 Music / Video Modes",
                            description = "Enabled seamless one-tap switching between Music and Video playback modes."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Person,
                            title = "🎤 Artist & Album Pages",
                            description = "Added direct navigation to dedicated artist and album detail pages."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.DarkMode,
                            title = "🖤 Pure Black Dark Theme",
                            description = "Added AMOLED pitch-black background with high-contrast Dark Mode."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "📻 Personalized Mixes & Radios",
                            description = "Integrated custom track mixes, artist radios, and discovery feeds."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.ColorLens,
                            title = "🎭 Moods & Genre Filters",
                            description = "Added filters like All, Energetic, Upbeat, Relaxing, Party, Sad, and Workout."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.SortByAlpha,
                            title = "✨ Language & Visual Enhancements",
                            description = "Applied complete English & Turkish localization and UI improvements."
                        )
                    )
                } else {
                    listOf(
                        ChangelogItemData(
                            icon = Icons.Rounded.Tune,
                            title = "🎛️ Kolay ve Profesyonel Kullanım",
                            description = "Sadeleştirilmiş Kolay Kullanım ve gelişmiş Profesyonel Kullanım modları eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.PhonelinkSetup,
                            title = "🌐 Çevrim İçi Ana Sayfa",
                            description = "Uygulamaya ilk kez eklenen Çevrim İçi Ana Sayfa ekranı ile dinleme alışkanlıklarınıza ve seçtiğiniz sanatçılara göre dinamik olarak yenilenen akıllı akış sunuldu."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.ViewAgenda,
                            title = "📱 Alt Menü Çubuğu Düzeni",
                            description = "Esnek gezinme ve gelişmiş alt menü çubuğu seçeneği eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.OndemandVideo,
                            title = "🎬 Müzik / Video Modları",
                            description = "Medya oynatıcıda Müzik ve Video modları arasında tek tıkla geçiş imkanı getirildi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Person,
                            title = "🎤 Sanatçı ve Albüm Sayfaları",
                            description = "Şarkılardan ve menülerden doğrudan sanatçı ve albüm detay sayfalarına erişim sağlandı."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.DarkMode,
                            title = "🖤 Koyu Siyah Tema",
                            description = "AMOLED siyah arka plan ve yüksek kontrastlı Koyu Tema seçeneği eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "📻 Sana Özel Miksler & Radyolar",
                            description = "Kullanıcıya özel sanatçı miksleri, şarkı radyoları ve keşif listeleri entegre edildi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.ColorLens,
                            title = "🎭 Ruh Halleri & Tür Filtreleri",
                            description = "Tümü, Enerjik, Keyifli, Rahatlama, Parti, Hüzünlü, Antrenman gibi gelişmiş tür filtreleri eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.SortByAlpha,
                            title = "✨ Dil ve Görsel İyileştirmeler",
                            description = "Eksiksiz Türkçe & İngilizce dil desteği ve arayüz iyileştirmeleri yapıldı."
                        )
                    )
                }

                changelogItems.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp).size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private data class ChangelogItemData(
    val icon: ImageVector,
    val title: String,
    val description: String
)
