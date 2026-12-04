package com.aiassistant.ui.screens.chat

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos
import com.aiassistant.data.repository.ChatGenerationManager

/** The application owns in-flight variants; screen recreation must recover their original host. */
internal fun activeStreamingBranchGroupId(conversationId: Long): String? =
    ChatGenerationManager.getSession(conversationId)?.takeIf { it.isGenerating.value }?.assistantVariantGroupId

internal data class ChatReplyRowKeys(
    val messageKeys: List<String>,
    val streamingKey: String,
    val hasPersistedReply: Boolean
)

/** A turn's first reply keeps its LazyColumn identity when streaming becomes a saved message. */
internal fun chatReplyRowKeys(
    items: List<DisplayMessageItem>,
    anchorUserMessageId: Long? = null,
    anchorUserGroupId: String? = null
): ChatReplyRowKeys {
    fun messageKey(item: DisplayMessageItem): String = item.groupId?.let { "chat_group:$it" }
        ?: "chat_message:${item.message.id}_${item.message.createdAt}_${item.message.role}"
    val anchor = items.lastOrNull {
        it.message.role == "user" &&
            (it.message.id == anchorUserMessageId || (anchorUserGroupId != null && it.groupId == anchorUserGroupId))
    } ?: if (anchorUserMessageId == null && anchorUserGroupId == null) items.lastOrNull { it.message.role == "user" } else null
    val anchorKey = anchor?.let(::messageKey)
        ?: anchorUserGroupId?.let { "chat_group:$it" }
        ?: anchorUserMessageId?.let { "deleted_user:$it" }
        ?: "pending"
    val streamingKey = "chat_reply:$anchorKey"
    var precedingUserKey: String? = null
    var hasReplyForUser = false
    val keys = items.map { item ->
        when (item.message.role) {
            "user" -> messageKey(item).also {
                precedingUserKey = it
                hasReplyForUser = false
            }
            "assistant" -> if (precedingUserKey != null && !hasReplyForUser) {
                hasReplyForUser = true
                "chat_reply:$precedingUserKey"
            } else messageKey(item)
            else -> messageKey(item)
        }
    }
    return ChatReplyRowKeys(keys, streamingKey, streamingKey in keys)
}

/**
 * 计算 `LazyColumn` 可见内容区的真实底边（不含底部 `contentPadding`，即输入栏正上方）。
 *
 * Compose 中 `LazyListLayoutInfo.viewportEndOffset` 等于 `mainAxisAvailableSize + afterContentPadding`，
 * 包含整个底部输入栏高度。直接拿 `viewportEndOffset` 算溢出，会让流式文本在输入栏背后积压数百像素不滚，
 * 直到 1.dp 底部锚点滑出可见区后触发 `scrollToItem` 单帧猛拽。
 */
internal fun contentViewportEndOffset(viewportEndOffset: Int, afterContentPadding: Int): Int =
    (viewportEndOffset - afterContentPadding.coerceAtLeast(0)).coerceAtLeast(0)

/** Only consume actual bottom overflow; never overshoot and rely on a later layout to undo it. */
internal fun bottomFollowDistance(
    itemOffset: Int,
    itemSize: Int,
    viewportEnd: Int,
    afterContentPadding: Int = 0
): Int = (itemOffset + itemSize - contentViewportEndOffset(viewportEnd, afterContentPadding)).coerceAtLeast(0)

/**
 * 基于真实内容视口底边判断是否处于底部，避免底部 `contentPadding`（输入栏高度）把“已上滑数百像素”误判为贴底。
 */
internal fun isAtMeasuredBottom(
    totalItemsCount: Int,
    lastVisibleIndex: Int?,
    lastVisibleOffset: Int,
    lastVisibleSize: Int,
    viewportEndOffset: Int,
    afterContentPadding: Int,
    canScrollForward: Boolean,
    tolerancePx: Int = 24
): Boolean {
    if (totalItemsCount <= 0 || lastVisibleIndex == null) return true
    if (!canScrollForward) return true
    if (lastVisibleIndex < totalItemsCount - 1) return false
    return bottomFollowDistance(lastVisibleOffset, lastVisibleSize, viewportEndOffset, afterContentPadding) <=
        tolerancePx.coerceAtLeast(0)
}

internal data class AutoFollowScrollSnapshot(
    val isDragging: Boolean,
    val isScrolling: Boolean,
    val isProgrammaticScroll: Boolean,
    val atBottom: Boolean
)

internal data class AutoFollowScrollStep(
    val autoFollowOutput: Boolean,
    val sawUserScroll: Boolean
)

/**
 * 流式自动跟随状态归约：
 * - 用户手指拖动始终立即生效，避免与用户抢占阅读位置；
 * - 程序化滚动期间的中间帧绝不误关 `autoFollowOutput`；
 * - 仅在真实用户滑动（含惯性滑行）停在底部时恢复 `autoFollowOutput`，不干扰 `autoScrollToBottomOnSend=false`。
 */
internal fun reduceAutoFollowOnScrollState(
    currentAutoFollow: Boolean,
    sawUserScroll: Boolean,
    isDragging: Boolean,
    isScrolling: Boolean,
    isProgrammaticScroll: Boolean,
    atBottom: Boolean
): AutoFollowScrollStep {
    if (isDragging) {
        return AutoFollowScrollStep(autoFollowOutput = atBottom, sawUserScroll = true)
    }
    if (isScrolling) {
        if (isProgrammaticScroll) {
            return AutoFollowScrollStep(autoFollowOutput = currentAutoFollow, sawUserScroll = sawUserScroll)
        }
        return AutoFollowScrollStep(autoFollowOutput = atBottom, sawUserScroll = true)
    }
    if (sawUserScroll) {
        return AutoFollowScrollStep(
            autoFollowOutput = if (atBottom) true else currentAutoFollow,
            sawUserScroll = false
        )
    }
    return AutoFollowScrollStep(autoFollowOutput = currentAutoFollow, sawUserScroll = false)
}

/**
 * 删除消息前的可见行锚点：删除后按 key 找回同一条消息并恢复像素偏移。
 *
 * 旧实现用 firstVisibleItemIndex - 1 手动补偿，只有“删除行恰好在视口上方且行数减一”才成立；
 * 删除变体分页时行数不变，反而会把整个窗口向上推一行。
 */
internal data class ChatListAnchor(
    val key: String,
    val offset: Int
)

/** 删除后解析锚点：目标 key 仍存在时返回其新索引，否则返回 -1 交给列表默认锚定。 */
internal fun resolveChatListAnchor(keys: List<String>, anchorKey: String?): Int {
    if (anchorKey == null) return -1
    return keys.indexOf(anchorKey)
}

/**
 * 流式跟随信号：正文与思考长度不足以覆盖“气泡长高但正文没变”的情形。
 *
 * 请求失败时正文可能一个字符都没有，气泡变高全部来自状态胶囊（“正在连接…”→ 具体报错文案）
 * 与逐条追加的实时 Key 报错明细。只监听正文长度会让这些报错无法像流式输出一样推动页面上滑，
 * 因此把这两项一并纳入采样。
 */
internal data class ChatFollowSignal(
    val outputLength: Int,
    val thinkingLength: Int,
    val statusText: String?,
    val keyErrorCount: Int
)

internal fun chatFollowSignal(
    output: String,
    thinking: String,
    reconnectStatus: String?,
    keyErrors: List<String>
): ChatFollowSignal = ChatFollowSignal(
    outputLength = output.length,
    thinkingLength = thinking.length,
    statusText = reconnectStatus,
    keyErrorCount = keyErrors.size
)

/**
 * 失败收尾是否还需要贴底：用户已经手动拖动阅读位置时让出控制，与流式跟随同一规则。
 */
internal fun shouldFollowFailedReply(autoFollowOutput: Boolean, isDragging: Boolean): Boolean =
    autoFollowOutput && !isDragging

internal suspend fun LazyListState.followMeasuredBottom() {
    val layout = layoutInfo
    val lastIndex = layout.totalItemsCount - 1
    if (lastIndex < 0) return
    if (!canScrollForward) return

    val lastVisible = layout.visibleItemsInfo.lastOrNull()
    if (lastVisible != null && lastVisible.index == lastIndex) {
        val distance = bottomFollowDistance(
            itemOffset = lastVisible.offset,
            itemSize = lastVisible.size,
            viewportEnd = layout.viewportEndOffset,
            afterContentPadding = layout.afterContentPadding
        )
        if (distance > 0) scrollBy(distance.toFloat())
        return
    }

    // 1.dp 底部锚点刚被流式增量推出视口、但流式回复本身仍在可见列表时，
    // 先沿已测量的流式气泡底边平滑 scrollBy 拉回锚点，避免 scrollToItem 硬切与重置 itemAnimator。
    if (lastVisible != null && lastVisible.index == lastIndex - 1) {
        val step = bottomFollowDistance(
            itemOffset = lastVisible.offset,
            itemSize = lastVisible.size + layout.mainAxisItemSpacing,
            viewportEnd = layout.viewportEndOffset,
            afterContentPadding = layout.afterContentPadding
        ).coerceAtLeast(1)
        scrollBy(step.toFloat())
        val updated = layoutInfo
        val updatedLast = updated.visibleItemsInfo.lastOrNull { it.index == updated.totalItemsCount - 1 }
        if (updatedLast != null) {
            val remaining = bottomFollowDistance(
                itemOffset = updatedLast.offset,
                itemSize = updatedLast.size,
                viewportEnd = updated.viewportEndOffset,
                afterContentPadding = updated.afterContentPadding
            )
            if (remaining > 0 && canScrollForward) scrollBy(remaining.toFloat())
            return
        }
        if (!canScrollForward) return
    }

    scrollToItem(lastIndex)
    withFrameNanos { }
    val settled = layoutInfo
    val last = settled.visibleItemsInfo.lastOrNull { it.index == settled.totalItemsCount - 1 } ?: return
    val distance = bottomFollowDistance(
        itemOffset = last.offset,
        itemSize = last.size,
        viewportEnd = settled.viewportEndOffset,
        afterContentPadding = settled.afterContentPadding
    )
    if (distance > 0 && canScrollForward) scrollBy(distance.toFloat())
}
