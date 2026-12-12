package com.example.ui

import android.app.Application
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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.Assessment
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
import com.example.data.cloud.CloudSessionLog
import com.example.data.cloud.CloudSubmission
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.GoogleAuthManager
import com.example.data.local.BatchEntity
import com.example.data.local.HomeworkStatus
import com.example.data.local.HomeworkSubmissionEntity
import com.example.data.local.SessionLogEntity
import com.example.data.local.StudentEntity
import com.example.ui.components.BatchEditorDialog
import com.example.ui.components.CloudStudentAnswerDialog
import com.example.ui.components.EditMeetingLinkDialog
import com.example.ui.components.SessionLogDialog
import com.example.ui.components.StudentAnswerDialog
import com.example.ui.components.StudentEditorDialog
import com.example.ui.components.StudentHistoryBottomSheet
import com.example.ui.components.TutorPulseTopBar
import com.example.ui.components.ZoomableImageDialog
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
import com.example.viewmodel.AppMode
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
    val imageBase64: String = "",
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
    val base64: String
)

@Composable
fun TutorPulseApp() {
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
            viewModel.setAppMode(AppMode.TUTOR)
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
        IntentHelper.copyToClipboard(context, "Bindu's Academy Code", code)
        scope.launch { snackbarHostState.showSnackbar("Academy Code $code copied") }
    }

    val shareAcademyCodeAction: (String) -> Unit = { code ->
        val inviteText = "Join Bindu's Academy in the app!\nOpen Student Portal -> Enter Academy Code: $code"
        IntentHelper.shareOnWhatsApp(context, inviteText, "Share Academy Code")
    }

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
                    showLockTutor = uiState.appMode == AppMode.TUTOR && uiState.isTutorAuthenticated,
                    onLockTutor = viewModel::lockTutorSession,
                    onGoogleSignOut = onGoogleSignOut
                )
            },
            bottomBar = {
                if (uiState.appMode == AppMode.TUTOR && uiState.isTutorAuthenticated && !useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TutorTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            val (filledIcon, outlinedIcon) = tabIcons(tab)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.setActiveTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(text = tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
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
                if (uiState.appMode == AppMode.TUTOR && uiState.isTutorAuthenticated && useNavRail) {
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
                                icon = {
                                    Icon(
                                        imageVector = if (selected) filledIcon else outlinedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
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
                            onJoinCloudAcademy = viewModel::joinCloudAcademy,
                            onLeaveCloudAcademy = viewModel::leaveCloudAcademy,
                            onOpenCloudAnswerDialog = { log, existingSub ->
                                val bName = uiState.joinedCloudState?.cloudBatches
                                    ?.firstOrNull { it.id == log.batchId }?.name ?: "Class"
                                cloudAnswerTarget = CloudAnswerTarget(log, bName, existingSub)
                            },
                            onLoginWithName = viewModel::loginStudentByName,
                            onSelectMatchedStudent = viewModel::selectMatchedStudent,
                            onLogoutStudent = viewModel::logoutStudent,
                            onJoinLiveClass = joinLiveClassAction,
                            onCopyMeetingLink = copyMeetingLinkAction,
                            onOpenAnswerDialog = { log, existingSub ->
                                studentAnswerTarget = StudentAnswerTarget(log, existingSub)
                            },
                            onPreviewImage = { title, subtitle, base64 ->
                                imagePreviewTarget = ImagePreviewTarget(title, subtitle, base64)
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
                                        sessionLogTarget = SessionLogTarget(
                                            batch = summary.batch,
                                            date = uiState.selectedDate,
                                            topic = summary.topicTaught,
                                            homework = summary.homeworkAssigned,
                                            homeworkStatus = summary.homeworkStatus,
                                            imageBase64 = summary.homeworkImageBase64,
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
                                            imageBase64 = existingLog?.homeworkImageBase64 ?: "",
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
                                            imageBase64 = existing?.homeworkImageBase64 ?: "",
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
                                    onClearAllCheckedStorage = viewModel::clearAllCheckedStorage,
                                    onPreviewImage = { title, subtitle, base64 ->
                                        imagePreviewTarget = ImagePreviewTarget(title, subtitle, base64)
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
            onSave = { name, subject, days, timeSlot, link, fee, colorIdx ->
                viewModel.saveBatch(
                    existingId = editingBatch?.id ?: 0L,
                    name = name,
                    subject = subject,
                    days = days,
                    timeSlot = timeSlot,
                    meetingLink = link,
                    defaultMonthlyFee = fee,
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
            onSave = { newLink ->
                viewModel.updateMeetingLink(batch.id, newLink)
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
            onSave = { batchId, name, phone, fee ->
                viewModel.saveStudent(
                    existingId = editingStudent?.id ?: 0L,
                    batchId = batchId,
                    name = name,
                    phone = phone,
                    monthlyFee = fee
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
            initialImageBase64 = target.imageBase64,
            initialOriginalKb = target.originalKb,
            initialCompressedKb = target.compressedKb,
            initialImageCleared = target.imageCleared,
            onPreviewImage = { title, subtitle, base64 ->
                imagePreviewTarget = ImagePreviewTarget(title, subtitle, base64)
            },
            onDismiss = { sessionLogTarget = null },
            onSave = { topic, hw, status, imgB64, origKb, compKb, cleared ->
                viewModel.saveSessionLog(
                    batchId = target.batch.id,
                    date = target.date,
                    topicTaught = topic,
                    homeworkAssigned = hw,
                    homeworkStatus = status,
                    homeworkImageBase64 = imgB64,
                    homeworkImageOriginalKb = origKb,
                    homeworkImageCompressedKb = compKb,
                    homeworkImageCleared = cleared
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
            onPreviewImage = { title, subtitle, base64 ->
                imagePreviewTarget = ImagePreviewTarget(title, subtitle, base64)
            },
            onDismiss = { studentAnswerTarget = null },
            onSubmit = { studentId, answerText, imgB64, origKb, compKb ->
                viewModel.submitHomeworkAnswer(
                    sessionLogId = target.log.id,
                    studentId = studentId,
                    answerText = answerText,
                    answerImageBase64 = imgB64,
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
            onPreviewImage = { title, subtitle, base64 ->
                imagePreviewTarget = ImagePreviewTarget(title, subtitle, base64)
            },
            onDismiss = { cloudAnswerTarget = null },
            onSubmit = { answerText, imgB64, origKb, compKb ->
                viewModel.submitCloudHomeworkAnswer(
                    sessionLogId = target.log.id,
                    answerText = answerText,
                    answerImageBase64 = imgB64,
                    imageOriginalKb = origKb,
                    imageCompressedKb = compKb
                )
                cloudAnswerTarget = null
            }
        )
    }

    imagePreviewTarget?.let { preview ->
        ZoomableImageDialog(
            title = preview.title,
            subtitle = preview.subtitle,
            imageBase64 = preview.base64,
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
            onDeleteStudent = {
                viewModel.deleteStudent(detail.student)
            }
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
}

private fun tabIcons(tab: TutorTab): Pair<ImageVector, ImageVector> {
    return when (tab) {
        TutorTab.DASHBOARD -> Icons.Filled.Dashboard to Icons.Outlined.Dashboard
        TutorTab.ATTENDANCE -> Icons.Filled.FactCheck to Icons.Outlined.FactCheck
        TutorTab.BATCHES -> Icons.Filled.Class to Icons.Outlined.Class
        TutorTab.STUDENTS -> Icons.Filled.Groups to Icons.Outlined.Groups
        TutorTab.REPORTS -> Icons.Filled.Assessment to Icons.Outlined.Assessment
    }
}
