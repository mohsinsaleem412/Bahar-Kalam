package com.example.ui.screens.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun QuickJumpDialog(
    onDismiss: () -> Unit,
    onJumpToSurah: (surahId: Int) -> Unit
) {
    var inputNumber by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun executeJump() {
        val number = inputNumber.trim().toIntOrNull()
        if (number != null && number in 1..114) {
            onJumpToSurah(number)
            onDismiss()
        } else {
            errorMessage = "Please enter a valid Surah number (1–114)"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = "Quick Jump to Surah",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag("quick_jump_dialog_title")
            )
        },
        text = {
            Column {
                Text(
                    text = "Enter a Surah number between 1 and 114 to jump directly to it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = inputNumber,
                    onValueChange = {
                        inputNumber = it.filter { char -> char in '0'..'9' }.take(3)
                        errorMessage = null
                    },
                    label = { Text("Enter Surah Number") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = {
                        if (errorMessage != null) {
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = { executeJump() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_jump_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { executeJump() },
                modifier = Modifier.testTag("quick_jump_confirm_button")
            ) {
                Text("JUMP")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("quick_jump_cancel_button")
            ) {
                Text("CANCEL")
            }
        }
    )
}
