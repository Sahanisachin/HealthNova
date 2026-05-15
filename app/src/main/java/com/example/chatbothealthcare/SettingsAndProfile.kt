package com.example.chatbothealthcare

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.chatbothealthcare.data.AppTheme
import com.google.firebase.auth.FirebaseAuth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavController, appViewModel: AppViewModel) {
    val context = LocalContext.current
    val currentTheme by appViewModel.theme.collectAsState()
    val notificationsEnabled by appViewModel.notificationsEnabled.collectAsState()
    val remindersEnabled by appViewModel.remindersEnabled.collectAsState()
    val language by appViewModel.language.collectAsState()
    val auth = FirebaseAuth.getInstance()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(Translations.getText("settings", language), fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { SettingSectionHeader(Translations.getText("appearance", language)) }
            item {
                ThemeSelectorCard(
                    selectedTheme = currentTheme,
                    onThemeSelected = { appViewModel.setTheme(it) }
                )
            }

            item { SettingSectionHeader(Translations.getText("language", language)) }
            item {
                LanguageSelectorCard(language) { appViewModel.setLanguage(it) }
            }
            
            item { SettingSectionHeader("Notifications") }
            item {
                PremiumSettingToggle(
                    title = "Push Notifications",
                    subtitle = "Receive alerts and updates",
                    icon = Icons.Default.Notifications,
                    checked = notificationsEnabled,
                    onCheckedChange = { appViewModel.setNotificationsEnabled(it) }
                )
            }
            item {
                PremiumSettingToggle(
                    title = "Health Reminders",
                    subtitle = "Get notified for your medicines",
                    icon = Icons.Default.Alarm,
                    checked = remindersEnabled,
                    onCheckedChange = { appViewModel.setRemindersEnabled(it) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        auth.signOut()
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFEBEE), contentColor = Color.Red),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.Red.copy(alpha = 0.1f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(Translations.getText("sign_out", language), fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
fun LanguageSelectorCard(currentLang: String, onLanguageSelected: (String) -> Unit) {
    val languages = listOf("English", "Hindi", "Tamil", "Telugu", "Kannada", "Marathi")
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(currentLang, fontWeight = FontWeight.Bold)
                }
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
            }
            
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    languages.forEach { lang ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { 
                                onLanguageSelected(lang)
                                expanded = false
                            }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = (lang == currentLang), onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(lang)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
    )
}

@Composable
fun PremiumSettingToggle(title: String, subtitle: String, icon: ImageVector, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Switch(
                checked = checked, 
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
fun ThemeSelectorCard(selectedTheme: AppTheme, onThemeSelected: (AppTheme) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val themes = listOf(
                AppTheme.SYSTEM to "System",
                AppTheme.LIGHT to "Light",
                AppTheme.DARK to "Dark",
                AppTheme.AMOLED to "AMOLED",
                AppTheme.BLUE to "Blue",
                AppTheme.GREEN to "Green",
                AppTheme.PURPLE to "Purple"
            )

            themes.chunked(2).forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowThemes.forEach { (theme, label) ->
                        val isSelected = selectedTheme == theme
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFFF5F5F5))
                                .clickable { onThemeSelected(theme) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label, 
                                color = if (isSelected) Color.White else Color.Gray,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreenRedesigned(navController: NavController, currentLanguage: String) {
    val userViewModel: UserViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val profile by userViewModel.userProfile
    val isLoading by userViewModel.isLoading
    val context = LocalContext.current
    var isEditing by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val currentProfile = profile ?: UserProfile()
            userViewModel.updateProfile(currentProfile.copy(profilePhotoUrl = uri.toString()))
        }
    }

    LaunchedEffect(Unit) { userViewModel.fetchProfile() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(Translations.getText("profile", currentLanguage), fontWeight = FontWeight.ExtraBold) },
                actions = {
                    TextButton(onClick = { isEditing = !isEditing }) {
                        Text(if (isEditing) Translations.getText("cancel", currentLanguage) else "Edit", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            if (isLoading && profile == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Modern Profile Header
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Surface(
                            shape = CircleShape,
                            modifier = Modifier.size(120.dp).shadow(8.dp, CircleShape),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            if (profile?.profilePhotoUrl.isNullOrBlank()) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Text(
                                        text = profile?.fullName?.take(1)?.uppercase() ?: "?",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = profile?.profilePhotoUrl,
                                    contentDescription = "Photo",
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                        IconButton(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).size(36.dp).border(2.dp, Color.White, CircleShape)
                        ) {
                            Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    if (isEditing) {
                        EditProfileForm(profile ?: UserProfile(), onSave = { updatedProfile ->
                            userViewModel.updateProfile(updatedProfile) { success ->
                                if (success) {
                                    isEditing = false
                                    Toast.makeText(context, "Profile Saved", Toast.LENGTH_SHORT).show()
                                }
                            }
                        })
                    } else {
                        ProfileInfoDisplay(profile ?: UserProfile(), userViewModel, currentLanguage)
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileInfoDisplay(profile: UserProfile, viewModel: UserViewModel, lang: String) {
    val bmi = viewModel.calculateBMI()

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (bmi != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier.padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Current BMI", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
                        Text(String.format("%.1f", bmi), color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                    }
                    Box(
                        modifier = Modifier.background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(viewModel.getBMICategory(bmi), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        PremiumInfoCard("Personal Information", Icons.Default.Person) {
            InfoRowPremium("Full Name", profile.fullName)
            InfoRowPremium("Age", profile.age)
            InfoRowPremium("Gender", profile.gender)
            InfoRowPremium("Email", profile.email)
        }

        PremiumInfoCard("Physical Stats", Icons.Default.MonitorWeight) {
            Row {
                InfoRowPremium("Height", "${profile.height} cm", Modifier.weight(1f))
                InfoRowPremium("Weight", "${profile.weight} kg", Modifier.weight(1f))
            }
            InfoRowPremium("Blood Group", profile.bloodGroup)
        }

        PremiumInfoCard("Medical Data", Icons.Default.MedicalInformation) {
            InfoRowPremium("Allergies", profile.allergies)
            InfoRowPremium("Conditions", profile.medicalConditions)
            InfoRowPremium("Current Medications", profile.medications)
        }

        PremiumInfoCard("Emergency", Icons.Default.EmergencyShare) {
            InfoRowPremium("Contact Person", profile.emergencyContact)
        }
        
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun PremiumInfoCard(title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Color.Black)
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), thickness = 0.5.dp, color = Color.LightGray.copy(alpha = 0.5f))
            content()
        }
    }
}

@Composable
fun InfoRowPremium(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.Gray)
        Text(if (value.isBlank()) "Not set" else value, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color.DarkGray)
    }
}

@Composable
fun EditProfileForm(initialProfile: UserProfile, onSave: (UserProfile) -> Unit) {
    var profile by remember { mutableStateOf(initialProfile) }
    var genderExpanded by remember { mutableStateOf(false) }
    val genders = listOf("Male", "Female", "Other")

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PremiumTextField(profile.fullName, { profile = profile.copy(fullName = it) }, "Full Name", Icons.Default.Person)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PremiumTextField(profile.age, { profile = profile.copy(age = it) }, "Age", Icons.Default.CalendarMonth, Modifier.weight(0.4f), KeyboardType.Number)
            
            Box(modifier = Modifier.weight(0.6f)) {
                OutlinedTextField(
                    value = profile.gender,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Gender") },
                    leadingIcon = { Icon(Icons.Default.Wc, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = { IconButton(onClick = { genderExpanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )
                DropdownMenu(expanded = genderExpanded, onDismissRequest = { genderExpanded = false }) {
                    genders.forEach { g ->
                        DropdownMenuItem(text = { Text(g) }, onClick = {
                            profile = profile.copy(gender = g)
                            genderExpanded = false
                        })
                    }
                }
            }
        }
        PremiumTextField(profile.bloodGroup, { profile = profile.copy(bloodGroup = it) }, "Blood Group", Icons.Default.Bloodtype)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PremiumTextField(profile.height, { profile = profile.copy(height = it) }, "Height (cm)", Icons.Default.Height, Modifier.weight(1f), KeyboardType.Number)
            PremiumTextField(profile.weight, { profile = profile.copy(weight = it) }, "Weight (kg)", Icons.Default.Scale, Modifier.weight(1f), KeyboardType.Number)
        }
        PremiumTextField(profile.allergies, { profile = profile.copy(allergies = it) }, "Allergies", Icons.Default.Warning)
        PremiumTextField(profile.medicalConditions, { profile = profile.copy(medicalConditions = it) }, "Conditions", Icons.Default.History)
        PremiumTextField(profile.medications, { profile = profile.copy(medications = it) }, "Medications", Icons.Default.Medication)
        PremiumTextField(profile.emergencyContact, { profile = profile.copy(emergencyContact = it) }, "Emergency Contact", Icons.Default.Phone)
        
        Button(
            onClick = { onSave(profile) },
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(top = 8.dp),
            shape = RoundedCornerShape(16.dp),
            elevation = ButtonDefaults.buttonColors().let { ButtonDefaults.elevatedButtonElevation(defaultElevation = 4.dp) }
        ) {
            Text("Update Health Profile", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun PremiumTextField(value: String, onValueChange: (String) -> Unit, label: String, icon: ImageVector, modifier: Modifier = Modifier, keyboardType: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        )
    )
}
