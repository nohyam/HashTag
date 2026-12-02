package com.nohyam.hashtag.navigation

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nohyam.hashtag.ui.home.HomeScreen
import com.nohyam.hashtag.ui.search.SearchResultScreen
import com.nohyam.hashtag.ui.detail.WorkDetailScreen
import com.nohyam.hashtag.ui.keyword.KeywordEditScreen
import com.nohyam.hashtag.ui.keyword.keywordSaveError
import com.nohyam.hashtag.ui.sample.sampleWorks

@Composable
fun HashTagNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    // 앱 화면 복원 범위의 로컬 더미 저장본. DB나 날짜별 생성 이력은 아닙니다.
    var savedKeywords by rememberSaveable { mutableStateOf(Bundle()) }
    NavHost(
        navController = navController,
        startDestination = "home",
        modifier = modifier
    ) {
        composable("home") {
            HomeScreen(onSearchClick = {
                navController.navigate("search") {
                    launchSingleTop = true
                }
            })
        }
        composable(
            route = "work/{mediaType}/{id}",
            arguments = listOf(
                navArgument("mediaType") { type = NavType.StringType },
                navArgument("id") { type = NavType.IntType }
            )
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: -1
            val mediaType = entry.arguments?.getString("mediaType").orEmpty()
            val key = "$mediaType/$id"
            WorkDetailScreen(
                id = id,
                mediaType = mediaType,
                savedSelection = savedKeywords.getStringArrayList("selected:$key"),
                onBackClick = { navController.popBackStack() },
                onEditKeywordsClick = {
                    navController.navigate("keywords/$mediaType/$id") { launchSingleTop = true }
                }
            )
        }
        composable(
            route = "keywords/{mediaType}/{id}",
            arguments = listOf(
                navArgument("mediaType") { type = NavType.StringType },
                navArgument("id") { type = NavType.IntType }
            )
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: -1
            val mediaType = entry.arguments?.getString("mediaType").orEmpty()
            val key = "$mediaType/$id"
            KeywordEditScreen(
                id = id,
                mediaType = mediaType,
                savedSelection = savedKeywords.getStringArrayList("selected:$key"),
                createdKeywords = savedKeywords.getStringArrayList("created").orEmpty(),
                usedToday = savedKeywords.getInt("usedToday", 0),
                onBackClick = { navController.popBackStack() },
                onSave = { selected, created ->
                    val existing = sampleWorks.flatMap { it.keywordVotes.keys } +
                        savedKeywords.getStringArrayList("created").orEmpty()
                    val used = savedKeywords.getInt("usedToday", 0)
                    val validWork = sampleWorks.any { it.id == id && it.mediaType == mediaType }
                    if (!validWork || keywordSaveError(selected, created, existing, used) != null) {
                        false
                    } else {
                        // 복사본을 한 번에 교체합니다. 실패·취소 때는 저장본을 변경하지 않습니다.
                        savedKeywords = Bundle(savedKeywords).apply {
                            putStringArrayList("selected:$key", ArrayList(selected))
                            putStringArrayList("created", ArrayList((savedKeywords.getStringArrayList("created").orEmpty() + created).distinct()))
                            putInt("usedToday", used + created.size)
                        }
                        true
                    }
                }
            )
        }
        composable("search") {
            SearchResultScreen(onBackClick = {
                navController.popBackStack()
            }, onWorkClick = { id, mediaType ->
                navController.navigate("work/$mediaType/$id") {
                    launchSingleTop = true
                }
            })
        }
    }
}
