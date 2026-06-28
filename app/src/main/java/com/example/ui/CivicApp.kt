package com.example.ui

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.Issue
import com.example.data.UserStats
import com.example.data.PredictionResult
import android.net.Uri
import android.widget.Toast
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.layout.ContentScale
import android.graphics.ImageDecoder

// --- Bento Grid Design Theme Color Palette ---
object CivicTheme {
    val Background = Color(0xFFFDFBFF)      // Bento light background
    val Surface = Color(0xFFF3F4F9)         // Bento card background
    val SurfaceLight = Color(0xFFE1E2E9)    // Soft border & tab indicator color
    val Primary = Color(0xFF0061A4)         // Vivid Cobalt Blue
    val PrimaryVariant = Color(0xFF003355)  // Deep Dark Navy
    val AccentGreen = Color(0xFF4CAF50)     // Safe / Success Green
    val AccentTeal = Color(0xFF0061A4)      // Auto-routed Cobalt/Teal Accent
    val SeverityRed = Color(0xFFBA1A1A)     // Danger Crimson
    val SeverityRedBg = Color(0xFFFFDAD6)   // Light Crimson bg
    val SeverityRedBorder = Color(0xFFFFB4AB) // Light Crimson border
    val SeverityOrange = Color(0xFFF97316)  // Amber Orange
    val SeverityGreenText = Color(0xFF15803D) // Green text for resolved tasks
    val SeverityGreenBg = Color(0xFFDCFCE7)   // Soft green background for status badges
    val TextPrimary = Color(0xFF1A1C1E)     // Dark charcoal text
    val TextSecondary = Color(0xFF44474E)   // Muted slate text
    val HighlightNavy = Color(0xFF001D36)   // Deepest navy for headers
    val Gold = Color(0xFFF59E0B)            // Gamification Gold
}

@Composable
fun CivicApp(viewModel: CivicViewModel) {
    val issues by viewModel.issues.collectAsState()
    val stats by viewModel.userStats.collectAsState()
    
    if (!viewModel.isUserLoggedIn) {
        AuthScreen(viewModel = viewModel)
    } else {
        // Core navigation states
        var isAdminMode by remember { mutableStateOf(viewModel.currentUserRole == "admin") }
        var selectedCitizenTab by remember { mutableStateOf(0) } // 0: Report, 1: Live Feed / Map, 2: My Impact
        var selectedAdminTab by remember { mutableStateOf(0) }   // 0: Dispatch / Verification, 1: AI Predictive Heatmap, 2: Analytics
        var selectedWorkerTab by remember { mutableStateOf(0) }  // 0: Active Assignments, 1: Completed Tasks
        
        val lightBlueBg = Color(0xFFD1E4FF)

        Scaffold(
            containerColor = CivicTheme.Background,
            topBar = {
                Column(
                    modifier = Modifier
                        .background(CivicTheme.Background)
                        .drawBehind {
                            // Draw thin border under header
                            drawLine(
                                color = CivicTheme.SurfaceLight,
                                start = Offset(0f, size.height),
                                end = Offset(size.width, size.height),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                ) {
                    // Bento-Style Main Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CivicLens AI",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = CivicTheme.HighlightNavy,
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                text = if (viewModel.currentUserRole == "worker") "Worker Mode" else "Triage Active",
                                fontSize = 10.sp,
                                color = CivicTheme.Primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Level Tracker Badge
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(lightBlueBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (viewModel.currentUserRole == "worker") {
                                        viewModel.currentUserDepartment ?: "Municipal Worker"
                                    } else {
                                        "Lvl ${stats.level} • ${stats.points} pts"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CivicTheme.HighlightNavy
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val initials = viewModel.currentUserName.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(CivicTheme.Primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials.ifEmpty { "PP" },
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.width(8.dp))
                            
                            // Elegant Logout Button
                            IconButton(
                                onClick = { viewModel.logoutUser() },
                                modifier = Modifier.size(32.dp).testTag("logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Logout,
                                    contentDescription = "Log Out",
                                    tint = CivicTheme.SeverityRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                
                    // Portal Selector and Mode Display
                    if (viewModel.currentUserRole == "admin") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (!isAdminMode) "CITIZEN PORTAL" else "ADMINISTRATOR DASHBOARD",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = CivicTheme.TextSecondary.copy(0.8f)
                            )
                            
                            // Portal Selector (Citizen vs Admin)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(CivicTheme.Surface)
                                    .border(1.dp, CivicTheme.SurfaceLight, RoundedCornerShape(30.dp))
                                    .padding(2.dp)
                            ) {
                                Button(
                                    onClick = { isAdminMode = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (!isAdminMode) CivicTheme.Primary else Color.Transparent,
                                        contentColor = if (!isAdminMode) Color.White else CivicTheme.TextSecondary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(30.dp),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("citizen_portal_btn")
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Citizen", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                
                                Button(
                                    onClick = { isAdminMode = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isAdminMode) CivicTheme.Gold else Color.Transparent,
                                        contentColor = if (isAdminMode) Color.White else CivicTheme.TextSecondary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(30.dp),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("admin_portal_btn")
                                ) {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Admin", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else if (viewModel.currentUserRole == "worker") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MUNICIPAL WORKER DISPATCH PORTAL",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = CivicTheme.Primary.copy(0.9f),
                                letterSpacing = 0.5.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CivicTheme.Primary.copy(0.15f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "ACTIVE ON DUTY",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CivicTheme.Primary
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CITIZEN PORTAL",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = CivicTheme.TextSecondary.copy(0.8f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CivicTheme.SeverityGreenBg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "COMMUNITY CONNECTED",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CivicTheme.SeverityGreenText
                                )
                            }
                        }
                    }
                
                    Spacer(modifier = Modifier.height(6.dp))
                    when (viewModel.currentUserRole) {
                        "worker" -> {
                            TabRow(
                                selectedTabIndex = selectedWorkerTab,
                                containerColor = CivicTheme.Background,
                                contentColor = CivicTheme.Primary,
                                indicator = { tabPositions ->
                                    TabRowDefaults.SecondaryIndicator(
                                        Modifier.tabIndicatorOffset(tabPositions[selectedWorkerTab]),
                                        color = CivicTheme.Primary
                                    )
                                }
                            ) {
                                Tab(
                                    selected = selectedWorkerTab == 0,
                                    onClick = { selectedWorkerTab = 0 },
                                    text = { Text("My Assignments", fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.Assignment, contentDescription = null) },
                                    selectedContentColor = CivicTheme.Primary,
                                    unselectedContentColor = CivicTheme.TextSecondary
                                )
                                Tab(
                                    selected = selectedWorkerTab == 1,
                                    onClick = { selectedWorkerTab = 1 },
                                    text = { Text("Completed Jobs", fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                                    selectedContentColor = CivicTheme.Primary,
                                    unselectedContentColor = CivicTheme.TextSecondary
                                )
                            }
                        }
                        "admin" -> {
                            if (!isAdminMode) {
                                TabRow(
                                    selectedTabIndex = selectedCitizenTab,
                                    containerColor = CivicTheme.Background,
                                    contentColor = CivicTheme.Primary,
                                    indicator = { tabPositions ->
                                        TabRowDefaults.SecondaryIndicator(
                                            Modifier.tabIndicatorOffset(tabPositions[selectedCitizenTab]),
                                            color = CivicTheme.Primary
                                        )
                                    }
                                ) {
                                    Tab(
                                        selected = selectedCitizenTab == 0,
                                        onClick = { selectedCitizenTab = 0 },
                                        text = { Text("Report Issue", fontWeight = FontWeight.Bold) },
                                        icon = { Icon(Icons.Default.AddPhotoAlternate, contentDescription = null) },
                                        selectedContentColor = CivicTheme.Primary,
                                        unselectedContentColor = CivicTheme.TextSecondary
                                    )
                                    Tab(
                                        selected = selectedCitizenTab == 1,
                                        onClick = { selectedCitizenTab = 1 },
                                        text = { Text("Live Map & Feed", fontWeight = FontWeight.Bold) },
                                        icon = { Icon(Icons.Default.Map, contentDescription = null) },
                                        selectedContentColor = CivicTheme.Primary,
                                        unselectedContentColor = CivicTheme.TextSecondary
                                    )
                                    Tab(
                                        selected = selectedCitizenTab == 2,
                                        onClick = { selectedCitizenTab = 2 },
                                        text = { Text("My Impact", fontWeight = FontWeight.Bold) },
                                        icon = { Icon(Icons.Default.Stars, contentDescription = null) },
                                        selectedContentColor = CivicTheme.Primary,
                                        unselectedContentColor = CivicTheme.TextSecondary
                                    )
                                }
                            } else {
                                TabRow(
                                    selectedTabIndex = selectedAdminTab,
                                    containerColor = CivicTheme.Background,
                                    contentColor = CivicTheme.Gold,
                                    indicator = { tabPositions ->
                                        TabRowDefaults.SecondaryIndicator(
                                            Modifier.tabIndicatorOffset(tabPositions[selectedAdminTab]),
                                            color = CivicTheme.Gold
                                        )
                                    }
                                ) {
                                    Tab(
                                        selected = selectedAdminTab == 0,
                                        onClick = { selectedAdminTab = 0 },
                                        text = { Text("Work Orders", fontWeight = FontWeight.Bold) },
                                        icon = { Icon(Icons.Default.Engineering, contentDescription = null) },
                                        selectedContentColor = CivicTheme.Gold,
                                        unselectedContentColor = CivicTheme.TextSecondary
                                    )
                                    Tab(
                                        selected = selectedAdminTab == 1,
                                        onClick = { selectedAdminTab = 1 },
                                        text = { Text("AI Predictive Heatmap", fontWeight = FontWeight.Bold) },
                                        icon = { Icon(Icons.Default.CrisisAlert, contentDescription = null) },
                                        selectedContentColor = CivicTheme.Gold,
                                        unselectedContentColor = CivicTheme.TextSecondary
                                    )
                                    Tab(
                                        selected = selectedAdminTab == 2,
                                        onClick = { selectedAdminTab = 2 },
                                        text = { Text("Analytics & Equity", fontWeight = FontWeight.Bold) },
                                        icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                                        selectedContentColor = CivicTheme.Gold,
                                        unselectedContentColor = CivicTheme.TextSecondary
                                    )
                                }
                            }
                        }
                        else -> { // citizen
                            TabRow(
                                selectedTabIndex = selectedCitizenTab,
                                containerColor = CivicTheme.Background,
                                contentColor = CivicTheme.Primary,
                                indicator = { tabPositions ->
                                    TabRowDefaults.SecondaryIndicator(
                                        Modifier.tabIndicatorOffset(tabPositions[selectedCitizenTab]),
                                        color = CivicTheme.Primary
                                    )
                                }
                            ) {
                                Tab(
                                    selected = selectedCitizenTab == 0,
                                    onClick = { selectedCitizenTab = 0 },
                                    text = { Text("Report Issue", fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.AddPhotoAlternate, contentDescription = null) },
                                    selectedContentColor = CivicTheme.Primary,
                                    unselectedContentColor = CivicTheme.TextSecondary
                                )
                                Tab(
                                    selected = selectedCitizenTab == 1,
                                    onClick = { selectedCitizenTab = 1 },
                                    text = { Text("Live Map & Feed", fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.Map, contentDescription = null) },
                                    selectedContentColor = CivicTheme.Primary,
                                    unselectedContentColor = CivicTheme.TextSecondary
                                )
                                Tab(
                                    selected = selectedCitizenTab == 2,
                                    onClick = { selectedCitizenTab = 2 },
                                    text = { Text("My Impact", fontWeight = FontWeight.Bold) },
                                    icon = { Icon(Icons.Default.Stars, contentDescription = null) },
                                    selectedContentColor = CivicTheme.Primary,
                                    unselectedContentColor = CivicTheme.TextSecondary
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                // Ambient footer branding with modern border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CivicTheme.Background)
                        .drawBehind {
                            drawLine(
                                color = CivicTheme.SurfaceLight,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        .navigationBarsPadding()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CIVICLENS AI • INTERNATIONAL MUNICIPAL TRIAGE STANDARD 1.0",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = CivicTheme.TextSecondary
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (viewModel.currentUserRole) {
                    "worker" -> {
                        WorkerDashboard(viewModel = viewModel, issues = issues, selectedTab = selectedWorkerTab)
                    }
                    "admin" -> {
                        if (isAdminMode) {
                            when (selectedAdminTab) {
                                0 -> AdminDispatchTab(viewModel, issues)
                                1 -> AdminPredictiveTab(viewModel)
                                2 -> AdminAnalyticsTab(issues)
                                else -> AdminDispatchTab(viewModel, issues)
                            }
                        } else {
                            when (selectedCitizenTab) {
                                0 -> ReportTab(viewModel)
                                1 -> LiveFeedTab(viewModel, issues)
                                2 -> ImpactTab(stats)
                                else -> ReportTab(viewModel)
                            }
                        }
                    }
                    else -> { // citizen
                        when (selectedCitizenTab) {
                            0 -> ReportTab(viewModel)
                            1 -> LiveFeedTab(viewModel, issues)
                            2 -> ImpactTab(stats)
                            else -> ReportTab(viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkerDashboard(viewModel: CivicViewModel, issues: List<Issue>, selectedTab: Int) {
    val workerEmail by viewModel.currentUserId.collectAsState()
    val workerIssues = issues.filter { it.assignedWorkerId == workerEmail }
    
    val activeIssues = workerIssues.filter { it.status != "resolved" }
    val completedIssues = workerIssues.filter { it.status == "resolved" }
    
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (selectedTab == 0) "My Active Work Orders" else "Completed Dispatch History",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = CivicTheme.TextPrimary
                    )
                    Text(
                        text = if (selectedTab == 0) {
                            "Total active tasks: ${activeIssues.size}"
                        } else {
                            "Total jobs completed: ${completedIssues.size}"
                        },
                        fontSize = 11.sp,
                        color = CivicTheme.TextSecondary
                    )
                }
            }
            
            if (selectedTab == 0) {
                // Active Assignments list
                if (activeIssues.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = null,
                                tint = CivicTheme.SeverityGreenText,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "No Active Assignments",
                                fontWeight = FontWeight.Bold,
                                color = CivicTheme.TextPrimary,
                                fontSize = 16.sp
                            )
                            Text(
                                "All reported citizens requests in your queue are resolved or waiting for dispatch.",
                                fontSize = 11.sp,
                                color = CivicTheme.TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activeIssues) { issue ->
                            WorkerIssueCard(viewModel = viewModel, issue = issue)
                        }
                    }
                }
            } else {
                // Completed Jobs list
                if (completedIssues.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = CivicTheme.TextSecondary,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "No Completed History",
                                fontWeight = FontWeight.Bold,
                                color = CivicTheme.TextPrimary,
                                fontSize = 16.sp
                            )
                            Text(
                                "Complete assigned tasks to view your resolved work logs here.",
                                fontSize = 11.sp,
                                color = CivicTheme.TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(completedIssues) { issue ->
                            WorkerCompletedIssueCard(issue = issue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkerIssueCard(viewModel: CivicViewModel, issue: Issue) {
    val context = LocalContext.current
    var isSubmittingCompletion by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var selectedPresetName by remember { mutableStateOf<String?>(null) }
    
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            val key = "camera_work_${System.currentTimeMillis()}"
            ImageAssets.registerCustomBitmap(key, bitmap)
            selectedPresetName = key
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                val bitmap = ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                val key = "gallery_work_${System.currentTimeMillis()}"
                ImageAssets.registerCustomBitmap(key, bitmap)
                selectedPresetName = key
            } catch (e: Exception) {
                try {
                    @Suppress("DEPRECATION")
                    val bitmap = android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    val key = "gallery_work_${System.currentTimeMillis()}"
                    ImageAssets.registerCustomBitmap(key, bitmap)
                    selectedPresetName = key
                } catch (ex: Exception) {
                    Toast.makeText(context, "Failed to load image from gallery", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        } else {
            Toast.makeText(context, "Camera permission is required to capture photos", Toast.LENGTH_SHORT).show()
        }
    }

    var showPhotoSourceDialog by remember { mutableStateOf(false) }

    if (showPhotoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            title = { Text("Capture Completion Photo", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = CivicTheme.TextPrimary) },
            text = { Text("Take a real photo of the resolved issue or select one from your gallery.", fontSize = 13.sp, color = CivicTheme.TextSecondary) },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            showPhotoSourceDialog = false
                            permissionLauncher.launch(android.Manifest.permission.CAMERA)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Take Real Photo")
                    }
                    
                    Button(
                        onClick = {
                            showPhotoSourceDialog = false
                            galleryLauncher.launch("image/*")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload from Gallery")
                    }
                    
                    TextButton(
                        onClick = { showPhotoSourceDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel", color = CivicTheme.TextSecondary)
                    }
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Row Category and Urgency
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (issue.status == "in_progress") CivicTheme.Primary else CivicTheme.SeverityOrange
                            )
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(issue.category, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary, fontSize = 14.sp)
                }
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(CivicTheme.Primary.copy(0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(issue.urgency, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.Primary)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Image and basic details
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)).background(CivicTheme.Background)) {
                    Image(
                        bitmap = ImageAssets.generateSimulatedBitmap(issue.imageUrl ?: "").asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("📍 Address: ${issue.locationAddress}", fontSize = 11.sp, color = CivicTheme.TextPrimary, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Reported Details:", fontSize = 9.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Bold)
                    Text(issue.summary, fontSize = 11.sp, color = CivicTheme.TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Bottom Action buttons
            if (!isSubmittingCompletion) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Status text indicator
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (issue.status == "in_progress") "Status: IN PROGRESS" else "Status: ASSIGNED",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (issue.status == "in_progress") CivicTheme.Primary else CivicTheme.TextSecondary
                        )
                    }
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (issue.status != "in_progress") {
                            Button(
                                onClick = {
                                    viewModel.assignIssue(issue.id, issue.assignedWorkerId ?: "")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("Begin Action", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        } else {
                            Button(
                                onClick = { isSubmittingCompletion = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.SeverityGreenText),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp).testTag("mark_resolved_toggle")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mark Resolved", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            } else {
                // Expanding inline card to fill details of work complete
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CivicTheme.Background)
                        .padding(12.dp)
                ) {
                    Text("Work Completion Report", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        modifier = Modifier.fillMaxWidth().height(80.dp).testTag("worker_notes_input"),
                        label = { Text("What actions were taken?", fontSize = 11.sp) },
                        placeholder = { Text("e.g. Cleared clogged storm drain, tested water flow rate.") },
                        singleLine = false,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CivicTheme.Primary,
                            unfocusedBorderColor = CivicTheme.SurfaceLight,
                            focusedContainerColor = CivicTheme.Surface,
                            unfocusedContainerColor = CivicTheme.Surface,
                            focusedTextColor = CivicTheme.TextPrimary,
                            unfocusedTextColor = CivicTheme.TextPrimary
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Text("Select Completion Work Photo:", fontSize = 10.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Custom camera / gallery trigger card
                        val isCustomSelected = selectedPresetName != null && (selectedPresetName!!.startsWith("camera_work_") || selectedPresetName!!.startsWith("gallery_work_"))
                        Card(
                            modifier = Modifier
                                .width(110.dp)
                                .clickable { showPhotoSourceDialog = true },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCustomSelected) CivicTheme.Primary.copy(0.1f) else CivicTheme.Surface
                            ),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.5.dp, if (isCustomSelected) CivicTheme.Primary else CivicTheme.SurfaceLight)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(CivicTheme.Background),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val customBmp = selectedPresetName?.let { name ->
                                        if (name.startsWith("camera_work_") || name.startsWith("gallery_work_")) {
                                            ImageAssets.generateSimulatedBitmap(name)
                                        } else null
                                    }
                                    if (customBmp != null) {
                                        Image(
                                            bitmap = customBmp.asImageBitmap(),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PhotoCamera,
                                            contentDescription = null,
                                            tint = CivicTheme.Primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Custom Capture", fontSize = 8.sp, color = CivicTheme.TextSecondary, maxLines = 1)
                            }
                        }

                        ImageAssets.PRESET_IMAGES.filter { it.isResolved && it.category == issue.category }.forEach { preset ->
                            val isSelected = selectedPresetName == preset.name
                            Card(
                                modifier = Modifier
                                    .width(110.dp)
                                    .clickable { selectedPresetName = preset.name },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) CivicTheme.Primary.copy(0.1f) else CivicTheme.Surface
                                ),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.5.dp, if (isSelected) CivicTheme.Primary else CivicTheme.SurfaceLight)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
                                    Box(modifier = Modifier.size(80.dp).clip(RoundedCornerShape(6.dp))) {
                                        Image(
                                            bitmap = ImageAssets.generateSimulatedBitmap(preset.name).asImageBitmap(),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Angle Preset", fontSize = 8.sp, color = CivicTheme.TextSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { isSubmittingCompletion = false },
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Cancel", fontSize = 11.sp, color = CivicTheme.TextSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.completeIssueByWorker(issue.id, notes, selectedPresetName)
                                isSubmittingCompletion = false
                            },
                            enabled = notes.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp).testTag("submit_completion_report_btn")
                        ) {
                            Text("Submit Report", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkerCompletedIssueCard(issue: Issue) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CivicTheme.SeverityGreenText, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(issue.category, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary, fontSize = 14.sp)
                }
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(CivicTheme.SeverityGreenBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("RESOLVED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.SeverityGreenText)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            Text("📍 Address: ${issue.locationAddress}", fontSize = 11.sp, color = CivicTheme.TextPrimary, fontWeight = FontWeight.Medium)
            
            Spacer(modifier = Modifier.height(10.dp))
            
            // Side-by-side Before/After Photo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Before", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.height(90.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(CivicTheme.Background)) {
                        Image(
                            bitmap = ImageAssets.generateSimulatedBitmap(issue.imageUrl ?: "").asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("After (Your Repair)", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.SeverityGreenText)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.height(90.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(CivicTheme.Background)) {
                        Image(
                            bitmap = ImageAssets.generateSimulatedBitmap(issue.afterImageUrl ?: "").asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Work notes block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CivicTheme.Background)
                    .padding(10.dp)
            ) {
                Text("Your Action Notes:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(issue.workerNotes ?: "No completion report notes provided.", fontSize = 11.sp, color = CivicTheme.TextSecondary, fontStyle = FontStyle.Italic)
            }
        }
    }
}

// --- CITIZEN TAB 1: REPORT ISSUE ---
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportTab(viewModel: CivicViewModel) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }

    // Launcher to request audio recording permission
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.voiceInputManager.startListening()
        } else {
            Toast.makeText(context, "Audio permission denied. Entering simulated high-fidelity mode.", Toast.LENGTH_SHORT).show()
            viewModel.voiceInputManager.startListening() // Fallback handles simulation gracefully
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.voiceInputManager.destroy()
        }
    }

    // Launcher to capture a photo from camera
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            val key = "camera_${System.currentTimeMillis()}"
            ImageAssets.registerCustomBitmap(key, bitmap)
            viewModel.selectSimulatedPhoto(key, bitmap)
        }
    }

    // Launcher to select a photo from gallery
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                val bitmap = ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                val key = "gallery_${System.currentTimeMillis()}"
                ImageAssets.registerCustomBitmap(key, bitmap)
                viewModel.selectSimulatedPhoto(key, bitmap)
            } catch (e: Exception) {
                try {
                    @Suppress("DEPRECATION")
                    val bitmap = android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    val key = "gallery_${System.currentTimeMillis()}"
                    ImageAssets.registerCustomBitmap(key, bitmap)
                    viewModel.selectSimulatedPhoto(key, bitmap)
                } catch (ex: Exception) {
                    Toast.makeText(context, "Failed to load image from gallery", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Launcher to request camera permission
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            cameraLauncher.launch(null)
        } else {
            Toast.makeText(context, "Camera permission is required to capture photos", Toast.LENGTH_SHORT).show()
        }
    }

    if (showPhotoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            title = { Text("Select Intake Photo", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = CivicTheme.TextPrimary) },
            text = { Text("Capture a real-time photo of the public hazard or load an image from your device's gallery.", fontSize = 13.sp, color = CivicTheme.TextSecondary) },
            confirmButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            showPhotoSourceDialog = false
                            permissionLauncher.launch(android.Manifest.permission.CAMERA)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Take Real Photo")
                    }
                    
                    Button(
                        onClick = {
                            showPhotoSourceDialog = false
                            galleryLauncher.launch("image/*")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload from Gallery")
                    }
                    
                    TextButton(
                        onClick = { showPhotoSourceDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel", color = CivicTheme.TextSecondary)
                    }
                }
            }
        )
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
        // Triage Header card
        Card(
            colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CivicTheme.SurfaceLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Multimodal Intake Console",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = CivicTheme.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Snap or select a simulated photo of the problem. Provide descriptive text context or select category guidance for the AI engine.",
                    fontSize = 12.sp,
                    color = CivicTheme.TextSecondary
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 1. Photo Selection Box (Simulates Camera Capture in Simulator)
        Text(text = "Step 1: Capture or Load Photo", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextSecondary)
        Spacer(modifier = Modifier.height(8.dp))
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(CivicTheme.Surface)
                .border(1.dp, CivicTheme.SurfaceLight, RoundedCornerShape(24.dp))
                .clickable { showPhotoSourceDialog = true },
            contentAlignment = Alignment.Center
        ) {
            if (viewModel.capturedPhoto == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Camera",
                        tint = CivicTheme.Primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Tap to Snap or Select Photo",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CivicTheme.TextPrimary
                    )
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = viewModel.capturedPhoto!!.asImageBitmap(),
                        contentDescription = "Simulated Capture",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    
                    // Floating Badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(0.7f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Intake Captured",
                            color = CivicTheme.AccentGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Horizontal preset picker to simulate camera capture options
        Text(text = "Available Simulated Camera Angles:", fontSize = 11.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ImageAssets.PRESET_IMAGES.filter { !it.isResolved }.forEach { preset ->
                Card(
                    modifier = Modifier
                        .width(130.dp)
                        .clickable {
                            val bmp = ImageAssets.generateSimulatedBitmap(preset.name)
                            viewModel.selectSimulatedPhoto(preset.name, bmp)
                            viewModel.selectedCategoryHint = preset.category
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (viewModel.simulatedPhotoName == preset.name) CivicTheme.Primary.copy(0.2f) else CivicTheme.Surface
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (viewModel.simulatedPhotoName == preset.name) CivicTheme.Primary else CivicTheme.SurfaceLight
                    )
                ) {
                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(preset.colorHex))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when(preset.category) {
                                    "Potholes" -> Icons.Default.AddRoad
                                    "Electrical" -> Icons.Default.Lightbulb
                                    "Water & Sewage" -> Icons.Default.WaterDrop
                                    else -> Icons.Default.DeleteSweep
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(preset.displayName, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        // 2. Text/Voice description
        Text(text = "Step 2: Add Written Context or Voice-input", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextSecondary)
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = viewModel.reportDescription,
            onValueChange = { viewModel.reportDescription = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .testTag("report_desc_input"),
            placeholder = { Text("e.g., Massive active sewer pipe leak flooding the entrance of Folsom St school...", color = CivicTheme.TextSecondary, fontSize = 13.sp) },
            trailingIcon = {
                IconButton(
                    onClick = {
                        showVoiceSheet = true
                        viewModel.voiceInputManager.finalText = ""
                        viewModel.voiceInputManager.partialText = ""
                        audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier.testTag("mic_trigger_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Start Voice Dictation",
                        tint = CivicTheme.Primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = CivicTheme.TextPrimary,
                unfocusedTextColor = CivicTheme.TextPrimary,
                focusedContainerColor = CivicTheme.Surface,
                unfocusedContainerColor = CivicTheme.Surface,
                focusedBorderColor = CivicTheme.Primary,
                unfocusedBorderColor = CivicTheme.SurfaceLight
            ),
            shape = RoundedCornerShape(16.dp)
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Simulated voice prompt tags
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            InputChip(
                selected = false,
                onClick = {
                    showVoiceSheet = true
                    viewModel.voiceInputManager.finalText = ""
                    viewModel.voiceInputManager.partialText = ""
                    audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                },
                label = { Text("Record with AI Voice Input", fontSize = 11.sp, color = CivicTheme.Primary) },
                leadingIcon = { Icon(Icons.Default.Mic, contentDescription = "AI Voice Dictation", modifier = Modifier.size(14.dp), tint = CivicTheme.Primary) },
                border = BorderStroke(1.dp, CivicTheme.Primary.copy(0.4f)),
                modifier = Modifier.testTag("ai_voice_record_btn")
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Submit Button / Trigger Triage
        Button(
            onClick = { viewModel.analyzeAndTriage() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("triage_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
            shape = RoundedCornerShape(24.dp),
            enabled = !viewModel.isTriageLoading && viewModel.capturedPhoto != null
        ) {
            if (viewModel.isTriageLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gemini Triage Active...", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Default.Memory, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyze Issue with Gemini AI", fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // --- Gemini Auto-Triage Structured Results Display ---
        AnimatedVisibility(
            visible = viewModel.triagedResult != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            viewModel.triagedResult?.let { triage ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(CivicTheme.Surface)
                        .border(1.dp, CivicTheme.Primary.copy(0.4f), RoundedCornerShape(24.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AI Triage Verification",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = CivicTheme.Primary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CivicTheme.Primary.copy(0.2f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "M3 Model Output",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = CivicTheme.Primary
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Metadata Badges
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BadgeItem(
                            icon = Icons.Default.Category,
                            label = triage.category,
                            color = CivicTheme.AccentTeal
                        )
                        BadgeItem(
                            icon = Icons.Default.PriorityHigh,
                            label = "Severity ${triage.severity}/5",
                            color = when (triage.severity) {
                                5 -> CivicTheme.SeverityRed
                                4 -> CivicTheme.SeverityOrange
                                else -> CivicTheme.Gold
                            }
                        )
                        BadgeItem(
                            icon = Icons.Default.Speed,
                            label = triage.urgency,
                            color = if (triage.urgency == "Critical") CivicTheme.SeverityRed else CivicTheme.Primary
                        )
                        BadgeItem(
                            icon = Icons.Default.CorporateFare,
                            label = triage.department,
                            color = CivicTheme.TextSecondary
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "Auto-Drafted Municipal Work Order:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CivicTheme.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = triage.summary,
                        fontSize = 13.sp,
                        color = CivicTheme.TextPrimary,
                        lineHeight = 18.sp
                    )
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // --- DEDUPLICATION CHECK OVERLAY (Core Feature) ---
                    if (viewModel.duplicateTargetIssue != null) {
                        val dupe = viewModel.duplicateTargetIssue!!
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CivicTheme.SeverityRed.copy(0.12f))
                                .border(1.dp, CivicTheme.SeverityRed.copy(0.5f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.ReportProblem,
                                    contentDescription = null,
                                    tint = CivicTheme.SeverityRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "AI Anti-Spam Detector Active",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = CivicTheme.SeverityRed
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "A duplicate '${dupe.category}' issue was already reported ${viewModel.duplicateDistanceMeters.toInt()}m away by ${dupe.reporterName}. Joining as validator cleans city workflow and earns you community points!",
                                fontSize = 11.sp,
                                color = CivicTheme.TextPrimary,
                                lineHeight = 15.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.mergeAsVerification() },
                                    colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.AccentGreen),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.weight(1f).testTag("merge_verify_btn"),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Verify (+15 Pts)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.submitAsNewIssue() },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CivicTheme.TextSecondary),
                                    border = BorderStroke(1.dp, CivicTheme.SurfaceLight),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.weight(1f).testTag("submit_anyway_btn"),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    Text("Submit Anyway", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        // Regular submission if no duplicate
                        Button(
                            onClick = { viewModel.submitAsNewIssue() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_issue_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.AccentGreen),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Confirm & File Work Order (+50 Points)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    
    // --- HIGH END VOICE ASSISTANT MODAL OVERLAY ---
        if (showVoiceSheet) {
            val voiceMgr = viewModel.voiceInputManager
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(0.65f))
                    .clickable { /* prevent click-through */ }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .testTag("voice_assistant_card"),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = CivicTheme.PrimaryVariant),
                    border = BorderStroke(1.5.dp, Color.White.copy(0.15f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header Area
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Civic AI Voice Triage",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Speak clearly to report hazard",
                                        fontSize = 10.sp,
                                        color = Color.White.copy(0.6f)
                                    )
                                }
                            }
                            
                            IconButton(
                                onClick = {
                                    voiceMgr.cancelSimulation()
                                    voiceMgr.stopListening()
                                    showVoiceSheet = false
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White.copy(0.7f)
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        // Waveform Visualizer
                        AudioWaveformVisualizer(
                            rmsDb = voiceMgr.rmsDb,
                            isListening = voiceMgr.isListening
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Transcript Area
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(0.3f))
                                .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            val displayTranscript = when {
                                voiceMgr.finalText.isNotEmpty() -> voiceMgr.finalText
                                voiceMgr.partialText.isNotEmpty() -> voiceMgr.partialText
                                voiceMgr.isListening -> "Listening for municipal details... Please speak now. (e.g., 'Street lamp flickering near bike lanes')"
                                else -> "Tap the mic icon below to initiate voice dictation."
                            }
                            
                            val fontStyle = if (voiceMgr.finalText.isEmpty() && voiceMgr.isListening) FontStyle.Italic else FontStyle.Normal
                            val textColor = if (voiceMgr.finalText.isNotEmpty()) Color.White else Color.White.copy(0.7f)
                            
                            Text(
                                text = displayTranscript,
                                fontSize = 12.sp,
                                fontStyle = fontStyle,
                                color = textColor,
                                modifier = Modifier.verticalScroll(rememberScrollState())
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Status Badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(30.dp))
                                .background(Color.White.copy(0.06f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (voiceMgr.isListening) Color(0xFF4CAF50) else Color.White.copy(0.4f))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = voiceMgr.statusMessage,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(0.8f)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Mic control trigger
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left: Microphone Pulse Button
                            Box(contentAlignment = Alignment.Center) {
                                // Pulsing Ring background
                                val scale by animateFloatAsState(
                                    targetValue = if (voiceMgr.isListening) 1.25f else 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1000, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "ring"
                                )
                                if (voiceMgr.isListening) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(CivicTheme.Primary.copy(0.4f * scale))
                                    )
                                }
                                
                                FloatingActionButton(
                                    onClick = {
                                        if (voiceMgr.isListening) {
                                            voiceMgr.stopListening()
                                            voiceMgr.cancelSimulation()
                                        } else {
                                            voiceMgr.finalText = ""
                                            voiceMgr.partialText = ""
                                            audioPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    shape = CircleShape,
                                    containerColor = if (voiceMgr.isListening) Color(0xFFEF4444) else CivicTheme.Primary,
                                    contentColor = Color.White,
                                    modifier = Modifier.size(54.dp).testTag("mic_voice_sheet_btn")
                                ) {
                                    Icon(
                                        imageVector = if (voiceMgr.isListening) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = "Mic Trigger",
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.width(32.dp))
                            
                            // Right: Consolidated Simulation Button
                            OutlinedButton(
                                onClick = {
                                    voiceMgr.finalText = ""
                                    voiceMgr.partialText = ""
                                    voiceMgr.isListening = true
                                    voiceMgr.statusMessage = "Simulating Voice Input..."
                                    voiceMgr.startListening()
                                },
                                border = BorderStroke(1.dp, Color.White.copy(0.15f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Simulate Voice", fontSize = 11.sp)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(20.dp))
                        
                        // Final Action row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    voiceMgr.cancelSimulation()
                                    voiceMgr.stopListening()
                                    showVoiceSheet = false
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, Color.White.copy(0.15f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White.copy(0.8f))
                            ) {
                                Text("Cancel", fontSize = 12.sp)
                            }
                            
                            Button(
                                onClick = {
                                    val transcript = if (voiceMgr.finalText.isNotEmpty()) {
                                        voiceMgr.finalText
                                    } else if (voiceMgr.partialText.isNotEmpty()) {
                                        voiceMgr.partialText
                                    } else {
                                        ""
                                    }
                                    if (transcript.isNotEmpty()) {
                                        viewModel.reportDescription = transcript
                                        Toast.makeText(context, "Voice transcript applied!", Toast.LENGTH_SHORT).show()
                                    }
                                    voiceMgr.cancelSimulation()
                                    voiceMgr.stopListening()
                                    showVoiceSheet = false
                                },
                                modifier = Modifier.weight(1.2f).testTag("apply_voice_transcript_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (voiceMgr.finalText.isNotEmpty() || voiceMgr.partialText.isNotEmpty()) Color(0xFFF59E0B) else Color.White.copy(0.15f)
                                ),
                                enabled = voiceMgr.finalText.isNotEmpty() || voiceMgr.partialText.isNotEmpty()
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Apply Text", fontSize = 12.sp, color = if (voiceMgr.finalText.isNotEmpty() || voiceMgr.partialText.isNotEmpty()) Color(0xFF00182E) else Color.White.copy(0.3f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioWaveformVisualizer(rmsDb: Float, isListening: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val targetAmplitude = if (isListening) {
        (4f * (rmsDb + 2f).coerceAtLeast(1f)).dp
    } else {
        0.dp
    }
    
    val density = androidx.compose.ui.platform.LocalDensity.current
    val amplitudePx = with(density) { targetAmplitude.toPx() }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .background(CivicTheme.PrimaryVariant.copy(0.15f), RoundedCornerShape(16.dp))
            .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(16.dp))
    ) {
        val width = size.width
        val height = size.height
        val centerY = height / 2f

        if (!isListening) {
            drawLine(
                color = Color.White.copy(0.2f),
                start = Offset(0f, centerY),
                end = Offset(width, centerY),
                strokeWidth = 2.dp.toPx()
            )
            return@Canvas
        }

        val waveLayers = listOf(
            Triple(1.0f, CivicTheme.Primary, 3.dp.toPx()),
            Triple(0.7f, CivicTheme.AccentGreen, 1.5.dp.toPx()),
            Triple(0.4f, Color(0xFFF59E0B), 1.dp.toPx())
        )

        waveLayers.forEachIndexed { index, (speedMult, color, strokeWidth) ->
            val path = androidx.compose.ui.graphics.Path()
            path.moveTo(0f, centerY)

            for (x in 0..width.toInt() step 4) {
                val xFloat = x.toFloat()
                val angle = (xFloat / width) * 2.5f * Math.PI.toFloat() + (phase * speedMult)
                val envelope = kotlin.math.sin((xFloat / width).toDouble() * Math.PI).toFloat()
                val y = centerY + kotlin.math.sin(angle.toDouble()).toFloat() * amplitudePx * envelope * (1f - index * 0.25f)
                path.lineTo(xFloat, y)
            }
            drawPath(
                path = path,
                color = color.copy(alpha = 0.6f - index * 0.15f),
                style = Stroke(width = strokeWidth)
            )
        }
    }
}

@Composable
fun BadgeItem(icon: ImageVector, label: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(color.copy(0.15f))
            .border(1.dp, color.copy(0.3f), RoundedCornerShape(30.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

// --- CITIZEN TAB 2: LIVE MAP & FEED ---
@Composable
fun LiveFeedTab(viewModel: CivicViewModel, issues: List<Issue>) {
    var isMapViewSelected by remember { mutableStateOf(true) }
    var selectedIssueDetail by remember { mutableStateOf<Issue?>(null) }
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Toggle view
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Municipal Triage Map", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary)
                Text("Active, Verified and Resolved tickets", fontSize = 11.sp, color = CivicTheme.TextSecondary)
            }
            
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(CivicTheme.Surface)
                    .padding(2.dp)
            ) {
                IconButton(
                    onClick = { isMapViewSelected = true },
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (isMapViewSelected) CivicTheme.Primary else Color.Transparent, RoundedCornerShape(6.dp))
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, tint = if (isMapViewSelected) Color.White else CivicTheme.TextSecondary)
                }
                IconButton(
                    onClick = { isMapViewSelected = false },
                    modifier = Modifier
                        .size(36.dp)
                        .background(if (!isMapViewSelected) CivicTheme.Primary else Color.Transparent, RoundedCornerShape(6.dp))
                ) {
                    Icon(Icons.Default.List, contentDescription = null, tint = if (!isMapViewSelected) Color.White else CivicTheme.TextSecondary)
                }
            }
        }
        
        Box(modifier = Modifier.weight(1f)) {
            if (isMapViewSelected) {
                // Interactive Custom Grid Map
                CustomCivicMap(
                    issues = issues,
                    predictions = emptyList<PredictionResult>(), // Draw standard markers
                    onMarkerClick = { selectedIssueDetail = it }
                )
            } else {
                // Feed list
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(issues) { issue ->
                        IssueItemCard(issue) { selectedIssueDetail = issue }
                    }
                }
            }
            
            // Detail sheet if marker is clicked
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedIssueDetail != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                selectedIssueDetail?.let { issue ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .testTag("issue_detail_sheet"),
                        colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(CivicTheme.Primary.copy(0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when(issue.category) {
                                                "Potholes" -> Icons.Default.AddRoad
                                                "Electrical" -> Icons.Default.Lightbulb
                                                "Water & Sewage" -> Icons.Default.WaterDrop
                                                else -> Icons.Default.DeleteSweep
                                            },
                                            contentDescription = null,
                                            tint = CivicTheme.Primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(issue.category, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary)
                                }
                                
                                IconButton(onClick = { selectedIssueDetail = null }) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = CivicTheme.TextSecondary)
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(10.dp))
                            
                            // Image and Status
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .size(90.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CivicTheme.Background)
                                ) {
                                    Image(
                                        bitmap = ImageAssets.generateSimulatedBitmap(issue.imageUrl ?: "").asImageBitmap(),
                                        contentDescription = "Before Photo",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Address: ${issue.locationAddress}", fontSize = 11.sp, color = CivicTheme.TextSecondary, maxLines = 1)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Reporter: ${issue.reporterName}", fontSize = 11.sp, color = CivicTheme.TextSecondary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    
                                    // Status Badge
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                when(issue.status) {
                                                    "resolved" -> CivicTheme.AccentGreen.copy(0.2f)
                                                    "in_progress" -> CivicTheme.Primary.copy(0.2f)
                                                    else -> CivicTheme.SeverityOrange.copy(0.2f)
                                                }
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = issue.status.uppercase(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when(issue.status) {
                                                "resolved" -> CivicTheme.AccentGreen
                                                "in_progress" -> CivicTheme.Primary
                                                else -> CivicTheme.SeverityOrange
                                            }
                                        )
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "AI Description: ${issue.summary}",
                                fontSize = 12.sp,
                                color = CivicTheme.TextPrimary,
                                lineHeight = 16.sp
                            )
                            
                            Spacer(modifier = Modifier.height(14.dp))
                            
                            // +1 Verification Community vote
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.People, contentDescription = null, tint = CivicTheme.Primary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${issue.verificationsCount} community verifications", fontSize = 11.sp, color = CivicTheme.TextSecondary)
                                }
                                
                                if (issue.status != "resolved") {
                                    Button(
                                        onClick = {
                                            viewModel.verifyIssueDirectly(issue)
                                            selectedIssueDetail = null
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                                        shape = RoundedCornerShape(15.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(28.dp).testTag("plus_one_verify_btn")
                                    ) {
                                        Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("I see this (+1)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IssueItemCard(issue: Issue, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(45.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CivicTheme.Background)
            ) {
                Image(
                    bitmap = ImageAssets.generateSimulatedBitmap(issue.imageUrl ?: "").asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(issue.category, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary, fontSize = 14.sp)
                Text(issue.locationAddress, fontSize = 11.sp, color = CivicTheme.TextSecondary, maxLines = 1)
                Spacer(modifier = Modifier.height(4.dp))
                Text(issue.summary, fontSize = 11.sp, color = CivicTheme.TextSecondary, maxLines = 1)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        when(issue.status) {
                            "resolved" -> CivicTheme.AccentGreen.copy(0.15f)
                            "in_progress" -> CivicTheme.Primary.copy(0.15f)
                            else -> CivicTheme.SeverityOrange.copy(0.15f)
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = issue.status.uppercase(),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = when(issue.status) {
                        "resolved" -> CivicTheme.AccentGreen
                        "in_progress" -> CivicTheme.Primary
                        else -> CivicTheme.SeverityOrange
                    }
                )
            }
        }
    }
}

// --- CITIZEN TAB 3: MY IMPACT (GAMIFICATION) ---
@Composable
fun ImpactTab(stats: UserStats) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Avatar Circle
        val avatarInitials = stats.name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(CivicTheme.Primary, CivicTheme.AccentTeal))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = avatarInitials.ifEmpty { "PP" },
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        Text(stats.name, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary)
        Text("Level ${stats.level} Civic Guardian", fontSize = 13.sp, color = CivicTheme.Gold, fontWeight = FontWeight.Bold)
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Progress Bar
        val currentLevelProgress = stats.points % 100
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Points: ${stats.points} XP", fontSize = 11.sp, color = CivicTheme.TextSecondary)
                Text("${currentLevelProgress}/100 XP to Level ${stats.level + 1}", fontSize = 11.sp, color = CivicTheme.TextSecondary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = currentLevelProgress / 100f,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = CivicTheme.Primary,
                trackColor = CivicTheme.SurfaceLight
            )
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        // Stats Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatsCard(title = "Reports Filed", value = "${stats.reportsCount}", label = "New Issues", color = CivicTheme.Primary, modifier = Modifier.weight(1f))
            StatsCard(title = "Verifications", value = "${stats.verificationsCount}", label = "Voted Confirm", color = CivicTheme.AccentTeal, modifier = Modifier.weight(1f))
            StatsCard(title = "Civic Trust", value = "${stats.trustScore}%", label = "Accuracy Rating", color = CivicTheme.AccentGreen, modifier = Modifier.weight(1f))
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        // Badge section
        Text(
            text = "My Achievements & Badges",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = CivicTheme.TextPrimary,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        BadgeRow("First Step", "Filed 1st valid report", Icons.Default.OfflineBolt, true)
        Spacer(modifier = Modifier.height(8.dp))
        BadgeRow("Active Guardian", "Submits over 5 validated reports", Icons.Default.Shield, stats.reportsCount >= 5)
        Spacer(modifier = Modifier.height(8.dp))
        BadgeRow("Verified Neighbor", "Completed over 10 verifications", Icons.Default.Verified, stats.verificationsCount >= 10)
        Spacer(modifier = Modifier.height(8.dp))
        BadgeRow("Eagle Eye", "Reports a priority level 5 issue", Icons.Default.Visibility, true)
        Spacer(modifier = Modifier.height(8.dp))
        BadgeRow("Streaker", "Maintain 5 days filing streak", Icons.Default.Whatshot, stats.streak >= 5)
    }
}

@Composable
fun StatsCard(title: String, value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 10.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
            Spacer(modifier = Modifier.height(2.dp))
            Text(label, fontSize = 9.sp, color = CivicTheme.TextSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun BadgeRow(title: String, desc: String, icon: ImageVector, unlocked: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (unlocked) CivicTheme.Primary.copy(0.4f) else CivicTheme.SurfaceLight)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) CivicTheme.Gold.copy(0.2f) else CivicTheme.SurfaceLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (unlocked) CivicTheme.Gold else CivicTheme.TextSecondary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = if (unlocked) CivicTheme.TextPrimary else CivicTheme.TextSecondary, fontSize = 13.sp)
                Text(desc, fontSize = 11.sp, color = CivicTheme.TextSecondary)
            }
            if (unlocked) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(CivicTheme.Gold.copy(0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("UNLOCKED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.Gold)
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(CivicTheme.SurfaceLight)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("LOCKED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextSecondary)
                }
            }
        }
    }
}


// --- ADMIN TAB 1: WORK ORDERS DISPATCH & PROOF-OF-RESOLUTION ---
@Composable
fun AdminDispatchTab(viewModel: CivicViewModel, issues: List<Issue>) {
    var isVerifyingIssue by remember { mutableStateOf<Issue?>(null) }
    
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Municipal Action Queue", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary)
                    Text("Validate contractor repairs using AI Before/After checks", fontSize = 11.sp, color = CivicTheme.TextSecondary)
                }
            }
            
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(issues.filter { it.status != "resolved" }) { issue ->
                    var showWorkerMenu by remember { mutableStateOf(false) }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (issue.status == "in_progress") CivicTheme.Primary else CivicTheme.SeverityOrange
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(issue.category, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary, fontSize = 14.sp)
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CivicTheme.Primary.copy(0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(issue.urgency, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.Primary)
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Work Order Summary: ${issue.summary}", fontSize = 11.sp, color = CivicTheme.TextSecondary, lineHeight = 15.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("📍 ${issue.locationAddress}", fontSize = 10.sp, color = CivicTheme.TextSecondary, maxLines = 1)
                                
                                Button(
                                    onClick = { 
                                        isVerifyingIssue = issue 
                                        viewModel.startResolutionFlow(issue)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Gold),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(28.dp).testTag("validate_repair_btn")
                                ) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Verify Repair", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = CivicTheme.SurfaceLight, thickness = 1.dp)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Assignment status
                                if (issue.assignedWorkerId != null) {
                                    val workerName = when(issue.assignedWorkerId) {
                                        "dave@civic.org" -> "Dave Kowalski"
                                        "maria@civic.org" -> "Maria Santos"
                                        "sam@civic.org" -> "Sam Wilson"
                                        else -> issue.assignedWorkerId
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Engineering, contentDescription = null, modifier = Modifier.size(12.dp), tint = CivicTheme.Primary)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Assigned: $workerName", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CivicTheme.Primary)
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.PersonOutline, contentDescription = null, modifier = Modifier.size(12.dp), tint = CivicTheme.TextSecondary)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Unassigned", fontSize = 10.sp, color = CivicTheme.TextSecondary)
                                    }
                                }
                                
                                // Action to trigger worker list expansion
                                OutlinedButton(
                                    onClick = { showWorkerMenu = !showWorkerMenu },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, CivicTheme.Primary.copy(0.4f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(24.dp).testTag("assign_worker_toggle")
                                ) {
                                    Text(if (issue.assignedWorkerId != null) "Reassign" else "Assign Worker", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CivicTheme.Primary)
                                }
                            }

                            AnimatedVisibility(
                                visible = showWorkerMenu,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .background(CivicTheme.Background)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                ) {
                                    Text("Select Worker to Assign:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val workers = viewModel.getAvailableWorkers()
                                    if (workers.isEmpty()) {
                                        Text("No municipal workers registered yet.", fontSize = 10.sp, color = CivicTheme.TextSecondary)
                                    } else {
                                        workers.forEach { worker ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        viewModel.assignIssue(issue.id, worker.email)
                                                        showWorkerMenu = false
                                                    }
                                                    .padding(vertical = 6.dp, horizontal = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(worker.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextPrimary)
                                                    Text(worker.department ?: "General Municipal", fontSize = 9.sp, color = CivicTheme.TextSecondary)
                                                }
                                                Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp), tint = CivicTheme.Primary)
                                            }
                                            HorizontalDivider(color = CivicTheme.SurfaceLight, thickness = 1.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        
        // Verification Dialog Sheet overlay
        AnimatedVisibility(
            visible = isVerifyingIssue != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            isVerifyingIssue?.let { issue ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("repair_verify_dialog"),
                    colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
                ) {
                    val scroll = rememberScrollState()
                    Column(modifier = Modifier.padding(16.dp).verticalScroll(scroll)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Before vs After Triage Analysis", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CivicTheme.TextPrimary)
                            IconButton(onClick = { isVerifyingIssue = null }) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = CivicTheme.TextSecondary)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        // Side-by-side Images
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Before card
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Before Photo", fontSize = 11.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.size(120.dp).clip(RoundedCornerShape(8.dp)).background(CivicTheme.Background)) {
                                    Image(
                                        bitmap = ImageAssets.generateSimulatedBitmap(issue.imageUrl ?: "").asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            
                            // After Picker card
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("After Repair", fontSize = 11.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(120.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CivicTheme.Background)
                                        .border(1.dp, CivicTheme.Primary, RoundedCornerShape(8.dp))
                                        .clickable { /* Choose after photo */ },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (viewModel.afterPhoto == null) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = CivicTheme.Primary, modifier = Modifier.size(36.dp))
                                    } else {
                                        Image(
                                            bitmap = ImageAssets.generateSimulatedBitmap(viewModel.simulatedAfterPhotoName ?: "").asImageBitmap(),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Select simulated after repair photo presets
                        Text("Simulated Repair Completed Angles:", fontSize = 10.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImageAssets.PRESET_IMAGES.filter { it.isResolved && it.category == issue.category }.forEach { preset ->
                                Card(
                                    modifier = Modifier
                                        .width(130.dp)
                                        .clickable {
                                            val bmp = ImageAssets.generateSimulatedBitmap(preset.name)
                                            viewModel.selectSimulatedAfterPhoto(preset.name, bmp)
                                        },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (viewModel.simulatedAfterPhotoName == preset.name) CivicTheme.Primary.copy(0.2f) else CivicTheme.SurfaceLight
                                    )
                                ) {
                                    Text(preset.displayName, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(6.dp), maxLines = 1, textAlign = TextAlign.Center)
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Verify Action Button
                        Button(
                            onClick = { 
                                val beforeBmp = ImageAssets.generateSimulatedBitmap(issue.imageUrl ?: "")
                                val afterBmp = viewModel.afterPhoto
                                viewModel.verifyAndResolveIssue(beforeBmp, afterBmp)
                            },
                            modifier = Modifier.fillMaxWidth().testTag("run_ai_verification_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                            shape = RoundedCornerShape(8.dp),
                            enabled = viewModel.afterPhoto != null && !viewModel.isResolutionLoading
                        ) {
                            if (viewModel.isResolutionLoading) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Gemini Comparing Pixels...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Run AI Proof-of-Resolution", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        // Result area
                        AnimatedVisibility(
                            visible = viewModel.resolutionVerificationResult != null,
                            enter = expandVertically() + fadeIn()
                        ) {
                            viewModel.resolutionVerificationResult?.let { res ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (res.resolved) CivicTheme.AccentGreen.copy(0.12f) else CivicTheme.SeverityRed.copy(0.12f))
                                        .padding(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (res.resolved) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                            contentDescription = null,
                                            tint = if (res.resolved) CivicTheme.AccentGreen else CivicTheme.SeverityRed
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (res.resolved) "Resolution Verified (${res.confidence}% confidence)" else "Failed Verification",
                                            fontWeight = FontWeight.Bold,
                                            color = if (res.resolved) CivicTheme.AccentGreen else CivicTheme.SeverityRed,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(res.explanation, fontSize = 11.sp, color = CivicTheme.TextPrimary)
                                    
                                    if (res.resolved) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = { isVerifyingIssue = null },
                                            modifier = Modifier.align(Alignment.End).height(28.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.AccentGreen)
                                        ) {
                                            Text("Close Work Order", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- ADMIN TAB 2: AI PREDICTIVE DECAY HEATMAP ---
@Composable
fun AdminPredictiveTab(viewModel: CivicViewModel) {
    var sourceText by remember { mutableStateOf(viewModel.predictionDataModelSource) }
    val context = LocalContext.current
    
    val presets = remember {
        listOf(
            Triple("💧 Storm Surge", "Winter precipitation surge +cast iron infrastructure logs", CivicTheme.Primary),
            Triple("⚡ Grid Strain", "Summer extreme heatwave 104°F + power grid strain on old transformers", CivicTheme.SeverityOrange),
            Triple("💨 High Winds", "High wind velocity storm + mature tree canopy near overhead cabling", CivicTheme.SeverityRed),
            Triple("🛣️ Transit Load", "Holiday transit peak traffic density + low grade concrete road surfaces", CivicTheme.AccentGreen)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // AI Model Intro Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CivicTheme.Primary.copy(0.06f)),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CivicTheme.Primary.copy(0.15f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(CivicTheme.Primary.copy(0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = CivicTheme.Primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gemini AI Risk Projection Model",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CivicTheme.Primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Simulating public utility failure likelihoods by combining historical structural age with live environmental parameters.",
                        fontSize = 11.sp,
                        color = CivicTheme.TextSecondary,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // Configuration Control Panel
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Configure Simulation Environment",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CivicTheme.TextPrimary
                )
                
                // Horizontal scrolling preset quick-select buttons
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "PRESET ENVIRONMENTAL SCENARIOS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = CivicTheme.TextSecondary,
                        letterSpacing = 0.5.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (label, prompt, color) ->
                            val isSelected = sourceText == prompt
                            Card(
                                modifier = Modifier
                                    .clickable {
                                        sourceText = prompt
                                        viewModel.predictionDataModelSource = prompt
                                        viewModel.refreshPredictions()
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) color.copy(0.12f) else CivicTheme.Background
                                ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) color else CivicTheme.SurfaceLight
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) color else CivicTheme.TextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = sourceText,
                    onValueChange = { 
                        sourceText = it
                        viewModel.predictionDataModelSource = it
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Custom Context Parameters", fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = CivicTheme.TextPrimary,
                        unfocusedTextColor = CivicTheme.TextPrimary,
                        focusedContainerColor = CivicTheme.Background,
                        unfocusedContainerColor = CivicTheme.Background,
                        focusedBorderColor = CivicTheme.Primary,
                        unfocusedBorderColor = CivicTheme.SurfaceLight
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                
                Button(
                    onClick = { viewModel.refreshPredictions() },
                    modifier = Modifier.fillMaxWidth().testTag("generate_predictions_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                    enabled = !viewModel.isPredictiveLoading,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (viewModel.isPredictiveLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gemini Correlating Indicators...", fontSize = 12.sp)
                    } else {
                        Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Predictive Risk Simulation", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Live Risk Map Panel
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI Risk Outage Heatmap Layer",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CivicTheme.TextPrimary
                    )
                    
                    // Small legend pills
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CivicTheme.SeverityRed.copy(0.1f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text("Critical Risk", color = CivicTheme.SeverityRed, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CivicTheme.SeverityOrange.copy(0.1f))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text("Moderate Risk", color = CivicTheme.SeverityOrange, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    CustomCivicMap(
                        issues = emptyList(),
                        predictions = viewModel.predictionsList,
                        onMarkerClick = {}
                    )
                }
            }
        }

        // Detailed Hotspots List
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Simulated Decay Hotspots (${viewModel.predictionsList.size})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CivicTheme.TextPrimary
            )
            
            if (viewModel.predictionsList.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = CivicTheme.TextSecondary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No predictions generated",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CivicTheme.TextPrimary
                        )
                        Text(
                            text = "Configure an environment scenario and tap Run above.",
                            fontSize = 11.sp,
                            color = CivicTheme.TextSecondary
                        )
                    }
                }
            } else {
                viewModel.predictionsList.forEach { pred ->
                    val isCritical = pred.riskScore >= 80
                    val badgeColor = if (isCritical) CivicTheme.SeverityRed else CivicTheme.SeverityOrange
                    val badgeBg = if (isCritical) CivicTheme.SeverityRed.copy(0.1f) else CivicTheme.SeverityOrange.copy(0.1f)
                    
                    // Categorize based on keywords in the reason
                    val categoryName = remember(pred.reason) {
                        when {
                            pred.reason.contains("water", ignoreCase = true) || pred.reason.contains("drain", ignoreCase = true) || pred.reason.contains("sewage", ignoreCase = true) -> "💧 WATER & SEWAGE"
                            pred.reason.contains("power", ignoreCase = true) || pred.reason.contains("grid", ignoreCase = true) || pred.reason.contains("transformer", ignoreCase = true) || pred.reason.contains("cable", ignoreCase = true) -> "⚡ ELECTRICAL & POWER"
                            pred.reason.contains("traffic", ignoreCase = true) || pred.reason.contains("road", ignoreCase = true) || pred.reason.contains("bus", ignoreCase = true) || pred.reason.contains("concrete", ignoreCase = true) -> "🛣️ ROADS & TRANSPORT"
                            else -> "🏗️ CIVIL INFRASTRUCTURE"
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Top Row: Score + Category Tag
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(badgeBg)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${pred.riskScore}% RISK",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                    }
                                    
                                    Text(
                                        text = categoryName,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CivicTheme.TextSecondary
                                    )
                                }
                                
                                Text(
                                    text = "📍 ${pred.latitude.toString().take(7)}, ${pred.longitude.toString().take(8)}",
                                    fontSize = 9.sp,
                                    color = CivicTheme.TextSecondary,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(10.dp))
                            
                            // Reason / Breakdown
                            Text(
                                text = pred.reason,
                                fontSize = 11.sp,
                                color = CivicTheme.TextPrimary,
                                lineHeight = 15.sp
                            )
                            
                            Spacer(modifier = Modifier.height(10.dp))
                            
                            // AI Suggestion badge
                            HorizontalDivider(color = CivicTheme.SurfaceLight, thickness = 0.5.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCritical) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isCritical) CivicTheme.SeverityRed else CivicTheme.AccentGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (isCritical) {
                                        "RECOMMENDED PREVENTATIVE WORK ORDER DISPATCH"
                                    } else {
                                        "RECOMMENDED PREVENTATIVE PATROL CHECK"
                                    },
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCritical) CivicTheme.SeverityRed else CivicTheme.AccentGreen,
                                    letterSpacing = 0.3.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- ADMIN TAB 3: MUNICIPAL ANALYTICS & EQUITY INDEX ---
@Composable
fun EquityGauge(score: Int, color: Color) {
    Box(
        modifier = Modifier
            .size(130.dp)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        val animatedScore by animateFloatAsState(
            targetValue = score.toFloat(),
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
            label = "score"
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h * 0.75f)
            val radius = w / 2f - 10.dp.toPx()
            
            // Background track
            drawArc(
                color = Color(0xFFE2E8F0),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            )
            
            // Colored fill
            drawArc(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFBA1A1A), // Red
                        Color(0xFFF97316), // Orange
                        Color(0xFFEAB308), // Yellow/Gold
                        Color(0xFF4CAF50)  // Green
                    )
                ),
                startAngle = 180f,
                sweepAngle = (animatedScore / 100f) * 180f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = 12.dp)
        ) {
            Text(
                text = "${score}",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CivicTheme.TextPrimary
            )
            Text(
                text = "INDEX SCORE",
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                color = CivicTheme.TextSecondary,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun AdminAnalyticsTab(issues: List<Issue>) {
    val scroll = rememberScrollState()
    val context = LocalContext.current
    var selectedDistrict by remember { mutableStateOf("City-Wide") }
    
    // Dynamically adjust statistics and metrics based on selected district
    val districtData = remember(selectedDistrict, issues) {
        when (selectedDistrict) {
            "SOMA & Mission" -> DistrictAnalytics(
                totalFiled = 24,
                resolved = 18,
                responseIndex = "4.9 Days",
                resolutionRate = "75.0%",
                disparityScore = "4.0 Days Gap",
                disparityColor = CivicTheme.SeverityOrange,
                equityHealthScore = 65,
                equityHealthText = "MODERATE GAP",
                equityHealthColor = CivicTheme.SeverityOrange,
                gapDays = "4.0 Days Difference",
                gapPercentage = "2.2x Delay Ratio",
                highIncomeDays = 3.2f,
                mediumIncomeDays = 4.5f,
                lowIncomeDays = 7.2f,
                potholesPct = 0.35f,
                electricalPct = 0.30f,
                waterPct = 0.15f,
                wastePct = 0.20f,
                aiRecommendation = "SOMA & Mission shows localized pavement and grid fatigue. Deploy 2 additional rapid-response pavement crews and re-route surplus lighting technicians to medium/low income sub-sectors."
            )
            "Pacific Heights" -> DistrictAnalytics(
                totalFiled = 12,
                resolved = 11,
                responseIndex = "1.8 Days",
                resolutionRate = "91.6%",
                disparityScore = "1.6 Days Gap",
                disparityColor = CivicTheme.AccentGreen,
                equityHealthScore = 92,
                equityHealthText = "EXCELLENT EQUITY",
                equityHealthColor = CivicTheme.AccentGreen,
                gapDays = "1.6 Days Difference",
                gapPercentage = "1.1x Delay Ratio",
                highIncomeDays = 1.4f,
                mediumIncomeDays = 2.1f,
                lowIncomeDays = 3.0f,
                potholesPct = 0.20f,
                electricalPct = 0.15f,
                waterPct = 0.40f,
                wastePct = 0.25f,
                aiRecommendation = "Pacific Heights district displays optimal municipal equity parameters. High response performance is maintained. Maintain baseline preventative neighborhood patrols."
            )
            "Tenderloin & Bayview" -> DistrictAnalytics(
                totalFiled = 36,
                resolved = 22,
                responseIndex = "6.8 Days",
                resolutionRate = "61.1%",
                disparityScore = "5.3 Days Gap",
                disparityColor = CivicTheme.SeverityRed,
                equityHealthScore = 35,
                equityHealthText = "SEVERE DISPARITY",
                equityHealthColor = CivicTheme.SeverityRed,
                gapDays = "5.3 Days Difference",
                gapPercentage = "4.2x Delay Ratio",
                highIncomeDays = 4.5f,
                mediumIncomeDays = 6.2f,
                lowIncomeDays = 9.8f,
                potholesPct = 0.50f,
                electricalPct = 0.10f,
                waterPct = 0.15f,
                wastePct = 0.25f,
                aiRecommendation = "Critical municipal service backlog detected. Reallocate 30% of standard roadway contractors to Tenderloin/Bayview quadrant immediately. Automate dispatch prioritization for public lighting hazards in safety-sensitive blocks."
            )
            else -> { // "City-Wide" (Overall)
                val total = if (issues.size > 20) issues.size else 54
                val res = if (issues.size > 20) issues.count { it.status == "resolved" } else 38
                val rate = ((res.toFloat() / total.toFloat()) * 100).toInt()
                DistrictAnalytics(
                    totalFiled = total,
                    resolved = res,
                    responseIndex = "4.2 Days",
                    resolutionRate = "$rate%",
                    disparityScore = "6.3 Days Gap",
                    disparityColor = CivicTheme.SeverityRed,
                    equityHealthScore = 45,
                    equityHealthText = "CRITICAL DISPARITY",
                    equityHealthColor = CivicTheme.SeverityRed,
                    gapDays = "6.3 Days Difference",
                    gapPercentage = "3.0x Delay Ratio",
                    highIncomeDays = 2.1f,
                    mediumIncomeDays = 4.8f,
                    lowIncomeDays = 8.4f,
                    potholesPct = 0.45f,
                    electricalPct = 0.25f,
                    waterPct = 0.20f,
                    wastePct = 0.10f,
                    aiRecommendation = "City-wide response times are skewed toward high-income sectors. Recommend reallocating 15% of public works dispatch queues to Low-Income zones to normalize the 6.3-day response disparity."
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .background(CivicTheme.Background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Redesigned Top Header
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CivicTheme.Primary.copy(0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Analytics, contentDescription = null, tint = CivicTheme.Primary, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Municipal Equity & Resolution Intelligence",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = CivicTheme.TextPrimary
                    )
                    Text(
                        text = "Unified telemetry on resolution dispatch disparity across neighborhood income tiers.",
                        fontSize = 11.sp,
                        color = CivicTheme.TextSecondary
                    )
                }
            }
        }

        // District Filter Tabs/Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "City-Wide" to Icons.Default.Public,
                "SOMA & Mission" to Icons.Default.LocationCity,
                "Pacific Heights" to Icons.Default.HomeWork,
                "Tenderloin & Bayview" to Icons.Default.Cabin
            ).forEach { (name, icon) ->
                val isSelected = selectedDistrict == name
                Card(
                    modifier = Modifier.clickable { selectedDistrict = name },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) CivicTheme.Primary else CivicTheme.Surface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isSelected) CivicTheme.Primary else CivicTheme.SurfaceLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else CivicTheme.TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = name,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else CivicTheme.TextPrimary
                        )
                    }
                }
            }
        }

        // Bento Grid KPI row (3 elegant metrics cards)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // StatsCard 1: Filed & Rate
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text("RESOLUTION RATE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextSecondary, letterSpacing = 0.5.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = districtData.resolutionRate, fontSize = 18.sp, fontWeight = FontWeight.Black, color = CivicTheme.Primary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "${districtData.resolved}/${districtData.totalFiled} Closed", fontSize = 9.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Medium)
                }
            }

            // StatsCard 2: Response Duration
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text("RESPONSE TIME", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextSecondary, letterSpacing = 0.5.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = districtData.responseIndex, fontSize = 18.sp, fontWeight = FontWeight.Black, color = CivicTheme.AccentGreen)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "Target: 3.0 Days", fontSize = 9.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Medium)
                }
            }

            // StatsCard 3: Disparity index
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text("DISPARITY GAP", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = CivicTheme.TextSecondary, letterSpacing = 0.5.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = districtData.disparityScore, fontSize = 18.sp, fontWeight = FontWeight.Black, color = districtData.disparityColor)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "Income Disparity", fontSize = 9.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Medium)
                }
            }
        }

        // --- CORE EQUITY GAP AND GAUGE MASTER WORK ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, districtData.equityHealthColor.copy(0.3f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Title and subtitle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Scale, contentDescription = null, tint = districtData.equityHealthColor, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Demographic Equity Analysis",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = CivicTheme.TextPrimary
                        )
                    }
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(districtData.equityHealthColor.copy(0.12f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = districtData.equityHealthText,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = districtData.equityHealthColor,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Content: Beautiful mobile-first vertical stack, preventing cramped horizontal layouts
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Center the circular Arc Gauge in a dedicated dashboard bubble
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CivicTheme.Background.copy(0.4f))
                            .border(1.dp, CivicTheme.SurfaceLight.copy(0.5f), RoundedCornerShape(16.dp))
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EquityGauge(score = districtData.equityHealthScore, color = districtData.equityHealthColor)
                            
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(districtData.equityHealthColor)
                                )
                                Text(
                                    text = "CLASSIFICATION: ${districtData.equityHealthText}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = districtData.equityHealthColor,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                    
                    // Income Tiers list with generous horizontal space for full-width linear progress bars
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CivicTheme.Background.copy(0.2f)),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CivicTheme.SurfaceLight.copy(0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "AVERAGE RESPONSE TIMES BY DEMOGRAPHIC TIER",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = CivicTheme.TextSecondary,
                                letterSpacing = 0.5.sp
                            )
                            
                            EquityRow(
                                incomeLevel = "High Income ($120k+)",
                                responseDays = districtData.highIncomeDays,
                                color = CivicTheme.AccentGreen,
                                icon = Icons.Default.TrendingUp
                            )
                            
                            EquityRow(
                                incomeLevel = "Medium Income ($60k-$120k)",
                                responseDays = districtData.mediumIncomeDays,
                                color = CivicTheme.Gold,
                                icon = Icons.Default.TrendingFlat
                            )
                            
                            EquityRow(
                                incomeLevel = "Low Income (<$60k)",
                                responseDays = districtData.lowIncomeDays,
                                color = CivicTheme.SeverityRed,
                                icon = Icons.Default.TrendingDown
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = CivicTheme.SurfaceLight, thickness = 0.8.dp)
                Spacer(modifier = Modifier.height(10.dp))
                
                // Dynamic Equity Gap Highlight Block
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(districtData.equityHealthColor.copy(0.06f))
                        .border(1.dp, districtData.equityHealthColor.copy(0.15f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = districtData.equityHealthColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "EQUITY DISPARITY TELEMETRY DETECTED",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = districtData.equityHealthColor,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Low-income neighborhoods suffer a delay of ${districtData.gapDays} compared to high-income counterparts. This represents an active ${districtData.gapPercentage}.",
                            fontSize = 11.sp,
                            color = CivicTheme.TextPrimary,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }

        // --- INTERACTIVE GEMINI AI DISPATCH POLICY CARD ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CivicTheme.Primary.copy(0.04f)),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CivicTheme.Primary.copy(0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(CivicTheme.Primary.copy(0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Psychology, contentDescription = null, tint = CivicTheme.Primary, modifier = Modifier.size(14.dp))
                    }
                    Text(
                        text = "Gemini AI Equity Dispatch Policy",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CivicTheme.Primary
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = districtData.aiRecommendation,
                    fontSize = 11.sp,
                    color = CivicTheme.TextPrimary,
                    lineHeight = 15.sp
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Button(
                    onClick = {
                        Toast.makeText(
                            context,
                            "Dynamic policy authorized! Reallocating resources to equalise $selectedDistrict response index.",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CivicTheme.Primary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Authorize Dynamic Dispatch Re-allocation", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Category distribution diagram (Bento Card)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Local Issue Category Proportions",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = CivicTheme.TextPrimary
                )
                
                CategoryBar("Potholes / Roadways", districtData.potholesPct, CivicTheme.Primary, Icons.Default.AddRoad)
                CategoryBar("Electrical Grid Outage", districtData.electricalPct, CivicTheme.Gold, Icons.Default.Lightbulb)
                CategoryBar("Water & Sanitation", districtData.waterPct, CivicTheme.AccentTeal, Icons.Default.WaterDrop)
                CategoryBar("Waste / Illegal Dump", districtData.wastePct, CivicTheme.SeverityOrange, Icons.Default.DeleteSweep)
            }
        }
    }
}

data class DistrictAnalytics(
    val totalFiled: Int,
    val resolved: Int,
    val responseIndex: String,
    val resolutionRate: String,
    val disparityScore: String,
    val disparityColor: Color,
    val equityHealthScore: Int,
    val equityHealthText: String,
    val equityHealthColor: Color,
    val gapDays: String,
    val gapPercentage: String,
    val highIncomeDays: Float,
    val mediumIncomeDays: Float,
    val lowIncomeDays: Float,
    val potholesPct: Float,
    val electricalPct: Float,
    val waterPct: Float,
    val wastePct: Float,
    val aiRecommendation: String
)

@Composable
fun CategoryBar(label: String, pct: Float, color: Color, icon: ImageVector) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
                Text(label, fontSize = 11.sp, color = CivicTheme.TextPrimary, fontWeight = FontWeight.Medium)
            }
            Text("${(pct * 100).toInt()}%", fontSize = 11.sp, color = CivicTheme.TextSecondary, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = pct,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = color,
            trackColor = CivicTheme.SurfaceLight
        )
    }
}

@Composable
fun EquityRow(incomeLevel: String, responseDays: Float, color: Color, icon: ImageVector) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
                Text(incomeLevel, fontSize = 11.sp, color = CivicTheme.TextPrimary, fontWeight = FontWeight.Medium)
            }
            Text("$responseDays Days avg", fontSize = 11.sp, color = color, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = (responseDays / 10f).coerceIn(0f, 1f), // Max 10 days scale
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = color,
            trackColor = CivicTheme.SurfaceLight
        )
    }
}


// --- INTERACTIVE CUSTOM DRAWN MAP CANVAS COMPONENT ---
@Composable
fun CustomCivicMap(
    issues: List<Issue>,
    predictions: List<PredictionResult>,
    onMarkerClick: (Issue) -> Unit
) {
    val context = LocalContext.current
    
    // Remember WebView instance to avoid recreating it on every recomposition
    val webView = remember {
        WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            }
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    updateMapMarkers(view as WebView, issues, predictions)
                }
            }
        }
    }

    // Add JavaScript interface
    DisposableEffect(webView, issues) {
        val jsInterface = object {
            @JavascriptInterface
            fun onMarkerClick(issueId: String) {
                val matchedIssue = issues.find { it.id == issueId }
                if (matchedIssue != null) {
                    webView.post {
                        onMarkerClick(matchedIssue)
                    }
                }
            }
        }
        webView.addJavascriptInterface(jsInterface, "AndroidMap")
        onDispose {
            webView.removeJavascriptInterface("AndroidMap")
        }
    }

    // Update map markers when issues or predictions list changes
    LaunchedEffect(issues, predictions) {
        updateMapMarkers(webView, issues, predictions)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(CivicTheme.Background)
            .border(1.dp, CivicTheme.SurfaceLight, RoundedCornerShape(24.dp))
    ) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )
        
        // Map HUD indicator overlaid on top!
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(0.6f))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(CivicTheme.Primary))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Live Map Connected (OSM)", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
            if (predictions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(CivicTheme.SeverityRed))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("AI Risk Outages Heatmap Layer ON", fontSize = 9.sp, color = CivicTheme.SeverityRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun updateMapMarkers(webView: WebView?, issues: List<Issue>, predictions: List<PredictionResult>) {
    webView ?: return
    
    if (webView.url == null) {
        val mapHtml = """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
                <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
                <style>
                    body, html, #map { margin: 0; padding: 0; height: 100%; width: 100%; background: #0b0f19; }
                    .leaflet-control-attribution { display: none; }
                    .custom-pin {
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        border-radius: 50%;
                        border: 2px solid white;
                        color: white;
                        box-shadow: 0 0 6px rgba(0,0,0,0.5);
                    }
                </style>
            </head>
            <body>
                <div id="map"></div>
                <script>
                    var map = L.map('map', { zoomControl: false }).setView([37.7749, -122.4194], 14);
                    
                    L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
                        maxZoom: 20
                    }).addTo(map);

                    function onMarkerClicked(issueId) {
                        if (window.AndroidMap) {
                            window.AndroidMap.onMarkerClick(issueId);
                        }
                    }

                    var markers = [];
                    var circles = [];

                    function clearMarkersAndCircles() {
                        markers.forEach(function(m) { map.removeLayer(m); });
                        circles.forEach(function(c) { map.removeLayer(c); });
                        markers = [];
                        circles = [];
                    }

                    function addIssueMarker(id, lat, lng, status, category) {
                        var color = '#f97316';
                        if (status === 'resolved') {
                            color = '#15803d';
                        } else if (status === 'in_progress') {
                            color = '#3b82f6';
                        } else if (status === 'verified') {
                            color = '#eab308';
                        }

                        var iconChar = '⚠️';
                        if (category === 'Potholes') iconChar = '🛣️';
                        else if (category === 'Electrical') iconChar = '💡';
                        else if (category === 'Water & Sewage') iconChar = '💧';
                        else if (category === 'Waste Management') iconChar = '🗑️';

                        var iconHtml = '<div class="custom-pin" style="background-color: ' + color + '; width: 28px; height: 28px; font-size: 14px;">' + iconChar + '</div>';

                        var customIcon = L.divIcon({
                            html: iconHtml,
                            className: '',
                            iconSize: [28, 28],
                            iconAnchor: [14, 14]
                        });

                        var marker = L.marker([lat, lng], { icon: customIcon }).addTo(map);
                        marker.on('click', function() {
                            onMarkerClicked(id);
                        });
                        markers.push(marker);
                    }

                    function addUserBeacon(lat, lng) {
                        var beaconHtml = '<div style="position: relative; width: 24px; height: 24px;">' +
                            '<div style="position: absolute; width: 24px; height: 24px; border-radius: 50%; background: rgba(59, 130, 246, 0.4); animation: pulse 2s infinite;"></div>' +
                            '<div style="position: absolute; width: 8px; height: 8px; border-radius: 50%; background: #ffffff; top: 8px; left: 8px; box-shadow: 0 0 4px rgba(0,0,0,0.5);"></div>' +
                            '<div style="position: absolute; width: 6px; height: 6px; border-radius: 50%; background: #3b82f6; top: 9px; left: 9px;"></div>' +
                            '</div>';
                            
                        var css = document.createElement("style");
                        css.type = "text/css";
                        css.innerHTML = "@keyframes pulse { 0% { transform: scale(0.5); opacity: 1; } 100% { transform: scale(2.5); opacity: 0; } }";
                        document.body.appendChild(css);

                        var userIcon = L.divIcon({
                            html: beaconHtml,
                            className: '',
                            iconSize: [24, 24],
                            iconAnchor: [12, 12]
                        });
                        var marker = L.marker([lat, lng], { icon: userIcon }).addTo(map);
                        markers.push(marker);
                    }

                    function addPredictionZone(lat, lng, radius, score) {
                        var color = '#ef4444';
                        var circle = L.circle([lat, lng], {
                            color: color,
                            fillColor: color,
                            fillOpacity: 0.15,
                            radius: radius
                        }).addTo(map);
                        circles.push(circle);
                    }
                </script>
            </body>
            </html>
        """.trimIndent()
        
        webView.loadDataWithBaseURL("https://openstreetmap.org", mapHtml, "text/html", "UTF-8", null)
    } else {
        val jsCode = StringBuilder()
        jsCode.append("clearMarkersAndCircles();")
        jsCode.append("addUserBeacon(37.7749, -122.4194);")
        
        for (issue in issues) {
            jsCode.append("addIssueMarker('${issue.id}', ${issue.latitude}, ${issue.longitude}, '${issue.status}', '${issue.category}');")
        }
        
        for (pred in predictions) {
            jsCode.append("addPredictionZone(${pred.latitude}, ${pred.longitude}, ${pred.riskScore * 100.0}, ${pred.riskScore});")
        }
        
        webView.evaluateJavascript(jsCode.toString(), null)
    }
}

@Composable
fun CivicAppLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(80.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF00182E),
                        Color(0xFF002D54),
                        Color(0xFF0061A4)
                    )
                )
            )
            .border(1.5.dp, Color.White.copy(0.15f), RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val w = size.width
            val h = size.height
            
            // 1. Draw radar/intelligence circular lines (soft background telemetry lines)
            drawCircle(
                color = Color.White.copy(0.08f),
                radius = w * 0.45f,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(0.05f),
                radius = w * 0.3f,
                style = Stroke(width = 1.dp.toPx())
            )
            
            // 2. Background skyline (soft buildings in the back)
            // Left skyscraper
            drawRect(
                color = Color.White.copy(0.15f),
                topLeft = Offset(w * 0.28f, h * 0.42f),
                size = Size(w * 0.12f, h * 0.33f)
            )
            // Right skyscraper
            drawRect(
                color = Color.White.copy(0.15f),
                topLeft = Offset(w * 0.60f, h * 0.38f),
                size = Size(w * 0.12f, h * 0.37f)
            )
            
            // 3. Central Justice/Stability Pillar
            drawRect(
                color = Color.White,
                topLeft = Offset(w * 0.46f, h * 0.32f),
                size = Size(w * 0.08f, h * 0.43f)
            )
            // Pedestal base
            drawRect(
                color = Color.White.copy(0.85f),
                topLeft = Offset(w * 0.38f, h * 0.75f),
                size = Size(w * 0.24f, h * 0.035f)
            )
            drawRect(
                color = Color.White.copy(0.7f),
                topLeft = Offset(w * 0.32f, h * 0.785f),
                size = Size(w * 0.36f, h * 0.035f)
            )
            
            // 4. Horizontal Balance Beam
            val beamPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.22f, h * 0.43f)
                quadraticTo(w * 0.5f, h * 0.36f, w * 0.78f, h * 0.43f)
            }
            drawPath(
                path = beamPath,
                color = Color.White,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            
            // 5. Scale pans suspended on strings
            // Left Strings & Pan
            drawLine(
                color = Color.White.copy(0.6f),
                start = Offset(w * 0.22f, h * 0.43f),
                end = Offset(w * 0.16f, h * 0.58f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(0.6f),
                start = Offset(w * 0.22f, h * 0.43f),
                end = Offset(w * 0.28f, h * 0.58f),
                strokeWidth = 1.dp.toPx()
            )
            // Left Pan (Gold/Accent)
            val leftPanPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.14f, h * 0.58f)
                quadraticTo(w * 0.22f, h * 0.64f, w * 0.30f, h * 0.58f)
                close()
            }
            drawPath(
                path = leftPanPath,
                color = Color(0xFFF59E0B) // soft gold
            )
            
            // Right Strings & Pan
            drawLine(
                color = Color.White.copy(0.6f),
                start = Offset(w * 0.78f, h * 0.43f),
                end = Offset(w * 0.72f, h * 0.58f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color.White.copy(0.6f),
                start = Offset(w * 0.78f, h * 0.43f),
                end = Offset(w * 0.84f, h * 0.58f),
                strokeWidth = 1.dp.toPx()
            )
            // Right Pan (Gold/Accent)
            val rightPanPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.70f, h * 0.58f)
                quadraticTo(w * 0.78f, h * 0.64f, w * 0.86f, h * 0.58f)
                close()
            }
            drawPath(
                path = rightPanPath,
                color = Color(0xFFF59E0B) // soft gold
            )
            
            // 6. Central AI Node / Diamond Crown Star
            val starPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.5f, h * 0.17f)
                lineTo(w * 0.54f, h * 0.23f)
                lineTo(w * 0.5f, h * 0.29f)
                lineTo(w * 0.46f, h * 0.23f)
                close()
            }
            drawPath(
                path = starPath,
                color = Color(0xFFF59E0B)
            )
            
            // Core central node point
            drawCircle(
                color = Color.White,
                radius = 1.5.dp.toPx(),
                center = Offset(w * 0.5f, h * 0.23f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(viewModel: CivicViewModel) {
    var isSignUp by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("citizen") } // "citizen", "admin", "worker"
    
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    
    // Worker specific
    var selectedDepartment by remember { mutableStateOf("Roads & Transport") }
    val departments = listOf(
        "Roads & Transport",
        "Water & Sanitation",
        "Electrical Grid",
        "Sanitation & Waste"
    )
    var showDeptDropdown by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CivicTheme.Background)
            .drawBehind {
                // Background artistic gradient representing community and lens theme
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CivicTheme.Primary.copy(0.15f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.25f),
                        radius = size.width * 0.85f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CivicTheme.Gold.copy(0.12f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.75f),
                        radius = size.width * 0.75f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // App Logo and Header Icon
            CivicAppLogo()
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "CivicLens AI",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = CivicTheme.HighlightNavy,
                letterSpacing = (-1).sp
            )
            
            Text(
                text = "Autonomous Municipal Triage & Work Dispatch",
                fontSize = 11.sp,
                color = CivicTheme.TextSecondary,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(20.dp))

            // Role selection tab bar at top
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CivicTheme.Surface)
                    .border(1.dp, CivicTheme.SurfaceLight, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "citizen" to "Citizen",
                    "admin" to "Admin",
                    "worker" to "Worker"
                ).forEach { (roleKey, roleLabel) ->
                    val isSelected = selectedRole == roleKey
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) {
                                    when (roleKey) {
                                        "admin" -> CivicTheme.Gold
                                        "worker" -> CivicTheme.Primary
                                        else -> CivicTheme.Primary
                                    }
                                } else Color.Transparent
                            )
                            .clickable { selectedRole = roleKey }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = roleLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else CivicTheme.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            // Login/Signup Main Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_card"),
                colors = CardDefaults.cardColors(containerColor = CivicTheme.Surface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, CivicTheme.SurfaceLight)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Custom tab-style toggle for Login vs Signup
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CivicTheme.Background)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (!isSignUp) CivicTheme.HighlightNavy else Color.Transparent)
                                .clickable { isSignUp = false }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sign In",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!isSignUp) Color.White else CivicTheme.TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSignUp) CivicTheme.HighlightNavy else Color.Transparent)
                                .clickable { isSignUp = true }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sign Up",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSignUp) Color.White else CivicTheme.TextSecondary
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // Error Notice Banner
                    viewModel.authError?.let { err ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CivicTheme.SeverityRedBg)
                                .border(1.dp, CivicTheme.SeverityRedBorder, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                tint = CivicTheme.SeverityRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = err,
                                fontSize = 11.sp,
                                color = CivicTheme.SeverityRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    
                    // Name Field (Only on Sign Up)
                    AnimatedVisibility(
                        visible = isSignUp,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_name_input"),
                                label = { Text("Full Name", fontSize = 11.sp) },
                                placeholder = { Text("e.g. Dave Kowalski") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = CivicTheme.TextSecondary, modifier = Modifier.size(18.dp)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CivicTheme.Primary,
                                    unfocusedBorderColor = CivicTheme.SurfaceLight,
                                    focusedContainerColor = CivicTheme.Background,
                                    unfocusedContainerColor = CivicTheme.Background,
                                    focusedLabelColor = CivicTheme.Primary,
                                    focusedTextColor = CivicTheme.TextPrimary,
                                    unfocusedTextColor = CivicTheme.TextPrimary
                                )
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                    
                    // Email Field
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input"),
                        label = { Text("Email Address", fontSize = 11.sp) },
                        placeholder = { Text(if (selectedRole == "worker") "worker@civic.org" else "name@example.com") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = CivicTheme.TextSecondary, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CivicTheme.Primary,
                            unfocusedBorderColor = CivicTheme.SurfaceLight,
                            focusedContainerColor = CivicTheme.Background,
                            unfocusedContainerColor = CivicTheme.Background,
                            focusedLabelColor = CivicTheme.Primary,
                            focusedTextColor = CivicTheme.TextPrimary,
                            unfocusedTextColor = CivicTheme.TextPrimary
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Password Field
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input"),
                        label = { Text("Password", fontSize = 11.sp) },
                        placeholder = { Text("••••••••") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = CivicTheme.TextSecondary, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            val icon = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(icon, contentDescription = "Toggle password visibility", modifier = Modifier.size(18.dp))
                            }
                        },
                        visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CivicTheme.Primary,
                            unfocusedBorderColor = CivicTheme.SurfaceLight,
                            focusedContainerColor = CivicTheme.Background,
                            unfocusedContainerColor = CivicTheme.Background,
                            focusedLabelColor = CivicTheme.Primary,
                            focusedTextColor = CivicTheme.TextPrimary,
                            unfocusedTextColor = CivicTheme.TextPrimary
                        )
                    )
                    
                    // Department Field (Only on Sign Up for Workers)
                    AnimatedVisibility(
                        visible = isSignUp && selectedRole == "worker",
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ExposedDropdownMenuBox(
                                expanded = showDeptDropdown,
                                onExpandedChange = { showDeptDropdown = !showDeptDropdown }
                            ) {
                                OutlinedTextField(
                                    value = selectedDepartment,
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                        .testTag("auth_dept_picker"),
                                    label = { Text("Municipal Department", fontSize = 11.sp) },
                                    leadingIcon = { Icon(Icons.Default.Engineering, contentDescription = null, tint = CivicTheme.TextSecondary, modifier = Modifier.size(18.dp)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showDeptDropdown) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CivicTheme.Primary,
                                        unfocusedBorderColor = CivicTheme.SurfaceLight,
                                        focusedContainerColor = CivicTheme.Background,
                                        unfocusedContainerColor = CivicTheme.Background,
                                        focusedTextColor = CivicTheme.TextPrimary,
                                        unfocusedTextColor = CivicTheme.TextPrimary
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = showDeptDropdown,
                                    onDismissRequest = { showDeptDropdown = false }
                                ) {
                                    departments.forEach { dept ->
                                        DropdownMenuItem(
                                            text = { Text(dept, fontSize = 13.sp) },
                                            onClick = {
                                                selectedDepartment = dept
                                                showDeptDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // Primary Action Button
                    Button(
                        onClick = {
                            if (isSignUp) {
                                viewModel.signupUser(
                                    name = name,
                                    email = email,
                                    word = password,
                                    role = selectedRole,
                                    department = if (selectedRole == "worker") selectedDepartment else null
                                )
                            } else {
                                viewModel.loginUser(email, password)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auth_primary_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (selectedRole) {
                                "admin" -> CivicTheme.Gold
                                else -> CivicTheme.Primary
                            }
                        )
                    ) {
                        Text(
                            text = if (isSignUp) "Create $selectedRole Account" else "Sign In as $selectedRole",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    HorizontalDivider(color = CivicTheme.SurfaceLight, thickness = 1.dp)
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    Text(
                        text = "DEMO QUICK ACCESS PORTALS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = CivicTheme.TextSecondary,
                        letterSpacing = 1.sp
                    )
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Citizen Demo Login
                        OutlinedButton(
                            onClick = {
                                email = "priya@civic.org"
                                password = "password123"
                                selectedRole = "citizen"
                                viewModel.loginUser(email, password)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("demo_citizen_login"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CivicTheme.Primary.copy(0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CivicTheme.Primary),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Citizen", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        // Admin Demo Login
                        OutlinedButton(
                            onClick = {
                                email = "admin@civic.org"
                                password = "admin123"
                                selectedRole = "admin"
                                viewModel.loginUser(email, password)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("demo_admin_login"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CivicTheme.Gold.copy(0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CivicTheme.Gold),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Admin", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        // Worker Demo Login
                        OutlinedButton(
                            onClick = {
                                email = "dave@civic.org"
                                password = "worker123"
                                selectedRole = "worker"
                                viewModel.loginUser(email, password)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("demo_worker_login"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CivicTheme.Primary.copy(0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CivicTheme.Primary),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Worker", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
