package com.nkapps.nkmuzik.ui.home.components

import androidx.compose.material.icons.automirrored.rounded.QueueMusic

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.nkapps.nkmuzik.R
import com.nkapps.nkmuzik.utils.ArtworkUtils
import com.nkapps.nkmuzik.ui.theme.AmberPrimary
import com.nkapps.nkmuzik.ui.theme.CardSurface
import com.nkapps.nkmuzik.ui.theme.DeepNightBlue
import com.nkapps.nkmuzik.ui.theme.LightAmberPrimary
import com.nkapps.nkmuzik.ui.theme.LightBackground
import com.nkapps.nkmuzik.ui.theme.LightCardSurface
import com.nkapps.nkmuzik.ui.theme.MysticGoldMat
import com.nkapps.nkmuzik.ui.theme.NKMüzikTheme
import com.nkapps.nkmuzik.ui.theme.PureBlackBackground
import com.nkapps.nkmuzik.ui.theme.PureBlackCardSurface
import com.nkapps.nkmuzik.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import java.util.Locale

data class OnboardingArtistItem(
    val id: String,
    val name: String,
    val genre: String,
    val imageUrl: String
)

data class OnboardingGenreItem(
    val id: String,
    val name: String,
    val gradientColors: List<Color>,
    val icon: ImageVector
)

// Türkçe arama filtresi normalizasyonu (örneğin "turku" -> "türkü", "muslum" -> "müslüm")
private fun String.normalizeTurkish(): String {
    return this.lowercase(Locale.forLanguageTag("tr-TR"))
        .replace("i̇", "i")
        .replace("ı", "i")
        .replace("ğ", "g")
        .replace("ü", "u")
        .replace("ş", "s")
        .replace("ö", "o")
        .replace("ç", "c")
}

val sampleGenres = listOf(
    OnboardingGenreItem("g_turku", "Türkü & Halk Müziği", listOf(Color(0xFF059669), Color(0xFF047857)), Icons.AutoMirrored.Rounded.QueueMusic),
    OnboardingGenreItem("g_sanat", "Geleneksel & Sanat Müziği", listOf(Color(0xFF991B1B), Color(0xFF7F1D1D)), Icons.Rounded.Album),
    OnboardingGenreItem("g_pop", "Pop", listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)), Icons.Rounded.MusicNote),
    OnboardingGenreItem("g_rock", "Rock & Metal", listOf(Color(0xFF8B5CF6), Color(0xFF3B82F6)), Icons.Rounded.GraphicEq),
    OnboardingGenreItem("g_rap", "Rap & Trap", listOf(Color(0xFFF59E0B), Color(0xFFEF4444)), Icons.Rounded.Mic),
    OnboardingGenreItem("g_arabesk", "Arabesk & Fantezi", listOf(Color(0xFFEF4444), Color(0xFF991B1B)), Icons.Rounded.Favorite),
    OnboardingGenreItem("g_akustik", "Akustik & Özgün", listOf(Color(0xFF10B981), Color(0xFF059669)), Icons.Rounded.Radio),
    OnboardingGenreItem("g_indie", "Indie & Alternatif", listOf(Color(0xFF84CC16), Color(0xFF10B981)), Icons.Rounded.Explore),
    OnboardingGenreItem("g_yoresel", "Karadeniz & Yöresel", listOf(Color(0xFF0284C7), Color(0xFF0369A1)), Icons.Rounded.Terrain),
    OnboardingGenreItem("g_elektronik", "Elektronik & Dance", listOf(Color(0xFF06B6D4), Color(0xFF3B82F6)), Icons.Rounded.FlashOn),
    OnboardingGenreItem("g_jazz", "Caz & Blues", listOf(Color(0xFFD97706), Color(0xFFB45309)), Icons.Rounded.LibraryMusic),
    OnboardingGenreItem("g_klasik", "Klasik Müzik", listOf(Color(0xFF6366F1), Color(0xFF4338CA)), Icons.Rounded.Piano),
    OnboardingGenreItem("g_dini", "Tasavvuf & Dini", listOf(Color(0xFF047857), Color(0xFF065F46)), Icons.Rounded.SelfImprovement),
    OnboardingGenreItem("g_yabanci", "Yabancı Pop", listOf(Color(0xFFF43F5E), Color(0xFFBE123C)), Icons.Rounded.Public),
    OnboardingGenreItem("g_90lar", "90'lar & Nostalji", listOf(Color(0xFFEAB308), Color(0xFFCA8A04)), Icons.Rounded.Restore)
)

// ANINDA VE KESİNTİSİZ YÜKLENEN SANATÇI PORTRE FOTOĞRAFLARI
val sampleArtists = listOf(
    // Türkü & Halk Müziği
    OnboardingArtistItem("a_neset", "Neşet Ertaş", "Türkü & Halk", "https://e-cdns-images.dzcdn.net/images/artist/c636f32863adfb0421255e4e89fb2d3b/250x250.jpg"),
    OnboardingArtistItem("a_musa", "Musa Eroğlu", "Türkü & Halk", "https://e-cdns-images.dzcdn.net/images/artist/0b36873523789f55e00311f9f2187bfb/250x250.jpg"),
    OnboardingArtistItem("a_veysel", "Aşık Veysel", "Türkü & Halk", "https://e-cdns-images.dzcdn.net/images/artist/1e7b165bf2d43cb8d9e2fb4201389e63/250x250.jpg"),
    OnboardingArtistItem("a_mahsuni", "Aşık Mahzuni Şerif", "Türkü & Halk", "https://e-cdns-images.dzcdn.net/images/artist/036f1b32d2011b931980ee98c2534f9a/250x250.jpg"),
    OnboardingArtistItem("a_selda", "Selda Bağcan", "Türkü & Halk", "https://e-cdns-images.dzcdn.net/images/artist/a1141ef19159981a4b9015926ec03b9b/250x250.jpg"),
    OnboardingArtistItem("a_volkan", "Volkan Konak", "Türkü & Yöresel", "https://e-cdns-images.dzcdn.net/images/artist/68d29b0a1d48c8b184f4e72be6114bf5/250x250.jpg"),
    OnboardingArtistItem("a_ahmet", "Ahmet Kaya", "Özgün Müzik", "https://e-cdns-images.dzcdn.net/images/artist/26f0f5b828d116c4c3b9b47000e395f8/250x250.jpg"),

    // Arabesk & Fantezi
    OnboardingArtistItem("a_muslum", "Müslüm Gürses", "Arabesk", "https://e-cdns-images.dzcdn.net/images/artist/4c3f58a3fdfebefef2f6f19069d2eb05/250x250.jpg"),
    OnboardingArtistItem("a_ibrahim", "İbrahim Tatlıses", "Arabesk", "https://e-cdns-images.dzcdn.net/images/artist/3364cd61f7dbbeec4aaeb27f12e1a3bc/250x250.jpg"),
    OnboardingArtistItem("a_ferdi", "Ferdi Tayfur", "Arabesk", "https://e-cdns-images.dzcdn.net/images/artist/4f4e78a6dbcdbb69fcd97103aeb0ee0e/250x250.jpg"),
    OnboardingArtistItem("a_ebru", "Ebru Gündeş", "Arabesk", "https://e-cdns-images.dzcdn.net/images/artist/ef8c558c738e469c362243d6cfbd3c62/250x250.jpg"),
    OnboardingArtistItem("a_yildiz", "Yıldız Tilbe", "Arabesk & Pop", "https://e-cdns-images.dzcdn.net/images/artist/44ebc40d216f4ec6d67b2d56d814ec9e/250x250.jpg"),

    // Rock & Anadolu Rock
    OnboardingArtistItem("a_baris", "Barış Manço", "Anadolu Rock", "https://e-cdns-images.dzcdn.net/images/artist/45f9fb5c7cf1e4a1a7c3971e422f281e/250x250.jpg"),
    OnboardingArtistItem("a_cem", "Cem Karaca", "Anadolu Rock", "https://e-cdns-images.dzcdn.net/images/artist/0506e76cf0e3b97775f05359a68a53e3/250x250.jpg"),
    OnboardingArtistItem("a_duman", "Duman", "Rock", "https://e-cdns-images.dzcdn.net/images/artist/90e50f55cf6e737c3555dbbb64a78cb9/250x250.jpg"),
    OnboardingArtistItem("a_sebnem", "Şebnem Ferah", "Rock", "https://e-cdns-images.dzcdn.net/images/artist/c1766a5c36ed577a06c823058aef10e2/250x250.jpg"),
    OnboardingArtistItem("a_teoman", "Teoman", "Rock", "https://e-cdns-images.dzcdn.net/images/artist/0d8b4e74bfd421255e4e89fb2d3bbef8/250x250.jpg"),
    OnboardingArtistItem("a_manga", "manga", "Rock", "https://e-cdns-images.dzcdn.net/images/artist/265d6bd5e6bcf12c32cf94df3cf1dfc8/250x250.jpg"),
    OnboardingArtistItem("a_haluk", "Haluk Levent", "Anadolu Rock", "https://e-cdns-images.dzcdn.net/images/artist/2b55f1f91b402cf89e3a6c116d9bb119/250x250.jpg"),
    OnboardingArtistItem("a_kirac", "Kıraç", "Anadolu Rock", "https://e-cdns-images.dzcdn.net/images/artist/4e90cbba6f7c8eb697f3ed6f634560a6/250x250.jpg"),

    // Pop
    OnboardingArtistItem("a_tarkan", "Tarkan", "Pop", "https://e-cdns-images.dzcdn.net/images/artist/f1b88e14b14d8bc0e998188151590740/250x250.jpg"),
    OnboardingArtistItem("a_sezen", "Sezen Aksu", "Pop", "https://e-cdns-images.dzcdn.net/images/artist/b17c76ba2925b39bfdb38bb4e1f74815/250x250.jpg"),
    OnboardingArtistItem("a_sertab", "Sertab Erener", "Pop", "https://e-cdns-images.dzcdn.net/images/artist/9ba26fbc1c9a6336e92ef3f545a90967/250x250.jpg"),
    OnboardingArtistItem("a_sila", "Sıla", "Pop", "https://e-cdns-images.dzcdn.net/images/artist/8b9ecf88bf8f3f619b027d7f7223b2dc/250x250.jpg"),
    OnboardingArtistItem("a_mabel", "Mabel Matiz", "Pop & Alternatif", "https://e-cdns-images.dzcdn.net/images/artist/733bc42ed4121bf30b05b81a79f53835/250x250.jpg"),
    OnboardingArtistItem("a_hadise", "Hadise", "Pop", "https://e-cdns-images.dzcdn.net/images/artist/3bbd8c82ebff4e0b04c0527376a894df/250x250.jpg"),

    // Rap & Hip-Hop
    OnboardingArtistItem("a_ezhel", "Ezhel", "Rap", "https://e-cdns-images.dzcdn.net/images/artist/8106f3ed8d227f2f1165a2503a749eb7/250x250.jpg"),
    OnboardingArtistItem("a_sagopa", "Sagopa Kajmer", "Rap", "https://e-cdns-images.dzcdn.net/images/artist/4d715df27edfb900d7fb473ce183a37b/250x250.jpg"),

    // Geleneksel & Türk Sanat Müziği
    OnboardingArtistItem("a_zeki", "Zeki Müren", "Türk Sanat Müziği", "https://e-cdns-images.dzcdn.net/images/artist/194bc0bfddf8a964bc149bdf546ec84d/250x250.jpg"),
    OnboardingArtistItem("a_muzeyyen", "Müzeyyen Senar", "Türk Sanat Müziği", "https://e-cdns-images.dzcdn.net/images/artist/8a83424d9f67a2130e6efbc1106e23bb/250x250.jpg"),

    // Indie & Alternatif
    OnboardingArtistItem("a_yuzyuzeyken", "Yüzyüzeyken Konuşuruz", "Indie", "https://e-cdns-images.dzcdn.net/images/artist/a824707e05eb4bb3cb44747ebc7fbc32/250x250.jpg"),
    OnboardingArtistItem("a_madrigal", "Madrigal", "Indie", "https://e-cdns-images.dzcdn.net/images/artist/cf98b18ecdddfd0aefea42f5342898c6/250x250.jpg"),
    OnboardingArtistItem("a_dedubluman", "Dedublüman", "Indie", "https://e-cdns-images.dzcdn.net/images/artist/e088d92cbce54bbca4aa20b0807b5aef/250x250.jpg"),
    OnboardingArtistItem("a_pinhani", "Pinhani", "Indie & Rock", "https://e-cdns-images.dzcdn.net/images/artist/0b182d8c39e23ebca4b711e72dcfbb89/250x250.jpg"),

    // Yabancı Pop & Rock
    OnboardingArtistItem("a_coldplay", "Coldplay", "Yabancı Rock", "https://e-cdns-images.dzcdn.net/images/artist/e722513f114c00f04f057e93081e7d23/250x250.jpg"),
    OnboardingArtistItem("a_weeknd", "The Weeknd", "Yabancı Pop", "https://e-cdns-images.dzcdn.net/images/artist/23019746a51d9eb1b84920b784ffeb09/250x250.jpg"),
    OnboardingArtistItem("a_billie", "Billie Eilish", "Yabancı Pop", "https://e-cdns-images.dzcdn.net/images/artist/8126b4d32095f9394f7f2b6e5e8e3d0d/250x250.jpg")
)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ProOnboardingDialog(
    currentTheme: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
    onModeSelected: (com.nkapps.nkmuzik.data.preferences.AppUsageMode) -> Unit = {},
    initialStep: Int = 1,
    onComplete: (selectedArtists: Set<String>, selectedGenres: Set<String>, isOnlineLayoutEnabled: Boolean) -> Unit
) {
    var step by remember { mutableIntStateOf(initialStep) }
    var selectedMode by remember { mutableStateOf(if (initialStep > 1) com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO else com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY) }
    var selectedTheme by remember { mutableStateOf(currentTheme) }
    var isOnlineLayoutEnabled by remember { mutableStateOf(true) }
    var selectedArtists by remember { mutableStateOf(setOf<String>()) }
    var selectedGenres by remember { mutableStateOf(setOf<String>()) }

    val totalSteps = remember(selectedMode) { if (selectedMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY) 1 else 5 }

    // FULL SCREEN KURULUM DİYALOĞU
    Dialog(
        onDismissRequest = { /* Modal dialog */ },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Header Row with Page Step Counter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 1) {
                        IconButton(onClick = { step-- }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Geri",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "$step/$totalSteps",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                // Step Transition Container
                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "OnboardingStepTransition"
                    ) { currentStep ->
                        when (currentStep) {
                            1 -> Step0ModeSelectionView(
                                selectedMode = selectedMode,
                                onModeSelected = { mode -> selectedMode = mode },
                                onNext = {
                                    onModeSelected(selectedMode)
                                    if (selectedMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) {
                                        step = 2
                                    } else {
                                        onComplete(emptySet(), emptySet(), false)
                                    }
                                }
                            )
                            2 -> Step1ThemeView(
                                selectedTheme = selectedTheme,
                                onThemeSelected = { mode ->
                                    selectedTheme = mode
                                },
                                onNext = {
                                    onThemeChanged(selectedTheme)
                                    step = 3
                                }
                            )
                            3 -> Step2HomeLayoutView(
                                isOnlineSelected = isOnlineLayoutEnabled,
                                onOptionSelected = { isOnline ->
                                    isOnlineLayoutEnabled = isOnline
                                },
                                onNext = {
                                    if (isOnlineLayoutEnabled) {
                                        step = 4
                                    } else {
                                        onComplete(emptySet(), emptySet(), false)
                                    }
                                }
                            )
                            4 -> Step3ArtistsView(
                                selectedArtists = selectedArtists,
                                onArtistToggle = { id ->
                                    selectedArtists = if (selectedArtists.contains(id)) selectedArtists - id else selectedArtists + id
                                },
                                onNext = { step = 5 }
                            )
                            5 -> Step4GenresView(
                                selectedGenres = selectedGenres,
                                onGenreToggle = { id ->
                                    selectedGenres = if (selectedGenres.contains(id)) selectedGenres - id else selectedGenres + id
                                },
                                onComplete = {
                                    onComplete(selectedArtists, selectedGenres, isOnlineLayoutEnabled)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Step0ModeSelectionView(
    selectedMode: com.nkapps.nkmuzik.data.preferences.AppUsageMode,
    onModeSelected: (com.nkapps.nkmuzik.data.preferences.AppUsageMode) -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.usage_mode_label),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_mode_prompt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
            )

            // Option 1: KOLAY KULLANIM (Varsayılan)
            val isKolaySelected = selectedMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isKolaySelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = if (isKolaySelected) 2.dp else 1.dp,
                    color = if (isKolaySelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onModeSelected(com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY) }
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isKolaySelected,
                        onClick = { onModeSelected(com.nkapps.nkmuzik.data.preferences.AppUsageMode.KOLAY) },
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.usage_mode_kolay_default),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.usage_mode_kolay_desc_full),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Option 2: PROFESYONEL KULLANIM
            val isProSelected = selectedMode == com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isProSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = if (isProSelected) 2.dp else 1.dp,
                    color = if (isProSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onModeSelected(com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) }
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isProSelected,
                        onClick = { onModeSelected(com.nkapps.nkmuzik.data.preferences.AppUsageMode.PRO) },
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.usage_mode_pro_label_full),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.usage_mode_pro_desc_full),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(bottom = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Devam Et",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

// BÜYÜK MEDYA OYNATICI (NowPlayingBottomSheet ile %100 Birebir Aynı Renk ve Kod Mantığı)
@Composable
fun AuthenticBigMediaPlayerPreviewCard(themeMode: ThemeMode) {
    NKMüzikTheme(themeMode = themeMode, dynamicColor = false) {
        val isDarkTheme = themeMode == ThemeMode.NIGHT_BLUE || themeMode == ThemeMode.DARK || (themeMode == ThemeMode.SYSTEM && isSystemInDarkTheme())
        val isLightTheme = !isDarkTheme

        // NowPlayingBottomSheet.kt kuralının BİREBİR aynısı:
        val activeProgressColor = if (isLightTheme) LightAmberPrimary else Color.White
        val inactiveProgressColor = if (isLightTheme) LightAmberPrimary.copy(alpha = 0.20f) else Color(0xFF505050)
        val playPauseBg = if (isDarkTheme) Color.White else Color(0xFFE0E0E0)
        val playPauseIconTint = if (isDarkTheme) DeepNightBlue else Color.Black
        val accentIconTint = if (isLightTheme) LightAmberPrimary else MysticGoldMat

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Top Action Bar (Down Arrow + Mode Switcher Widget + Cast/More)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(22.dp)
                    )

                    // Mode Toggle Widget
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        modifier = Modifier.height(24.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.OndemandVideo,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cast,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. Large Square Album Cover
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainer,
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = accentIconTint,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 3. Track Title, Artist & Favorite Heart Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Track",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Artist",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = accentIconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 4. Progress Seek Bar with Timestamps
                Column(modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { 0.42f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = activeProgressColor,
                        trackColor = inactiveProgressColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "02:15", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurface)
                        Text(text = "04:45", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // 5. Controls Row (NowPlayingBottomSheet ile birebir aynı)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = playPauseBg,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = playPauseIconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = accentIconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// STEP 1: TEMA SEÇİMİ (1/4)
@Composable
private fun Step1ThemeView(
    selectedTheme: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_theme_title),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_theme_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )

            // BÜYÜK MEDYA OYNATICI (Uygulamanın NowPlayingBottomSheet Kurallarını Doğradian Kullanır)
            AuthenticBigMediaPlayerPreviewCard(themeMode = selectedTheme)

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeCardItem(
                    title = "Gece Mavisi",
                    subtitle = "Derin mavi tonları ve şık altın detaylar",
                    colors = listOf(DeepNightBlue, CardSurface, AmberPrimary),
                    isSelected = selectedTheme == ThemeMode.NIGHT_BLUE,
                    onClick = { onThemeSelected(ThemeMode.NIGHT_BLUE) }
                )

                ThemeCardItem(
                    title = "Koyu",
                    subtitle = "AMOLED siyah arka plan ve yüksek kontrast",
                    colors = listOf(PureBlackBackground, PureBlackCardSurface, AmberPrimary),
                    isSelected = selectedTheme == ThemeMode.DARK,
                    onClick = { onThemeSelected(ThemeMode.DARK) }
                )

                ThemeCardItem(
                    title = "Açık",
                    subtitle = "Ferah ve aydınlık sıcak amber görünüm",
                    colors = listOf(LightBackground, LightCardSurface, LightAmberPrimary),
                    isSelected = selectedTheme == ThemeMode.LIGHT,
                    onClick = { onThemeSelected(ThemeMode.LIGHT) }
                )

                ThemeCardItem(
                    title = "Sistem",
                    subtitle = "Cihazın sistem temasına uyum sağlar",
                    colors = listOf(Color(0xFF334155), Color(0xFF64748B), AmberPrimary),
                    isSelected = selectedTheme == ThemeMode.SYSTEM,
                    onClick = { onThemeSelected(ThemeMode.SYSTEM) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Devam Et",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun ThemeCardItem(
    title: String,
    subtitle: String,
    colors: List<Color>,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = MaterialTheme.colorScheme.outline
                )
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                colors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    )
                }
            }
        }
    }
}

// STEP 2: ANA SAYFA DÜZENİ (2/4)
@Composable
private fun Step2HomeLayoutView(
    isOnlineSelected: Boolean,
    onOptionSelected: (Boolean) -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_home_layout_title),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_home_layout_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
        )

        // ONLINE LAYOUT
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isOnlineSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                width = if (isOnlineSelected) 2.dp else 1.dp,
                color = if (isOnlineSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOptionSelected(true) }
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = isOnlineSelected,
                        onClick = { onOptionSelected(true) },
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_online_layout_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_online_layout_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 40.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // LOCAL ONLY LAYOUT
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (!isOnlineSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                width = if (!isOnlineSelected) 2.dp else 1.dp,
                color = if (!isOnlineSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOptionSelected(false) }
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = !isOnlineSelected,
                        onClick = { onOptionSelected(false) },
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.FolderSpecial,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sadece Yerel Medya",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_offline_layout_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 40.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = if (isOnlineSelected) "Devam Et" else "Tamamla",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

// STEP 3: SEVDİĞİNİZ SANATÇILAR (3/4) - RESMİ SANATÇI PORTRE FOTOĞRAFLARI (ANINDA YÜKLENEN PARALEL ASYNC HD KANALLAR)
@Composable
private fun Step3ArtistsView(
    selectedArtists: Set<String>,
    onArtistToggle: (String) -> Unit,
    onNext: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val isValid = selectedArtists.size >= 3
    val context = androidx.compose.ui.platform.LocalContext.current

    var prebuiltArtistsWithLiveImages by remember { mutableStateOf(sampleArtists) }
    var onlineSearchResults by remember { mutableStateOf<List<OnboardingArtistItem>>(emptyList()) }
    var isSearchingOnline by remember { mutableStateOf(false) }

    // Ekrana girildiği an tüm hazır sanatçıların canlı taze resimlerini safe supervisorScope ile arka planda çekme
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            supervisorScope {
                sampleArtists.forEach { artist ->
                    launch {
                        try {
                            val encodedName = java.net.URLEncoder.encode(artist.name, "UTF-8")
                            val url = java.net.URL("https://api.deezer.com/search/artist?q=$encodedName")
                            val conn = url.openConnection() as java.net.HttpURLConnection
                            conn.connectTimeout = 3000
                            conn.readTimeout = 3000
                            conn.requestMethod = "GET"
                            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")

                            val responseCode = conn.responseCode
                            if (responseCode == 200) {
                                val response = conn.inputStream.bufferedReader().readText()
                                val json = org.json.JSONObject(response)
                                val data = json.optJSONArray("data")
                                if (data != null && data.length() > 0) {
                                    val firstObj = data.optJSONObject(0)
                                    if (firstObj != null) {
                                        val livePic = firstObj.optString("picture_big", "").ifBlank { firstObj.optString("picture_medium", "") }
                                        if (livePic.isNotBlank()) {
                                            withContext(Dispatchers.Main) {
                                                prebuiltArtistsWithLiveImages = prebuiltArtistsWithLiveImages.map { item ->
                                                    if (item.id == artist.id) item.copy(imageUrl = livePic) else item
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (_: Throwable) {}
                    }
                }
            }
        }
    }

    // Canlı Deezer API arama sorgusu (Aramada tüm sanatçıların HD 1:1 portre fotoğraflarını anında bulur)
    LaunchedEffect(searchQuery) {
        val query = searchQuery.trim()
        if (query.length >= 2) {
            isSearchingOnline = true
            try {
                withContext(Dispatchers.IO) {
                    val encodedQuery = java.net.URLEncoder.encode(query, "UTF-8")
                    val url = java.net.URL("https://api.deezer.com/search/artist?q=$encodedQuery")
                    val conn = url.openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 3000
                    conn.readTimeout = 3000
                    conn.requestMethod = "GET"
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    val response = conn.inputStream.bufferedReader().readText()

                    val json = org.json.JSONObject(response)
                    val data = json.optJSONArray("data")

                    val results = mutableListOf<OnboardingArtistItem>()
                    if (data != null && data.length() > 0) {
                        for (i in 0 until minOf(data.length(), 15)) {
                            val item = data.getJSONObject(i)
                            val name = item.getString("name")
                            val picture = item.optString("picture_big", "").ifBlank { item.optString("picture_medium", "") }
                            if (name.isNotBlank() && picture.isNotBlank()) {
                                results.add(
                                    OnboardingArtistItem(
                                        id = name,
                                        name = name,
                                        genre = "Sanatçı",
                                        imageUrl = picture
                                    )
                                )
                            }
                        }
                    }

                    withContext(Dispatchers.Main) {
                        onlineSearchResults = results
                        isSearchingOnline = false
                    }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    isSearchingOnline = false
                }
            }
        } else {
            onlineSearchResults = emptyList()
            isSearchingOnline = false
        }
    }

    val displayArtists = remember(searchQuery, onlineSearchResults, prebuiltArtistsWithLiveImages) {
        if (searchQuery.isBlank()) {
            prebuiltArtistsWithLiveImages
        } else {
            val normQuery = searchQuery.normalizeTurkish().trim()
            val localMatches = prebuiltArtistsWithLiveImages.filter {
                it.name.normalizeTurkish().contains(normQuery) ||
                it.genre.normalizeTurkish().contains(normQuery)
            }
            (onlineSearchResults + localMatches).distinctBy { it.name.normalizeTurkish() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_artists_title),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_artists_subtitle, selectedArtists.size),
            style = MaterialTheme.typography.bodyMedium,
            color = if (isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        // Search Bar (Canlı Arama Çubuğu)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_artists_search_placeholder), fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
            trailingIcon = {
                if (isSearchingOnline) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(displayArtists, key = { it.id }) { artist ->
                val isSelected = selectedArtists.contains(artist.id) || selectedArtists.contains(artist.name)
                val toggleId = artist.id

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.clickable { onArtistToggle(toggleId) }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Surface(
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                AsyncImage(
                                    model = coil.request.ImageRequest.Builder(context)
                                        .data(artist.imageUrl)
                                        .crossfade(true)
                                        .setHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                                        .build(),
                                    contentDescription = artist.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(Color.Black, CircleShape)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = onNext,
            enabled = isValid,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Devam Et",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

// STEP 4: MÜZİK TÜRLERİ (4/4)
@Composable
private fun Step4GenresView(
    selectedGenres: Set<String>,
    onGenreToggle: (String) -> Unit,
    onComplete: () -> Unit
) {
    val isValid = selectedGenres.size >= 3

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_genres_title),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = androidx.compose.ui.res.stringResource(com.nkapps.nkmuzik.R.string.onboarding_genres_subtitle, selectedGenres.size),
            style = MaterialTheme.typography.bodyMedium,
            color = if (isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(sampleGenres, key = { it.id }) { genre ->
                val isSelected = selectedGenres.contains(genre.id)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                        .clickable { onGenreToggle(genre.id) },
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(genre.gradientColors))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = genre.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else genre.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onComplete,
            enabled = isValid,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Tamamla",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 680)
@Composable
fun ProOnboardingStep1ThemePreview() {
    NKMüzikTheme(themeMode = ThemeMode.NIGHT_BLUE) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            Step1ThemeView(
                selectedTheme = ThemeMode.NIGHT_BLUE,
                onThemeSelected = {},
                onNext = {}
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 620)
@Composable
fun ProOnboardingStep2LayoutPreview() {
    NKMüzikTheme(themeMode = ThemeMode.NIGHT_BLUE) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            Step2HomeLayoutView(
                isOnlineSelected = true,
                onOptionSelected = {},
                onNext = {}
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 620)
@Composable
fun ProOnboardingStep3ArtistsPreview() {
    NKMüzikTheme(themeMode = ThemeMode.NIGHT_BLUE) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            Step3ArtistsView(
                selectedArtists = setOf("a_neset", "a_muslum", "a_tarkan"),
                onArtistToggle = {},
                onNext = {}
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 620)
@Composable
fun ProOnboardingStep4GenresPreview() {
    NKMüzikTheme(themeMode = ThemeMode.NIGHT_BLUE) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            Step4GenresView(
                selectedGenres = setOf("g_turku", "g_pop", "g_rock"),
                onGenreToggle = {},
                onComplete = {}
            )
        }
    }
}
