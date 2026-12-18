package com.esli.aurahome.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.esli.aurahome.data.LauncherApp
import com.esli.aurahome.util.FuzzySearch
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Full-screen search with a real text field and the system keyboard.
 * Empty query shows the most-used apps first; typing uses fuzzy matching.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SearchOverlay(
    apps: List<LauncherApp>,
    badges: Map<String, Int>,
    usage: Map<String, Int>,
    topInset: Dp,
    onLaunch: (LauncherApp, Rect?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }

    val results = remember(query, apps, usage) {
        if (query.isBlank()) {
            apps.sortedWith(
                compareByDescending<LauncherApp> { usage[it.packageName] ?: 0 }
                    .thenBy { it.label.lowercase(Locale.getDefault()) }
            ).take(12)
        } else {
            FuzzySearch.filter(apps, query)
        }
    }

    val heading = when {
        query.isBlank() -> "Suggestions"
        results.isEmpty() -> "No results"
        results.size == 1 -> "1 result"
        else -> "${results.size} results"
    }

    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(260)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }

    DisposableEffect(Unit) {
        onDispose { keyboard?.hide() }
    }

    val fieldShape = RoundedCornerShape(23.dp)
    val panelShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.34f))
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topInset + 4.dp, start = 14.dp, end = 14.dp)
                .padding(bottom = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(fieldShape)
                        .background(Color.White.copy(alpha = 0.20f), fieldShape)
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), fieldShape)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Glyph(
                        kind = GlyphKind.SEARCH,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.2f
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search apps",
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 17.sp
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { results.firstOrNull()?.let { onLaunch(it, null) } }
                            )
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClickLabel = "Clear search") { query = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Glyph(
                                kind = GlyphKind.CLOSE,
                                color = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 2.6f
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Cancel",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.Button, onClick = onClose)
                        .padding(horizontal = 8.dp, vertical = 9.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(panelShape)
                    .background(Color.Black.copy(alpha = 0.34f), panelShape)
                    .border(0.9.dp, Color.White.copy(alpha = 0.18f), panelShape)
            ) {
                Text(
                    text = heading.uppercase(Locale.getDefault()),
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 4.dp)
                )

                if (results.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Glyph(
                                kind = GlyphKind.SEARCH,
                                color = Color.White.copy(alpha = 0.40f),
                                modifier = Modifier.size(34.dp),
                                strokeWidth = 1.8f
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (query.isBlank()) "No apps installed" else "No apps found",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 24.dp)
                    ) {
                        items(results, key = { it.packageName }) { app ->
                            AppCell(
                                app = app,
                                badgeCount = badges[app.packageName] ?: 0,
                                modifier = Modifier.height(100.dp),
                                onLaunch = onLaunch
                            )
                        }
                    }
                }
            }
        }
    }
}
