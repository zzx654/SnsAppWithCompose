package com.androiddev.snsappwithcompose.feature.chat.chatnotification

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.androiddev.snsappwithcompose.R

@Composable
fun ChatRequestNotificationItem(
    chatRequestsCount: Int,
    onNotificationClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 15.dp)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onNotificationClick() },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Row {
            ChatRequestIcon()
            Text(text = stringResource(R.string.chat_request))
        }
        Text(text = stringResource(R.string.chat_request_count,chatRequestsCount))

    }

}
@Composable
fun ChatRequestIcon() {
    Box(
        modifier = Modifier
            .size(56.dp) // 전체 크기 지정
            .background(color = Color.Black, shape = CircleShape), // 검은색 원 배경
        contentAlignment = Alignment.Center // 중앙 정렬
    ) {
        Icon(
            imageVector = Icons.Default.ChatBubble, // 머티리얼 기본 챗 아이콘
            contentDescription = "채팅 아이콘",
            tint = Color.White, // 흰색 색상 적용
            modifier = Modifier.size(28.dp) // 내부 아이콘 크기 (여백 조절 효과)
        )
    }
}