package com.pruebas.posetracker.ui

import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pruebas.posetracker.PoseViewModel
import com.pruebas.posetracker.R
import com.pruebas.posetracker.UiState
import com.pruebas.posetracker.camera.Lens
import com.pruebas.posetracker.camera.LensKind
import com.pruebas.posetracker.pose.FrameStats
import com.pruebas.posetracker.pose.PoseModel
import com.pruebas.posetracker.ui.theme.Spacing

@Composable
fun PoseScreen(viewModel: PoseViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pose = viewModel.pose.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            // Shows everything the model sees. SkeletonOverlay assumes this scaling.
            scaleType = PreviewView.ScaleType.FIT_CENTER
            keepScreenOn = true
        }
    }

    val lens = state.selected
    LaunchedEffect(lens, owner) {
        if (lens != null) viewModel.runCamera(lens, context, owner, previewView.surfaceProvider)
    }

    val snackbar = remember { SnackbarHostState() }
    val notice = state.notice?.let { stringResource(it) }
    LaunchedEffect(notice) {
        if (notice != null) {
            snackbar.showSnackbar(notice)
            viewModel.noticeShown()
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        SkeletonOverlay(pose, Modifier.fillMaxSize())

        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(Spacing.m)) {
            state.stats?.let { StatsLabel(it, state.usesGpu, Modifier.align(Alignment.TopStart)) }
            PreciseChip(state.model, viewModel::setModel, Modifier.align(Alignment.TopEnd))
            state.fatalError?.let { Message(it, Modifier.align(Alignment.Center)) }
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SnackbarHost(snackbar)
                if (state.fatalError == null && !state.personInView) {
                    Message(if (state.stats == null) R.string.hint_starting else R.string.hint_no_person)
                }
                Controls(state, onSelect = viewModel::select, onFlip = viewModel::flip)
            }
        }
    }
}

@Composable
private fun StatsLabel(stats: FrameStats, usesGpu: Boolean, modifier: Modifier = Modifier) {
    Surface(modifier, MaterialTheme.shapes.small, MaterialTheme.colorScheme.surfaceContainer) {
        Text(
            text = stringResource(R.string.stats, stats.fps, stats.inferenceMs, if (usesGpu) "GPU" else "CPU"),
            modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** Lets people trade the surer model for the quicker one if the skeleton falls behind. */
@Composable
private fun PreciseChip(model: PoseModel, onChange: (PoseModel) -> Unit, modifier: Modifier = Modifier) {
    val precise = model == PoseModel.PRECISE
    FilterChip(
        selected = precise,
        onClick = { onChange(if (precise) PoseModel.FAST else PoseModel.PRECISE) },
        label = { Text(stringResource(R.string.model_precise)) },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    )
}

@Composable
private fun Message(text: Int, modifier: Modifier = Modifier) {
    Surface(modifier, MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainer) {
        Text(
            text = stringResource(text),
            modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Controls(state: UiState, onSelect: (Lens) -> Unit, onFlip: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            for (lens in state.lenses) {
                FilterChip(
                    selected = lens == state.selected,
                    onClick = { onSelect(lens) },
                    label = { Text(lens.label()) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                )
            }
        }
        val onFront = state.selected?.kind == LensKind.FRONT
        if (state.lenses.any { it.kind == LensKind.FRONT } && state.lenses.any { it.kind != LensKind.FRONT }) {
            FilledIconButton(onClick = onFlip, modifier = Modifier.size(56.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_cameraswitch),
                    contentDescription = stringResource(
                        if (onFront) R.string.switch_to_rear else R.string.switch_to_front,
                    ),
                )
            }
        }
    }
}

@Composable
private fun Lens.label(): String {
    val name = stringResource(
        when (kind) {
            LensKind.ULTRA_WIDE -> R.string.lens_ultra_wide
            LensKind.MAIN -> R.string.lens_main
            LensKind.TELEPHOTO -> R.string.lens_telephoto
            LensKind.FRONT -> R.string.lens_front
        },
    )
    return if (focalMm == null) name else stringResource(R.string.lens_with_focal, name, focalMm)
}
