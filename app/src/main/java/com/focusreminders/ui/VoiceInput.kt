package com.focusreminders.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.focusreminders.R

object VoiceInput {
    fun merge(existing: String, spoken: String, multiline: Boolean): String {
        val addition = spoken.trim()
        if (addition.isEmpty()) return existing
        if (existing.isBlank()) return addition
        return if (multiline) {
            if (existing.endsWith("\n")) "$existing$addition" else "$existing\n$addition"
        } else {
            "$existing $addition"
        }
    }
}

@Composable
fun rememberVoiceInputHandler(
    prompt: String,
    onSpoken: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val unavailable = stringResource(R.string.voice_input_unavailable)

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) onSpoken(spoken)
    }

    return remember(prompt, unavailable) {
        {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                launcher.launch(intent)
            } else {
                Toast.makeText(context, unavailable, Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
fun VoiceInputMicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = Icons.Outlined.Mic,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}