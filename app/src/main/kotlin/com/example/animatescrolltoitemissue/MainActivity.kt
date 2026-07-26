package com.example.animatescrolltoitemissue

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation
    .layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val StartIndex = 20
private const val DeletedWord = "c"
private val InitialWords =
    ('a'..'z').map(Char::toString) +
        (27..60).map { index -> "word $index" }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReproTheme {
                ReproApp()
            }
        }
    }
}

private enum class ReproMode(
    val title: String,
    val appliesWorkaround: Boolean
) {
    Affected(title = "Affected", appliesWorkaround = false),
    Workaround(title = "Workaround", appliesWorkaround = true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReproApp() {
    val modes = remember { ReproMode.entries }
    val pagerState = rememberPagerState(pageCount = modes::size)
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "LazyList animator repro",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = pagerState.currentPage) {
                modes.forEachIndexed { index, mode ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        },
                        text = { Text(mode.title) }
                    )
                }
            }
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                ReproScreen(mode = modes[page])
            }
        }
    }
}

@Composable
private fun ReproScreen(mode: ReproMode) {
    val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = StartIndex)
    val scope = rememberCoroutineScope()
    var words by remember { mutableStateOf(InitialWords) }
    var isRunning by remember { mutableStateOf(false) }

    fun runScenario() {
        scope.launch {
            isRunning = true
            words = InitialWords
            withFrameNanos { }
            lazyListState.scrollToItem(StartIndex)
            withFrameNanos { }
            delay(1000)
            lazyListState.animateScrollToItem(0)
            delay(1000)
            if (mode.appliesWorkaround) {
                delay(1000)
                lazyListState.scrollToItem(0)
                delay(1000)
            }
            words = words.filterNot { it == DeletedWord }
            isRunning = false
        }
    }

    fun reset() {
        scope.launch {
            isRunning = true
            words = InitialWords
            withFrameNanos { }
            lazyListState.scrollToItem(StartIndex)
            isRunning = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = ::runScenario,
                enabled = !isRunning,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("run-${mode.name.lowercase()}")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null
                )
                Text(
                    text = "Run scenario",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            IconButton(
                onClick = ::reset,
                enabled = !isRunning,
                modifier = Modifier.testTag("reset-${mode.name.lowercase()}")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset"
                )
            }
        }
        HorizontalDivider()
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("list-${mode.name.lowercase()}")
            ) {
                items(
                    items = words,
                    key = { word -> word },
                    contentType = { String::class }
                ) { word ->
                    WordItem(
                        word = word,
                        onDelete = {
                            words = words.filterNot { it == word }
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            }

            FloatingActionButton(
                onClick = {
                    scope.launch {
                        lazyListState.animateScrollToItem(0)
                        if (mode.appliesWorkaround) {
                            lazyListState.scrollToItem(0)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("scroll-to-top-${mode.name.lowercase()}")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Scroll to top"
                )
            }
        }
    }
}

@Composable
private fun WordItem(
    word: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTarget = word == DeletedWord
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isTarget) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isTarget) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 4.dp)
        ) {
            Text(
                text = word,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isTarget) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete-$word")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete $word",
                    tint = if (isTarget) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF006B5F),
    onPrimary = Color.White,
    secondary = Color(0xFF725C00),
    tertiary = Color(0xFF9C423D),
    background = Color(0xFFF7F9F7),
    surface = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF62DBC8),
    onPrimary = Color(0xFF003730),
    secondary = Color(0xFFE8C448),
    tertiary = Color(0xFFFFB3AD),
    background = Color(0xFF111411),
    surface = Color(0xFF191C19)
)

@Composable
private fun ReproTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
