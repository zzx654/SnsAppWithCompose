package com.androiddev.snsappwithcompose.feature.PostDetail

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.androiddev.snsappwithcompose.common.base.BaseViewModel
import com.androiddev.domain.model.Comment
import com.androiddev.domain.model.CommentSortType
import com.androiddev.domain.model.Media
import com.androiddev.domain.use_case.chat.ChatUseCases
import com.androiddev.domain.use_case.postdetail.CommentUseCases
import com.androiddev.domain.use_case.postdetail.PostDetailUseCases
import com.androiddev.domain.use_case.postdetail.VoteUseCases
import com.androiddev.snsappwithcompose.feature.PostDetail.comment.CommentEvent
import com.androiddev.snsappwithcompose.feature.PostDetail.vote.VoteEvent
import com.androiddev.snsappwithcompose.feature.PostDetail.vote.VoteState
import com.androiddev.snsappwithcompose.R
import com.androiddev.snsappwithcompose.common.navigation.component.Screen
import com.androiddev.snsappwithcompose.common.base.UiEvent
import com.androiddev.snsappwithcompose.common.state.AlertDialogState
import com.androiddev.snsappwithcompose.common.state.BottomSheetDialogState

import com.androiddev.snsappwithcompose.common.util.UiText
import com.androiddev.snsappwithcompose.common.util.generateAnonymousNickname
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PostDetailsViewModel @Inject constructor(
    private val postDetailUseCases: PostDetailUseCases,
    private val commentUseCases: CommentUseCases,
    private val voteUseCases: VoteUseCases,
    private val chatUseCases: ChatUseCases,
    savedStateHandle: SavedStateHandle
) : BaseViewModel() {
    //로딩처리. 댓글 상단 고정
    val args:Screen.PostDetailScreen = savedStateHandle.toRoute<Screen.PostDetailScreen>()
    private val _alertDialogState = MutableStateFlow(AlertDialogState())
    val alertDialogState: StateFlow<AlertDialogState> = _alertDialogState.asStateFlow()
    private val _bottomSheetDialogState =  MutableStateFlow(BottomSheetDialogState<CommentOption>())
    val bottomSheetDialogState = _bottomSheetDialogState.asStateFlow()

    private val _postDetailUiState = MutableStateFlow(PostDetailUiState(isLoading = true))
    val postDetailUiState: StateFlow<PostDetailUiState> = _postDetailUiState.asStateFlow()
    private val _commentStateMap = MutableStateFlow<Map<Long, Comment>>(emptyMap())
    val commentStateMap: StateFlow<Map<Long,Comment>> = _commentStateMap.asStateFlow()


    private val _newlyAddedComments = MutableStateFlow<List<Comment>>(emptyList())
    val newlyAddedComments: StateFlow<List<Comment>> = _newlyAddedComments.asStateFlow()

    private val _deletedComments = MutableStateFlow<List<Comment>>(emptyList())
    val deletedComments: StateFlow<List<Comment>> = _deletedComments.asStateFlow()
    private val _notificationComment:MutableStateFlow<Comment?> =  MutableStateFlow(null)
    val notificationComment:StateFlow<Comment?> = _notificationComment.asStateFlow()
    private val _notificationReply:MutableStateFlow<Comment?> =  MutableStateFlow(null)
    val notificationReply:StateFlow<Comment?> = _notificationReply.asStateFlow()
    private val _commentSortType = MutableStateFlow(CommentSortType.OLDEST)
    val commentSortType: StateFlow<CommentSortType> = _commentSortType.asStateFlow()

    private val _anonymousChecked = MutableStateFlow(false)
    val anonymousChecked: StateFlow<Boolean> = _anonymousChecked.asStateFlow()

    private val voteState:VoteState
        get() = postDetailUiState.value.voteState




    private val _commentText = mutableStateOf("")
    val commentText: State<String> = _commentText

    init {
        fetchPostDetail()
        observePostDetailState()

    }
    val pagingCommentStream: Flow<PagingData<Comment>> = combine(
        _commentSortType,
        _notificationComment,
        _notificationReply,
        _newlyAddedComments
    ) { sort, notiComment, notiReply, newlyAdded ->
        val excludeIds = buildSet {
            notiComment?.commentId?.let { add(it) }
            notiReply?.commentId?.let { add(it) }
            addAll(newlyAdded.mapNotNull { it.commentId })
        }
        Pair(sort, excludeIds)
    }.flatMapLatest { (sort, excludeIds) ->

        commentUseCases.GetComments(postId = args.postId, sortType = sort)
            .map { pagingData ->
                pagingData.filter { comment -> comment.commentId !in excludeIds }
            }
    }.cachedIn(viewModelScope)

    fun fetchPostDetail() {
        viewModelScope.launch {
            postDetailUseCases.GetPost(postId = args.postId).collect { result ->
                result.handle (
                    onLoading = {
                        _postDetailUiState.update { it.copy(isLoading = true) }
                    },
                    onSuccess = { post ->
                        if (post.isEmpty()) {
                            emitUiEvent(UiEvent.ShowToast(UiText.StringResource(R.string.post_not_exist_alert)))
                            emitUiEvent(UiEvent.popBackStack)
                        } else {
                            val fetchedPost = post[0]
                            val hasNoVote = fetchedPost.vote == null

                            _postDetailUiState.update { currentState ->
                                currentState.copy(
                                    post = fetchedPost,
                                    isLiked = fetchedPost.isliked,
                                    voteState = if (hasNoVote) {
                                        currentState.voteState.copy(isLoading = false)
                                    } else {
                                        currentState.voteState
                                    }
                                )
                            }
                            if (!hasNoVote) {
                                fetchVoteInfo()
                            }
                        }
                    },
                    onFinally = {
                        _postDetailUiState.update{ it.copy(isLoading = false)}
                    }
                )
            }
        }
        args.notificationCommentId?.let { commentId ->
            loadCommentByNotification(commentId)
        }
    }
    private fun fetchVoteInfo() {
        viewModelScope.launch {
            voteUseCases.getVoteInfo(args.postId).collect { result ->
                result.handle(
                    onSuccess = { vote ->
                        if(vote.voteOptions.isNotEmpty()) {
                            _postDetailUiState.update {
                                it.copy(
                                    voteState = it.voteState.copy(
                                        isMyPost = vote.isMyPost,
                                        hasVoted = vote.hasVoted,
                                        selectedChoiceId = vote.selectedChoiceId,
                                        voteOptions = vote.voteOptions,
                                        isLoading = false
                                    )
                                )
                            }

                        }
                    },
                    onLoading = {
                        _postDetailUiState.update {
                            it.copy( voteState = it.voteState.copy(isLoading = true))
                        }
                    },
                    onFinally = {
                        _postDetailUiState.update {
                            it.copy(
                                voteState = it.voteState.copy(isLoading = false)
                            )
                        }
                    }
                )

            }

        }


    }
    private fun observePostDetailState() {
        viewModelScope.launch {
            postDetailUseCases.GetPostDetailFlow().collect { updatedPost ->
                if (updatedPost != null && updatedPost.postId == args.postId) {
                    _postDetailUiState.update { currentState ->
                        currentState.copy(
                            post = updatedPost,
                            isLiked = updatedPost.isliked
                        )
                    }
                }
            }
        }
    }
    private fun loadCommentByNotification(commentId: Long) {
        viewModelScope.launch {
            commentUseCases.GetNotificationComment(commentId).collect { result ->
                result.handle (
                    onSuccess = { notiComment ->
                        _notificationComment.value = notiComment.comment
                        _notificationReply.value = notiComment.reply
                    },
                    onLoading = {}
                )
            }
        }
    }
    fun onVoteEvent(event: VoteEvent) {
        when(event) {
            is VoteEvent.OnVoteClick -> {
                viewModelScope.launch {
                    if(!voteState.hasVoted) {
                        voteState.selectedChoiceId?.let { optionId ->
                            voteUseCases.vote(args.postId,optionId).collect { result ->
                                result.handle(
                                    onSuccess = { vote ->
                                        if(vote.voteOptions.isNotEmpty()) {
                                            _postDetailUiState.update { currentUiState ->
                                                currentUiState.copy(
                                                    voteState = currentUiState.voteState.copy(
                                                        isMyPost = vote.isMyPost,
                                                        hasVoted = vote.hasVoted,
                                                        selectedChoiceId = vote.selectedChoiceId,
                                                        voteOptions = vote.voteOptions
                                                    )
                                                )

                                            }
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        voteUseCases.cancelVote(args.postId).collect { result ->
                            result.handle(
                                onSuccessUnit = {
                                    _postDetailUiState.update{
                                        it.copy(
                                            voteState = it.voteState.copy(
                                                hasVoted = false,
                                                selectedChoiceId = null
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
            is VoteEvent.SelectOption -> {
                _postDetailUiState.update {
                    it.copy(
                        voteState = it.voteState.copy(
                            selectedChoiceId = event.optionId
                        )
                    )

                }

            }
        }

    }
    fun onCommentEvent(event: CommentEvent) {
        when(event) {
            is CommentEvent.ShowCommentOptions -> {
                showBottomSheetDialog(
                    myUserId = event.myUserId,
                    commentUserId = event.commentUserId,
                    commentId = event.commentId
                )
            }
            is CommentEvent.TypeComment -> {
                _commentText.value = event.comment
            }

            is CommentEvent.ToggleAnonymous -> {
                _anonymousChecked.value = event.checked
            }
            is CommentEvent.ToggleLikeComment -> {
                val comment = event.comment
                val commentId = comment.commentId ?: return
                val currentIsLiked = comment.commentLiked == 1
                val targetIsLiked = !currentIsLiked

                val updatedComment = comment.toggleLike(isLiked = targetIsLiked)


                viewModelScope.launch {
                    commentUseCases.ToggleLikeComment(commentId).collect { result ->
                        result.handle(
                            onSuccess = {
                                _commentStateMap.update { currentMap ->
                                    currentMap + (commentId to updatedComment)
                                }
                            },
                            onError = {
                                _commentStateMap.update { currentMap ->
                                    currentMap + (commentId to comment) // 원래 상태로 원복
                                }
                            }
                        )
                    }
                }
            }
            is CommentEvent.SetCommentSortType -> {
                setLoading(true)
                _commentSortType.value = event.commentSortType
            }

            is CommentEvent.PostComment -> {
                viewModelScope.launch {
                    commentUseCases.PostComment(
                        postId = args.postId?:0,
                        text = commentText.value,
                        anonymousNick = if(anonymousChecked.value) generateAnonymousNickname() else null
                    ).collect { result ->
                        result.handle(
                            onSuccess = {
                                _commentText.value = ""
                                _newlyAddedComments.update { currentList ->
                                    currentList + it
                                }
                            }
                        )
                    }
                }
            }
            is CommentEvent.GotoReplyScreen -> {
                /**id만 보내도록 변경하기**/
                viewModelScope.launch {
                    setEvent(
                        UiEvent.navigate(
                            Screen.ReplyScreen(event.commentId)
                        )
                    )
                }
            }
            else-> null
        }
    }
    fun onPostDetailEvent(event: PostDetailEvent) {
        when (event) {
            is PostDetailEvent.LoadEditedPostDetails -> {
                _postDetailUiState.update { currentState ->
                    currentState.copy(
                        post = event.post
                    )
                }
                fetchVoteInfo()
            }

            is PostDetailEvent.ToggleLikePost -> {
                viewModelScope.launch {
                    postDetailUseCases.ToggleLikePost(event.postId).collect { result ->
                        result.handle(
                            onSuccess = {
                                _postDetailUiState.update { currentUiState ->
                                    currentUiState.copy(isLiked = it.isLiked) }
                            }
                        )
                    }
                }
            }
            is PostDetailEvent.DeletePost -> {
              showDeleteAlert()
            }
            is PostDetailEvent.RequestChat -> {
                postDetailUiState.value.post?.let {
                    requestChat(
                        postId = it.postId
                    )
                }
            }

        }
    }
    private fun requestChat(postId:Long, commentId:Long? = null) {
        viewModelScope.launch {
            postDetailUiState.value.post?.let {
                chatUseCases.createChatRequest(
                    targetUserId = it.userId,
                    postId = postId,
                    commentId = commentId
                ).collect { result ->
                    result.handle(
                        onSuccessUnit = {
                            setEvent(
                                UiEvent.ShowToast(UiText.StringResource(R.string.chat_request_complete))
                            )
                        }
                    )

                }
            }
        }



    }
    private fun showDeleteAlert() {

        _alertDialogState.value = AlertDialogState(
            title = UiText.StringResource(R.string.delete_post_alert),
            confirmText = UiText.StringResource(R.string.confirm),
            cancelText = UiText.StringResource(R.string.cancel),
            onClickConfirm = {
                deletePost(args.postId ?: 0)
                resetDialogState()
            },
            onClickCancel = { resetDialogState() }
        )
    }
    private fun deletePost(postId: Long) {
        viewModelScope.launch {
            postDetailUseCases.DeletePost(postId).collect { result ->
                result.handle(
                    onSuccess = {
                        setEvent(UiEvent.popBackStack)
                    }
                )
            }
        }
    }
    protected fun resetDialogState() {
        _alertDialogState.value = AlertDialogState()
    }
    private fun showBottomSheetDialog(myUserId: Long, commentUserId: Long,commentId:Long) {
        val options = if (myUserId == commentUserId) {
            listOf(CommentOption.Edit, CommentOption.Delete)
        } else {
            listOf(CommentOption.Report, CommentOption.Block, CommentOption.RequestChat)
        }

        _bottomSheetDialogState.value = BottomSheetDialogState(
            showDialog = true,
            options = options,
            onOptionSelected = { option ->
                resetBottomSheetDialogState()
                handleCommentOption(
                    option = option,
                    myUserId = myUserId,
                    commentId = commentId
                )
            },
            onClickCancel = { resetBottomSheetDialogState() }
        )
    }
    private fun handleCommentOption(option: CommentOption,myUserId: Long,commentId:Long) {
        when (option) {
            CommentOption.Edit -> { resetBottomSheetDialogState() }
            CommentOption.Delete -> { resetBottomSheetDialogState() }
            CommentOption.Report -> { resetBottomSheetDialogState() }
            CommentOption.Block -> { resetBottomSheetDialogState() }
            CommentOption.RequestChat -> {
                postDetailUiState.value.post?.let {
                    requestChat(
                        postId = it.postId,
                        commentId = commentId )
                }

            }
        }
    }

    private fun resetBottomSheetDialogState() {
        _bottomSheetDialogState.value = BottomSheetDialogState()
    }

}
data class MediaUiModel(
    val visualMedia: List<Media>, // image + video
    val audioMedia: List<Media>
)


sealed class KeyBoardEvent {
    object HideKeyboard : KeyBoardEvent()
    object ShowKeyboard : KeyBoardEvent()
}