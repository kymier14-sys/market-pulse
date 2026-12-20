package com.marketpulse.launcher.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch

const val COMMAND_PAGE = 0
const val HOME_PAGE = 1

@Composable
fun LauncherApp(
    viewModel: MarketViewModel,
    homeRequest: Int,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = HOME_PAGE, pageCount = { 2 })
    var isDefaultHome by remember { mutableStateOf(isDefaultHomeApp(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultHome = isDefaultHomeApp(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(homeRequest) {
        if (homeRequest > 0 && pagerState.currentPage != HOME_PAGE) {
            pagerState.animateScrollToPage(HOME_PAGE)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage == COMMAND_PAGE) {
            viewModel.onCommandCenterVisible()
        }
    }

    BackHandler(enabled = true) {
        if (pagerState.currentPage == COMMAND_PAGE) {
            scope.launch { pagerState.animateScrollToPage(HOME_PAGE) }
        }
    }

    Box(Modifier.fillMaxSize().background(LauncherBackground)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            when (page) {
                COMMAND_PAGE -> CommandCenterScreen(
                    viewModel = viewModel,
                    onGoHome = {
                        scope.launch { pagerState.animateScrollToPage(HOME_PAGE) }
                    },
                )
                else -> HomeScreen(
                    isDefaultHome = isDefaultHome,
                    onOpenCommandCenter = {
                        scope.launch { pagerState.animateScrollToPage(COMMAND_PAGE) }
                    },
                )
            }
        }
    }
}

private fun isDefaultHomeApp(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        ?: return false
    return resolved.activityInfo?.packageName == context.packageName
}
