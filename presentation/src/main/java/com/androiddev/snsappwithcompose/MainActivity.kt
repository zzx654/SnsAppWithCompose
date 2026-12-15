package com.androiddev.snsappwithcompose


import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.navigation.compose.rememberNavController
import com.androiddev.snsappwithcompose.common.navigation.component.Navigation
import com.androiddev.snsappwithcompose.ui.theme.SnsAppWithComposeTheme
import dagger.hilt.android.AndroidEntryPoint
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.androiddev.snsappwithcompose.feature.chat.ChatViewModel
import com.androiddev.snsappwithcompose.feature.notification.NotificationViewModel
import com.androiddev.snsappwithcompose.feature.notification.PendingNotification
import com.androiddev.snsappwithcompose.service.fcm.FcmKeys

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val notificationViewModel: NotificationViewModel by viewModels()
    private val chatViewModel: ChatViewModel by viewModels()

    @SuppressLint("RestrictedApi", "UnusedMaterial3ScaffoldPaddingParameter")
    @RequiresApi(Build.VERSION_CODES.N)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
       // createNotificationChannel(this)
        handleNotificationIntent(intent)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // 권한 요청 콜백 등록
        val requestNotificationPermissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
                if (isGranted) {
                    // 권한 허용됨
                } else {
                    // 권한 거부됨
                }
            }
        setContent {

            val navController = rememberNavController()
            val useDarkIcons = !isSystemInDarkTheme()
            val selectionColors = TextSelectionColors(
                handleColor = Color.Gray,         // 선택 핸들의 색상
                backgroundColor = Color.LightGray // 선택 영역 배경의 색상
            )

            SnsAppWithComposeTheme {
                Surface(
                    color = androidx.compose.material3.MaterialTheme.colorScheme.background,
                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .fillMaxSize()
                        .focusable(true)
                        .navigationBarsPadding()
                        .systemBarsPadding()
                ) {
                    CompositionLocalProvider(
                        LocalTextSelectionColors provides selectionColors,
                        LocalOverscrollFactory provides null
                    ) {
                        Navigation(
                            notificationViewModel = notificationViewModel,
                            chatViewModel = chatViewModel,
                            navController = navController,
                            modifier = Modifier.fillMaxSize()
                        )
                        val sampleData = listOf("유튜브 모작 영상 아이템 1개","유튜브 모작 영상 아이템 2개")
                        //val sampleData = listOf("유튜브 모작 영상 아이템 1개","유튜브 모작 영상 아이템 2개","3","4","5","6","7")
                        //YouTubeStyleProfileScreen()
                    }

                }
            }
        }
        // Android 13 이상이면 알림 권한 요청
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }
    private fun handleNotificationIntent(intent: Intent) {
        val chatRequestId = intent.getLongExtra(FcmKeys.CHAT_REQUEST_ID, -1L)
        val extraJson = intent.getStringExtra(FcmKeys.EXTRA_JSON) ?: ""

        if (chatRequestId != -1L) {
            // 채팅 요청 알림 클릭으로 진입한 경우
            chatViewModel.setChatRequestPending()
            intent.removeExtra(FcmKeys.CHAT_REQUEST_ID)
            intent.removeExtra(FcmKeys.EXTRA_JSON)
            return
        }

        val type = intent.getStringExtra(FcmKeys.TYPE) ?: return
        val pending = PendingNotification(
            notificationId = intent.getLongExtra(FcmKeys.NOTIFICATION_ID, 0L),
            type = type,
            extraJson = extraJson
        )
        notificationViewModel.setPending(pending)
    }
}
