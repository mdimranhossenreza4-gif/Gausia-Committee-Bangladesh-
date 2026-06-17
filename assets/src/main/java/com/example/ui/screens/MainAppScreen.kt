package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.database.Campaign
import com.example.data.database.FinancialTransaction
import com.example.data.database.Member
import com.example.data.database.Notice
import com.example.viewmodel.EkotaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: EkotaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(0) }

    val deepLinkData by viewModel.deepLinkData.collectAsStateWithLifecycle()
    LaunchedEffect(deepLinkData) {
        if (deepLinkData != null) {
            currentTab = 1 // Switch to Members tab (index 1)
        }
    }

    // Dialog state controllers
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showAddNoticeDialog by remember { mutableStateOf(false) }
    var showAddCampaignDialog by remember { mutableStateOf(false) }
    var showAddTransactionDialog by remember { mutableStateOf(false) }
    var showSharingGuideDialog by remember { mutableStateOf(false) }

    // --- Admin security state management ---
    val adminPrefs = remember { context.getSharedPreferences("GauchiaAdminPrefs", android.content.Context.MODE_PRIVATE) }
    var adminPin by remember { mutableStateOf(adminPrefs.getString("admin_pin", "2026") ?: "2026") } // Default PIN: 2026
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInputField by remember { mutableStateOf("") }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var newPinInputField by remember { mutableStateOf("") }
    var pendingAdminAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val runWithAdmin: (() -> Unit) -> Unit = { action ->
        if (isAdminUnlocked) {
            action()
        } else {
            pendingAdminAction = action
            pinInputField = ""
            showPinDialog = true
        }
    }

    val shareBackup = {
        val backupText = viewModel.generateBackupFileContent()
        try {
            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_SUBJECT, "গাউছিয়া কমিটি কোলাগাঁও ২নং (খ) শাঁখা - ডাটা ব্যাকআপ")
                putExtra(android.content.Intent.EXTRA_TEXT, backupText)
            }
            context.startActivity(android.content.Intent.createChooser(shareIntent, "ডাটাবেজ ব্যাকআপ ও রিপোর্ট ডাউনলোড করুন"))
            Toast.makeText(context, "ডাটাবেজ ব্যাকআপ ও ডাউনলোডেড রিপোর্ট প্রস্তুত!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "ডাউনলোডে ত্রুটি: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_gumbad),
                            contentDescription = "গুমবুজ লোগো",
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "গাউছিয়া কমিটি বাংলাদেশ",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "কোলাগাঁও ২নং (খ) শাঁখা",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    // --- 1. Backup Share Download Button ---
                    IconButton(
                        onClick = { shareBackup() }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share, 
                            contentDescription = "ডাউনলোড ও ব্যাকআপ",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // --- 2. Change PIN Setting Button (only visible when unlocked) ---
                    if (isAdminUnlocked) {
                        IconButton(
                            onClick = { 
                                newPinInputField = ""
                                showChangePinDialog = true 
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings, 
                                contentDescription = "পিন কোড পরিবর্তন করুন",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    // --- 3. Lock/Unlock status button ---
                    IconButton(
                        onClick = {
                            if (isAdminUnlocked) {
                                viewModel.setAdminUnlocked(false)
                                Toast.makeText(context, "এডমিন মোড সফলভাবে লক করা হয়েছে!", Toast.LENGTH_SHORT).show()
                            } else {
                                runWithAdmin {
                                    Toast.makeText(context, "এডমিন মোড সক্রিয় হয়েছে!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isAdminUnlocked) Icons.Default.Check else Icons.Default.Lock,
                            contentDescription = "এডমিন লক কন্ট্রোল",
                            tint = if (isAdminUnlocked) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "ড্যাশবোর্ড") },
                    label = { Text("মূল পাতা", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    alwaysShowLabel = true,
                    modifier = Modifier.testTag("nav_dashboard")
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.Person, contentDescription = "সদস্য") },
                    label = { Text("সদস্যবৃন্দ", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    alwaysShowLabel = true,
                    modifier = Modifier.testTag("nav_members")
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.Favorite, contentDescription = "কর্মসূচি") },
                    label = { Text("কর্মসূচি", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    alwaysShowLabel = true,
                    modifier = Modifier.testTag("nav_campaigns")
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Default.List, contentDescription = "হিসাব-নিকাশ") },
                    label = { Text("হিসাব", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    alwaysShowLabel = true,
                    modifier = Modifier.testTag("nav_ledger")
                )
                NavigationBarItem(
                    selected = currentTab == 4,
                    onClick = { currentTab = 4 },
                    icon = { Icon(Icons.Default.Create, contentDescription = "এআই রাইটার") },
                    label = { Text("এআই লেখক", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    alwaysShowLabel = true,
                    modifier = Modifier.testTag("nav_gemini")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                0 -> DashboardTab(
                    viewModel = viewModel,
                    onAddNoticeClick = { runWithAdmin { showAddNoticeDialog = true } },
                    onDeleteNotice = { notice -> runWithAdmin { viewModel.deleteNotice(notice) } },
                    onShowGuideClick = { showSharingGuideDialog = true }
                )
                1 -> MembersTab(
                    viewModel = viewModel,
                    onAddMemberClick = { runWithAdmin { showAddMemberDialog = true } },
                    onDeleteMember = { member -> runWithAdmin { viewModel.deleteMember(member) } }
                )
                2 -> CampaignsTab(
                    viewModel = viewModel,
                    onAddCampaignClick = { runWithAdmin { showAddCampaignDialog = true } },
                    onDeleteCampaign = { campaign -> runWithAdmin { viewModel.deleteCampaign(campaign) } }
                )
                3 -> LedgerTab(
                    viewModel = viewModel,
                    onAddTransactionClick = { runWithAdmin { showAddTransactionDialog = true } },
                    onDeleteTransaction = { trx -> runWithAdmin { viewModel.deleteTransaction(trx) } }
                )
                4 -> GeminiWriterTab(
                    viewModel = viewModel
                )
            }
        }
    }

    // --- Dialogs ---
    if (showAddMemberDialog) {
        AddMemberDialog(
            onDismiss = { showAddMemberDialog = false },
            onConfirm = { name, role, bloodGroup, phone, date, address ->
                viewModel.addMember(name, role, bloodGroup, phone, date, address)
                showAddMemberDialog = false
                Toast.makeText(context, "নতুন সদস্য সফলভাবে যুক্ত হয়েছে!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showAddNoticeDialog) {
        AddNoticeDialog(
            onDismiss = { showAddNoticeDialog = false },
            onConfirm = { title, content, isHighPriority, creator ->
                viewModel.addNotice(title, content, isHighPriority, creator)
                showAddNoticeDialog = false
                Toast.makeText(context, "নতুন নোটিশ প্রকাশিত হয়েছে!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showAddCampaignDialog) {
        AddCampaignDialog(
            onDismiss = { showAddCampaignDialog = false },
            onConfirm = { name, desc, location, date, maxVol, targetFund ->
                viewModel.addCampaign(name, desc, location, date, maxVol, targetFund)
                showAddCampaignDialog = false
                Toast.makeText(context, "নতুন কর্মসূচি সফলভাবে তৈরি হয়েছে!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showAddTransactionDialog) {
        val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
        AddTransactionDialog(
            campaigns = campaigns,
            onDismiss = { showAddTransactionDialog = false },
            onConfirm = { type, amount, name, desc, date ->
                viewModel.addTransaction(type, amount, name, desc, date)
                showAddTransactionDialog = false
                Toast.makeText(context, "লেনদেন সফলভাবে লিপিবদ্ধ হয়েছে!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { 
                showPinDialog = false
                pendingAdminAction = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock, 
                        contentDescription = null, 
                        tint = MaterialTheme.colorScheme.error, 
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("এডমিন মোড আনলক করুন", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("সংগঠনের তথ্য পরিবর্তন, সংযোজন বা বিয়োজনের জন্য এডমিন পিন কোড প্রবেশ করুন।", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = pinInputField,
                        onValueChange = { pinInputField = it },
                        placeholder = { Text("পিন কোড লিখুন (যেমন: ২০২৬)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInputField == adminPin) {
                            viewModel.setAdminUnlocked(true)
                            showPinDialog = false
                            Toast.makeText(context, "এডমিন মোড সফলভাবে সক্রিয় হয়েছে!", Toast.LENGTH_SHORT).show()
                            pendingAdminAction?.invoke()
                            pendingAdminAction = null
                        } else {
                            Toast.makeText(context, "ভুল পিন কোড! পুনরায় সঠিক কোড দিন।", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("নিশ্চিত করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPinDialog = false
                        pendingAdminAction = null
                    }
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (showChangePinDialog) {
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Settings, 
                        contentDescription = null, 
                        tint = MaterialTheme.colorScheme.secondary, 
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("পিন কোড পরিবর্তন করুন", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("আপনার সংগঠনের নিরাপত্তার জন্য একটি নতুন সংখ্যা সংবলিত পিন কোড নির্ধারণ করুন।", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = newPinInputField,
                        onValueChange = { newPinInputField = it },
                        placeholder = { Text("নতুন পিন কোড টাইপ করুন") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPinInputField.trim().isNotEmpty()) {
                            val cleanPin = newPinInputField.trim()
                            adminPrefs.edit().putString("admin_pin", cleanPin).apply()
                            adminPin = cleanPin
                            showChangePinDialog = false
                            Toast.makeText(context, "এডমিন পিন কোড সফলভাবে পরিবর্তিত হয়েছে!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "পিন কোড খালি রাখা যাবেনা!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("পরিবর্তন করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showChangePinDialog = false }
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (showSharingGuideDialog) {
        SharingGuideDialog(
            onDismiss = { showSharingGuideDialog = false }
        )
    }
}

// ==========================================
// TAB 1: DASHBOARD
// ==========================================
@Composable
fun DashboardTab(
    viewModel: EkotaViewModel,
    onAddNoticeClick: () -> Unit,
    onDeleteNotice: (Notice) -> Unit,
    onShowGuideClick: () -> Unit
) {
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val netBalance by viewModel.netBalance.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        // Welcome Card with dynamic stats
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "স্বাগতম!",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "গাউছিয়া কমিটি বাংলাদেশ",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "কোলাগাঁও ২নং (খ) শাঁখা",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Image(
                            painter = painterResource(id = R.drawable.ic_gumbad),
                            contentDescription = "গুমবুজ লোগো",
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // Dashboard stats grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DashboardStatItem(
                            count = "${members.size} জন",
                            label = "মোট সদস্য",
                            icon = Icons.Default.Person,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        )
                        DashboardStatItem(
                            count = "৳${netBalance.toInt()}",
                            label = "বর্তমান তহবিল",
                            icon = Icons.Default.List,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        )
                        DashboardStatItem(
                            count = "${campaigns.size} টি",
                            label = "মোট কর্মসূচি",
                            icon = Icons.Default.Favorite,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Download & Sharing Guide Button
                    Button(
                        onClick = onShowGuideClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_sharing_guide"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            contentColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share, 
                                contentDescription = "ডাউনলোড ও শেয়ার গাইড", 
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "📥 সদস্যদের মাঝে অ্যাপ পৌঁছানো ও ডাউনলোড গাইড", 
                                fontSize = 11.sp, 
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Section header for Notice Board
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "নোটিশ বোর্ড",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = onAddNoticeClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Notice", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নোটিশ দিন", fontSize = 13.sp)
                }
            }
        }

        // Notices List
        if (notices.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "No notice",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "কোনো নোটিশ পাওয়া যায়নি",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(notices) { notice ->
                NoticeItemCard(notice = notice, onDelete = { onDeleteNotice(notice) })
            }
        }
    }
}

@Composable
fun DashboardStatItem(
    count: String,
    label: String,
    imageVector: androidx.compose.ui.graphics.vector.ImageVector? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    borderColor: Color
) {
    Box(
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = count,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun NoticeItemCard(
    notice: Notice,
    onDelete: () -> Unit
) {
    val cardBg = if (notice.isHighPriority) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    }

    val contentColor = if (notice.isHighPriority) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (notice.isHighPriority) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "High Priority",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "জরুরী ঘোষণা",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Standard Note",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "বিজ্ঞপ্তি",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = contentColor.copy(alpha = 0.5f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = notice.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = notice.content,
                fontSize = 14.sp,
                color = contentColor.copy(alpha = 0.9f),
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = contentColor.copy(alpha = 0.15f))
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "প্রেরক: ${notice.creatorName}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = contentColor.copy(alpha = 0.6f)
                )
                Text(
                    text = "সংগঠন দপ্তর",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = contentColor.copy(alpha = 0.6f)
                )
            }
        }
    }
}

// ==========================================
// TAB 2: MEMBERS DIRECTORY
// ==========================================
@Composable
fun MembersTab(
    viewModel: EkotaViewModel,
    onAddMemberClick: () -> Unit,
    onDeleteMember: (Member) -> Unit
) {
    val members by viewModel.filteredMembers.collectAsStateWithLifecycle()
    val selectedBloodGroup by viewModel.selectedBloodGroup.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    val bloodGroups = listOf("সবগুলো", "A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")
    val context = LocalContext.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current

    // Sim variables for Online Registration Link Portal
    var isSelfRegPortalOpen by remember { mutableStateOf(false) }
    var showQRDialog by remember { mutableStateOf(false) }

    var simName by remember { mutableStateOf("") }
    var simRole by remember { mutableStateOf("সাধারণ সদস্য") }
    var simBlood by remember { mutableStateOf("B+") }
    var simPhone by remember { mutableStateOf("") }
    var simAddress by remember { mutableStateOf("") }

    var activeLinkUrl by remember { mutableStateOf("https://gausia-committee-register.online/join?org=gausia_committee_chittagong") }
    val linkUrl = activeLinkUrl
    var isWebViewOpen by remember { mutableStateOf(false) }

    val deepLinkData by viewModel.deepLinkData.collectAsStateWithLifecycle()
    LaunchedEffect(deepLinkData) {
        deepLinkData?.let { data ->
            val name = data["name"] ?: data["member_name"] ?: ""
            val phone = data["phone"] ?: data["mobile"] ?: ""
            val address = data["address"] ?: data["location"] ?: ""
            var blood = data["blood"] ?: data["blood_group"] ?: "B+"
            val role = data["role"] ?: data["designation"] ?: "সাধারণ সদস্য"
            
            // Clean/validate blood group to match drop-down
            val formattedBlood = blood.trim().uppercase()
            if (bloodGroups.contains(formattedBlood)) {
                simBlood = formattedBlood
            } else if (formattedBlood == "A_POSITIVE") {
                simBlood = "A+"
            } else if (formattedBlood == "A_NEGATIVE") {
                simBlood = "A-"
            } else if (formattedBlood == "B_POSITIVE") {
                simBlood = "B+"
            } else if (formattedBlood == "B_NEGATIVE") {
                simBlood = "B-"
            } else if (formattedBlood == "AB_POSITIVE") {
                simBlood = "AB+"
            } else if (formattedBlood == "AB_NEGATIVE") {
                simBlood = "AB-"
            } else if (formattedBlood == "O_POSITIVE") {
                simBlood = "O+"
            } else if (formattedBlood == "O_NEGATIVE") {
                simBlood = "O-"
            }

            simName = name
            simPhone = phone
            simAddress = address
            simRole = role
            
            isSelfRegPortalOpen = true
            Toast.makeText(context, "অনলাইন লিংক থেকে সদস্য তথ্য অটো-লোড করা হয়েছে!", Toast.LENGTH_LONG).show()
            viewModel.clearDeepLink()
        }
    }

    var memberSectionState by remember { mutableStateOf("LIST") } // "LIST" or "ATTENDANCE"
    val allAttendance by viewModel.meetingAttendance.collectAsStateWithLifecycle()
    val allRawMembers by viewModel.members.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Tab Toggle: Member List & Reg vs Meeting Attendance
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (memberSectionState == "LIST") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .clickable { memberSectionState = "LIST" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "সদস্য তালিকা ও নিবন্ধন",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (memberSectionState == "LIST") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (memberSectionState == "ATTENDANCE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .clickable { memberSectionState = "ATTENDANCE" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "মিটিং উপস্থিতি ট্র্যাকার",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (memberSectionState == "ATTENDANCE") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (memberSectionState == "LIST") {
            // Original listing structure
            if (isSelfRegPortalOpen) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .animateContentSize(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Share, 
                                contentDescription = null, 
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "সদস্য স্ব-নিবন্ধন ফর্ম (পাবলিক লিংক)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { isSelfRegPortalOpen = false },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.error)
                        }
                    }

                    Text(
                        text = "গাউছিয়া কমিটির সদস্যরা সাধারণ পাবলিক লিংকে প্রবেশ করে যেভাবে নিজের নাম, পদবী, জেলা/ঠিকানা ও মোবাইল দিয়ে সরাসরি যুক্ত হবেন, এখানে সেটি টাইপ করে অটো-যুক্ত করতে পারবেন:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = simName,
                        onValueChange = { simName = it },
                        label = { Text("সদস্যের পূর্ণ নাম (বাংলায়)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary) }
                    )

                    OutlinedTextField(
                        value = simPhone,
                        onValueChange = { simPhone = it },
                        label = { Text("মোবাইল নম্বর") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Call, null, tint = MaterialTheme.colorScheme.primary) }
                    )

                    OutlinedTextField(
                        value = simAddress,
                        onValueChange = { simAddress = it },
                        label = { Text("স্থায়ী বা বর্তমান ঠিকানা (যেমন: পতেঙ্গা, চট্টগ্রাম)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary) }
                    )

                    OutlinedTextField(
                        value = simRole,
                        onValueChange = { simRole = it },
                        label = { Text("পদবী / ভূমিকা (পদের নাম টাইপ করুন)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Star, null, tint = MaterialTheme.colorScheme.primary) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("রক্তের গ্রুপ:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(listOf("A+", "O+", "B+", "AB+", "A-", "O-", "B-", "AB-")) { b ->
                                    val isSel = simBlood == b
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { simBlood = b }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(b, fontSize = 11.sp, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text("পদবী দ্রুত নির্বাচন করুন:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(listOf("সাধারণ সদস্য", "স্বেচ্ছাসেবক", "আজীবন দাতা", "সহযোগী")) { r ->
                                    val isSel = simRole == r
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { simRole = r }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(r, fontSize = 11.sp, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (simName.isNotEmpty() && simPhone.isNotEmpty() && simAddress.isNotEmpty()) {
                                viewModel.addMember(
                                    name = simName,
                                    role = "$simRole (🔗 লিংক)",
                                    bloodGroup = simBlood,
                                    phone = simPhone,
                                    joinDate = "১৬ জুন ২০২৬",
                                    address = simAddress
                                )
                                Toast.makeText(context, "অনলাইন নিবন্ধন সম্পন্ন! সদস্যটি অটোমেটিক তালিকায় যুক্ত হয়েছে।", Toast.LENGTH_LONG).show()
                                simName = ""
                                simPhone = ""
                                simAddress = ""
                                isSelfRegPortalOpen = false
                            } else {
                                Toast.makeText(context, "দয়া করে নাম, মোবাইল এবং ঠিকানা সম্পূর্ণ পূরণ করুন!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("লিস্টে অটোমেটিক যুক্ত করুন (নিবন্ধন)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // General Invite Link Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share, 
                                    contentDescription = null, 
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "সদস্য সংগ্রহ ও স্ব-নিবন্ধন অনলাইন লিংক",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        TextButton(
                            onClick = { showQRDialog = true },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "QR Code", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("কিউআর কোড", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "নিচের যেকোনো একটি পোর্টাল সিলেক্ট করে লিংকটি সাধারণ পাবলিক ও দ্বীনি ভাইদের সাথে শেয়ার করুন। অথবা সরাসরি ব্রাউজারের মাধ্যমে ডিরেক্ট প্রবেশ করুন:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Link selector tabs inside card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val isOpGausia = activeLinkUrl.contains("gausia")
                        Button(
                            onClick = { activeLinkUrl = "https://gausia-committee-register.online/join?org=gausia_committee_chittagong" },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp, horizontal = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isOpGausia) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isOpGausia) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("গাউছিয়া অনলাইন পোর্টাল", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { activeLinkUrl = "https://social-connect-440735702916.asia-southeast1.run.app" },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp, horizontal = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isOpGausia) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (!isOpGausia) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("সোশ্যাল কানেক্ট পোর্টাল", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = linkUrl,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )

                        TextButton(
                            onClick = {
                                val inviteMsg = "সম্মানিত দ্বীনি ভাই, গাউছিয়া কমিটি সমাজকল্যাণ কার্যক্রমে যুক্ত হওয়ার জন্য নিচের লিংকে ক্লিক করে সরাসরি আপনার নাম, মোবাইল, রক্তের গ্রুপ ও ঠিকানা দিয়ে মেম্বার হিসেবে ফর্ম পূরণ করুন: $linkUrl"
                                clipboardManager.setText(AnnotatedString(inviteMsg))
                                Toast.makeText(context, "আমন্ত্রণ বার্তাসহ নিবন্ধন লিংক কপি হয়েছে!", Toast.LENGTH_SHORT).show()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("লিংক কপি", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Open in phone browser
                        Button(
                            onClick = {
                                try {
                                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(activeLinkUrl))
                                    context.startActivity(webIntent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "ব্রাউজার ওপেন করা যাচ্ছে না!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("মোবাইল ব্রাউজারে খুলুন", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // Open in custom web browser inside app
                        Button(
                            onClick = { isWebViewOpen = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("অ্যাপের ভেতর ব্রাউজ করুন", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { isSelfRegPortalOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("🔗 লিংক থেকে সদস্য নিবন্ধন (সিমুলেটর পোর্টাল)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Search text field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            label = { Text("নাম, ফোন, পদবী বা ঠিকানা দিয়ে খুঁজুন") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                        Icon(Icons.Default.Check, contentDescription = "Clear")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_members_input"),
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Blood group horizontal list
        Text(
            text = "রক্তের গ্রুপ অনুযায়ী খুঁজুন:",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(bloodGroups) { group ->
                val isSelected = selectedBloodGroup == group
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        )
                        .clickable { viewModel.setBloodGroupFilter(group) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = group,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Member Header and Add FAB
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "সদস্য তালিকা (${members.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Button(
                onClick = onAddMemberClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Member", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("যুক্ত করুন", fontSize = 13.sp)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Members list
        if (members.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "No member",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("কোনো সদস্য পাওয়া যায়নি", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(members) { member ->
                    MemberItemRow(
                        member = member,
                        onDelete = { onDeleteMember(member) },
                        onCall = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone}"))
                            context.startActivity(intent)
                        }
                    )
                }
            }
        }
        } else {
            // "ATTENDANCE" tracker
            var selectedYear by remember { mutableStateOf("২০২৬") }
            var selectedMonth by remember { mutableStateOf("জুন") }

            val banglaMonths = listOf(
                "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
                "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
            )

            // Year selection row
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "মিটিং বছর নির্বাচন করুন:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("২০২৪", "২০২৫", "২০২৬", "২০২৭").forEach { yr ->
                        val isSel = selectedYear == yr
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { selectedYear = yr }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = yr,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Month selection Row
            Text(
                text = "মিটিং মাস নির্বাচন করুন:",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                items(banglaMonths) { mName ->
                    val isSelected = selectedMonth == mName
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { selectedMonth = mName }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = mName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Attendance calculations
            val activeMonthAttendance = allAttendance.filter { it.year == selectedYear && it.month == selectedMonth }
            val presentCount = activeMonthAttendance.count { it.isPresent }
            val absentCount = activeMonthAttendance.count { !it.isPresent }
            val unrecordedCount = allRawMembers.size - activeMonthAttendance.size

            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "মিটিং উপস্থিতি সারসংক্ষেপ (${selectedMonth} ${selectedYear})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF2E7D32)))
                            Text(text = "উপস্থিত: $presentCount জন", fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFC62828)))
                            Text(text = "অনুপস্থিত: $absentCount জন", fontSize = 11.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color.Gray))
                            Text(text = "রেকর্ডহীন: $unrecordedCount জন", fontSize = 11.sp)
                        }
                    }

                    if (unrecordedCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    if (viewModel.isAdminUnlocked.value) {
                                        allRawMembers.forEach { m ->
                                            val hasRecord = activeMonthAttendance.any { it.memberId == m.id }
                                            if (!hasRecord) {
                                                viewModel.addMeetingAttendance(
                                                    memberId = m.id,
                                                    memberName = m.name,
                                                    year = selectedYear,
                                                    month = selectedMonth,
                                                    isPresent = true,
                                                    remarks = ""
                                                )
                                            }
                                        }
                                        Toast.makeText(context, "সকল রেকর্ডহীন সদস্যকে এক ক্লিকে 'উপস্থিত' করা হয়েছে!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "এই পরিবর্তনটি করতে এডমিন মোড আনলক করুন! (টপ বারের লক চিহ্নে ট্যাপ করুন)", Toast.LENGTH_LONG).show()
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("রেকর্ডহীনদের 'উপস্থিত' হিসেবে চিহ্নিত করুন", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (allRawMembers.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("উপস্থিতি নিতে প্রথমে বাম পাশের ট্যাবে সদস্য যুক্ত করুন।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(allRawMembers) { member ->
                        val matchingRecord = activeMonthAttendance.firstOrNull { it.memberId == member.id }
                        val statusText = when {
                            matchingRecord == null -> "রেকর্ডহীন"
                            matchingRecord.isPresent -> "উপস্থিত"
                            else -> "অনুপস্থিত"
                        }
                        val statusColor = when {
                            matchingRecord == null -> Color.Gray
                            matchingRecord.isPresent -> Color(0xFF2E7D32)
                            else -> Color(0xFFC62828)
                        }
                        val bgColor = when {
                            matchingRecord == null -> MaterialTheme.colorScheme.surface
                            matchingRecord.isPresent -> Color(0xFFE8F5E9)
                            else -> Color(0xFFFFEBEE)
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (matchingRecord != null) statusColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            ),
                            colors = CardDefaults.cardColors(containerColor = bgColor)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(statusColor.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = member.name.take(1),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = statusColor
                                            )
                                        }

                                        Column {
                                            Text(
                                                text = member.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = member.role,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (matchingRecord != null && matchingRecord.remarks.isNotEmpty()) {
                                                Text(
                                                    text = "মন্তব্য: ${matchingRecord.remarks}",
                                                    fontSize = 10.sp,
                                                    color = Color.DarkGray
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(statusColor.copy(alpha = 0.15f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = statusText,
                                            fontSize = 10.sp,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (viewModel.isAdminUnlocked.value) {
                                                viewModel.addMeetingAttendance(
                                                    id = matchingRecord?.id ?: 0,
                                                    memberId = member.id,
                                                    memberName = member.name,
                                                    year = selectedYear,
                                                    month = selectedMonth,
                                                    isPresent = true,
                                                    remarks = matchingRecord?.remarks ?: ""
                                                )
                                            } else {
                                                Toast.makeText(context, "এই পরিবর্তনটি করতে এডমিন মোড আনলক করুন! (টপ বারের লক চিহ্নে ট্যাপ করুন)", Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (matchingRecord?.isPresent == true) Color(0xFF2E7D32) else Color(0xFF2E7D32).copy(alpha = 0.08f),
                                            contentColor = if (matchingRecord?.isPresent == true) Color.White else Color(0xFF2E7D32)
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1.5f).height(34.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("উপস্থিত", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            if (viewModel.isAdminUnlocked.value) {
                                                viewModel.addMeetingAttendance(
                                                    id = matchingRecord?.id ?: 0,
                                                    memberId = member.id,
                                                    memberName = member.name,
                                                    year = selectedYear,
                                                    month = selectedMonth,
                                                    isPresent = false,
                                                    remarks = matchingRecord?.remarks ?: ""
                                                )
                                            } else {
                                                Toast.makeText(context, "এই পরিবর্তনটি করতে এডমিন মোড আনলক করুন! (টপ বারের লক চিহ্নে ট্যাপ করুন)", Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (matchingRecord != null && !matchingRecord.isPresent) Color(0xFFC62828) else Color(0xFFC62828).copy(alpha = 0.08f),
                                            contentColor = if (matchingRecord != null && !matchingRecord.isPresent) Color.White else Color(0xFFC62828)
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1.5f).height(34.dp),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(Icons.Default.Close, null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("অনুপস্থিত", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    var showRemarksInputForUser by remember { mutableStateOf(false) }
                                    var remarksTempInput by remember { mutableStateOf(matchingRecord?.remarks ?: "") }

                                    IconButton(
                                        onClick = { showRemarksInputForUser = true },
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Remarks",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }

                                    if (showRemarksInputForUser) {
                                        AlertDialog(
                                            onDismissRequest = { showRemarksInputForUser = false },
                                            title = { Text("মন্তব্য সংশোধন করুন", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
                                            text = {
                                                OutlinedTextField(
                                                    value = remarksTempInput,
                                                    onValueChange = { remarksTempInput = it },
                                                    placeholder = { Text("অনুপস্থিতির কারণ বা কোনো নোট...") },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            },
                                            confirmButton = {
                                                TextButton(onClick = {
                                                    if (viewModel.isAdminUnlocked.value) {
                                                        viewModel.addMeetingAttendance(
                                                            id = matchingRecord?.id ?: 0,
                                                            memberId = member.id,
                                                            memberName = member.name,
                                                            year = selectedYear,
                                                            month = selectedMonth,
                                                            isPresent = matchingRecord?.isPresent ?: true,
                                                            remarks = remarksTempInput
                                                        )
                                                        showRemarksInputForUser = false
                                                    } else {
                                                        Toast.makeText(context, "এই পরিবর্তনটি করতে এডমিন মোড আনলক করুন! (টপ বারের লক চিহ্নে ট্যাপ করুন)", Toast.LENGTH_LONG).show()
                                                    }
                                                }) {
                                                    Text("সংরক্ষণ")
                                                }
                                            },
                                            dismissButton = {
                                                TextButton(onClick = { showRemarksInputForUser = false }) {
                                                    Text("বাতিল")
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // QR Code Dialog
    if (showQRDialog) {
        Dialog(onDismissRequest = { showQRDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "গাউছিয়া কমিটি স্ব-নিবন্ধন QR",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    // Styled Canvas QR Generator Block
                    androidx.compose.foundation.Canvas(
                        modifier = Modifier
                            .size(180.dp)
                            .background(Color.White)
                            .padding(12.dp)
                    ) {
                        val size = size.width
                        val cols = 8
                        val cellSize = size / cols
                        for (i in 0 until cols) {
                            for (j in 0 until cols) {
                                val drawBlack = (i == 0 || i == cols - 1 || j == 0 || j == cols - 1) && 
                                        !(i in 2..5 && j in 2..5) || 
                                        (i in 2..3 && j in 2..3) ||
                                        (i == 0 && j in 0..2) || (j == 0 && i in 0..2) ||
                                        ((i + j) % 3 == 0 && (i > 3 || j > 3))
                                
                                if (drawBlack) {
                                    drawRect(
                                        color = Color(0xFF1E7A44),
                                        topLeft = androidx.compose.ui.geometry.Offset(i * cellSize, j * cellSize),
                                        size = androidx.compose.ui.geometry.Size(cellSize - 1f, cellSize - 1f)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "প্রদর্শিত কিউআর কোড স্ক্যান করে গাউছিয়া কমিটির সদস্যবৃন্দ যেকোনো মোবাইলে সরাসরি স্ব-নিবন্ধিত হতে পারবেন এবং অটো যুক্ত হতে পারবেন!",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = { showQRDialog = false },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("বন্ধ করুন")
                    }
                }
            }
        }
    }

    if (isWebViewOpen) {
        EmbeddedWebBrowserDialog(
            url = activeLinkUrl,
            onDismissRequest = { isWebViewOpen = false }
        )
    }
}

@Composable
fun EmbeddedWebBrowserDialog(
    url: String,
    onDismissRequest: () -> Unit
) {
    var refreshTrigger by remember { mutableStateOf(0) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onDismissRequest,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
                        ) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text(
                                text = "অনলাইন নিবন্ধন ব্রাউজার",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = url,
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    
                    IconButton(
                        onClick = { refreshTrigger++ },
                        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }

                // WebView Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    var isLoading by remember { mutableStateOf(true) }
                    
                    AndroidView(
                        factory = { context ->
                            WebView(context).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                        isLoading = true
                                    }
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                    }
                                }
                                loadUrl(url)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        update = { webView ->
                            if (refreshTrigger > 0) {
                                webView.reload()
                            }
                        }
                    )
                    
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SharingGuideDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val shareLink = "https://ais-pre-dp4cidxnlqahyyxy7jjyye-48103005173.asia-east1.run.app"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState()),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Icon & Title
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "ডাউনলোড ও শেয়ার গাইড",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = "সদস্যদের মাঝে অ্যাপ পৌঁছানো ও ডাউনলোড গাইড",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Method 1: Web Link (Fastest & Super Convenient)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "১. অনলাইন ডিরেক্ট ডেমো লিংক (সবচেয়ে সহজ উপায়)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "কোনোরকম ডাউনলোড বা ফোনে ইনস্টলের ঝামেলা ছাড়াই যেকোনো মেম্বার এই লিংকে ক্লিক করে সরাসরি ব্রাউজার থেকেই লাইভ অ্যাপটি ব্যবহার করতে পারবেন ও ডাটা এনট্রি দিতে পারবেন!",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = shareLink,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val inviteMsg = "গাউছিয়া কমিটি বাংলাদেশ কোলাগাঁও ২নং (খ) শাঁখা অ্যাপের ডেমো ও মেম্বার ডিরেক্টরি লাইভ লিংক: $shareLink"
                                    clipboardManager.setText(AnnotatedString(inviteMsg))
                                    Toast.makeText(context, "ডাউনলোড ও শেয়ারিং গাইড লিংক কপি হয়েছে!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Share, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val inviteMsg = "সম্মানিত দ্বীনি ভাই, আমাদের গাউছিয়া কমিটি কোলাগাঁও শাঁখার ডিজিটাল অ্যাপ লিংকটি নিচের লিংকে ক্লিক করে ব্রাউজ করুন এবং আপনার নাম অন্তর্ভুক্ত করুন: $shareLink"
                                clipboardManager.setText(AnnotatedString(inviteMsg))
                                Toast.makeText(context, "মেম্বারদের জন্য আমন্ত্রণ মেসেজ কপি হয়েছে!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                        ) {
                            Text("লিংকসহ মেম্বারদের আমন্ত্রণ মেসেজ কপি করুন", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Method 2: APK Installation & Full App Delivery
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "২. মেম্বারদের জন্য সরাসরি অ্যাপ ফাইল (APK) তৈরির সহজ নিয়ম",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "আপনার নিজের অ্যান্ড্রয়েড মোবাইল অথবা কম্পিউটারে অ্যাপটির মূল ফাইল (.apk) তৈরি করে সরাসরি ডাউনলোড করতে নিচের সহজ ধাপগুলো অনুসরণ করুন:",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        val instructions = listOf(
                            "📌 ১. মোবাইল স্ক্রিনের ওপরের বামদিকের ৩টি দাগে (মেনু বার) অথবা ডানদিকের গিয়ার (Settings ⚙️) আইকনটিতে ট্যাপ করুন।",
                            "📌 ২. সেখানে 'Generate APK', 'Build APK' অথবা 'Download APK' নামে একটি নীল বা সবুজ রঙের বাটন দেখতে পাবেন।",
                            "📌 ৩. ওই বাটনে একটি ক্লিক করুন। ক্লিক করার সাথে সাথে সিস্টেম ব্যাকগ্রাউন্ডে কয়েক সেকেন্ডে সম্পূর্ণ সাকসেসফুল APK রেডি করে ফেলবে এবং আপনার ফোনে ডিরেক্ট ডাউনলোড শুরু হয়ে যাবে।",
                            "📌 ৪. ডাউনলোড হওয়া APK ফাইলটি আপনি আপনার মেমোরি কার্ড বা ফাইল ম্যানেজার থেকে হোয়াটসঅ্যাপ, মেসেঞ্জার, কিংবা শেয়ারইটের মাধ্যমে অন্যান্য সদস্যদের পাঠিয়ে দিন। তারা ফোনে টাচ করে সরাসরি এটি অফলাইনে ইন্সটল করে চালাতে পারবেন।"
                        )
                        
                        instructions.forEach { step ->
                            Text(
                                text = step,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("বুঝেছি, বন্ধ করুন", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun MemberItemRow(
    member: Member,
    onDelete: () -> Unit,
    onCall: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Profile Circle with Blood tag
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = member.bloodGroup,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "রক্ত",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = member.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = member.role.replace(" (🔗 লিংক)", ""),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                        
                        // Origin Source Badge: Auto added via self-registration link vs admin added
                        if (member.role.contains("🔗") || member.role.contains("লিংক")) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFE0F2F1))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "🔗 লিংক থেকে অটো-যুক্ত", 
                                    fontSize = 9.sp, 
                                    color = Color(0xFF00796B), 
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFFFF3E0))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "💼 পর্ষদ ডাটা", 
                                    fontSize = 9.sp, 
                                    color = Color(0xFFE65100), 
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    
                    // Display Permanent / Current Address withLocation Pin
                    Row(
                        modifier = Modifier.padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Address",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "ঠিকানা: ${if (member.address.isNotEmpty()) member.address else "আন্দরকিল্লাহ, চট্টগ্রাম"}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "যোগদান: ${member.joinDate}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            // Callback/Action operations
            Row {
                IconButton(
                    onClick = onCall,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Call",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// TAB 3: CAMPAIGNS & PROJECTS
// ==========================================
@Composable
fun CampaignsTab(
    viewModel: EkotaViewModel,
    onAddCampaignClick: () -> Unit,
    onDeleteCampaign: (Campaign) -> Unit
) {
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "চলতি কর্মসূচি ও সাহায্য প্রকল্প",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Button(
                onClick = onAddCampaignClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Campaign", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("নতুন প্রকল্প", fontSize = 13.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (campaigns.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "No campaigns",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("কোনো সক্রিয় কর্মসূচি পাওয়া যায়নি", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(campaigns) { campaign ->
                    CampaignCardItem(
                        campaign = campaign,
                        onDelete = { onDeleteCampaign(campaign) },
                        onRegisterVolunteer = {
                            val updated = campaign.copy(currentVolunteersCount = campaign.currentVolunteersCount + 1)
                            viewModel.updateCampaign(updated)
                            Toast.makeText(context, "ধন্যবাদ! আপনি এই কর্মসূচিতে সফলভাবে সাড়া দিয়েছেন।", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CampaignCardItem(
    campaign: Campaign,
    onDelete: () -> Unit,
    onRegisterVolunteer: () -> Unit
) {
    val progress = if (campaign.targetFund > 0) {
        (campaign.collectedFund / campaign.targetFund).toFloat().coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = campaign.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Location",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "স্থান: ${campaign.location}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(16.dp))
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Date",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "তারিখ: ${campaign.dateStr}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = campaign.description,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Fund Progress (If campaign has a target)
            if (campaign.targetFund > 0.0) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "তহবিল সংগ্রহ: ৳${campaign.collectedFund.toInt()} (লক্ষ্য: ৳${campaign.targetFund.toInt()})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Volunteer Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = "Volunteers count",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${campaign.currentVolunteersCount}/${campaign.requiredVolunteers} জন স্বেচ্ছাসেবক নিবন্ধিত",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = onRegisterVolunteer,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(imageVector = Icons.Default.ThumbUp, contentDescription = "Spondan", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("যোগ দিন", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// TAB 4: FINANCIALS & LEDGER
// ==========================================
@Composable
fun LedgerTab(
    viewModel: EkotaViewModel,
    onAddTransactionClick: () -> Unit,
    onDeleteTransaction: (FinancialTransaction) -> Unit
) {
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val totalDonations by viewModel.totalDonations.collectAsStateWithLifecycle()
    val totalExpenses by viewModel.totalExpenses.collectAsStateWithLifecycle()
    val netBalance by viewModel.netBalance.collectAsStateWithLifecycle()

    val members by viewModel.members.collectAsStateWithLifecycle()
    val contributions by viewModel.memberContributions.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()

    var ledgerSection by remember { mutableStateOf("LEDGER") } // "LEDGER" or "CONTRIBUTION"
    var selectedMemberForView by remember { mutableStateOf<Member?>(null) }
    var selectedYearForView by remember { mutableStateOf("২০২৬") }
    var showAddContributionDialog by remember { mutableStateOf(false) }

    // Preset options for grid click shortcuts
    var presetMonthForAdd by remember { mutableStateOf("") }
    var presetTypeForAdd by remember { mutableStateOf("MONTHLY") }

    val context = LocalContext.current

    // Auto-select first member if none is active
    LaunchedEffect(members) {
        if (selectedMemberForView == null && members.isNotEmpty()) {
            selectedMemberForView = members.first()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Balance Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "সংগঠনের নীট ফান্ড ব্যালেন্স", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "৳${netBalance.toInt()}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "মোট আয়/অনুদান", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "৳${totalDonations.toInt()}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "মোট ব্যয়", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(text = "৳${totalExpenses.toInt()}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Toggle Tabs: General Ledger vs. Member Contribution
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (ledgerSection == "LEDGER") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .clickable { ledgerSection = "LEDGER" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "আয় ও ব্যয় হিসাব",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (ledgerSection == "LEDGER") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (ledgerSection == "CONTRIBUTION") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .clickable { ledgerSection = "CONTRIBUTION" }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "সদস্য কন্ট্রিবিউশন",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (ledgerSection == "CONTRIBUTION") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (ledgerSection == "LEDGER") {
            // General Income/Expense Module (Original feature preserved)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "আয় ও ব্যয়ের বিবরণী",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Button(
                    onClick = onAddTransactionClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add ledger", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("হিসাব লিখুন", fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = "Empty ledger",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("কোনো লেনদেন রেকর্ড করা নেই", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(transactions) { trx ->
                        TransactionRowItem(trx = trx, onDelete = { onDeleteTransaction(trx) })
                    }
                }
            }
        } else {
            // Member Financial Contribution module
            if (members.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Empty Members",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "কোনো সদস্য নিবন্ধিত নেই",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "অনুগ্রহ করে প্রথমে সদস্যবৃন্দ টপিক থেকে সদস্য যুক্ত করুন।",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Member Selector LazyRow (Modern, horizontal layout)
                Text(
                    text = "সদস্য নির্বাচন করুন:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    items(members) { m ->
                        val isSel = selectedMemberForView?.id == m.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { selectedMemberForView = m }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = m.name.take(1),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = m.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Year selector filters
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "বছর ফিল্টার:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("২০২৪", "২০২৫", "২০২৬", "২০২৭").forEach { yr ->
                            val isSel = selectedYearForView == yr
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { selectedYearForView = yr }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = yr,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Stats summaries & Add operations card
                selectedMemberForView?.let { member ->
                    // Filter monthly payments
                    val memberPaidMonthly = contributions
                        .filter { it.memberId == member.id && it.type == "MONTHLY" && it.year == selectedYearForView }
                        .sumOf { it.amount }

                    // Filter program payments
                    val memberPaidProgram = contributions
                        .filter { it.memberId == member.id && it.type == "PROGRAM" }
                        .sumOf { it.amount }

                    val totalContribution = memberPaidMonthly + memberPaidProgram

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${member.name} এর আর্থিক বিবরণী (${selectedYearForView})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "মাসিক ফি: ৳${memberPaidMonthly.toInt()}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "কর্মসূচি অনুদান: ৳${memberPaidProgram.toInt()}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    text = "সর্বমোট অবদান: ৳${totalContribution.toInt()}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Button(
                                onClick = {
                                    presetMonthForAdd = ""
                                    presetTypeForAdd = "MONTHLY"
                                    showAddContributionDialog = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("অবদান লিখুন", fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        // Monthly tracker table
                        item {
                            Text(
                                text = "মাসিক পরিশোধ ট্র্যাকার (${selectedYearForView})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        val banglaMonths = listOf(
                            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
                            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
                        )

                        // Display in 2 column grids using Row blocks inside LazyColumn
                        val chunkedMonths = banglaMonths.chunked(2)
                        items(chunkedMonths) { rowMonths ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowMonths.forEach { mName ->
                                    val matchPayment = contributions.firstOrNull {
                                        it.memberId == member.id &&
                                        it.type == "MONTHLY" &&
                                        it.year == selectedYearForView &&
                                        it.month == mName
                                    }

                                    val isPaid = matchPayment != null

                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(72.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isPaid) Color(0xFF2E7D32).copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                        ),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isPaid) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surface
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = mName,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isPaid) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (isPaid && matchPayment != null) {
                                                    Text(
                                                        text = "৳${matchPayment.amount.toInt()} PAID",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color(0xFF2E7D32)
                                                    )
                                                    Text(
                                                        text = matchPayment.dateStr,
                                                        fontSize = 8.sp,
                                                        color = Color.Gray
                                                    )
                                                } else {
                                                    Text(
                                                        text = "বকেয়া রয়েছে",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                                    )
                                                }
                                            }

                                            if (isPaid && matchPayment != null) {
                                                // Cancel payment option
                                                IconButton(
                                                    onClick = {
                                                        if (viewModel.isAdminUnlocked.value) {
                                                            viewModel.deleteMemberContribution(matchPayment)
                                                            Toast.makeText(context, "${mName} এর পরিশোধের হিসাব বাতিল করা হয়েছে!", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            Toast.makeText(context, "এই পরিবর্তনটি করতে এডমিন মোড আনলক করুন! (টপ বারের লক চিহ্নে ট্যাপ করুন)", Toast.LENGTH_LONG).show()
                                                        }
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Cancel Payment",
                                                        tint = Color.Red,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                // Quick cell add shortcut
                                                IconButton(
                                                    onClick = {
                                                        presetMonthForAdd = mName
                                                        presetTypeForAdd = "MONTHLY"
                                                        showAddContributionDialog = true
                                                    },
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = "Pay for $mName",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Program contributions list Section
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "কর্মসূচি অনুদান বিবরণী",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        val memberProgramDonations = contributions.filter {
                            it.memberId == member.id && it.type == "PROGRAM"
                        }

                        if (memberProgramDonations.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f))
                                ) {
                                    Box(
                                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "কোনো কর্মসূচি অনুদান রেকর্ড করা নেই",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(memberProgramDonations) { don ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Favorite,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = don.programName ?: "কর্মসূচি অনুদান",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = don.dateStr,
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "৳${don.amount.toInt()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            IconButton(
                                                onClick = {
                                                    if (viewModel.isAdminUnlocked.value) {
                                                        viewModel.deleteMemberContribution(don)
                                                        Toast.makeText(context, "অনুদান রসিদ বাতিল করা হয়েছে!", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        Toast.makeText(context, "এই পরিবর্তনটি করতে এডমিন মোড আনলক করুন! (টপ বারের লক চিহ্নে ট্যাপ করুন)", Toast.LENGTH_LONG).show()
                                                    }
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Delete Contribution Record",
                                                    tint = Color.Red,
                                                    modifier = Modifier.size(16.dp)
                                                )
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

    // Modal Sheet or Dialog for new Contribution additions
    if (showAddContributionDialog && selectedMemberForView != null) {
        val finalSelMember = selectedMemberForView!!
        AddContributionDialog(
            members = members,
            campaigns = campaigns,
            presetMember = finalSelMember,
            presetMonth = presetMonthForAdd,
            presetType = presetTypeForAdd,
            onDismiss = { showAddContributionDialog = false },
            onConfirm = { memberId, memberName, typeCode, valueAmt, yr, mn, pId, pName, dtStr ->
                viewModel.addMemberContribution(memberId, memberName, typeCode, valueAmt, yr, mn, pId, pName, dtStr)
                showAddContributionDialog = false
                Toast.makeText(context, "অবদান সফলভাবে সংযুক্ত হয়েছে ও ক্যাশ এন্ট্রিতে যোগ হয়েছে!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddContributionDialog(
    members: List<Member>,
    campaigns: List<Campaign>,
    presetMember: Member,
    presetMonth: String = "",
    presetType: String = "MONTHLY",
    onDismiss: () -> Unit,
    onConfirm: (memberId: Int, memberName: String, typeCode: String, valueAmt: Double, yr: String, mn: String, pId: Int?, pName: String?, dtStr: String) -> Unit
) {
    var selectedMember by remember { mutableStateOf(presetMember) }
    var type by remember { mutableStateOf(presetType) } // "MONTHLY" or "PROGRAM"

    var amount by remember { mutableStateOf("৫০০") }
    var date by remember { mutableStateOf("১৬ জুন ২০২৬") }

    val banglaMonths = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    val years = listOf("২০২৪", "২০২৫", "২০২৬", "২০২৭")

    var selectedMonth by remember { mutableStateOf(if (presetMonth.isNotEmpty()) presetMonth else "জুন") }
    var selectedYear by remember { mutableStateOf("২০২৬") }

    var selectedCampaign by remember { mutableStateOf<Campaign?>(if (campaigns.isNotEmpty()) campaigns.first() else null) }

    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "সদস্য আর্থিক অবদান সংযোজন",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // Profile display of Selected Member
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "সদস্য:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedMember.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "(${selectedMember.role})",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Type selector tab-pill selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "অবদানের ধরণ:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (type == "MONTHLY") MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .clickable { type = "MONTHLY" }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "মাসিক ফি",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (type == "MONTHLY") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (type == "PROGRAM") MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                .clickable { type = "PROGRAM" }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "কর্মসূচি অনুদান",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (type == "PROGRAM") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Month / Year or campaign configuration
                if (type == "MONTHLY") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "মাস নির্বাচন করুন:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(banglaMonths) { mName ->
                                val isSelected = selectedMonth == mName
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { selectedMonth = mName }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = mName,
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "বছর নির্বাচন করুন:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            years.forEach { yr ->
                                val isSelected = selectedYear == yr
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { selectedYear = yr }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = yr,
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Campaign/program list selection
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "সংশ্লিষ্ট কর্মসূচি (প্রোগ্রাম):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (campaigns.isEmpty()) {
                            Text(
                                text = "কোনো কর্মসূচি পাওয়া যায়নি! অনুগ্রহ করে আগে কর্মসূচি তৈরি করুন।",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(campaigns) { camp ->
                                    val isSelected = selectedCampaign?.id == camp.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { selectedCampaign = camp }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = camp.name,
                                            fontSize = 11.sp,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Amount & Date Input fields
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("টাকার পরিমাণ (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("তারিখ (যেমন: ১৬ জুন ২০২৬)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("বাতিল")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val valAmt = amount.toDoubleOrNull() ?: 0.0
                            if (valAmt <= 0.0) {
                                Toast.makeText(context, "সঠিক টাকার পরিমাণ লিখুন!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (type == "PROGRAM" && selectedCampaign == null) {
                                Toast.makeText(context, "প্রোগ্রাম অনুদানের জন্য ১টি কর্মসূচি নির্বাচন করুন!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            onConfirm(
                                selectedMember.id,
                                selectedMember.name,
                                type,
                                valAmt,
                                selectedYear,
                                selectedMonth,
                                selectedCampaign?.id,
                                selectedCampaign?.name,
                                date
                            )
                        },
                        enabled = amount.isNotEmpty() && (type == "MONTHLY" || selectedCampaign != null),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionRowItem(
    trx: FinancialTransaction,
    onDelete: () -> Unit
) {
    val isDonation = trx.type == "DONATION"
    val tintColor = if (isDonation) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
    val modifierPrefix = if (isDonation) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(tintColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDonation) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = tintColor
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = trx.description,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isDonation) "দাতা: ${trx.name}" else "খাত/প্রাপক: ${trx.name}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                    Text(
                        text = trx.dateStr,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$modifierPrefix ৳${trx.amount.toInt()}",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = tintColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// TAB 5: GEMINI WRITER ASSISTANT
// ==========================================
@Composable
fun GeminiWriterTab(
    viewModel: EkotaViewModel
) {
    var promptInput by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    var selectedNoteType by remember { mutableStateOf("বিজ্ঞপ্তি (Notice)") }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val systemInstruction = """
        You are a warm, eloquent Bengali social helper assistant and content writer for 'একতা (Ekota) Social Welfare Organization'.
        Your task is to write polished, respectful, and highly motivating social welfare notices, emergency support requests (such as blood or shelter assistance), and campaign promotion details.
        Generate the content ENTIRELY IN BENGALI with polite greetings, detailed structures, appropriate spacing, and inspiring words that encourage volunteering and donating.
        Do not output any introductory English text, just provide the final social report or notice directly.
    """.trimIndent()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "এআই রাইটার অ্যাসিস্ট্যান্ট",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "সংগঠনের নোটিশ ও প্রচারপত্র এক ক্লিকে লিখুন!",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Selection of Content Type
        item {
            Column {
                Text(
                    text = "লেখার ধরণ নির্বাচন করুন:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("বিজ্ঞপ্তি (Notice)", "রক্তদান আবেদন", "ত্রাণ বিতরণ পোস্ট").forEach { type ->
                        val isSelected = selectedNoteType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable {
                                    selectedNoteType = type
                                    promptInput = when (type) {
                                        "বিজ্ঞপ্তি (Notice)" -> "আগামী ২৩ জুন বিকেল ৫ টায় সাধারণ সভা হবে, আলোচ্য বিষয় ঈদ উপহার ফান্ড।"
                                        "রক্তদান আবেদন" -> "সিলেট ওসমানী মেডিকেল হাসপাতালে চিকিৎসাধীন একজন অসহায় মুমূর্ষু রোগীর জন্য জরুরী 'A+' রক্তদান প্রয়োজন।"
                                        "ত্রাণ বিতরণ পোস্ট" -> "বন্যাদুর্গত সুনামগঞ্জ এলাকায় ১০০০ পরিবারের সাহায্যার্থে ফান্ডের জন্য একটি আকুল আবেদন পোস্ট।"
                                        else -> ""
                                    }
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = type,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Prompt input
        item {
            OutlinedTextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                label = { Text("মূল বিষয়বস্তু লিখুন (বাংলা বা ইংরেজি)") },
                placeholder = { Text("যেমন: আগামী শুক্রবার মিটিং, বন্যা সাহায্য ইত্যাদি...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .testTag("gemini_prompt_input"),
                shape = RoundedCornerShape(16.dp)
            )
        }

        // Generate Action Button
        item {
            Button(
                onClick = {
                    if (promptInput.trim().isEmpty()) {
                        Toast.makeText(context, "দয়া করে কিছু বিবরণ পূরণ করুন!", Toast.LENGTH_SHORT).show()
                    } else {
                        val taskPrompt = "Type: $selectedNoteType. Details: $promptInput"
                        viewModel.generateAINotice(taskPrompt, systemInstruction) { result ->
                            resultText = result
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gemini_generate_button"),
                enabled = !isGenerating,
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("সংকলন করা হচ্ছে...")
                } else {
                    Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("এআই দিয়ে ম্যাজিক লেখা তৈরি করুন")
                }
            }
        }

        // Results Card
        if (resultText.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "এআই এর লেখা খসড়া পোস্ট:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = resultText,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Button(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(resultText))
                                    Toast.makeText(context, "লেখাটি ক্লিপবোর্ডে কপি হয়েছে!", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Share, contentDescription = "Copy", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("কপি করুন")
                            }

                            Button(
                                onClick = {
                                    // Instantly publish this as a notice in Notice Board!
                                    viewModel.addNotice(
                                        title = "$selectedNoteType খসড়া",
                                        content = resultText,
                                        isHighPriority = false,
                                        creatorName = "সহকারী এআই লেখক"
                                    )
                                    Toast.makeText(context, "লেখাটি ড্যাশবোর্ডে নোটিশ হিসেবে প্রকাশিত হয়েছে!", Toast.LENGTH_LONG).show()
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Publish", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("নোটিশে পোস্ট করুন")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// FORM DIALOGS (CLEAN POPUPS)
// ==========================================

@Composable
fun AddMemberDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("স্বেচ্ছাসেবক") }
    var bloodGroup by remember { mutableStateOf("A+") }
    var phone by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("১৬ জুন ২০২৬") }
    var address by remember { mutableStateOf("") }

    val roles = listOf("সভাপতি", "সহ-সভাপতি", "সাধারণ সম্পাদক", "রক্তদান সমন্বয়ক", "কোষাধ্যক্ষ", "প্রচার সম্পাদক", "স্বেচ্ছাসেবক", "সদস্য")
    val bloods = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")
    var roleExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "নতুন সদস্য যুক্ত করুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("নাম") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    placeholder = { Text("যেমন: ০১৭********") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Role Selector Custom Row
                Column {
                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("পদবী / ভূমিকা (পদের নাম টাইপ করুন)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("পদবী দ্রুত নির্বাচন করুন:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(roles) { r ->
                            val isSelected = role == r
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { role = r }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(r, fontSize = 11.sp, color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }

                // Blood Group Selector Row
                Column {
                    Text("রক্তের গ্রুপ:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(bloods) { bg ->
                            val isSelected = bloodGroup == bg
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable { bloodGroup = bg }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(bg, fontSize = 12.sp, color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("যোগদানের তারিখ") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("স্থায়ী/বর্তমান ঠিকানা (যেমন: রাউজান, চট্টগ্রাম)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            if (name.isNotEmpty() && phone.isNotEmpty()) {
                                onConfirm(name, role, bloodGroup, phone, date, address)
                            }
                        },
                        enabled = name.isNotEmpty() && phone.isNotEmpty(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("দাখিল করুন")
                    }
                }
            }
        }
    }
}

@Composable
fun AddNoticeDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Boolean, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var isHighPriority by remember { mutableStateOf(false) }
    var creator by remember { mutableStateOf("সাধারণ সম্পাদক") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "নতুন নোটিশ বা اعلان",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("নোটিশের শিরোনাম") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("নোটিশের বিবরণ") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                )

                OutlinedTextField(
                    value = creator,
                    onValueChange = { creator = it },
                    label = { Text("প্রকাশক/পদবী") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // High Priority toggle card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isHighPriority) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    onClick = { isHighPriority = !isHighPriority }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = if (isHighPriority) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("জরুরী নোটিশ হিসেবে দেখান", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Switch(
                            checked = isHighPriority,
                            onCheckedChange = { isHighPriority = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.error)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            if (title.isNotEmpty() && content.isNotEmpty()) {
                                onConfirm(title, content, isHighPriority, creator)
                            }
                        },
                        enabled = title.isNotEmpty() && content.isNotEmpty(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("পোস্ট করুন")
                    }
                }
            }
        }
    }
}

@Composable
fun AddCampaignDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, Int, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("১৬ জুন ২০২৬") }
    var requiredVolunteers by remember { mutableStateOf("10") }
    var targetFund by remember { mutableStateOf("20000") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "নতুন সমাজসেবামূলক প্রজেক্ট তৈরি",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("কর্মসূচির নাম") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("কর্মসূচির বিবরণ") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("স্থান") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("তারিখ (যেমন: ১৬ জুন ২০২৬)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = requiredVolunteers,
                        onValueChange = { requiredVolunteers = it },
                        label = { Text("স্বেচ্ছাসেবক লক্ষ্য") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = targetFund,
                        onValueChange = { targetFund = it },
                        label = { Text("তহবিল লক্ষ্য (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            if (name.isNotEmpty() && desc.isNotEmpty()) {
                                onConfirm(
                                    name, desc, location, date,
                                    requiredVolunteers.toIntOrNull() ?: 10,
                                    targetFund.toDoubleOrNull() ?: 0.0
                                )
                            }
                        },
                        enabled = name.isNotEmpty() && desc.isNotEmpty(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("অনুমোদন করুন")
                    }
                }
            }
        }
    }
}

@Composable
fun AddTransactionDialog(
    campaigns: List<Campaign> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String, String, String) -> Unit
) {
    var type by remember { mutableStateOf("DONATION") } // "DONATION" or "EXPENSE"
    var expenseCategory by remember { mutableStateOf("GENERAL") } // "GENERAL" or "PROGRAM"
    var selectedCampaign by remember { mutableStateOf<Campaign?>(null) }

    var amount by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("১৬ জুন ২০২৬") }

    // Dynamic Topics / Breakdown state
    var topicName by remember { mutableStateOf("") }
    var topicAmount by remember { mutableStateOf("") }
    var topicsList by remember { mutableStateOf(listOf<Pair<String, Double>>()) }

    val context = LocalContext.current

    // Automatically set amount-field value if topicsList is not empty
    LaunchedEffect(topicsList) {
        if (topicsList.isNotEmpty()) {
            amount = topicsList.sumOf { it.second }.toInt().toString()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "আয়-ব্যয়ের নতুন হিসাব",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                // Transaction Type Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (type == "DONATION") Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { type = "DONATION" }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("আয় / অনুদান (+)", color = if (type == "DONATION") Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (type == "EXPENSE") Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { 
                                type = "EXPENSE"
                                if (name.isEmpty() || name == "সাধারণ খরচ") {
                                    name = "সাধারণ খরচ"
                                }
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("ব্যয় / খরচ (-)", color = if (type == "EXPENSE") Color(0xFFC62828) else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    }
                }

                // If EXPENSE is chosen, show General Expense vs. Program Expense choice
                if (type == "EXPENSE") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ব্যয়ের ধরণ:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (expenseCategory == "GENERAL") MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                    .clickable { 
                                        expenseCategory = "GENERAL" 
                                        name = "সাধারণ খরচ"
                                        selectedCampaign = null
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "সাধারণ ব্যয়",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (expenseCategory == "GENERAL") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (expenseCategory == "PROGRAM") MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                    .clickable { 
                                        expenseCategory = "PROGRAM" 
                                        if (campaigns.isNotEmpty() && selectedCampaign == null) {
                                            selectedCampaign = campaigns.first()
                                            name = "কর্মসূচি: ${campaigns.first().name}"
                                        } else if (campaigns.isEmpty()) {
                                            name = "কর্মসূচি ভিত্তিক ব্যয়"
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "প্রোগ্রামভিত্তিক ব্যয়",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (expenseCategory == "PROGRAM") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // If "PROGRAM" is chosen, show Campaign selection row
                        if (expenseCategory == "PROGRAM") {
                            if (campaigns.isEmpty()) {
                                Text(
                                    text = "কোনো কর্মসূচি পাওয়া যায়নি! অনুগ্রহ করে প্রথমে কর্মসূচি তৈরি করুন।",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            } else {
                                Text(
                                    text = "সংশ্লিষ্ট কর্মসূচি নির্বাচন করুন:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    items(campaigns) { camp ->
                                        val isSel = selectedCampaign?.id == camp.id
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { 
                                                    selectedCampaign = camp
                                                    name = "কর্মসূচি: ${camp.name}"
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = camp.name,
                                                fontSize = 11.sp,
                                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Dynamic helper input for adding breakdown topics / items one by one
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ধাপে ধাপে ব্যয় খাত/টপিক যুক্ত করুন (+) :",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = topicName,
                                onValueChange = { topicName = it },
                                label = { Text("খাত/আইটেমের নাম", fontSize = 11.sp) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1.5f),
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = topicAmount,
                                onValueChange = { topicAmount = it },
                                label = { Text("টাকা", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                singleLine = true
                            )

                            Button(
                                onClick = {
                                    val amtDbl = topicAmount.toDoubleOrNull() ?: 0.0
                                    if (topicName.isNotEmpty() && amtDbl > 0.0) {
                                        topicsList = topicsList + Pair(topicName, amtDbl)
                                        topicName = ""
                                        topicAmount = ""
                                    } else {
                                        Toast.makeText(context, "সঠিক আইটেম নাম ও টাকা লিখুন", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(48.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            }
                        }

                        // Added topics list
                        if (topicsList.isNotEmpty()) {
                            Text(
                                text = "যুক্ত হওয়া খাতসমূহ (ট্যাপ করে ডিলিট করুন):",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(topicsList) { item ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                                            .clickable { 
                                                topicsList = topicsList.filter { it != item } 
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${item.first}: ৳${item.second.toInt()}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Delete Item",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("টাকার পরিমাণ (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (type == "DONATION") "দাতার নাম" else "হিসাব খাত / প্রাপক") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("বিবরণ") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("যেমন: কম্বল কেনার চাঁদা বা ব্যানার তৈরি খরচ") }
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("তারিখ (যেমন: ১৬ জুন ২০২৬)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            val amt = amount.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0 && name.isNotEmpty()) {
                                val finalDesc = if (topicsList.isEmpty()) {
                                    description
                                } else {
                                    val breakdown = topicsList.joinToString("\n") { "• ${it.first}: ৳${it.second.toInt()}" }
                                    if (description.isEmpty()) {
                                        "খাতওয়ারী হিসাব:\n$breakdown"
                                    } else {
                                        "$description\n\nখাতওয়ারী হিসাব:\n$breakdown"
                                    }
                                }
                                onConfirm(type, amt, name, finalDesc, date)
                            } else {
                                Toast.makeText(context, "দয়া করে সঠিক পরিমাণ এবং হিসাব খাত পূরণ করুন!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = amount.isNotEmpty() && name.isNotEmpty(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}
