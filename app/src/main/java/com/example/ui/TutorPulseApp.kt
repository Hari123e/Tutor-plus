package com.example.ui

import android.Manifest
import android.app.Application
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.AuthResult
import com.example.data.cloud.CloudPaymentClaim
import com.example.data.cloud.CloudSessionLog
import com.example.data.cloud.CloudSubmission
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.GoogleAuthManager
import com.example.data.local.BatchEntity
import com.example.data.local.BillingMode
import com.example.data.local.FeeStatus
import com.example.data.local.HomeworkStatus
import com.example.data.local.HomeworkSubmissionEntity
import com.example.data.local.SessionLogEntity
import com.example.data.local.StudentEntity
import com.example.ui.components.AcademySettingsDialog
import com.example.ui.components.BatchEditorDialog
import com.example.ui.components.CloudStudentAnswerDialog
import com.example.ui.components.EditMeetingLinkDialog
import com.example.ui.components.NotificationCenterBottomSheet
import com.example.ui.components.SendReminderDialog
import com.example.ui.components.SessionLogDialog
import com.example.ui.components.StudentAnswerDialog
import com.example.ui.components.StudentEditorDialog
import com.example.ui.components.StudentHistoryBottomSheet
import com.example.ui.components.StudentPayFeesBottomSheet
import com.example.ui.components.TutorPulseTopBar
import com.example.ui.components.ZoomableImageGalleryDialog
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.BatchesScreen
import com.example.ui.screens.ChangeTutorCredentialsDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.StudentPortalScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.TutorAuthScreen
import com.example.util.CalendarDate
import com.example.util.ExportFormatter
import com.example.util.IntentHelper
import com.example.util.NotificationHelper
import com.example.viewmodel.AppMode
import com.example.viewmodel.StudentTab
import com.example.viewmodel.TuitionViewModel
import com.example.viewmodel.TutorTab
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

private data class SessionLogTarget(
    val batch: BatchEntity,
    val date: CalendarDate,
    val topic: String,
    val homework: String,
    val homeworkStatus: HomeworkStatus,
    val images: List<String> = emptyList(),
    val originalKb: Int = 0,
    val compressedKb: Int = 0,
    val imageCleared: Boolean = false
)

private data class StudentAnswerTarget(
    val log: SessionLogEntity,
    val existingSubmission: HomeworkSubmissionEntity?
)

private data class CloudAnswerTarget(
    val log: CloudSessionLog,
    val batchName: String,
    val existingSubmission: CloudSubmission?
)

private data class ImagePreviewTarget(
    val title: String,
    val subtitle: String,
    val images: List<String>,
    val initialIndex: Int = 0
)

private data class PayFeesTarget(
    val monthKey: String,
    val amountDue: Double,
    val billingMode: BillingMode,
    val attendedClasses: Int,
    val ratePerClass: Double,
    val feeStatus: FeeStatus,
    val latestClaim: CloudPaymentClaim?
)

@Composable
fun TutorPulseApp(incomingInviteCode: String? = null) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val authManager = remember(application) { GoogleAuthManager(application) }
    val cloudRepo = remember(application) { CloudSyncRepository(application) }

    var currentUser by remember { mutableStateOf(authManager.currentUser()) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    DisposableEffect(authManager) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        authManager.addAuthStateListener(listener)
        currentUser = authManager.currentUser()
        onDispose {
            authManager.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(Unit) {
        if (authManager.currentUser() == null) {
            isSigningIn = true
            try {
                val signedIn = authManager.attemptSilentSignIn(context)
                if (signedIn != null) {
                    currentUser = signedIn
                }
            } finally {
                isSigningIn = false
            }
        }
    }

    val user = currentUser
    if (user == null) {
        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars
        ) { innerPadding ->
            GoogleAuthScreen(
                isSigningIn = isSigningIn,
                errorMessage = authError,
                onGoogleSignInClick = {
                    if (isSigningIn) return@GoogleAuthScreen
                    scope.launch {
                        isSigningIn = true
                        authError = null
                        try {
                            when (val result = authManager.signInInteractive(context)) {
                                is AuthResult.Success -> {
                                    authError = null
                                    currentUser = result.user
                                }
                                AuthResult.Cancelled -> authError = null
                                is AuthResult.Error -> authError = result.message
                            }
                        } finally {
                            isSigningIn = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    } else {
        key(user.uid) {
            val viewModel: TuitionViewModel = viewModel(
                key = user.uid,
                factory = TuitionViewModel.provideFactory(application, user.uid, cloudRepo)
            )
            AuthenticatedTutorPulseWorkspace(
                viewModel = viewModel,
                incomingInviteCode = incomingInviteCode,
                onGoogleSignOut = {
                    scope.launch {
                        authManager.signOut()
                        currentUser = authManager.currentUser()
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedTutorPulseWorkspace(
    viewModel: TuitionViewModel,
    incomingInviteCode: String?,
    onGoogleSignOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Dialog / Modal state
    var showBatchDialog by remember { mutableStateOf(false) }
    var editingBatch by remember { mutableStateOf<BatchEntity?>(null) }
    var linkEditBatch by remember { mutableStateOf<BatchEntity?>(null) }
    var showStudentDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var defaultStudentBatchId by remember { mutableStateOf<Long?>(null) }
    var sessionLogTarget by remember { mutableStateOf<SessionLogTarget?>(null) }
    var studentAnswerTarget by remember { mutableStateOf<StudentAnswerTarget?>(null) }
    var cloudAnswerTarget by remember { mutableStateOf<CloudAnswerTarget?>(null) }
    var imagePreviewTarget by remember { mutableStateOf<ImagePreviewTarget?>(null) }
    var showChangeCredentialsDialog by remember { mutableStateOf(false) }
    var showAcademySettingsDialog by remember { mutableStateOf(false) }
    var showSendReminderDialog by remember { mutableStateOf(false) }
    var reminderTargetBatchId by remember { mutableStateOf<Long?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var payFeesTarget by remember { mutableStateOf<PayFeesTarget?>(null) }

    // Notifications Permission & Live Local Alerts
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val requestNotificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }
    val sessionStartMs = remember { System.currentTimeMillis() }
    val seenNotificationIds = remember { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(incomingInviteCode) {
        viewModel.handleIncomingInviteCode(incomingInviteCode)
    }

    LaunchedEffect(
        uiState.cloudNotifications,
        uiState.appMode,
        uiState.academySettings.systemAlertsEnabled
    ) {
        val currentIds = uiState.cloudNotifications.map { it.id }.toSet()
        if (uiState.appMode == AppMode.STUDENT &&
            uiState.academySettings.systemAlertsEnabled &&
            hasNotificationPermission
        ) {
            uiState.cloudNotifications.forEach { notif ->
                val createdMs = notif.createdAt?.toDate()?.time ?: Long.MAX_VALUE
                if (notif.id !in seenNotificationIds.value && createdMs > sessionStartMs) {
                    NotificationHelper.showNotification(
                        context = context,
                        notificationKey = notif.id,
                        title = notif.title,
                        body = notif.message
                    )
                }
            }
        }
        if (currentIds.isNotEmpty()) {
            seenNotificationIds.value = seenNotificationIds.value + currentIds
        }
    }

    // Pending SAF Export Content
    var pendingCsvContent by remember { mutableStateOf("") }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null && pendingCsvContent.isNotEmpty()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingCsvContent.toByteArray(Charsets.UTF_8))
                }
                scope.launch { snackbarHostState.showSnackbar("CSV report saved") }
            } catch (e: Exception) {
                scope.launch { snackbarHostState.showSnackbar("Failed to save CSV: ${e.message}") }
            }
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar("Offline JSON backup saved")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Backup failed: ${e.message}")
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                    if (!json.isNullOrBlank()) {
                        viewModel.restoreBackupJson(json)
                    } else {
                        snackbarHostState.showSnackbar("Selected file is empty")
                    }
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Could not read backup file: ${e.message}")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = uiState.appMode == AppMode.STUDENT || uiState.activeTab != TutorTab.DASHBOARD) {
        if (uiState.appMode == AppMode.STUDENT) {
            if (uiState.joinedCloudState?.joinedAcademy != null && uiState.studentTab != StudentTab.DASHBOARD) {
                viewModel.setStudentTab(StudentTab.DASHBOARD)
            } else {
                viewModel.setAppMode(AppMode.TUTOR)
            }
        } else {
            viewModel.setActiveTab(TutorTab.DASHBOARD)
        }
    }

    val joinLiveClassAction: (BatchEntity) -> Unit = { batch ->
        val launched = IntentHelper.openMeetingLink(context, batch.meetingLink)
        if (!launched) {
            Toast.makeText(context, "Please save a valid Google Meet or Zoom link first", Toast.LENGTH_SHORT).show()
        }
    }

    val copyMeetingLinkAction: (BatchEntity) -> Unit = { batch ->
        if (batch.meetingLink.isBlank()) {
            scope.launch { snackbarHostState.showSnackbar("No meeting link saved for ${batch.name}") }
        } else {
            IntentHelper.copyToClipboard(context, "Live Class Link", IntentHelper.normalizeMeetingUrl(batch.meetingLink))
            scope.launch { snackbarHostState.showSnackbar("Meeting link copied") }
        }
    }

    val copyAcademyCodeAction: (String) -> Unit = { code ->
        IntentHelper.copyToClipboard(context, "Academy Code", code)
        scope.launch { snackbarHostState.showSnackbar("Academy Code $code copied") }
    }

    val shareAcademyCodeAction: (String) -> Unit = { code ->
        val inviteText = IntentHelper.buildAcademyInviteMessage(uiState.academySettings.academyName, code)
        IntentHelper.shareOnWhatsApp(context, inviteText, "Share Academy Invite")
    }

    val showTutorNav = uiState.appMode == AppMode.TUTOR && uiState.isTutorAuthenticated
    val showStudentNav = uiState.appMode == AppMode.STUDENT && uiState.joinedCloudState?.joinedAcademy != null

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideScreen = maxWidth >= 840.dp
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TutorPulseTopBar(
                    appMode = uiState.appMode,
                    onModeChange = viewModel::setAppMode,
                    showLockTutor = showTutorNav,
                    onLockTutor = viewModel::lockTutorSession,
                    unreadNotificationsCount = uiState.unreadNotificationsCount,
                    onNotificationsClick = {
                        showNotificationsSheet = true
                        viewModel.markNotificationsRead()
                    },
                    onGoogleSignOut = onGoogleSignOut
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    if (showTutorNav) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            TutorTab.entries.forEach { tab ->
                                val selected = uiState.activeTab == tab
                                val (filledIcon, outlinedIcon) = tabIcons(tab)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.setActiveTab(tab) },
                                    icon = { Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.label) },
                                    label = { Text(text = tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    } else if (showStudentNav) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            StudentTab.entries.forEach { tab ->
                                val selected = uiState.studentTab == tab
                                val (filledIcon, outlinedIcon) = studentTabIcons(tab)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.setStudentTab(tab) },
                                    icon = { Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.label) },
                                    label = { Text(text = tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("student_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    if (showTutorNav) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            TutorTab.entries.forEach { tab ->
                                val selected = uiState.activeTab == tab
                                val (filledIcon, outlinedIcon) = tabIcons(tab)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.setActiveTab(tab) },
                                    icon = { Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    } else if (showStudentNav) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            StudentTab.entries.forEach { tab ->
                                val selected = uiState.studentTab == tab
                                val (filledIcon, outlinedIcon) = studentTabIcons(tab)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.setStudentTab(tab) },
                                    icon = { Icon(if (selected) filledIcon else outlinedIcon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("student_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isWideScreen) 1100.dp else 720.dp)

                    if (uiState.appMode == AppMode.STUDENT) {
                        StudentPortalScreen(
                            uiState = uiState,
                            onJoinCloudAcademy = { code, name ->
                                viewModel.joinCloudAcademy(code, name)
                            },
                            onSelectStudentTab = viewModel::setStudentTab,
                            onSelectCloudBatch = viewModel::selectStudentCloudBatch,
                            onLeaveCloudAcademy = viewModel::leaveCloudAcademy,
                            onOpenCloudAnswerDialog = { log, existingSub ->
                                val bName = uiState.joinedCloudState?.cloudBatches
                                    ?.firstOrNull { it.id == log.batchId }?.name ?: "Class"
                                cloudAnswerTarget = CloudAnswerTarget(log, bName, existingSub)
                            },
                            onOpenPayFees = { mKey, amtDue, bMode, attended, rate, fStatus, claim ->
                                payFeesTarget = PayFeesTarget(
                                    monthKey = mKey,
                                    amountDue = amtDue,
                                    billingMode = bMode,
                                    attendedClasses = attended,
                                    ratePerClass = rate,
                                    feeStatus = fStatus,
                                    latestClaim = claim
                                )
                            },
                            onLoginWithName = viewModel::loginStudentByName,
                            onSelectMatchedStudent = viewModel::selectMatchedStudent,
                            onLogoutStudent = viewModel::logoutStudent,
                            onJoinLiveClass = joinLiveClassAction,
                            onCopyMeetingLink = copyMeetingLinkAction,
                            onOpenAnswerDialog = { log, existingSub ->
                                studentAnswerTarget = StudentAnswerTarget(log, existingSub)
                            },
                            onPreviewImages = { title, subtitle, images, idx ->
                                imagePreviewTarget = ImagePreviewTarget(title, subtitle, images, idx)
                            },
                            onSwitchToTutor = { viewModel.setAppMode(AppMode.TUTOR) },
                            modifier = contentModifier
                        )
                    } else if (!uiState.isTutorAuthenticated) {
                        TutorAuthScreen(
                            isConfigured = uiState.isTutorConfigured,
                            configuredTutorId = uiState.configuredTutorId,
                            errorMessage = uiState.tutorAuthError,
                            onSetupCredentials = viewModel::setupTutorCredentials,
                            onLogin = viewModel::loginTutor,
                            onSwitchToStudentMode = { viewModel.setAppMode(AppMode.STUDENT) },
                            modifier = contentModifier
                        )
                    } else {
                        when (uiState.activeTab) {
                            TutorTab.DASHBOARD -> {
                                DashboardScreen(
                                    uiState = uiState,
                                    isWideScreen = isWideScreen,
                                    onSelectDate = viewModel::selectCalendarDate,
                                    onShiftCalendarMonth = viewModel::shiftCalendarMonth,
                                    onOpenAttendance = viewModel::openAttendanceFor,
                                    onJoinLiveClass = joinLiveClassAction,
                                    onCopyMeetingLink = copyMeetingLinkAction,
                                    onShareWhatsApp = { summary ->
                                        val msg = ExportFormatter.buildLiveClassWhatsAppMessage(
                                            batch = summary.batch,
                                            topic = summary.topicTaught,
                                            homework = summary.homeworkAssigned
                                        )
                                        IntentHelper.shareOnWhatsApp(context, msg, "Share Class Link")
                                    },
                                    onEditMeetingLink = { batch -> linkEditBatch = batch },
                                    onOpenSessionLog = { summary ->
                                        val imgs = summary.homeworkImages.ifEmpty {
                                            if (summary.homeworkImageBase64.isNotBlank()) listOf(summary.homeworkImageBase64) else emptyList()
                                        }
                                        sessionLogTarget = SessionLogTarget(
                                            batch = summary.batch,
                                            date = uiState.selectedDate,
                                            topic = summary.topicTaught,
                                            homework = summary.homeworkAssigned,
                                            homeworkStatus = summary.homeworkStatus,
                                            images = imgs,
                                            originalKb = summary.homeworkImageOriginalKb,
                                            compressedKb = summary.homeworkImageCompressedKb,
                                            imageCleared = summary.homeworkImageCleared
                                        )
                                    },
                                    onToggleCancelled = { bId, date, cancelled ->
                                        viewModel.toggleClassCancelled(bId, date, cancelled)
                                    },
                                    onCreateBatchClick = {
                                        editingBatch = null
                                        showBatchDialog = true
                                    },
                                    onLoadSampleData = viewModel::loadSampleData,
                                    onSyncCloudNow = { viewModel.syncWorkspaceToCloud(quiet = false) },
                                    onCopyAcademyCode = copyAcademyCodeAction,
                                    onShareAcademyCode = shareAcademyCodeAction,
                                    onOpenAcademySettings = { showAcademySettingsDialog = true },
                                    onOpenSendAlert = {
                                        reminderTargetBatchId = null
                                        showSendReminderDialog = true
                                    },
                                    modifier = contentModifier
                                )
                            }

                            TutorTab.ATTENDANCE -> {
                                AttendanceScreen(
                                    uiState = uiState,
                                    onSelectBatch = viewModel::setAttendanceBatch,
                                    onSelectDate = viewModel::setAttendanceDate,
                                    onMarkStatus = viewModel::markStudentAttendance,
                                    onMarkAllPresent = viewModel::markAllPresent,
                                    onToggleCancelled = { bId, date, cancelled ->
                                        viewModel.toggleClassCancelled(bId, date, cancelled)
                                    },
                                    onOpenSessionLog = { batch, date, topic, hw, hwStatus ->
                                        val existingLog = uiState.sessionLogs.firstOrNull {
                                            it.batchId == batch.id && it.dateIso == date.toIso()
                                        }
                                        sessionLogTarget = SessionLogTarget(
                                            batch = batch,
                                            date = date,
                                            topic = topic,
                                            homework = hw,
                                            homeworkStatus = hwStatus,
                                            images = existingLog?.allHomeworkImages().orEmpty(),
                                            originalKb = existingLog?.homeworkImageOriginalKb ?: 0,
                                            compressedKb = existingLog?.homeworkImageCompressedKb ?: 0,
                                            imageCleared = existingLog?.homeworkImageCleared ?: false
                                        )
                                    },
                                    onOpenStudentHistory = viewModel::openStudentHistory,
                                    onCreateBatchClick = {
                                        editingBatch = null
                                        showBatchDialog = true
                                    },
                                    onAddStudentClick = { batchId ->
                                        editingStudent = null
                                        defaultStudentBatchId = batchId
                                        showStudentDialog = true
                                    },
                                    modifier = contentModifier
                                )
                            }

                            TutorTab.BATCHES -> {
                                BatchesScreen(
                                    uiState = uiState,
                                    onCreateBatchClick = {
                                        editingBatch = null
                                        showBatchDialog = true
                                    },
                                    onEditBatchClick = { batch ->
                                        editingBatch = batch
                                        showBatchDialog = true
                                    },
                                    onDeleteBatch = viewModel::deleteBatch,
                                    onAddStudentToBatch = { batchId ->
                                        editingStudent = null
                                        defaultStudentBatchId = batchId
                                        showStudentDialog = true
                                    },
                                    onOpenAttendance = viewModel::openAttendanceFor,
                                    onJoinLiveClass = joinLiveClassAction,
                                    onCopyMeetingLink = copyMeetingLinkAction,
                                    onShareWhatsApp = { batch ->
                                        val latestLog = uiState.sessionLogs
                                            .firstOrNull { it.batchId == batch.id && it.topicTaught.isNotBlank() }
                                        val msg = ExportFormatter.buildLiveClassWhatsAppMessage(
                                            batch = batch,
                                            topic = latestLog?.topicTaught,
                                            homework = latestLog?.homeworkAssigned
                                        )
                                        IntentHelper.shareOnWhatsApp(context, msg, "Share Class Link")
                                    },
                                    onEditMeetingLink = { batch -> linkEditBatch = batch },
                                    onNotifyBatch = { batch ->
                                        reminderTargetBatchId = batch.id
                                        showSendReminderDialog = true
                                    },
                                    modifier = contentModifier
                                )
                            }

                            TutorTab.STUDENTS -> {
                                StudentsScreen(
                                    uiState = uiState,
                                    onAddStudentClick = {
                                        editingStudent = null
                                        defaultStudentBatchId = uiState.studentBatchFilterId
                                        showStudentDialog = true
                                    },
                                    onEditStudentClick = { st ->
                                        editingStudent = st
                                        defaultStudentBatchId = st.batchId
                                        showStudentDialog = true
                                    },
                                    onCreateBatchClick = {
                                        editingBatch = null
                                        showBatchDialog = true
                                    },
                                    onSearchQueryChange = viewModel::setStudentSearchQuery,
                                    onFeeFilterChange = viewModel::setFeeFilter,
                                    onBatchFilterChange = viewModel::setStudentBatchFilter,
                                    onShiftFeeMonth = viewModel::shiftFeeMonth,
                                    onSetFeeStatus = viewModel::setFeeStatus,
                                    onShareFeeReminder = { item ->
                                        val msg = ExportFormatter.buildFeeReminderMessage(
                                            student = item.student,
                                            batchName = item.batch?.name ?: "Tuition",
                                            monthTitle = uiState.feeMonth.displayTitle(),
                                            amount = item.feeAmount,
                                            status = item.feeStatus
                                        )
                                        IntentHelper.shareOnWhatsApp(context, msg, "Send Fee Update")
                                    },
                                    onInspectStudent = viewModel::openStudentHistory,
                                    onReviewPaymentClaim = { claim, approve ->
                                        viewModel.approveOrRejectPaymentClaim(claim, approve)
                                    },
                                    onPreviewImages = { title, subtitle, images, idx ->
                                        imagePreviewTarget = ImagePreviewTarget(title, subtitle, images, idx)
                                    },
                                    modifier = contentModifier
                                )
                            }

                            TutorTab.REPORTS -> {
                                ReportsScreen(
                                    uiState = uiState,
                                    onSaveBatchCsv = { batch, month ->
                                        pendingCsvContent = viewModel.generateBatchCsv(batch, month)
                                        val safeName = batch.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        createCsvLauncher.launch("attendance_${safeName}_${month.toKey()}.csv")
                                    },
                                    onShareBatchCsv = { batch, month ->
                                        val csv = viewModel.generateBatchCsv(batch, month)
                                        val safeName = batch.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        IntentHelper.shareCsvFile(context, "attendance_${safeName}_${month.toKey()}.csv", csv)
                                    },
                                    onShareBatchWhatsApp = { batch, month ->
                                        val report = viewModel.generateBatchWhatsAppReport(batch, month)
                                        IntentHelper.shareOnWhatsApp(context, report, "Share Monthly Report")
                                    },
                                    onSaveStudentCsv = { student, month ->
                                        pendingCsvContent = viewModel.generateStudentCsv(student, month)
                                        val safeName = student.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        createCsvLauncher.launch("attendance_${safeName}_${month.toKey()}.csv")
                                    },
                                    onShareStudentCsv = { student, month ->
                                        val csv = viewModel.generateStudentCsv(student, month)
                                        val safeName = student.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        IntentHelper.shareCsvFile(context, "attendance_${safeName}_${month.toKey()}.csv", csv)
                                    },
                                    onShareStudentWhatsApp = { student, month ->
                                        val report = viewModel.generateStudentWhatsAppReport(student, month)
                                        IntentHelper.shareOnWhatsApp(context, report, "Share Student Report")
                                    },
                                    onExportJsonBackup = {
                                        createBackupLauncher.launch("tutorpulse_backup_${CalendarDate.today().toIso()}.json")
                                    },
                                    onRestoreJsonBackup = {
                                        restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                    },
                                    onLoadSampleData = viewModel::loadSampleData,
                                    onAddOrEditLog = { batch, date, existing ->
                                        sessionLogTarget = SessionLogTarget(
                                            batch = batch,
                                            date = date,
                                            topic = existing?.topicTaught ?: "",
                                            homework = existing?.homeworkAssigned ?: "",
                                            homeworkStatus = existing?.let { HomeworkStatus.fromString(it.homeworkStatus) }
                                                ?: HomeworkStatus.ASSIGNED,
                                            images = existing?.allHomeworkImages().orEmpty(),
                                            originalKb = existing?.homeworkImageOriginalKb ?: 0,
                                            compressedKb = existing?.homeworkImageCompressedKb ?: 0,
                                            imageCleared = existing?.homeworkImageCleared ?: false
                                        )
                                    },
                                    onDeleteLog = viewModel::deleteSessionLog,
                                    onClearLogImage = viewModel::clearLogHomeworkImage,
                                    onCheckSubmission = viewModel::markSubmissionChecked,
                                    onCheckCloudSubmission = viewModel::markCloudSubmissionChecked,
                                    onLinkCloudEnrollment = viewModel::linkCloudEnrollmentManually,
                                    onSyncCloudNow = { viewModel.syncWorkspaceToCloud(quiet = false) },
                                    onCopyAcademyCode = copyAcademyCodeAction,
                                    onShareAcademyCode = shareAcademyCodeAction,
                                    onOpenAcademySettings = { showAcademySettingsDialog = true },
                                    onOpenSendAlert = {
                                        reminderTargetBatchId = null
                                        showSendReminderDialog = true
                                    },
                                    onClearAllCheckedStorage = viewModel::clearAllCheckedStorage,
                                    onPreviewImages = { title, subtitle, images, idx ->
                                        imagePreviewTarget = ImagePreviewTarget(title, subtitle, images, idx)
                                    },
                                    onOpenChangeCredentials = { showChangeCredentialsDialog = true },
                                    onLockTutorSession = viewModel::lockTutorSession,
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Sheets
    if (showBatchDialog) {
        BatchEditorDialog(
            initialBatch = editingBatch,
            onDismiss = { showBatchDialog = false },
            onSave = { name, subject, days, timeSlot, link, fee, billingMode, perClassRate, colorIdx ->
                viewModel.saveBatch(
                    existingId = editingBatch?.id ?: 0L,
                    name = name,
                    subject = subject,
                    days = days,
                    timeSlot = timeSlot,
                    meetingLink = link,
                    defaultMonthlyFee = fee,
                    billingMode = billingMode,
                    perClassRate = perClassRate,
                    colorIndex = colorIdx
                )
                showBatchDialog = false
            }
        )
    }

    linkEditBatch?.let { batch ->
        EditMeetingLinkDialog(
            batch = batch,
            onDismiss = { linkEditBatch = null },
            onSave = { newLink, notifyStudents ->
                viewModel.updateMeetingLink(batch.id, newLink, notifyStudents)
                linkEditBatch = null
            }
        )
    }

    if (showStudentDialog && uiState.batches.isNotEmpty()) {
        StudentEditorDialog(
            batches = uiState.batches,
            initialStudent = editingStudent,
            defaultBatchId = defaultStudentBatchId,
            onDismiss = { showStudentDialog = false },
            onSave = { batchId, name, phone, fee, billingMode, perClassRate ->
                viewModel.saveStudent(
                    existingId = editingStudent?.id ?: 0L,
                    batchId = batchId,
                    name = name,
                    phone = phone,
                    monthlyFee = fee,
                    billingMode = billingMode,
                    perClassRate = perClassRate
                )
                showStudentDialog = false
            }
        )
    }

    sessionLogTarget?.let { target ->
        SessionLogDialog(
            batchName = target.batch.name,
            date = target.date,
            initialTopic = target.topic,
            initialHomework = target.homework,
            initialHomeworkStatus = target.homeworkStatus,
            initialImages = target.images,
            initialOriginalKb = target.originalKb,
            initialCompressedKb = target.compressedKb,
            initialImageCleared = target.imageCleared,
            onPreviewImages = { title, subtitle, images, idx ->
                imagePreviewTarget = ImagePreviewTarget(title, subtitle, images, idx)
            },
            onDismiss = { sessionLogTarget = null },
            onSave = { topic, hw, status, images, origKb, compKb, cleared, notifyStudents ->
                viewModel.saveSessionLog(
                    batchId = target.batch.id,
                    date = target.date,
                    topicTaught = topic,
                    homeworkAssigned = hw,
                    homeworkStatus = status,
                    homeworkImages = images,
                    homeworkImageOriginalKb = origKb,
                    homeworkImageCompressedKb = compKb,
                    homeworkImageCleared = cleared,
                    notifyStudents = notifyStudents
                )
                sessionLogTarget = null
            }
        )
    }

    studentAnswerTarget?.let { target ->
        val batchName = uiState.batches.firstOrNull { it.id == target.log.batchId }?.name ?: "Class"
        val batchStudents = uiState.students.filter { it.isActive && it.batchId == target.log.batchId }
        val dateLabel = CalendarDate.fromIso(target.log.dateIso)?.displayShort() ?: target.log.dateIso
        StudentAnswerDialog(
            batchName = batchName,
            dateLabel = dateLabel,
            homeworkText = target.log.homeworkAssigned,
            students = batchStudents,
            initialStudentId = uiState.loggedInStudentId ?: uiState.portalStudentId,
            existingSubmission = target.existingSubmission,
            onPreviewImages = { title, subtitle, images, idx ->
                imagePreviewTarget = ImagePreviewTarget(title, subtitle, images, idx)
            },
            onDismiss = { studentAnswerTarget = null },
            onSubmit = { studentId, answerText, images, origKb, compKb ->
                viewModel.submitHomeworkAnswer(
                    sessionLogId = target.log.id,
                    studentId = studentId,
                    answerText = answerText,
                    answerImages = images,
                    imageOriginalKb = origKb,
                    imageCompressedKb = compKb
                )
                studentAnswerTarget = null
            }
        )
    }

    cloudAnswerTarget?.let { target ->
        val dateLabel = CalendarDate.fromIso(target.log.dateIso)?.displayShort() ?: target.log.dateIso
        val sName = uiState.cloudStudentName.ifBlank { "Student" }
        CloudStudentAnswerDialog(
            batchName = target.batchName,
            dateLabel = dateLabel,
            homeworkText = target.log.homeworkAssigned,
            studentName = sName,
            existingSubmission = target.existingSubmission,
            onPreviewImages = { title, subtitle, images, idx ->
                imagePreviewTarget = ImagePreviewTarget(title, subtitle, images, idx)
            },
            onDismiss = { cloudAnswerTarget = null },
            onSubmit = { answerText, imagesBase64, origKb, compKb ->
                viewModel.submitCloudHomeworkAnswer(
                    sessionLogId = target.log.id,
                    answerText = answerText,
                    answerImages = imagesBase64,
                    imageOriginalKb = origKb,
                    imageCompressedKb = compKb
                )
                cloudAnswerTarget = null
            }
        )
    }

    imagePreviewTarget?.let { preview ->
        ZoomableImageGalleryDialog(
            title = preview.title,
            subtitle = preview.subtitle,
            images = preview.images,
            initialIndex = preview.initialIndex,
            onDismiss = { imagePreviewTarget = null }
        )
    }

    uiState.inspectedStudentDetail?.let { detail ->
        StudentHistoryBottomSheet(
            detail = detail,
            onDismiss = viewModel::closeStudentHistory,
            onShiftMonth = viewModel::shiftStudentHistoryMonth,
            onChangeFeeStatus = { fs ->
                viewModel.setFeeStatus(
                    studentId = detail.student.id,
                    monthKey = uiState.feeMonth.toKey(),
                    amount = detail.currentFeeAmount,
                    status = fs
                )
            },
            onShareWhatsAppSummary = {
                val msg = viewModel.generateStudentWhatsAppReport(detail.student, detail.month)
                IntentHelper.shareOnWhatsApp(context, msg, "Share Student Attendance")
            },
            onShareFeeReminder = {
                val msg = ExportFormatter.buildFeeReminderMessage(
                    student = detail.student,
                    batchName = detail.batch?.name ?: "Tuition",
                    monthTitle = uiState.feeMonth.displayTitle(),
                    amount = detail.currentFeeAmount,
                    status = detail.currentFeeStatus
                )
                IntentHelper.shareOnWhatsApp(context, msg, "Send Fee Reminder")
            },
            onDeleteStudent = { viewModel.deleteStudent(detail.student) }
        )
    }

    if (showChangeCredentialsDialog) {
        ChangeTutorCredentialsDialog(
            currentTutorId = uiState.configuredTutorId ?: "",
            onDismiss = { showChangeCredentialsDialog = false },
            onSave = { currentPass, newId, newPass ->
                viewModel.updateTutorCredentials(currentPass, newId, newPass)
                showChangeCredentialsDialog = false
            }
        )
    }

    if (showAcademySettingsDialog) {
        AcademySettingsDialog(
            initialSettings = uiState.academySettings,
            onDismiss = { showAcademySettingsDialog = false },
            onSave = { updated ->
                viewModel.saveAcademySettings(updated)
                showAcademySettingsDialog = false
            }
        )
    }

    if (showSendReminderDialog) {
        SendReminderDialog(
            batches = uiState.batches.filter { it.isActive },
            initialBatchId = reminderTargetBatchId,
            onDismiss = { showSendReminderDialog = false },
            onSend = { title, message, category, batchId ->
                viewModel.sendNotification(title, message, category, batchId)
                showSendReminderDialog = false
            }
        )
    }

    if (showNotificationsSheet) {
        NotificationCenterBottomSheet(
            notifications = uiState.cloudNotifications,
            systemAlertsEnabled = uiState.academySettings.systemAlertsEnabled,
            hasNotificationPermission = hasNotificationPermission,
            onToggleSystemAlerts = viewModel::updateSystemAlertsEnabled,
            onRequestPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestNotificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    hasNotificationPermission = true
                }
            },
            onMarkAllRead = viewModel::markNotificationsRead,
            onDismiss = { showNotificationsSheet = false }
        )
    }

    payFeesTarget?.let { target ->
        val academy = uiState.joinedCloudState?.joinedAcademy
        StudentPayFeesBottomSheet(
            academyName = academy?.academyName ?: "Bindu's Academy",
            upiId = academy?.upiId ?: "",
            paymentQrBase64 = academy?.paymentQrBase64 ?: "",
            monthKey = target.monthKey,
            amountDue = target.amountDue,
            billingMode = target.billingMode,
            attendedClasses = target.attendedClasses,
            ratePerClass = target.ratePerClass,
            feeStatus = target.feeStatus,
            latestClaim = target.latestClaim,
            isBusy = uiState.isCloudBusy,
            onPreviewQr = { qrBase64 ->
                imagePreviewTarget = ImagePreviewTarget(
                    title = "Academy Payment QR",
                    subtitle = academy?.academyName ?: "Bindu's Academy",
                    images = listOf(qrBase64),
                    initialIndex = 0
                )
            },
            onSubmitClaim = { mKey, amt, upiUsed, note, proofB64 ->
                viewModel.submitStudentPaymentClaim(mKey, amt, upiUsed, note, proofB64)
            },
            onDismiss = { payFeesTarget = null }
        )
    }
}

private fun tabIcons(tab: TutorTab): Pair<ImageVector, ImageVector> = when (tab) {
    TutorTab.DASHBOARD -> Icons.Filled.Dashboard to Icons.Outlined.Dashboard
    TutorTab.ATTENDANCE -> Icons.Filled.FactCheck to Icons.Outlined.FactCheck
    TutorTab.BATCHES -> Icons.Filled.Class to Icons.Outlined.Class
    TutorTab.STUDENTS -> Icons.Filled.Groups to Icons.Outlined.Groups
    TutorTab.REPORTS -> Icons.Filled.Assessment to Icons.Outlined.Assessment
}

private fun studentTabIcons(tab: StudentTab): Pair<ImageVector, ImageVector> = when (tab) {
    StudentTab.DASHBOARD -> Icons.Filled.Dashboard to Icons.Outlined.Dashboard
    StudentTab.ATTENDANCE -> Icons.Filled.FactCheck to Icons.Outlined.FactCheck
    StudentTab.HOMEWORK -> Icons.Filled.Assignment to Icons.Outlined.Assignment
    StudentTab.FEES -> Icons.Filled.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet
}
