package com.fctools.matchdaysiu.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fctools.matchdaysiu.data.AppData
import com.fctools.matchdaysiu.data.DataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class TabItem(val label: String, val icon: ImageVector) {
    HOME("主页", Icons.Default.Home),
    FIXTURES("赛程", Icons.Default.List),
    STANDINGS("排名", Icons.Default.Star),
    NEWS("动态", Icons.Default.Notifications),
    ME("我的", Icons.Default.Person),
}

@Composable
fun MatchdayApp() {
    val context = LocalContext.current
    val repository = remember { DataRepository(context.assets) }
    var data by remember { mutableStateOf<AppData?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { withContext(Dispatchers.IO) { repository.loadBundle() } }
            .onSuccess { data = it }
            .onFailure { error = it.message ?: "数据加载失败" }
    }

    val currentError = error
    val currentData = data
    when {
        currentError != null -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("数据加载失败", style = MaterialTheme.typography.titleMedium)
                Text(currentError, textAlign = TextAlign.Center)
            }
        }

        currentData == null -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Text("正在加载内嵌数据…", style = MaterialTheme.typography.bodyMedium)
            }
        }

        else -> MainScaffold(currentData)
    }
}

@Composable
private fun MainScaffold(data: AppData) {
    var tab by remember { mutableStateOf(TabItem.HOME) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                TabItem.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                TabItem.HOME -> HomeScreen(
                    data = data,
                    onOpenFixtures = { tab = TabItem.FIXTURES },
                    onOpenStandings = { tab = TabItem.STANDINGS },
                )

                TabItem.FIXTURES -> FixturesScreen(data)
                TabItem.STANDINGS -> StandingsScreen(data)
                TabItem.NEWS -> PlaceholderScreen("主队动态", "Android 版移植中，敬请期待。")
                TabItem.ME -> PlaceholderScreen("我的", "Android 版移植中，敬请期待。")
            }
        }
    }
}
