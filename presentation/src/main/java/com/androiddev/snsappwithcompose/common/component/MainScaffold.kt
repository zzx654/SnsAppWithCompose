package com.androiddev.snsappwithcompose.common.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.androiddev.snsappwithcompose.common.navigation.bottom_navigation.component.BottomNavItem
import com.androiddev.snsappwithcompose.common.navigation.bottom_navigation.component.BottomNavigationBar
import com.androiddev.snsappwithcompose.feature.home.HomeScreen
import com.androiddev.snsappwithcompose.common.navigation.component.Screen
import com.androiddev.snsappwithcompose.common.navigation.component.Screen.HomeScreen
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Notifications

import androidx.compose.runtime.getValue

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.androiddev.snsappwithcompose.feature.chat.ChatViewModel
import com.androiddev.snsappwithcompose.feature.chat.chatnotification.ChatNotificationScreen

import com.androiddev.snsappwithcompose.feature.home.tags.TagViewModel
import com.androiddev.snsappwithcompose.feature.home.user.UserViewModel

import com.androiddev.snsappwithcompose.feature.notification.NotificationScreen
import com.androiddev.snsappwithcompose.feature.notification.NotificationViewModel

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun MainScaffold(
    rootNavController: NavHostController,
    startTab: Screen = HomeScreen,
    tagViewModel: TagViewModel,
    userViewModel: UserViewModel,
    notificationViewModel: NotificationViewModel,
    chatViewModel: ChatViewModel,
    onHomeReadyChange: (Boolean) -> Unit
) {
    val tabNavController = rememberNavController()
    val hasNewNoti by notificationViewModel.hasUnreadNotification.collectAsStateWithLifecycle()
    val chatRequestsCount by chatViewModel.chatRequestsCount.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            Column {
                HorizontalDivider(color = Color.Gray, thickness = 0.5.dp)
                BottomNavigationBar(
                    items = listOf(
                        BottomNavItem("홈", HomeScreen, Icons.Default.Home),
                        BottomNavItem("글쓰기", Screen.UploadPostScreen(), Icons.Default.Create),
                        BottomNavItem("알림", Screen.NotificationScreen,Icons.Default.Notifications,hasNewNoti),
                        BottomNavItem("채팅",Screen.ChatNotificationScreen,Icons.Default.ChatBubble,chatRequestsCount>0)

                        //여기다가 hasNew포함 알림처리
                    ),
                    initialScreen = Screen.InitScreen::class,
                    navController = tabNavController,
                    onItemClick = {
                        if(it.route == Screen.UploadPostScreen()) {
                            rootNavController.navigate(it.route)
                        } else {
                            tabNavController.navigate(it.route) {
                                //if (it.route != Screen.UploadPostScreen) {
                                popUpTo(tabNavController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                                // }
                            }
                        }
                    }
                )
            }
        }

    ) { paddingValues ->
        NavHost(
            navController = tabNavController,
            startDestination = startTab,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable<HomeScreen> {
                BackHandler(true) {
                }
                HomeScreen(
                    navController = rootNavController,
                    tagViewModel = tagViewModel,
                    userViewModel = userViewModel,
                    onHomeReady = { onHomeReadyChange(it) }
                )
            }
            composable<Screen.NotificationScreen> {
                BackHandler(true) {
                }
                NotificationScreen(viewModel = notificationViewModel)
            }
            composable<Screen.ChatNotificationScreen> {
                BackHandler(true) {
                }
                ChatNotificationScreen(
                    viewModel = chatViewModel,
                    navController = rootNavController
                )
            }
        }

    }
}