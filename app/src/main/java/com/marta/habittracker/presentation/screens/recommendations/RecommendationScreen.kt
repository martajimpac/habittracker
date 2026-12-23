package com.marta.habittracker.presentation.screens.recommendations

import android.content.ActivityNotFoundException
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marta.habittracker.R
import com.marta.habittracker.domain.model.AssistantRole
import com.marta.habittracker.domain.model.AssistantTurn
import com.marta.habittracker.domain.model.ChallengeDiscard
import com.marta.habittracker.domain.model.ChallengeDiscardReason
import com.marta.habittracker.presentation.utils.ObserveAsEvents
import kotlinx.coroutines.launch
import com.marta.habittracker.presentation.components.HabitIconButton
import com.marta.habittracker.presentation.theme.BloomTheme
import com.marta.habittracker.presentation.theme.habitTopBarButtonHorizontalPadding
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

private const val TAG = "RecommendationScreen"

private val UserBubbleShape = RoundedCornerShape(
    topStart = 22.dp,
    topEnd = 22.dp,
    bottomEnd = 8.dp,
    bottomStart = 22.dp,
)
private val AssistantBubbleShape = RoundedCornerShape(
    topStart = 8.dp,
    topEnd = 22.dp,
    bottomEnd = 22.dp,
    bottomStart = 22.dp,
)
private val ComposerShape = RoundedCornerShape(28.dp)

@Composable
fun RecommendationScreen(
    onBack: () -> Unit,
    onOpenChallenge: (String) -> Unit = {},
    viewModel: RecommendationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()

    val voicePrompt = stringResource(R.string.chat_voice_prompt)
    // A second tap can arrive before the panel covers the chat. Back in the chat, the microphone
    // always works again, even if the panel never returned a result.
    var openingVoicePanel by remember { mutableStateOf(false) }
    val voicePanel = rememberLauncherForActivityResult(
        contract = remember { SpeechInputContract() },
        onResult = viewModel::onSpeechResult,
    )
    LifecycleResumeEffect(Unit) {
        openingVoicePanel = false
        onPauseOrDispose { }
    }
    val openVoicePanel: () -> Unit = {
        if (!openingVoicePanel) {
            openingVoicePanel = true
            try {
                voicePanel.launch(SpeechInputRequest(speechLanguageTag(Locale.getDefault()), voicePrompt))
            } catch (e: ActivityNotFoundException) {
                openingVoicePanel = false
                Log.e(TAG, "No voice panel on this device", e)
                viewModel.onSpeechResult(SpeechInputResult.Unavailable)
            } catch (e: SecurityException) {
                openingVoicePanel = false
                Log.e(TAG, "Not allowed to open the voice panel", e)
                viewModel.onSpeechResult(SpeechInputResult.Unavailable)
            }
        }
    }

    ObserveAsEvents(flow = viewModel.events) { event ->
        when (event) {
            is ChatEvent.ShowError -> scope.launch {
                snackbarHostState.showSnackbar(resources.getString(event.messageRes))
            }
        }
    }

    RecommendationContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onDraftChange = viewModel::onDraftChange,
        onSend = viewModel::send,
        onRetry = viewModel::retry,
        onConfirmAction = viewModel::confirmAction,
        onCancelAction = viewModel::cancelAction,
        onOpenChallenge = onOpenChallenge,
        onVoiceInput = openVoicePanel,
        dictatedDraft = viewModel.dictatedDraft,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendationContent(
    uiState: ChatUiState,
    onBack: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onConfirmAction: (Int) -> Unit,
    onCancelAction: (Int) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onOpenChallenge: (String) -> Unit = {},
    onVoiceInput: () -> Unit = {},
    dictatedDraft: Flow<String> = emptyFlow(),
) {
    val scheme = MaterialTheme.colorScheme
    Scaffold(
        containerColor = scheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.recommendation_title)) },
                navigationIcon = {
                    HabitIconButton(
                        onClick = onBack,
                        modifier = Modifier.habitTopBarButtonHorizontalPadding(),
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.preferences_back),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when (uiState.phase) {
                    ChatPhase.LoadingHabits -> CenteredStatus {
                        CircularProgressIndicator(color = scheme.primary)
                    }
                    ChatPhase.Ready,
                    ChatPhase.Sending,
                    -> ChatTranscript(
                        uiState = uiState,
                        onConfirmAction = onConfirmAction,
                        onCancelAction = onCancelAction,
                        onOpenChallenge = onOpenChallenge,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                // Here and not in the Scaffold, so it does not cover the message field.
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
            val errorMessage = uiState.errorRes?.takeIf {
                uiState.phase == ChatPhase.Ready &&
                    uiState.messages.lastOrNull()?.role == AssistantRole.User
            }
            if (errorMessage != null) {
                RetryBar(
                    message = stringResource(errorMessage),
                    onRetry = onRetry,
                )
            }
            if (uiState.phase != ChatPhase.LoadingHabits) {
                Composer(
                    draft = uiState.draft,
                    sending = uiState.phase == ChatPhase.Sending,
                    retryAvailable = errorMessage != null,
                    onDraftChange = onDraftChange,
                    onSend = onSend,
                    onRetry = onRetry,
                    onVoiceInput = onVoiceInput,
                    dictatedDraft = dictatedDraft,
                )
            }
        }
    }
}

@Composable
private fun CenteredStatus(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun ChatTranscript(
    uiState: ChatUiState,
    onConfirmAction: (Int) -> Unit,
    onCancelAction: (Int) -> Unit,
    onOpenChallenge: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val sending = uiState.phase == ChatPhase.Sending
    LaunchedEffect(uiState.messages.size, sending, uiState.errorRes) {
        val last = listState.layoutInfo.totalItemsCount - 1
        if (last >= 0) listState.animateScrollToItem(last)
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = listState,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 16.dp,
            vertical = 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (uiState.messages.isEmpty() && !sending) {
            item {
                Greeting(hasHabits = uiState.hasHabits)
            }
        }
        itemsIndexed(uiState.messages) { index, message ->
            MessageBubble(
                message = message,
                saving = index in uiState.savingActions,
                onConfirm = { onConfirmAction(index) },
                onCancel = { onCancelAction(index) },
                onOpenChallenge = onOpenChallenge,
            )
        }
        if (sending) {
            item { TypingBubble() }
        }
    }
}

@Composable
private fun Greeting(hasHabits: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 72.dp, bottom = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(
                if (hasHabits) R.string.recommendation_greeting else R.string.recommendation_greeting_no_habits,
            ),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun MessageBubble(
    message: AssistantTurn,
    saving: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onOpenChallenge: (String) -> Unit,
) {
    val fromUser = message.role == AssistantRole.User
    // A discarded challenge or an invalid proposal shows the app's notice instead of Bloom's text.
    val text = when {
        message.invalidProposal -> stringResource(R.string.chat_proposal_invalid)
        else -> message.discard?.let { challengeNotice(it) } ?: message.text
    }
    val label = stringResource(
        if (fromUser) R.string.recommendation_you else R.string.recommendation_assistant,
    )
    val spoken = if (fromUser) text else assistantPlainText(text).ifBlank { text }
    val action = message.action.takeIf { !fromUser }
    val actionStatus = message.actionStatus
    val wide = !fromUser && (action != null || parseAssistantMarkdown(text).any { it.isStructural() })
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start,
        ) {
            Surface(
                modifier = Modifier
                    .then(if (wide) Modifier.fillMaxWidth() else Modifier.widthIn(max = 300.dp))
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$label. $spoken"
                    },
                shape = if (fromUser) UserBubbleShape else AssistantBubbleShape,
                color = if (fromUser) scheme.primary else scheme.surfaceContainerLowest,
                contentColor = if (fromUser) scheme.onPrimary else scheme.onSurface,
            ) {
                if (fromUser) {
                    Text(
                        text = text,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                } else {
                    AssistantMarkdownText(
                        text = text,
                        color = scheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
        if (action != null && actionStatus != null) {
            ActionCard(
                action = action,
                status = actionStatus,
                saving = saving,
                onConfirm = onConfirm,
                onCancel = onCancel,
                modifier = Modifier.padding(top = 6.dp),
                onOpenChallenge = onOpenChallenge,
            )
        }
    }
}

/** The app's notice for a challenge it could not show. Null keeps Bloom's text (friends not loaded). */
@Composable
private fun challengeNotice(discard: ChallengeDiscard): String? = when (discard.reason) {
    ChallengeDiscardReason.FriendNotFound ->
        stringResource(R.string.chat_challenge_friend_not_found, discard.proposal.friendQuery)
    ChallengeDiscardReason.FriendAmbiguous -> stringResource(
        R.string.chat_challenge_friend_ambiguous,
        discard.proposal.friendQuery,
        discard.candidates.joinToString(", "),
    )
    ChallengeDiscardReason.NoFriends -> stringResource(R.string.chat_challenge_no_friends)
    ChallengeDiscardReason.LookupFailed -> null
}

@Composable
private fun TypingBubble() {
    val label = stringResource(R.string.recommendation_sending)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            modifier = Modifier.semantics { contentDescription = label },
            shape = AssistantBubbleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RetryBar(message: String, onRetry: () -> Unit) {
    val retryLabel = stringResource(R.string.recommendation_retry)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = AssistantBubbleShape,
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ) {
            Text(
                text = message,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Button(
            onClick = onRetry,
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .semantics { contentDescription = retryLabel },
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
            )
            Text(
                text = retryLabel,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun Composer(
    draft: String,
    sending: Boolean,
    retryAvailable: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onVoiceInput: () -> Unit,
    dictatedDraft: Flow<String>,
) {
    // Only the selection and the keyboard composition live here; the text is always the draft.
    var field by remember { mutableStateOf(TextFieldValue(draft, TextRange(draft.length))) }
    // Two edits can arrive before the draft recomposes, so each one is compared with the last text reported.
    var lastText by remember(draft) { mutableStateOf(draft) }
    ObserveAsEvents(flow = dictatedDraft) { text ->
        field = TextFieldValue(text, TextRange(text.length))
    }
    val scheme = MaterialTheme.colorScheme
    val canSend = !sending && draft.isNotBlank()
    val canRetry = retryAvailable && !sending && draft.isBlank()
    val sendLabel = stringResource(R.string.recommendation_send)
    val retryLabel = stringResource(R.string.recommendation_retry)
    val voiceLabel = stringResource(R.string.chat_voice_input)
    val actionLabel = if (canRetry) retryLabel else sendLabel
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        shape = ComposerShape,
        color = scheme.surfaceContainerLowest,
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            TextField(
                value = field.copy(text = draft),
                onValueChange = { changed ->
                    field = changed
                    if (changed.text != lastText) {
                        lastText = changed.text
                        onDraftChange(changed.text)
                    }
                },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = stringResource(R.string.recommendation_hint),
                        color = scheme.onSurfaceVariant,
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                minLines = 1,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        when {
                            canSend -> onSend()
                            canRetry -> onRetry()
                        }
                    },
                ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    cursorColor = scheme.primary,
                ),
            )
            IconButton(
                onClick = onVoiceInput,
                // The end gap keeps the send button's 48 dp touch area from taking part of this one.
                modifier = Modifier
                    .padding(end = 4.dp, bottom = 2.dp)
                    .size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = voiceLabel,
                    tint = scheme.onSurfaceVariant,
                )
            }
            FilledIconButton(
                onClick = {
                    when {
                        canSend -> onSend()
                        canRetry -> onRetry()
                    }
                },
                enabled = canSend || canRetry,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .semantics { contentDescription = actionLabel },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary,
                    disabledContainerColor = scheme.surfaceContainerHighest,
                    disabledContentColor = scheme.onSurfaceVariant,
                ),
            ) {
                Icon(
                    imageVector = if (canRetry) Icons.Rounded.Refresh else Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(name = "360 dp, text 200 %", showBackground = true, widthDp = 360, heightDp = 640, fontScale = 2f)
@Composable
private fun RecommendationContentPreview() {
    BloomTheme {
        RecommendationContent(
            uiState = ChatUiState(
                phase = ChatPhase.Ready,
                draft = "Hola Bloom, ¿cómo voy esta semana?",
                hasHabits = true,
            ),
            onBack = {},
            onDraftChange = {},
            onSend = {},
            onRetry = {},
            onConfirmAction = {},
            onCancelAction = {},
        )
    }
}
