package dev.daika.davy.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.daika.davy.core.domain.model.CategoryMutationResult
import dev.daika.davy.core.domain.model.CategoryValidationError
import dev.daika.davy.core.ui.R
import dev.daika.davy.core.ui.util.ignoreUnpairedSelectKeyUp
import dev.daika.davy.core.ui.util.toDisplayMessage
import kotlinx.coroutines.launch

@Composable
fun TvCategoryNameDialog(
    title: String,
    confirmLabel: String,
    initialValue: String,
    onConfirm: suspend (String) -> CategoryMutationResult,
    onSuccess: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initialValue) { mutableStateOf(initialValue) }
    var error by remember { mutableStateOf<CategoryValidationError?>(null) }
    val textFieldFocusRequester = remember { FocusRequester() }
    val confirmButtonFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        runCatching { textFieldFocusRequester.requestFocus() }
    }

    fun submit() {
        keyboardController?.hide()
        scope.launch {
            when (val result = onConfirm(name)) {
                is CategoryMutationResult.Success -> {
                    onSuccess(result.categoryId)
                    onDismiss()
                }

                is CategoryMutationResult.Error -> {
                    error = result.error
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    RoundedCornerShape(16.dp),
                )
                .padding(20.dp)
                .ignoreUnpairedSelectKeyUp(),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(14.dp))

            TextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.bookmarks_category_name_placeholder),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        runCatching { confirmButtonFocusRequester.requestFocus() }
                    }
                ),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.inverseOnSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedContainerColor = MaterialTheme.colorScheme.inverseSurface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .focusRequester(textFieldFocusRequester),
                textStyle = MaterialTheme.typography.bodyLarge,
            )

            error?.let { validationError ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = validationError.toDisplayMessage(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, androidx.compose.ui.Alignment.End),
            ) {
                Button(
                    onClick = {
                        keyboardController?.hide()
                        onDismiss()
                    },
                    shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.primary,
                        focusedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }

                Button(
                    onClick = ::submit,
                    modifier = Modifier.focusRequester(confirmButtonFocusRequester),
                    shape = ButtonDefaults.shape(RoundedCornerShape(8.dp)),
                    colors = ButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        focusedContainerColor = MaterialTheme.colorScheme.primary,
                        focusedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(text = confirmLabel)
                }
            }
        }
    }
}
