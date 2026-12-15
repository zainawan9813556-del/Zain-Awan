package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.signOut
import com.example.data.firebase.SchoolRepository
import com.example.data.model.AppLanguage
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.preferences.LanguagePreferences
import com.example.localization.stringsFor
import com.example.ui.components.SchoolTopBanner
import com.example.ui.screens.AcademicsScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FeesScreen
import com.example.ui.screens.NoticesScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.theme.JinnahCrimson
import com.example.ui.theme.JinnahSchoolTheme
import com.example.ui.theme.JinnahSoftRose
import com.example.ui.theme.PureWhite
import com.example.viewmodel.SchoolViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_STUDENTS = "students"
const val ROUTE_ATTENDANCE = "attendance"
const val ROUTE_ACADEMICS = "academics"
const val ROUTE_FEES = "fees"
const val ROUTE_NOTICES = "notices"

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SchoolAppRoot()
        }
    }
}

@Composable
fun SchoolAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePreferences = remember(context) { LanguagePreferences(context.applicationContext) }
    val preLoginLang by languagePreferences.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.ENGLISH)
    var selectedLoginRole by remember { mutableStateOf(UserRole.STUDENT) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        val strings = stringsFor(preLoginLang)
        val layoutDirection = if (preLoginLang == AppLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            JinnahSchoolTheme(isUrdu = preLoginLang == AppLanguage.URDU) {
                AuthScreen(
                    strings = strings,
                    selectedRole = selectedLoginRole,
                    onRoleSelected = { selectedLoginRole = it },
                    onToggleLanguage = {
                        scope.launch {
                            val next = if (preLoginLang == AppLanguage.ENGLISH) AppLanguage.URDU else AppLanguage.ENGLISH
                            languagePreferences.setLanguage(next)
                        }
                    },
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                    }
                )
            }
        }
    } else {
        key(user.uid) {
            AuthenticatedSchoolApp(
                currentUserId = user.uid,
                initialPreferredRole = selectedLoginRole
            )
        }
    }
}

@Composable
private fun AuthenticatedSchoolApp(
    currentUserId: String,
    initialPreferredRole: UserRole
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SchoolViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SchoolViewModel(
                    repository = SchoolRepository(db),
                    languagePreferences = LanguagePreferences(app),
                    currentUserId = currentUserId,
                    initialPreferredRole = initialPreferredRole
                )
            }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeRole.collectAsStateWithLifecycle()
    val registeredRole by viewModel.registeredRole.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val examResultsState by viewModel.examResultsState.collectAsStateWithLifecycle()
    val homeworkState by viewModel.homeworkState.collectAsStateWithLifecycle()
    val homeworkCompletions by viewModel.homeworkCompletionsState.collectAsStateWithLifecycle()
    val feeRecordsState by viewModel.feeRecordsState.collectAsStateWithLifecycle()
    val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
    val allUsersState by viewModel.allUsersState.collectAsStateWithLifecycle()

    val strings = stringsFor(language)
    val layoutDirection = if (language == AppLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val destinations = remember(activeRole, strings) {
        when (activeRole) {
            UserRole.ADMIN -> listOf(
                NavDestination(ROUTE_DASHBOARD, strings.navDashboard, Icons.Default.Dashboard, "nav_dashboard"),
                NavDestination(ROUTE_STUDENTS, strings.navStudents, Icons.Default.Groups, "nav_students"),
                NavDestination(ROUTE_ATTENDANCE, strings.navAttendance, Icons.Default.FactCheck, "nav_attendance"),
                NavDestination(ROUTE_ACADEMICS, strings.navAcademics, Icons.AutoMirrored.Filled.MenuBook, "nav_academics"),
                NavDestination(ROUTE_FEES, strings.navFees, Icons.Default.AccountBalanceWallet, "nav_fees")
            )
            UserRole.TEACHER -> listOf(
                NavDestination(ROUTE_DASHBOARD, strings.navDashboard, Icons.Default.Dashboard, "nav_dashboard"),
                NavDestination(ROUTE_STUDENTS, strings.navStudents, Icons.Default.Groups, "nav_students"),
                NavDestination(ROUTE_ATTENDANCE, strings.navAttendance, Icons.Default.FactCheck, "nav_attendance"),
                NavDestination(ROUTE_ACADEMICS, strings.navAcademics, Icons.AutoMirrored.Filled.MenuBook, "nav_academics"),
                NavDestination(ROUTE_NOTICES, strings.navNotices, Icons.Default.Campaign, "nav_notices")
            )
            UserRole.STUDENT, UserRole.PARENT -> listOf(
                NavDestination(ROUTE_DASHBOARD, strings.navDashboard, Icons.Default.Dashboard, "nav_dashboard"),
                NavDestination(ROUTE_ATTENDANCE, strings.navAttendance, Icons.Default.FactCheck, "nav_attendance"),
                NavDestination(ROUTE_ACADEMICS, strings.navAcademics, Icons.AutoMirrored.Filled.MenuBook, "nav_academics"),
                NavDestination(ROUTE_FEES, strings.navFees, Icons.Default.AccountBalanceWallet, "nav_fees"),
                NavDestination(ROUTE_NOTICES, strings.navNotices, Icons.Default.Campaign, "nav_notices")
            )
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD
    val noticeCount = (noticesState as? UiState.Success)?.data?.size ?: 0

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        JinnahSchoolTheme(isUrdu = language == AppLanguage.URDU) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 700.dp

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        Column {
                            SchoolTopBanner(
                                strings = strings,
                                activeRole = activeRole,
                                isAdminAccount = registeredRole == UserRole.ADMIN,
                                noticeCount = noticeCount,
                                onOpenNotices = { navigateTo(ROUTE_NOTICES) },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onSwitchRole = { role ->
                                    viewModel.switchPortalRole(role)
                                    navigateTo(ROUTE_DASHBOARD)
                                },
                                onSignOut = {
                                    signOut(credentialManager, scope)
                                }
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = PureWhite,
                                modifier = Modifier.navigationBarsPadding()
                            ) {
                                destinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        modifier = Modifier.testTag(dest.testTag),
                                        icon = {
                                            if (dest.route == ROUTE_NOTICES && noticeCount > 0) {
                                                BadgedBox(badge = { Badge { Text(noticeCount.toString()) } }) {
                                                    Icon(dest.icon, contentDescription = dest.label)
                                                }
                                            } else {
                                                Icon(dest.icon, contentDescription = dest.label)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = JinnahCrimson,
                                            selectedTextColor = JinnahCrimson,
                                            indicatorColor = JinnahSoftRose
                                        )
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
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = PureWhite,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                destinations.forEach { dest ->
                                    NavigationRailItem(
                                        selected = currentRoute == dest.route,
                                        onClick = { navigateTo(dest.route) },
                                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                                        label = { Text(dest.label, maxLines = 1) }
                                    )
                                }
                                if (activeRole == UserRole.ADMIN) {
                                    NavigationRailItem(
                                        selected = currentRoute == ROUTE_NOTICES,
                                        onClick = { navigateTo(ROUTE_NOTICES) },
                                        icon = { Icon(Icons.Default.Campaign, contentDescription = strings.navNotices) },
                                        label = { Text(strings.navNotices, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_DASHBOARD
                            ) {
                                composable(ROUTE_DASHBOARD) {
                                    DashboardScreen(
                                        strings = strings,
                                        language = language,
                                        activeRole = activeRole,
                                        isBootstrappedAdmin = viewModel.isBootstrappedAdmin,
                                        isBusy = isBusy,
                                        userProfile = (userProfileState as? UiState.Success)?.data,
                                        studentsState = studentsState,
                                        attendanceState = attendanceState,
                                        examResultsState = examResultsState,
                                        homeworkState = homeworkState,
                                        feeRecordsState = feeRecordsState,
                                        noticesState = noticesState,
                                        allUsersState = allUsersState,
                                        onNavigateToStudents = { navigateTo(ROUTE_STUDENTS) },
                                        onNavigateToAttendance = { navigateTo(ROUTE_ATTENDANCE) },
                                        onNavigateToAcademics = { navigateTo(ROUTE_ACADEMICS) },
                                        onNavigateToFees = { navigateTo(ROUTE_FEES) },
                                        onNavigateToNotices = { navigateTo(ROUTE_NOTICES) },
                                        onSeedSampleData = { viewModel.seedSampleData() },
                                        onUpdateUserRole = { uid, role, email ->
                                            viewModel.updateUserRole(uid, role, email)
                                        }
                                    )
                                }
                                composable(ROUTE_STUDENTS) {
                                    StudentsScreen(
                                        strings = strings,
                                        language = language,
                                        activeRole = activeRole,
                                        studentsState = studentsState,
                                        onSaveStudent = { id, roll, nameEn, nameUr, father, cls, sec, admDate, phone, addr, status, asSelf ->
                                            viewModel.saveStudent(
                                                id, roll, nameEn, nameUr, father, cls, sec, admDate, phone, addr, status, asSelf
                                            )
                                        },
                                        onDeleteStudent = { viewModel.deleteStudent(it) }
                                    )
                                }
                                composable(ROUTE_ATTENDANCE) {
                                    AttendanceScreen(
                                        strings = strings,
                                        activeRole = activeRole,
                                        studentsState = studentsState,
                                        attendanceState = attendanceState,
                                        onMarkAttendance = { student, date, status, remarks ->
                                            viewModel.markAttendance(student, date, status, remarks)
                                        }
                                    )
                                }
                                composable(ROUTE_ACADEMICS) {
                                    AcademicsScreen(
                                        strings = strings,
                                        activeRole = activeRole,
                                        studentsState = studentsState,
                                        examResultsState = examResultsState,
                                        homeworkState = homeworkState,
                                        homeworkCompletions = homeworkCompletions,
                                        onSaveExamResult = { id, st, term, subj, obt, tot, rem ->
                                            viewModel.saveExamResult(id, st, term, subj, obt, tot, rem)
                                        },
                                        onSaveHomework = { id, cls, subj, title, desc, due ->
                                            viewModel.saveHomework(id, cls, subj, title, desc, due)
                                        },
                                        onDeleteHomework = { viewModel.deleteHomework(it) },
                                        onToggleHomeworkCompletion = { hwId, done ->
                                            viewModel.toggleHomeworkCompletion(hwId, done)
                                        }
                                    )
                                }
                                composable(ROUTE_FEES) {
                                    FeesScreen(
                                        strings = strings,
                                        activeRole = activeRole,
                                        studentsState = studentsState,
                                        feeRecordsState = feeRecordsState,
                                        onCreateFeeChallan = { st, month, challan, amt, due ->
                                            viewModel.createFeeChallan(st, month, challan, amt, due)
                                        },
                                        onUpdateFeePayment = { fee, newStatus, paidAmt, paidDate ->
                                            viewModel.updateFeePayment(fee, newStatus, paidAmt, paidDate)
                                        }
                                    )
                                }
                                composable(ROUTE_NOTICES) {
                                    NoticesScreen(
                                        strings = strings,
                                        language = language,
                                        activeRole = activeRole,
                                        currentUserId = currentUserId,
                                        noticesState = noticesState,
                                        onPublishNotice = { title, titleUr, body, bodyUr, cat, aud, pinned ->
                                            viewModel.publishNotice(title, titleUr, body, bodyUr, cat, aud, pinned)
                                        },
                                        onDeleteNotice = { viewModel.deleteNotice(it) }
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
