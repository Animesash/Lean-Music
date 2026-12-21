package com.lean.music.app.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lean.music.app.R

/**
 * First-launch onboarding: screen 1 (welcome) → screen 2 (audio permission
 * explanation) → screen 3 (optional notifications). System dialogs are
 * launched only from the forward buttons, never automatically.
 *
 * Completion is persisted by the parent (see [LeanMusicViewModel.
 * completeOnboarding]) once the notifications step is answered or skipped —
 * the optional notification answer never blocks the library.
 */
@Composable
fun OnboardingFlow(
    permissionState: PermissionUiState,
    onOpenSettings: () -> Unit,
    onAudioPermissionResult: (Boolean) -> Unit,
    onCompleteOnboarding: () -> Unit,
) {
    // 1 = welcome, 2 = audio permission, 3 = notifications; survives rotation.
    var step by rememberSaveable { mutableStateOf(1) }

    val context = LocalContext.current
    val activity = context as? Activity
    val audioPermission =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    // Launchers live here so their results can drive the step machine:
    // an audio grant advances to the notifications step; the (optional)
    // notifications answer — granted, denied or dismissed — always ends
    // onboarding.
    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onAudioPermissionResult(granted)
        if (granted) step = 3
    }
    val notificationsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        // Optional permission: any outcome finishes onboarding.
        onCompleteOnboarding()
    }

    // System back steps towards the welcome screen instead of exiting.
    BackHandler(enabled = step > 1) { step -= 1 }

    when (step) {
        1 -> WelcomeStep(onContinue = { step = 2 })

        2 -> PermissionStep(
            permissionState = permissionState,
            // Denied + !shouldShowRationale means the system will not show
            // the dialog again: forward then opens the app settings page.
            permanentlyDenied = permissionState == PermissionUiState.Denied &&
                activity?.shouldShowRequestPermissionRationale(audioPermission) == false,
            onBack = { step = 1 },
            onForward = {
                val canAskAgain = activity
                    ?.shouldShowRequestPermissionRationale(audioPermission)
                    ?: true
                if (permissionState == PermissionUiState.Denied && !canAskAgain) {
                    onOpenSettings()
                } else {
                    audioLauncher.launch(audioPermission)
                }
            },
        )

        3 -> NotificationsStep(
            onBack = { step = 2 },
            onForward = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // Explicit user action → system dialog (API 33+ only).
                    notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    // No runtime notification permission on older Androids.
                    onCompleteOnboarding()
                }
            },
        )
    }
}

@Composable
private fun WelcomeStep(onContinue: () -> Unit) {
    OnboardingScaffold(
        // The headline is replaced by the centered logo block (brand first).
        title = null,
        paragraphs = listOf(stringResource(R.string.onboarding_welcome_p1)),
        // Alpha notice lives in a soft Material 3 card below the greeting.
        alphaCard = stringResource(R.string.onboarding_welcome_p2),
        hint = null,
        actionsArrangement = Arrangement.End,
        // Tighter brand→text gap than the default; shrinks further on
        // short viewports (adaptiveSpacing).
        headerSpacing = 20.dp,
        adaptiveSpacing = true,
        showStepIndicator = true,
        header = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Note-in-a-circle mark built from existing resources: the
                // PNG foreground layer (shape unchanged) tinted with the
                // exact note colour, over a circle in the exact background
                // colour — dedicated values, not the theme, so nothing else
                // is recoloured. Never pass an adaptive-icon XML to
                // painterResource — it throws (only vectors/PNG are supported).
                Image(
                    painter = painterResource(R.mipmap.ic_launcher_foreground),
                    contentDescription = null, // decorative: caption names it
                    colorFilter = ColorFilter.tint(
                        colorResource(R.color.onboarding_logo_note),
                        BlendMode.SrcIn,
                    ),
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(colorResource(R.color.onboarding_logo_background)),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.onboarding_brand),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
            }
        },
    ) {
        SquareIconButton(
            onClick = onContinue,
            icon = R.drawable.ic_arrow_forward,
            contentDescription = stringResource(R.string.onboarding_continue),
            tonal = false,
        )
    }
}

@Composable
private fun PermissionStep(
    permissionState: PermissionUiState,
    permanentlyDenied: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
) {
    val hint = when {
        permissionState != PermissionUiState.Denied -> null
        permanentlyDenied -> stringResource(R.string.onboarding_denied_settings_hint)
        else -> stringResource(R.string.onboarding_denied_hint)
    }

    OnboardingScaffold(
        title = stringResource(R.string.onboarding_permission_title),
        paragraphs = listOf(stringResource(R.string.onboarding_permission_body)),
        hint = hint,
        actionsArrangement = Arrangement.SpaceBetween,
        header = {
            // "Audio files" glyph: a simple solid folder centred in the
            // brand circle — same size/colours as the welcome logo, exact
            // resource colours (no gradient, no dynamic theming). Decorative:
            // the title and body below explain the screen.
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(colorResource(R.color.onboarding_logo_background)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_folder_solid),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = colorResource(R.color.onboarding_logo_note),
                    )
                }
            }
        },
    ) {
        SquareIconButton(
            onClick = onBack,
            icon = R.drawable.ic_arrow_back,
            contentDescription = stringResource(R.string.onboarding_back),
            tonal = true,
        )
        SquareIconButton(
            onClick = onForward,
            icon = R.drawable.ic_arrow_forward,
            contentDescription = stringResource(R.string.onboarding_grant),
            tonal = false,
        )
    }
}

/**
 * Step 3: optional notifications permission. Same visual system as the
 * audio step (brand circle icon, square arrow buttons). Forward shows the
 * system dialog on API 33+ or completes onboarding directly below it;
 * any dialog outcome finishes onboarding — the permission is optional.
 */
@Composable
private fun NotificationsStep(
    onBack: () -> Unit,
    onForward: () -> Unit,
) {
    OnboardingScaffold(
        title = stringResource(R.string.onboarding_notifications_title),
        paragraphs = listOf(stringResource(R.string.onboarding_notifications_body)),
        hint = null,
        actionsArrangement = Arrangement.SpaceBetween,
        header = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(colorResource(R.color.onboarding_logo_background)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_notifications),
                        contentDescription = null, // title carries the meaning
                        modifier = Modifier.size(48.dp),
                        tint = colorResource(R.color.onboarding_logo_note),
                    )
                }
            }
        },
    ) {
        SquareIconButton(
            onClick = onBack,
            icon = R.drawable.ic_arrow_back,
            contentDescription = stringResource(R.string.onboarding_back),
            tonal = true,
        )
        SquareIconButton(
            onClick = onForward,
            icon = R.drawable.ic_arrow_forward,
            contentDescription = stringResource(R.string.onboarding_continue),
            tonal = false,
        )
    }
}

/**
 * Shared layout: scrollable text area on top (optional centered [header]
 * slot, e.g. the brand block), optional alpha-warning [alphaCard] and
 * step indicator, fixed action row at the bottom.
 * Safe-area insets (status/navigation bars, cutouts) are applied to the whole
 * screen; on small displays or large system fonts the text scrolls while the
 * buttons stay visible and reachable. With [adaptiveSpacing] the vertical
 * rhythm tightens automatically on short viewports.
 */
@Composable
private fun OnboardingScaffold(
    title: String?,
    paragraphs: List<String>,
    hint: String?,
    actionsArrangement: Arrangement.Horizontal,
    header: (@Composable () -> Unit)? = null,
    headerSpacing: Dp = 32.dp,
    alphaCard: String? = null,
    showStepIndicator: Boolean = false,
    adaptiveSpacing: Boolean = false,
    actions: @Composable RowScope.() -> Unit,
) {
    val stepLabel = if (showStepIndicator) {
        stringResource(R.string.onboarding_step_1_of_3)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                // Short viewports (small phones, landscape, large fonts):
                // compact rhythm + scrolling; normal screens keep the air.
                val compact = maxHeight < 600.dp
                val topSpacing = if (adaptiveSpacing && compact) 24.dp else 40.dp
                val gapAfterHeader = when {
                    !adaptiveSpacing -> headerSpacing
                    compact -> 14.dp
                    else -> headerSpacing
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                ) {
                    Spacer(Modifier.height(topSpacing))
                    if (header != null) {
                        header()
                        Spacer(Modifier.height(gapAfterHeader))
                    }
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(18.dp))
                    }
                    paragraphs.forEachIndexed { index, paragraph ->
                        if (index > 0) Spacer(Modifier.height(14.dp))
                        Text(
                            text = paragraph,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (alphaCard != null) {
                        Spacer(Modifier.height(16.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = 14.dp,
                                    vertical = 12.dp,
                                ),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_info),
                                    contentDescription = null, // text says it all
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = alphaCard,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    if (hint != null) {
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (stepLabel != null) {
                // "Step 1 of 3": active dot first, two subtle dots for the
                // remaining steps — aligned with the action row so it never
                // competes with copy.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .semantics { contentDescription = stepLabel },
                    horizontalArrangement = actionsArrangement,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = actionsArrangement,
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

/**
 * Square (1:1) Material icon button, 56dp — a comfortable touch target.
 * Forward uses the filled primary accent, back the tonal variant so the two
 * buttons are visually distinct.
 */
@Composable
private fun SquareIconButton(
    onClick: () -> Unit,
    icon: Int,
    contentDescription: String?,
    tonal: Boolean,
) {
    val shape = RoundedCornerShape(16.dp)
    val modifier = Modifier.size(56.dp)
    if (tonal) {
        FilledTonalIconButton(onClick = onClick, modifier = modifier, shape = shape) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                modifier = Modifier.size(26.dp),
            )
        }
    } else {
        FilledIconButton(onClick = onClick, modifier = modifier, shape = shape) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}
