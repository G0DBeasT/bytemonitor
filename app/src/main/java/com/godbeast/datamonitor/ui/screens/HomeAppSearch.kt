package com.godbeast.datamonitor.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.godbeast.datamonitor.R
import com.godbeast.datamonitor.ui.viewmodels.AppUsageInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Filter only the current ranking. The totals, selected period and bar scale stay unchanged.
@Composable
internal fun matchingUsageApps(apps: List<AppUsageInfo>, query: String): List<AppUsageInfo> {
    val term = query.trim()
    if (term.isEmpty()) return apps
    var matches by remember(apps) { mutableStateOf(apps) }
    LaunchedEffect(apps, term) {
        matches = withContext(Dispatchers.Default) {
            apps.filter {
                it.appName.contains(term, ignoreCase = true) || it.packageName.contains(term, ignoreCase = true)
            }
        }
    }
    return matches
}

@Composable
internal fun HomeAppsHeader(
    scope: String,
    query: TextFieldState?,
    onSearchOpenChange: (Boolean) -> Unit,
    isHomeVisible: Boolean,
) {
    val search = stringResource(R.string.search_apps)
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    var requestFocus by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.chart_apps_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = scope,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
            if (query == null) {
                IconButton(onClick = {
                    requestFocus = true
                    onSearchOpenChange(true)
                }) {
                    Icon(Icons.Rounded.Search, search, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (query != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp).size(20.dp),
                    )
                    BasicTextField(
                        state = query,
                        modifier = Modifier.weight(1f).focusRequester(requester)
                            .focusProperties { canFocus = isHomeVisible }
                            .semantics { contentDescription = search },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        onKeyboardAction = { focus.clearFocus() },
                        decorator = { field ->
                            Box(Modifier.heightIn(min = 46.dp), contentAlignment = Alignment.CenterStart) {
                                if (query.text.isEmpty()) {
                                    Text(search, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                field()
                            }
                        },
                    )
                    IconButton(onClick = {
                        if (query.text.isEmpty()) {
                            focus.clearFocus()
                            onSearchOpenChange(false)
                        } else {
                            query.clearText()
                            requester.requestFocus()
                        }
                    }) {
                        Icon(
                            Icons.Rounded.Close,
                            stringResource(if (query.text.isEmpty()) R.string.close_app_search else R.string.clear_app_search),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (requestFocus) {
                SideEffect {
                    requester.requestFocus()
                    requestFocus = false
                }
            }
        }
    }
}
