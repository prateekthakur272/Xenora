package io.github.prateekthakur272.xenora.presentation.features.calls.state

import androidx.compose.runtime.Stable
import io.github.prateekthakur272.xenora.domain.model.CallRecord

enum class CallsFilter { All, Missed }

data class CallsUiState(
    val calls: List<CallRecord> = emptyList(),
    val filter: CallsFilter = CallsFilter.All,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
)

@Stable
class CallsActions(
    val onFilter: (CallsFilter) -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onOpenChat: (chatId: Long) -> Unit = {},
)
