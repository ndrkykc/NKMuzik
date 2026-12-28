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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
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
                            icon = Icons.Rounded.AutoAwesome,
                            title = "✨ Interactive Playback Controls",
                            description = "Added horizontal swipe track switching in the mini player and pull-down fullscreen lyrics support."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Tune,
                            title = "🔍 Search Settings & Smart Filtering",
                            description = "Consolidated search filters and history controls into the Search Settings sheet, with duration and content filtering enabled by default in Pro mode."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.PhonelinkSetup,
                            title = "📱 Widget & Interface Refinements",
                            description = "Refreshed the home screen widget with adaptive cover colors and streamlined home, artist, and category layouts."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Lyrics,
                            title = "🎵 PRO Player & Fullscreen Lyrics",
                            description = "Added quick action pills, expandable fullscreen lyrics mode, and a Cast shortcut to the player."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Language,
                            title = "🌍 Complete Language & Theme Polish",
                            description = "Completed English localization across all screens and balanced pill and dynamic cover colors for every theme."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Backup,
                            title = "💾 Playlist & Favorites Backup",
                            description = "Back up and restore your playlists, favorite tracks, and favorite artists with a single tap."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Tune,
                            title = "🎶 Enhanced Lyrics Support",
                            description = "Added automatic multi-source lyrics (LRCLIB, Lyrics.ovh, YouTube Captions), local .lrc file support, and offline caching."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.FilterAlt,
                            title = "📂 Library Filters",
                            description = "Added options to hide short audio clips and exclude unwanted folders from your music library."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.BarChart,
                            title = "📊 Listening Statistics (My Summary)",
                            description = "Added an on-device summary screen showing your most played tracks and top artists."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Equalizer,
                            title = "🎚️ Persistent Equalizer Settings",
                            description = "Your equalizer and bass boost preferences are now automatically saved across app restarts."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Bolt,
                            title = "⚡ Speed, Security & Size Improvements",
                            description = "Faster app startup, smaller app size, stronger connection security, and smoother local library scanning."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Person,
                            title = "🎤 Artist Detail Revamped",
                            description = "Artist profile pages completely redesigned with a more modern and comprehensive layout."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.ViewAgenda,
                            title = "🔍 Artists Added to Search Suggestions",
                            description = "Artist profiles are now included along with songs in search results."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "✨ Visual Improvements Made",
                            description = "General visual improvements applied throughout the app."
                        )
                    )
                } else {
                    listOf(
                        ChangelogItemData(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "✨ Etkileşimli Oynatma Kontrolleri",
                            description = "Mini oynatıcıda yatay kaydırma ile parça geçişi ve şarkı sözü ekranında aşağı sürükleyerek tam ekran görünümü desteği eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Tune,
                            title = "🔍 Arama Ayarları & Akıllı Filtreleme",
                            description = "Arama filtreleri ve geçmiş yönetimi Arama Ayarları panelinde toplandı; Profesyonel modda içerik ve süre filtresi varsayılan olarak etkinleştirildi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.PhonelinkSetup,
                            title = "📱 Widget & Arayüz İyileştirmeleri",
                            description = "Ana ekran widget'ı dinamik kapak renkleriyle yenilendi; ana sayfa, sanatçı ve kategori görünümleri optimize edildi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Lyrics,
                            title = "🎵 PRO Oynatıcı & Tam Ekran Şarkı Sözleri",
                            description = "Oynatıcıya hızlı aksiyon kapsülleri, genişletilebilir tam ekran şarkı sözü modu ve Ekrana Yansıt kısayolu eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Language,
                            title = "🌍 Geliştirilmiş Dil & Tema Uyumu",
                            description = "Tüm ekranlarda İngilizce dil desteği tamamlandı; kapsül ve dinamik kapak renkleri her temaya göre dengelendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Backup,
                            title = "💾 Liste ve Favori Yedekleme",
                            description = "Çalma listelerinizi, favori şarkılarınızı ve favori sanatçılarınızı tek dokunuşla yedekleyip geri yükleyebilirsiniz."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Tune,
                            title = "🎶 Gelişmiş Şarkı Sözleri",
                            description = "Otomatik çoklu kaynak (LRCLIB, Lyrics.ovh, YouTube Altyazıları), yerel .lrc dosyaları ve çevrimdışı önbellek desteği eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.FilterAlt,
                            title = "📂 Kütüphane Filtreleri",
                            description = "Kısa ses kliplerini gizleme ve istenmeyen klasörleri müzik kütüphanesinden hariç tutma seçenekleri eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.BarChart,
                            title = "📊 Dinleme İstatistikleri (Özetim)",
                            description = "En çok dinlediğiniz şarkıları ve sanatçıları tamamen cihaz içinde gösteren Özetim ekranı eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Equalizer,
                            title = "🎚️ Kalıcı Ekolayzer Ayarları",
                            description = "Ekolayzer ve bas güçlendirme tercihleriniz artık uygulama kapatılıp açıldığında otomatik korunur."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Bolt,
                            title = "⚡ Hız, Güvenlik ve Boyut İyileştirmeleri",
                            description = "Daha hızlı uygulama açılışı, daha hafif kurulum dosyası, güçlendirilmiş bağlantı güvenliği ve daha akıcı kütüphane taraması sağlandı."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.Person,
                            title = "🎤 Sanatçı Detayı Yenilendi",
                            description = "Sanatçı profil sayfaları daha modern ve kapsamlı bir tasarımla baştan aşağı yenilendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.ViewAgenda,
                            title = "🔍 Arama Önerilerine Sanatçılar Eklendi",
                            description = "Arama sonuçlarında şarkılarla birlikte sanatçı profilleri de eklendi."
                        ),
                        ChangelogItemData(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "✨ Görsel İyileştirmeler Yapıldı",
                            description = "Uygulama genelinde görsel iyileştirmeler yapıldı."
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
