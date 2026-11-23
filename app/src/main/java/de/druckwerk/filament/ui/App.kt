package de.druckwerk.filament.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import de.druckwerk.filament.InventoryViewModel
import de.druckwerk.filament.data.StartView
import de.druckwerk.filament.data.ThemeMode

@Composable
fun App(
    vm: InventoryViewModel = viewModel(),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
) {
    val navController = rememberNavController()
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(it)
            vm.clearError()
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.clearMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Tippen außerhalb eines Eingabefelds schließt die Tastatur.
                detectTapGestures(onTap = { focusManager.clearFocus() })
            },
    ) {
        NavHost(navController = navController, startDestination = "inventory") {

            composable("inventory") {
                InventoryScreen(
                    state = state,
                    onRefresh = vm::refresh,
                    onScan = { navController.navigate("scan") },
                    onAdd = { navController.navigate("create") },
                    onOpen = { id -> navController.navigate("detail/${Uri.encode(id)}") },
                    onSettings = { navController.navigate("settings") },
                    onSelectProfile = vm::selectProfile,
                    startInGrid = state.startView == StartView.GRID,
                )
            }

            composable("scan") {
                ScanScreen(
                    onBack = { navController.popBackStack() },
                    findSpool = { id -> state.spools.firstOrNull { it.id.equals(id, true) } },
                    onScanned = { id ->
                        val exists = state.spools.any { it.id.equals(id, true) }
                        if (exists) {
                            navController.navigate("detail/${Uri.encode(id)}") {
                                popUpTo("scan") { inclusive = true }
                            }
                        } else {
                            navController.navigate("create?scanned=${Uri.encode(id)}") {
                                popUpTo("scan") { inclusive = true }
                            }
                        }
                    },
                    onWeigh = { id ->
                        navController.navigate("detail/${Uri.encode(id)}?weigh=true") {
                            popUpTo("scan") { inclusive = true }
                        }
                    },
                    onCreateWithId = { id ->
                        navController.navigate("create?scanned=${Uri.encode(id)}") {
                            popUpTo("scan") { inclusive = true }
                        }
                    },
                )
            }

            composable(
                route = "detail/{id}?weigh={weigh}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("weigh") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val weigh = entry.arguments?.getBoolean("weigh") ?: false
                val spool = state.spools.firstOrNull { it.id.equals(id, true) }
                DetailScreen(
                    spool = spool,
                    loading = state.loading,
                    openWeightOnStart = weigh,
                    onBack = { navController.popBackStack() },
                    onRefresh = vm::refresh,
                    onEdit = { navController.navigate("edit/${Uri.encode(id)}") },
                    onSaveWeight = { measured, spoolWeight ->
                        vm.updateSpool(
                            id,
                            mapOf(
                                "measuredWeight" to measured,
                                "spoolWeight" to spoolWeight,
                            ),
                        )
                    },
                    onDelete = {
                        vm.deleteSpool(id) {
                            navController.popBackStack("inventory", inclusive = false)
                        }
                    },
                    onCreateMissing = {
                        navController.navigate("create?scanned=${Uri.encode(id)}") {
                            popUpTo("inventory")
                        }
                    },
                )
            }

            composable(
                route = "edit/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val spool = state.spools.firstOrNull { it.id.equals(id, true) }
                if (spool == null) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                } else {
                    EditSpoolScreen(
                        existing = spool,
                        initialId = spool.id,
                        isNew = false,
                        busy = state.saving,
                        onBack = { navController.popBackStack() },
                        onSave = { _, fields ->
                            vm.updateSpool(spool.id, fields) { navController.popBackStack() }
                        },
                    )
                }
            }

            composable(
                route = "create?scanned={scanned}",
                arguments = listOf(
                    navArgument("scanned") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                val scanned = entry.arguments?.getString("scanned").orEmpty()
                EditSpoolScreen(
                    existing = null,
                    initialId = scanned,
                    isNew = true,
                    busy = state.creating,
                    spools = state.spools,
                    onBack = { navController.popBackStack() },
                    onSave = { id, fields ->
                        vm.createSpool(id, fields) { newId ->
                            navController.navigate("detail/${Uri.encode(newId)}") {
                                popUpTo("inventory")
                            }
                        }
                    },
                )
            }

            composable("settings") {
                SettingsScreen(
                    state = state,
                    themeMode = themeMode,
                    startView = state.startView,
                    onBack = { navController.popBackStack() },
                    onTables = { navController.navigate("settings/tables") },
                    onData = { navController.navigate("settings/data") },
                    onAppearance = { navController.navigate("settings/appearance") },
                )
            }

            composable("settings/tables") {
                TableSettingsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSave = { name, endpoint, secret ->
                        vm.saveSettings(name, endpoint, secret)
                        navController.popBackStack()
                    },
                    onTest = vm::testConnection,
                    onPrepare = vm::prepareTable,
                    onAddProfile = vm::addProfile,
                    onSelectProfile = vm::selectProfile,
                    onDeleteProfile = vm::deleteProfile,
                    onClearTest = vm::clearTestResult,
                )
            }

            composable("settings/data") {
                DataSettingsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onImport = vm::importSpools,
                    onMessage = vm::showMessage,
                )
            }

            composable("settings/appearance") {
                AppearanceSettingsScreen(
                    themeMode = themeMode,
                    startView = state.startView,
                    onBack = { navController.popBackStack() },
                    onThemeModeChange = onThemeModeChange,
                    onStartViewChange = vm::setStartView,
                )
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        AnimatedVisibility(
            visible = state.loading && !state.initialLoadComplete,
            enter = EnterTransition.None,
            exit = fadeOut(animationSpec = tween(350)),
        ) {
            LoadingOverlay()
        }
    }
}
