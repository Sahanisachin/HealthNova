package com.example.chatbothealthcare

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.*
import java.text.SimpleDateFormat

// --- DATA MODELS ---

data class MedicineReminder(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val dosage: String = "",
    val times: List<String> = emptyList(),
    val doseFrequency: String = "Daily",
    val schedule: String = "After Food",
    val duration: String = "3 Days",
    val isEnabled: Boolean = true
)

// --- NAVIGATION ---

sealed class Screen(val route: String, val title: String = "", val icon: ImageVector? = null) {
    object Launch : Screen("launch")
    object Login : Screen("login")
    object Signup : Screen("signup")
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Chatbot : Screen("chatbot", "Nova AI", Icons.Default.ChatBubble)
    object Reminders : Screen("reminders", "Schedule", Icons.Default.Notifications)
    object Profile : Screen("profile", "Profile", Icons.Default.Person)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

// --- MAIN ACTIVITY ---

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appViewModel: AppViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
            val currentTheme by appViewModel.theme.collectAsState()
            
            com.example.chatbothealthcare.ui.theme.ChatBotHealthcareTheme(appTheme = currentTheme) {
                MainScreen(appViewModel)
            }
        }
    }
}

@Composable
fun MainScreen(appViewModel: AppViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val currentLanguage by appViewModel.language.collectAsState()
    
    val auth = remember { FirebaseAuth.getInstance() }
    val startDestination = Screen.Launch.route

    var locationPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        locationPermissionGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.RECORD_AUDIO
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
            ) {
                Spacer(Modifier.height(24.dp))
                Column(modifier = Modifier.padding(24.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Icon(Icons.Default.HealthAndSafety, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("HealthNova", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Text("Premium AI Health", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                Spacer(Modifier.height(12.dp))
                DrawerItem(Icons.Default.Dashboard, Translations.getText("home", currentLanguage)) { scope.launch { drawerState.close() }; navController.navigate(Screen.Home.route) }
                DrawerItem(Icons.Default.Settings, Translations.getText("settings", currentLanguage)) { scope.launch { drawerState.close() }; navController.navigate(Screen.Settings.route) }
                DrawerItem(Icons.Default.ShieldMoon, "Privacy Hub") { scope.launch { drawerState.close() } }
                DrawerItem(Icons.AutoMirrored.Filled.Help, "Help Center") { scope.launch { drawerState.close() } }
                Spacer(Modifier.weight(1f))
                DrawerItem(Icons.AutoMirrored.Filled.Logout, Translations.getText("sign_out", currentLanguage), color = Color.Red) { 
                    scope.launch { 
                        drawerState.close()
                        auth.signOut()
                        navController.navigate(Screen.Login.route) { popUpTo(0) { inclusive = true } }
                    } 
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                val mainScreens = listOf(Screen.Home, Screen.Chatbot, Screen.Reminders, Screen.Profile)
                val authScreens = listOf(Screen.Login.route, Screen.Signup.route)
                val isAuthScreen = currentRoute in authScreens
                val showBottomBar = !isAuthScreen && (currentRoute in mainScreens.map { it.route } || currentRoute?.startsWith(Screen.Chatbot.route) == true)
                
                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = slideInVertically(initialOffsetY = { it }),
                    exit = slideOutVertically(targetOffsetY = { it })
                ) {
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 8.dp,
                        modifier = Modifier.shadow(16.dp)
                    ) {
                        mainScreens.forEach { screen ->
                            val selected = currentRoute == screen.route || (screen == Screen.Chatbot && currentRoute?.startsWith(Screen.Chatbot.route) == true)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { 
                                    screen.icon?.let { 
                                        Icon(it, contentDescription = screen.title, modifier = Modifier.size(if (selected) 26.dp else 24.dp)) 
                                    } 
                                },
                                label = { Text(Translations.getText(screen.route, currentLanguage), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(innerPadding),
                enterTransition = { fadeIn(tween(300)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300)) },
                exitTransition = { fadeOut(tween(300)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300)) },
                popEnterTransition = { fadeIn(tween(300)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300)) },
                popExitTransition = { fadeOut(tween(300)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300)) }
            ) {
                composable(Screen.Launch.route) { LaunchScreen(navController) }
                composable(Screen.Login.route) { LoginScreen(navController) }
                composable(Screen.Signup.route) { SignupScreen(navController) }
                composable(Screen.Home.route) { HomeScreen(navController, locationPermissionGranted, currentLanguage) }
                composable(
                    route = Screen.Chatbot.route + "?query={query}",
                    arguments = listOf(navArgument("query") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { backStackEntry ->
                    val query = backStackEntry.arguments?.getString("query")
                    ChatbotScreen(navController, query, onMenuClick = { scope.launch { drawerState.open() } }, currentLanguage)
                }
                composable(Screen.Reminders.route) { RemindersScreen(navController, currentLanguage) }
                composable(Screen.Profile.route) { ProfileScreenRedesigned(navController, currentLanguage) }
                composable(Screen.Settings.route) { SettingsScreen(navController, appViewModel) }
            }
        }
    }
}

@Composable
fun LaunchScreen(navController: NavController) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    
    LaunchedEffect(Unit) {
        // Check and create chat history file if it doesn't exist
        ChatStorage.loadMessages(context)
        
        delay(2000) // Show splash for 2 seconds
        
        val nextRoute = if (auth.currentUser != null) Screen.Home.route else Screen.Login.route
        navController.navigate(nextRoute) {
            popUpTo(Screen.Launch.route) { inclusive = true }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.background)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                modifier = Modifier.size(120.dp),
                shape = RoundedCornerShape(32.dp),
                color = Color.White,
                shadowElevation = 12.dp
            ) {
                Icon(
                    Icons.Default.HealthAndSafety,
                    contentDescription = null,
                    modifier = Modifier.padding(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                "HealthNova",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Initializing your companion...",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun DrawerItem(icon: ImageVector, label: String, color: Color = Color.Black, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(label, fontWeight = FontWeight.SemiBold, color = color) },
        selected = false,
        onClick = onClick,
        icon = { Icon(icon, null, tint = color) },
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp)
    )
}

// --- HOME SCREEN ---

@Composable
fun HomeScreen(navController: NavController, locationPermissionGranted: Boolean, currentLanguage: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val userViewModel: UserViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val profile by userViewModel.userProfile
    
    var nearbyHospitals by remember { mutableStateOf<List<Hospital>>(emptyList()) }
    var isLoadingHospitals by remember { mutableStateOf(false) }
    val hospitalService = remember { HospitalService(BuildConfig.MAPS_API_KEY) }

    LaunchedEffect(Unit) {
        userViewModel.fetchProfile()
    }

    LaunchedEffect(locationPermissionGranted) {
        if (locationPermissionGranted) {
            isLoadingHospitals = true
            try {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { location ->
                        if (location != null) {
                            scope.launch {
                                nearbyHospitals = hospitalService.getNearbyHospitals(location.latitude, location.longitude)
                                isLoadingHospitals = false
                            }
                        } else isLoadingHospitals = false
                    }
                } else isLoadingHospitals = false
            } catch (e: SecurityException) { isLoadingHospitals = false }
        }
    }

    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> Translations.getText("good_morning", currentLanguage)
        in 12..16 -> Translations.getText("good_afternoon", currentLanguage)
        in 17..20 -> Translations.getText("good_evening", currentLanguage)
        else -> Translations.getText("good_night", currentLanguage)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), Color.Transparent)
                        )
                    )
                    .padding(top = 60.dp, start = 24.dp, end = 24.dp, bottom = 20.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("$greeting,", style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
                        Text(profile?.fullName?.split(" ")?.firstOrNull() ?: "User", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomeIconButton(Icons.Default.Notifications) { navController.navigate(Screen.Reminders.route) }
                        HomeIconButton(Icons.Default.Settings) { navController.navigate(Screen.Settings.route) }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(Translations.getText("daily_tip", currentLanguage), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                        Text("Stay active and keep a healthy lifestyle for a better future.", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Icon(Icons.Default.Lightbulb, null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
        }

        item {
            SectionHeader(Translations.getText("bmi_index", currentLanguage), "Overview", currentLanguage) {
                navController.navigate(Screen.Profile.route)
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { 
                    val bmi = userViewModel.calculateBMI()
                    TrackerCard(Translations.getText("bmi_index", currentLanguage), String.format("%.1f", bmi ?: 0.0), userViewModel.getBMICategory(bmi ?: 0.0), Icons.Default.AccessibilityNew, Color(0xFF6C63FF)) {
                        navController.navigate(Screen.Profile.route)
                    } 
                }
            }
        }

        item {
            SectionHeader(Translations.getText("quick_actions", currentLanguage), null, currentLanguage) {}
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                QuickActionCard(Translations.getText("ai_doctor", currentLanguage), Icons.Default.SmartToy, MaterialTheme.colorScheme.primary, Modifier.weight(1f)) { navController.navigate(Screen.Chatbot.route) }
                QuickActionCard(Translations.getText("symptoms", currentLanguage), Icons.Default.Search, Color(0xFF00C853), Modifier.weight(1f)) { navController.navigate(Screen.Chatbot.route + "?query=symptom check") }
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                QuickActionCard(Translations.getText("reminders", currentLanguage), Icons.Default.Alarm, Color(0xFFE91E63), Modifier.weight(1f)) { navController.navigate(Screen.Reminders.route) }
                QuickActionCard(Translations.getText("diet_plan", currentLanguage), Icons.Default.Restaurant, Color(0xFFFF9800), Modifier.weight(1f)) { navController.navigate(Screen.Chatbot.route + "?query=diet plan") }
            }
        }

        item { SectionHeader(Translations.getText("emergency_nearby", currentLanguage), "Hospitals", currentLanguage) {
            val uri = Uri.parse("geo:0,0?q=hospitals")
            val mapIntent = Intent(Intent.ACTION_VIEW, uri)
            context.startActivity(mapIntent)
        } }
        
        if (isLoadingHospitals) {
            items(3) { ShimmerHospitalCard(); Spacer(Modifier.height(12.dp)) }
        } else if (nearbyHospitals.isEmpty()) {
            item { 
                Text("Hospitals service unavailable or permission missing", color = Color.Gray, modifier = Modifier.padding(horizontal = 24.dp))
                Button(onClick = {
                    if (locationPermissionGranted) {
                        isLoadingHospitals = true
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { location ->
                                if (location != null) {
                                    scope.launch {
                                        nearbyHospitals = hospitalService.getNearbyHospitals(location.latitude, location.longitude)
                                        isLoadingHospitals = false
                                    }
                                } else isLoadingHospitals = false
                            }
                        }
                    }
                }, modifier = Modifier.padding(horizontal = 24.dp)) {
                    Text("Retry Fetch")
                }
            }
        } else {
            items(nearbyHospitals.take(4)) { hospital ->
                HospitalCard(hospital)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun HomeIconButton(icon: ImageVector, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.background(Color.White, CircleShape).shadow(2.dp, CircleShape)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String?, lang: String, onViewAllClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        }
        Text(Translations.getText("view_all", lang), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onViewAllClick() })
    }
}

@Composable
fun TrackerCard(title: String, value: String, label: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Card(
        modifier = Modifier.width(160.dp).clickable { onClick() },
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Box(modifier = Modifier.size(40.dp).background(color.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(title, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun QuickActionCard(title: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.height(100.dp).clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = color, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
fun HospitalCard(hospital: Hospital) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(48.dp).background(Color(0xFFFFEBEE), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.LocalHospital, null, tint = Color.Red, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(hospital.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                Text(hospital.address, style = MaterialTheme.typography.bodySmall, color = Color.Gray, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Default.LocationOn, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("${String.format("%.1f", hospital.distance / 1000)} km", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    if (hospital.rating != null) {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.Star, null, modifier = Modifier.size(14.dp), tint = Color(0xFFFFB300))
                        Text(hospital.rating.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ShimmerHospitalCard() {
    Card(
        modifier = Modifier.fillMaxWidth().height(80.dp).padding(horizontal = 24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(20.dp)
    ) { }
}

// --- CHATBOT SCREEN ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatbotScreen(navController: NavController, initialQuery: String? = null, onMenuClick: () -> Unit, currentLanguage: String) {
    val context = LocalContext.current
    val viewModel: ChatViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    val userViewModel: UserViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val profile by userViewModel.userProfile
    
    LaunchedEffect(Unit) { userViewModel.fetchProfile() }
    LaunchedEffect(profile) { viewModel.userProfile = profile }
    LaunchedEffect(currentLanguage) { viewModel.currentLanguage = currentLanguage }
    
    val messages = viewModel.messages
    val isSearching by viewModel.isSearching
    var messageText by viewModel.messageText
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val listState = rememberLazyListState()
    
    var showAddReminderDialog by remember { mutableStateOf(false) }
    var pendingReminderTask by remember { mutableStateOf("Medicine") }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it))
            } else @Suppress("DEPRECATION") MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            selectedBitmap = bitmap
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) selectedBitmap = bitmap
    }

    if (showAddReminderDialog) {
        AddReminderDialog(
            initialName = pendingReminderTask,
            onDismiss = { showAddReminderDialog = false },
            onAdd = { reminder ->
                userViewModel.addReminder(reminder)
                scheduleMedicineAlarms(context, reminder)
                showAddReminderDialog = false
                messages.add(ChatMessage("✅ Reminder set: ${reminder.name} at ${reminder.times.joinToString(", ")}.", false))
            },
            lang = currentLanguage
        )
    }

    LaunchedEffect(initialQuery) {
        if (initialQuery != null && messages.size <= 1) viewModel.sendMessage(initialQuery, null)
    }

    LaunchedEffect(messages.size, isSearching) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.SmartToy, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(8.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Nova AI", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val statusColor = if (isSearching) MaterialTheme.colorScheme.primary else Color(0xFF00C853)
                                val statusText = if (isSearching) "Thinking..." else "Always Active"
                                Box(modifier = Modifier.size(6.dp).background(statusColor, CircleShape))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(statusText, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            }
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onMenuClick) { Icon(Icons.Default.Menu, "Menu") } },
                actions = {
                    IconButton(onClick = { viewModel.clearChat() }) { Icon(Icons.Default.DeleteSweep, "Clear") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 8.dp,
                color = Color.White
            ) {
                Column {
                    ChatSuggestionChips(currentLanguage) { if (!isSearching) viewModel.sendMessage(it, null) }
                    ChatInputBar(
                        messageText = messageText,
                        onMessageChange = { messageText = it },
                        selectedBitmap = selectedBitmap,
                        onRemoveImage = { selectedBitmap = null },
                        onGalleryClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onCameraClick = { cameraLauncher.launch(null) },
                        isSearching = isSearching,
                        onSend = {
                            if (messageText.isNotBlank() || selectedBitmap != null) {
                                viewModel.sendMessage(messageText, selectedBitmap)
                                selectedBitmap = null
                            }
                        },
                        currentLanguage = currentLanguage
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).background(Color(0xFFF7F8FA))) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(messages) { message -> 
                    PremiumChatBubble(
                        message = message,
                        onSetReminder = { 
                            pendingReminderTask = extractMedicineName(message.text)
                            showAddReminderDialog = true 
                        }
                    ) 
                }
                if (isSearching) { 
                    item { TypingIndicatorPremium() } 
                }
                // Invisible item at bottom to help with scrolling
                item { Spacer(modifier = Modifier.height(1.dp)) }
            }
        }
    }
}

@Composable
fun ChatSuggestionChips(lang: String, onChipClick: (String) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val chips = listOf(
            Translations.getText("symptoms", lang),
            "Health Tips",
            Translations.getText("diet_plan", lang),
            "BMI Help"
        )
        items(chips) { chip ->
            SuggestionChip(
                onClick = { onChipClick(chip) },
                label = { Text(chip, fontSize = 12.sp) },
                shape = RoundedCornerShape(12.dp),
                colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Color(0xFFF0EFFF), labelColor = MaterialTheme.colorScheme.primary),
                border = null
            )
        }
    }
}

@Composable
fun ChatInputBar(
    messageText: String,
    onMessageChange: (String) -> Unit,
    selectedBitmap: Bitmap?,
    onRemoveImage: () -> Unit,
    onGalleryClick: () -> Unit,
    onCameraClick: () -> Unit,
    isSearching: Boolean,
    onSend: () -> Unit,
    currentLanguage: String
) {
    val context = LocalContext.current
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.get(0)
            if (spokenText != null) onMessageChange(spokenText)
        }
    }

    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 0.dp)) {
        selectedBitmap?.let {
            Box(modifier = Modifier.padding(bottom = 8.dp, start = 8.dp)) {
                Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                IconButton(onClick = onRemoveImage, modifier = Modifier.size(20.dp).align(Alignment.TopEnd).offset(4.dp, (-4).dp).background(Color.Red, CircleShape)) {
                    Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }
        
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = { /* Plus menu */ }) { Icon(Icons.Default.Add, null, tint = Color.Black) }
            
            Row(
                modifier = Modifier.weight(1f).background(Color(0xFFF5F5F5), RoundedCornerShape(24.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (messageText.isEmpty()) {
                        Text(Translations.getText("ask_nova", currentLanguage), color = Color.Gray, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = messageText,
                        onValueChange = onMessageChange,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(fontSize = 14.sp, color = Color.Black),
                        maxLines = 3
                    )
                }
                IconButton(onClick = onGalleryClick, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Image, null, tint = Color.Gray) }
            }
            
            Spacer(Modifier.width(4.dp))
            
            if (messageText.isBlank()) {
                IconButton(onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (currentLanguage == "Hindi") "hi-IN" else "en-US")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Tell Nova your problem")
                    }
                    try { speechLauncher.launch(intent) } catch (e: Exception) { Toast.makeText(context, "Speech not supported", Toast.LENGTH_SHORT).show() }
                }) { Icon(Icons.Default.Mic, null, tint = Color.Black) }
            } else {
                FloatingActionButton(
                    onClick = { if (!isSearching) onSend() },
                    modifier = Modifier.size(40.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(0.dp)
                ) {
                    if (isSearching) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                    else Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun PremiumChatBubble(message: ChatMessage, onSetReminder: () -> Unit) {
    val isUser = message.isUser
    val showReminderBtn = !isUser && message.text.contains("reminder", ignoreCase = true)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start, modifier = Modifier.fillMaxWidth(if (isUser) 0.85f else 0.9f)) {
            Surface(
                color = if (isUser) MaterialTheme.colorScheme.primaryContainer else Color.White,
                shape = RoundedCornerShape(
                    topStart = 20.dp, topEnd = 20.dp, 
                    bottomStart = if (isUser) 20.dp else 4.dp, 
                    bottomEnd = if (isUser) 4.dp else 20.dp
                ),
                shadowElevation = 0.5.dp
            ) {
                Column {
                    message.image?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)), contentScale = ContentScale.Crop)
                    }
                    Box(modifier = Modifier.padding(14.dp)) {
                        if (isUser) Text(message.text, color = Color.Black, fontSize = 15.sp)
                        else PremiumFormattedText(message.text)
                    }
                }
            }
            Text(SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.timestamp)), style = MaterialTheme.typography.labelSmall, color = Color.Gray, modifier = Modifier.padding(top = 4.dp))
            
            if (showReminderBtn) {
                Button(
                    onClick = onSetReminder,
                    modifier = Modifier.padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Alarm, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Set Task Reminder", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun TypingIndicatorPremium() {
    val transition = rememberInfiniteTransition()
    Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(3) { i ->
            val scale by transition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(600, delayMillis = i * 200), RepeatMode.Reverse))
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = scale)))
        }
    }
}

@Composable
fun PremiumFormattedText(text: String) {
    val sections = text.split("##")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sections.forEach { section ->
            val trimmed = section.trim()
            if (trimmed.isEmpty()) return@forEach
            when {
                trimmed.startsWith("Possible Causes") -> HealthActionCard("Potential Causes", Icons.Default.MedicalServices, Color(0xFF1A73E8), trimmed.substringAfter("Possible Causes"))
                trimmed.startsWith("What You Can Do") -> HealthActionCard("Recommended Actions", Icons.Default.Info, Color(0xFF00C853), trimmed.substringAfter("What You Can Do"))
                trimmed.startsWith("When to See a Doctor") -> HealthActionCard("Medical Advice", Icons.Default.Warning, Color(0xFFD32F2F), trimmed.substringAfter("When to See a Doctor"))
                trimmed.startsWith("Diet Plan") -> DietSection(trimmed.substringAfter("Diet Plan"))
                trimmed.contains("EMERGENCY ALERT") || trimmed.contains("URGENT") -> EmergencyBox(trimmed)
                else -> Text(parseBoldText(trimmed), fontSize = 15.sp, color = Color.Black, lineHeight = 22.sp)
            }
        }
    }
}

@Composable
fun HealthActionCard(title: String, icon: ImageVector, color: Color, content: String) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.05f)), border = BorderStroke(1.dp, color.copy(alpha = 0.3f))) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.Bold, color = color, fontSize = 15.sp)
            }
            Spacer(Modifier.height(8.dp))
            content.split("\n").filter { it.isNotBlank() }.forEach { line ->
                Row(modifier = Modifier.padding(vertical = 2.dp)) {
                    Text("• ", color = color, fontWeight = FontWeight.Bold)
                    Text(parseBoldText(line.trim().removePrefix("-").trim()), fontSize = 14.sp, color = Color.DarkGray)
                }
            }
        }
    }
}

@Composable
fun DietSection(content: String) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("🥗 Personalized Diet Plan", fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E7D32))
            Spacer(Modifier.height(8.dp))
            Text(parseBoldText(content.trim()), fontSize = 14.sp, color = Color.Black)
        }
    }
}

@Composable
fun EmergencyBox(text: String) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)), shape = RoundedCornerShape(16.dp), border = BorderStroke(2.dp, Color.Red)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, null, tint = Color.Red, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(16.dp))
            Text(text.replace("🚨", "").trim(), color = Color.Red, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
    }
}

// --- REMINDERS SCREEN ---

@Composable
fun RemindersScreen(navController: NavController, currentLanguage: String) {
    val context = LocalContext.current
    val userViewModel: UserViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val profile by userViewModel.userProfile
    var showAddDialog by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) { userViewModel.fetchProfile() }

    val reminders = profile?.reminders ?: emptyList()

    if (showAddDialog) {
        AddReminderDialog(
            initialName = "",
            onDismiss = { showAddDialog = false },
            onAdd = { reminder ->
                userViewModel.addReminder(reminder)
                scheduleMedicineAlarms(context, reminder)
                showAddDialog = false
            },
            lang = currentLanguage
        )
    }

    Scaffold(
        topBar = {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 50.dp, start = 24.dp, end = 24.dp, bottom = 10.dp)) {
                Text(Translations.getText("my_schedule", currentLanguage), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }, containerColor = MaterialTheme.colorScheme.primary, shape = CircleShape) {
                Icon(Icons.Default.Add, "Add", tint = Color.White)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EventNote, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(16.dp))
                        Text("You have ${reminders.size} reminders set", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            
            items(reminders) { reminder ->
                ReminderCardPremium(
                    reminder = reminder,
                    onToggle = { isEnabled ->
                        userViewModel.updateReminderStatus(reminder.id, isEnabled)
                        if (isEnabled) scheduleMedicineAlarms(context, reminder)
                        else cancelMedicineAlarms(context, reminder)
                    },
                    onDelete = {
                        cancelMedicineAlarms(context, reminder)
                        userViewModel.deleteReminder(reminder.id)
                    }
                )
            }
            
            if (reminders.isEmpty()) {
                item {
                    Text("No reminders yet. Tap + to add one.", color = Color.Gray, modifier = Modifier.padding(16.dp))
                }
            }
            
            item {
                Spacer(Modifier.height(20.dp))
                Text("Suggestions", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                SuggestionChip(onClick = {}, label = { Text("Water Reminder") }, icon = { Icon(Icons.Default.WaterDrop, null, modifier = Modifier.size(16.dp)) })
            }
        }
    }
}

@Composable
fun ReminderCardPremium(reminder: MedicineReminder, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Medication, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(reminder.name, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                if (reminder.dosage.isNotBlank()) {
                    Text(reminder.dosage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Text(reminder.schedule, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(14.dp), tint = Color.Gray)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        reminder.times.joinToString(", "),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Switch(checked = reminder.isEnabled, onCheckedChange = onToggle)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

// --- UTILS & HELPERS ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReminderDialog(initialName: String, onDismiss: () -> Unit, onAdd: (MedicineReminder) -> Unit, lang: String) {
    var name by remember { mutableStateOf(initialName) }
    var dosage by remember { mutableStateOf("") }
    var selectedHour by remember { mutableIntStateOf(8) }
    var selectedMinute by remember { mutableIntStateOf(0) }
    var showTimePicker by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(initialHour = selectedHour, initialMinute = selectedMinute)

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedHour = timePickerState.hour
                    selectedMinute = timePickerState.minute
                    showTimePicker = false
                }) { Text(Translations.getText("save", lang)) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text(Translations.getText("cancel", lang)) } },
            text = { TimePicker(state = timePickerState) }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Translations.getText("new_reminder", lang), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(Translations.getText("medicine_name", lang)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text(Translations.getText("dosage", lang)) },
                    placeholder = { Text("e.g. 2 times or 3 tablets") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                Button(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${Translations.getText("first_dose", lang)}: ${format24To12(selectedHour, selectedMinute)}")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        // Extract number of doses from dosage text, default to 1 if none found
                        val extractedDoses = Regex("\\d+").find(dosage)?.value?.toIntOrNull() ?: 1
                        // Coerce between 1 and 4 as per system requirements
                        val dosesCount = extractedDoses.coerceIn(1, 4)
                        
                        val generatedTimes = generateDoseTimes(selectedHour, selectedMinute, dosesCount)
                        onAdd(
                            MedicineReminder(
                                name = name,
                                dosage = dosage,
                                times = generatedTimes,
                                doseFrequency = "$dosesCount times daily",
                                schedule = "Daily Schedule"
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(Translations.getText("save", lang))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(Translations.getText("cancel", lang))
            }
        }
    )
}

fun generateDoseTimes(firstHour: Int, firstMinute: Int, numberOfDoses: Int): List<String> {
    val times = mutableListOf<String>()
    if (numberOfDoses <= 0) return times

    times.add(format24To12(firstHour, firstMinute))

    if (numberOfDoses > 1) {
        val gapHours = 12.0 / (numberOfDoses - 1)
        for (i in 1 until numberOfDoses) {
            val totalMinutes = (firstHour * 60 + firstMinute + (i * gapHours * 60).toInt())
            val h = (totalMinutes / 60) % 24
            val m = totalMinutes % 60
            times.add(format24To12(h, m))
        }
    }
    return times
}

fun scheduleMedicineAlarms(context: Context, reminder: MedicineReminder) {
    // Always cancel existing alarms for this reminder before scheduling new ones
    cancelMedicineAlarms(context, reminder)
    
    if (!reminder.isEnabled) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    
    reminder.times.forEachIndexed { index, timeStr ->
        val parts = timeStr.split(":", " ")
        if (parts.size < 3) return@forEachIndexed
        
        try {
            var h = parts[0].trim().toInt()
            val m = parts[1].trim().toInt()
            val amPm = parts[2].trim().uppercase()
            
            if (amPm == "PM" && h < 12) h += 12
            if (amPm == "AM" && h == 12) h = 0
            
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            
            if (calendar.timeInMillis <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_YEAR, 1)
            }
            
            val intent = Intent(context, ReminderReceiver::class.java).apply { 
                putExtra("MEDICINE_NAME", reminder.name)
                putExtra("DOSAGE", reminder.dosage)
                putExtra("DOSE_TIME", timeStr)
                putExtra("REMINDER_ID", reminder.id)
            }
            
            // Use index-based requestCode to prevent duplicates and allow easy cancellation
            val requestCode = (reminder.id + index).hashCode()
            val pendingIntent = PendingIntent.getBroadcast(
                context, 
                requestCode, 
                intent, 
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            }
        } catch (e: Exception) {
            Log.e("AlarmManager", "Error scheduling alarm: ${e.message}")
        }
    }
}

fun cancelMedicineAlarms(context: Context, reminder: MedicineReminder) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    // Cancel all possible dose slots (max 4 as per requirements)
    for (index in 0 until 4) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val requestCode = (reminder.id + index).hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context, 
            requestCode, 
            intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}

fun format24To12(h24: Int, m: Int): String {
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    return String.format(Locale.getDefault(), "%02d:%02d %s", h12, m, amPm)
}

fun extractMedicineName(text: String): String {
    val patterns = listOf(Regex("""(?i)reminder\s+for\s+your\s+([A-Za-z0-9\s]+)\?"""), Regex("""(?i)take\s+([A-Z][a-z]+)"""), Regex("""(?i)reminder\s+for\s+([A-Z][a-z]+)"""))
    for (pattern in patterns) {
        val match = pattern.find(text)
        if (match != null) return match.groupValues[1].trim().take(20)
    }
    return "Medicine"
}

fun parseBoldText(text: String): AnnotatedString = buildAnnotatedString {
    var currentIndex = 0
    val boldRegex = Regex("""\*\*(.*?)\*\*""")
    boldRegex.findAll(text).forEach { match ->
        append(text.substring(currentIndex, match.range.first))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(match.groupValues[1]) }
        currentIndex = match.range.last + 1
    }
    if (currentIndex < text.length) append(text.substring(currentIndex))
}
