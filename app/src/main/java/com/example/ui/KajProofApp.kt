package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.util.WhatsAppSender

enum class AppTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelBnRes: Int,
    val labelEnRes: Int,
    val tag: String
) {
    SUBMIT(
        selectedIcon = Icons.Filled.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt,
        labelBnRes = R.string.nav_submit_bn,
        labelEnRes = R.string.nav_submit_en,
        tag = "nav_tab_submit"
    ),
    HISTORY(
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        labelBnRes = R.string.nav_history_bn,
        labelEnRes = R.string.nav_history_en,
        tag = "nav_tab_history"
    ),
    SETTINGS(
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        labelBnRes = R.string.nav_settings_bn,
        labelEnRes = R.string.nav_settings_en,
        tag = "nav_tab_settings"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KajProofApp(
    viewModel: KajProofViewModel = viewModel()
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val submissions by viewModel.submissions.collectAsStateWithLifecycle()
    val submitState by viewModel.submitState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.SUBMIT) }
    var previewPhotoModel by remember { mutableStateOf<Any?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val language = settings.language

    LaunchedEffect(submitState.snackbarMessage) {
        val message = submitState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    // Handle system Back cleanly when on secondary tabs or photo preview
    BackHandler(enabled = previewPhotoModel != null || currentTab != AppTab.SUBMIT) {
        if (previewPhotoModel != null) {
            previewPhotoModel = null
        } else {
            currentTab = AppTab.SUBMIT
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    ),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_trust_agency_logo),
                                contentDescription = stringResource(R.string.app_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = biString(
                                        language,
                                        R.string.header_subtitle_bn,
                                        R.string.header_subtitle_en
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            onClick = { viewModel.toggleLanguage() },
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("language_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = stringResource(R.string.cd_toggle_language),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (language == AppLanguage.BANGLA) {
                                        stringResource(R.string.lang_toggle_to_en)
                                    } else {
                                        stringResource(R.string.lang_toggle_to_bn)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null
                                    )
                                },
                                label = {
                                    Text(biString(language, tab.labelBnRes, tab.labelEnRes))
                                },
                                modifier = Modifier.testTag(tab.tag)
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
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = null
                                    )
                                },
                                label = {
                                    Text(biString(language, tab.labelBnRes, tab.labelEnRes))
                                },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 620.dp)
                    ) {
                        when (currentTab) {
                            AppTab.SUBMIT -> SubmitWorkScreen(
                                settings = settings,
                                formState = submitState,
                                onAddPhotos = viewModel::addPhotos,
                                onRemovePhoto = viewModel::removePhoto,
                                onWorkerNameChange = viewModel::updateWorkerName,
                                onCategorySelected = viewModel::selectCategory,
                                onWorkNoteChange = viewModel::updateWorkNote,
                                onClearForm = viewModel::clearForm,
                                onSendToWhatsApp = {
                                    viewModel.submitWorkProof(
                                        context = context,
                                        onMissingBossNumber = { currentTab = AppTab.SETTINGS }
                                    )
                                },
                                onGoToSetup = { currentTab = AppTab.SETTINGS },
                                onPreviewPhoto = { previewPhotoModel = it },
                                onCameraError = viewModel::showSnackbar
                            )

                            AppTab.HISTORY -> HistoryScreen(
                                language = language,
                                submissions = submissions,
                                onResend = { viewModel.resendSubmission(context, it) },
                                onDelete = viewModel::deleteSubmission,
                                onPreviewPhoto = { previewPhotoModel = it }
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                onSaveSettings = { updated ->
                                    viewModel.saveSettings(updated)
                                    currentTab = AppTab.SUBMIT
                                },
                                onValidationError = viewModel::showSnackbar
                            )
                        }
                    }
                }
            }
        }
    }

    // Fallback Dialog if WhatsApp isn't installed on the device
    val fallback = submitState.pendingFallback
    if (fallback != null) {
        val shareTitle = biString(language, R.string.action_share_other_bn, R.string.action_share_other_en)
        AlertDialog(
            onDismissRequest = { viewModel.dismissFallbackDialog() },
            title = {
                Text(
                    biString(
                        language,
                        R.string.dialog_wa_missing_title_bn,
                        R.string.dialog_wa_missing_title_en
                    )
                )
            },
            text = {
                Text(
                    biString(
                        language,
                        R.string.dialog_wa_missing_body_bn,
                        R.string.dialog_wa_missing_body_en
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        WhatsAppSender.launchSystemShareFallback(
                            context = context,
                            files = fallback.files,
                            caption = fallback.caption,
                            chooserTitle = shareTitle
                        )
                        viewModel.dismissFallbackDialog()
                    },
                    modifier = Modifier.testTag("fallback_share_other_button")
                ) {
                    Text(shareTitle)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            WhatsAppSender.launchWhatsAppWebFallback(
                                context = context,
                                bossPhone = fallback.bossPhone,
                                caption = fallback.caption
                            )
                            viewModel.dismissFallbackDialog()
                        },
                        modifier = Modifier.testTag("fallback_wa_web_button")
                    ) {
                        Text(
                            biString(
                                language,
                                R.string.action_open_wa_web_bn,
                                R.string.action_open_wa_web_en
                            )
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = { viewModel.dismissFallbackDialog() }) {
                        Text(biString(language, R.string.action_close_bn, R.string.action_close_en))
                    }
                }
            }
        )
    }

    // Full-screen Proof Photo Lightbox
    if (previewPhotoModel != null) {
        Dialog(
            onDismissRequest = { previewPhotoModel = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .padding(16.dp)
            ) {
                AsyncImage(
                    model = previewPhotoModel,
                    contentDescription = stringResource(R.string.cd_work_proof_preview),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.medium)
                )
                IconButton(
                    onClick = { previewPhotoModel = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 24.dp)
                        .size(48.dp)
                        .testTag("close_photo_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = biString(
                            language,
                            R.string.action_close_bn,
                            R.string.action_close_en
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
