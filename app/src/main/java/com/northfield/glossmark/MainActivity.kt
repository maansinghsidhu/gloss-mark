package com.northfield.glossmark

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.northfield.glossmark.domain.VehicleBodyStyle
import com.northfield.glossmark.shortcuts.LaunchActions
import com.northfield.glossmark.ui.GlossMarkAction
import com.northfield.glossmark.ui.GlossMarkUiState
import com.northfield.glossmark.ui.GlossMarkViewModel
import com.northfield.glossmark.ui.screens.AiInspectorSheet
import com.northfield.glossmark.ui.screens.CameraInspectionScreen
import com.northfield.glossmark.ui.screens.GarageHistoryScreen
import com.northfield.glossmark.ui.screens.QuoteBuilderScreen
import com.northfield.glossmark.ui.screens.SettingsAndProScreen
import com.northfield.glossmark.ui.screens.WalkaroundScreen
import com.northfield.glossmark.ui.theme.GlossMarkTheme

object Routes {
    const val WALKAROUND = "walkaround"
    const val QUOTE = "quote"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val CAMERA = "camera"
}

class MainActivity : ComponentActivity() {
    private val viewModel: GlossMarkViewModel by viewModels {
        GlossMarkViewModel.Factory(application as GlossMarkApplication)
    }

    private var pendingLaunchAction by mutableStateOf<String?>(null)
    private var pendingLaunchTorch by mutableStateOf(false)
    private var pendingLaunchInspectionId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            captureIntent(intent)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            GlossMarkAppRoot(
                state = state,
                viewModel = viewModel,
                launchAction = pendingLaunchAction,
                launchTorch = pendingLaunchTorch,
                launchInspectionId = pendingLaunchInspectionId,
                onConsumeLaunchAction = {
                    pendingLaunchAction = null
                    pendingLaunchTorch = false
                    pendingLaunchInspectionId = null
                    setIntent(Intent(this, MainActivity::class.java))
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        (application as GlossMarkApplication).billingRepository.onResumeReconcile()
    }

    private fun captureIntent(intent: Intent?) {
        pendingLaunchAction = intent?.action
        pendingLaunchTorch = intent?.getBooleanExtra(LaunchActions.EXTRA_TORCH_ON, false) ?: false
        pendingLaunchInspectionId = intent?.getStringExtra(LaunchActions.EXTRA_INSPECTION_ID)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun GlossMarkAppRoot(
    state: GlossMarkUiState,
    viewModel: GlossMarkViewModel,
    launchAction: String? = null,
    launchTorch: Boolean = false,
    launchInspectionId: String? = null,
    onConsumeLaunchAction: () -> Unit = {},
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var showAiSheet by rememberSaveable { mutableStateOf(false) }

    HandleLaunchIntent(
        launchAction = launchAction,
        launchInspectionId = launchInspectionId,
        navController = navController,
        onAction = viewModel::onAction,
        onConsumeLaunchAction = onConsumeLaunchAction,
    )

    val activeMessage = state.snackbarMessage
        ?: state.entitlement.statusMessage
        ?: state.cloudAccount.statusMessage

    LaunchedEffect(activeMessage) {
        if (!activeMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(activeMessage)
            viewModel.onAction(GlossMarkAction.ClearStatusMessages)
        }
    }

    GlossMarkTheme(
        themeMode = state.preferences.themeMode,
        dynamicColor = state.preferences.dynamicColor,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
        ) {
            GlossMarkNavHost(
                navController = navController,
                state = state,
                viewModel = viewModel,
                launchTorch = launchTorch,
                onShowAiSheet = { showAiSheet = true },
            )

            if (showAiSheet) {
                AiInspectorSheet(
                    state = state,
                    onDismiss = { showAiSheet = false },
                    onOpenCamera = {
                        showAiSheet = false
                        navController.navigate(Routes.CAMERA) { launchSingleTop = true }
                    },
                    onAction = viewModel::onAction,
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
            )
        }
    }
}

@Composable
private fun HandleLaunchIntent(
    launchAction: String?,
    launchInspectionId: String?,
    navController: NavHostController,
    onAction: (GlossMarkAction) -> Unit,
    onConsumeLaunchAction: () -> Unit,
) {
    LaunchedEffect(launchAction, launchInspectionId) {
        when (launchAction) {
            LaunchActions.ACTION_NEW_SEDAN -> {
                onAction(GlossMarkAction.CreateWalkaround("New Sedan Walkaround", VehicleBodyStyle.SEDAN, ""))
                navController.popBackStack(Routes.WALKAROUND, inclusive = false)
                onConsumeLaunchAction()
            }
            LaunchActions.ACTION_QUICK_DEPTH -> {
                navController.popBackStack(Routes.WALKAROUND, inclusive = false)
                onConsumeLaunchAction()
            }
            LaunchActions.ACTION_LAST_QUOTE -> {
                if (!launchInspectionId.isNullOrBlank()) {
                    onAction(GlossMarkAction.SelectWalkaround(launchInspectionId))
                }
                navController.navigate(Routes.QUOTE) { launchSingleTop = true }
                onConsumeLaunchAction()
            }
            LaunchActions.ACTION_CAMERA_INSPECT -> {
                navController.navigate(Routes.CAMERA) { launchSingleTop = true }
                onConsumeLaunchAction()
            }
        }
    }
}

@Composable
private fun GlossMarkNavHost(
    navController: NavHostController,
    state: GlossMarkUiState,
    viewModel: GlossMarkViewModel,
    launchTorch: Boolean,
    onShowAiSheet: () -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = Routes.WALKAROUND,
        modifier = Modifier.fillMaxSize(),
    ) {
        composable(Routes.WALKAROUND) {
            WalkaroundScreen(
                state = state,
                onAction = viewModel::onAction,
                onOpenQuote = { navController.navigate(Routes.QUOTE) { launchSingleTop = true } },
                onOpenAiInspector = onShowAiSheet,
                onOpenCameraInspect = { navController.navigate(Routes.CAMERA) { launchSingleTop = true } },
                onOpenHistory = { navController.navigate(Routes.HISTORY) { launchSingleTop = true } },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
            )
        }
        composable(Routes.QUOTE) {
            QuoteBuilderScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onOpenProUpgrade = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                onBuildPlainText = viewModel::buildPlainTextSummary,
                onCreateCsvUri = viewModel::createCsvShareUri,
                onCreatePdfUri = viewModel::createPdfCertificateUri,
                onAction = viewModel::onAction,
            )
        }
        composable(Routes.HISTORY) {
            GarageHistoryScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onExportJsonBackup = viewModel::exportBackupJson,
                onAction = viewModel::onAction,
            )
        }
        composable(Routes.SETTINGS) {
            SettingsAndProScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onAction = viewModel::onAction,
            )
        }
        composable(Routes.CAMERA) {
            CameraInspectionScreen(
                initialTorchEnabled = launchTorch,
                onBack = { navController.popBackStack() },
                onPhotoCaptured = { uri ->
                    viewModel.onAction(GlossMarkAction.AddPhoto(uri))
                    onShowAiSheet()
                },
                onShowMessage = { msg -> viewModel.onAction(GlossMarkAction.ShowMessage(msg)) },
            )
        }
    }
}
