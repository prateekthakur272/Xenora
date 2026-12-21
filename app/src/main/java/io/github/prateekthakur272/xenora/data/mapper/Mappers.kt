package io.github.prateekthakur272.xenora.data.mapper

import io.github.prateekthakur272.xenora.data.telegram.TelegramStore
import io.github.prateekthakur272.xenora.data.telegram.key
import io.github.prateekthakur272.xenora.domain.model.CallEndReason
import io.github.prateekthakur272.xenora.domain.model.Chat
import io.github.prateekthakur272.xenora.domain.model.ChatKind
import io.github.prateekthakur272.xenora.domain.model.DeliveryStatus
import io.github.prateekthakur272.xenora.domain.model.Message
import io.github.prateekthakur272.xenora.domain.model.MessageContent
import io.github.prateekthakur272.xenora.domain.model.Reply
import io.github.prateekthakur272.xenora.domain.model.SAVED_MESSAGES_TITLE
import io.github.prateekthakur272.xenora.domain.model.SecretChatDetails
import io.github.prateekthakur272.xenora.domain.model.SecretChatStage
import io.github.prateekthakur272.xenora.domain.model.UrlPreview
import io.github.prateekthakur272.xenora.domain.model.UserProfile
import io.github.prateekthakur272.xenora.domain.model.UserStatus
import io.github.prateekthakur272.xenora.domain.model.formatAutoDeleteDuration
import io.github.prateekthakur272.xenora.domain.model.formatCallDuration
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

/** Converts TDLib objects into domain models. Only the data layer may touch TdApi. */
@Singleton
class TdMapper @Inject constructor(private val store: TelegramStore) {

    fun isSavedMessages(c: TdApi.Chat): Boolean {
        val selfId = (store.option("my_id") as? TdApi.OptionValueInteger)?.value ?: return false
        return (c.type as? TdApi.ChatTypePrivate)?.userId == selfId
    }

    fun chat(c: TdApi.Chat, list: TdApi.ChatList = TdApi.ChatListMain()): Chat {
        val main = c.positions.firstOrNull { it.list.key() == list.key() }
        val saved = isSavedMessages(c)
        return Chat(
            id = c.id,
            title = if (saved) SAVED_MESSAGES_TITLE else c.title,
            kind = when (val t = c.type) {
                is TdApi.ChatTypePrivate -> ChatKind.Private
                is TdApi.ChatTypeSecret -> ChatKind.Secret
                is TdApi.ChatTypeBasicGroup -> ChatKind.Group
                is TdApi.ChatTypeSupergroup -> if (t.isChannel) ChatKind.Channel else ChatKind.Group
                else -> ChatKind.Private
            },
            lastMessagePreview = c.lastMessage?.let { preview(it.content) }.orEmpty(),
            lastMessageDate = c.lastMessage?.date ?: 0,
            unreadCount = c.unreadCount + if (c.isMarkedAsUnread && c.unreadCount == 0) 1 else 0,
            isPinned = main?.isPinned == true,
            isMuted = c.notificationSettings?.muteFor?.let { it > 0 } == true,
            activity = activity(c.id),
            avatarFileId = if (saved) null else c.photo?.small?.id,
            isVerified = isVerified(c),
            isBot = (c.type as? TdApi.ChatTypePrivate)?.let { store.user(it.userId)?.type is TdApi.UserTypeBot } == true,
            isSavedMessages = saved,
            lastMessageStatus = c.lastMessage?.takeIf { it.isOutgoing }?.let { m ->
                when {
                    m.sendingState is TdApi.MessageSendingStatePending -> DeliveryStatus.Sending
                    m.sendingState is TdApi.MessageSendingStateFailed -> DeliveryStatus.Failed
                    m.id <= c.lastReadOutboxMessageId -> DeliveryStatus.Read
                    else -> DeliveryStatus.Sent
                }
            },
            autoDeleteSeconds = c.messageAutoDeleteTime,
            canDeleteForEveryone = c.canBeDeletedForAllUsers,
            secretChat = secretDetails(c),
        )
    }

    private fun secretDetails(c: TdApi.Chat): SecretChatDetails? {
        val secretType = c.type as? TdApi.ChatTypeSecret ?: return null
        val sc = store.secretChat(secretType.secretChatId)
        val stage = when (sc?.state) {
            is TdApi.SecretChatStateReady -> SecretChatStage.Ready
            is TdApi.SecretChatStateClosed -> SecretChatStage.Closed
            else -> SecretChatStage.Pending
        }
        return SecretChatDetails(
            secretChatId = secretType.secretChatId,
            peerUserId = secretType.userId,
            stage = stage,
            isOutbound = sc?.isOutbound ?: true,
            autoDeleteSeconds = c.messageAutoDeleteTime,
            keyHash = sc?.keyHash ?: ByteArray(0),
            layer = sc?.layer ?: 0,
        )
    }

    /** [selfId] is the signed-in user's id; [full] holds the bio and common-group count once Telegram has sent it. */
    fun profile(u: TdApi.User, full: TdApi.UserFullInfo?, selfId: Long?): UserProfile = UserProfile(
        id = u.id,
        firstName = u.firstName,
        lastName = u.lastName,
        username = u.usernames?.activeUsernames?.firstOrNull() ?: u.usernames?.editableUsername?.ifEmpty { null },
        phone = u.phoneNumber?.takeIf { it.isNotBlank() }?.let { if (it.startsWith("+")) it else "+$it" },
        bio = full?.bio?.text?.ifBlank { null },
        avatarFileId = u.profilePhoto?.big?.id,
        status = when (val s = u.status) {
            is TdApi.UserStatusOnline -> UserStatus.Online
            is TdApi.UserStatusOffline -> UserStatus.Offline(s.wasOnline)
            is TdApi.UserStatusRecently -> UserStatus.Recently
            is TdApi.UserStatusLastWeek -> UserStatus.LastWeek
            is TdApi.UserStatusLastMonth -> UserStatus.LastMonth
            else -> UserStatus.LongAgo
        },
        isVerified = u.verificationStatus?.isVerified == true,
        isBot = u.type is TdApi.UserTypeBot,
        isPremium = u.isPremium,
        isContact = u.isContact,
        isSelf = u.id == selfId,
        commonGroups = full?.groupInCommonCount ?: 0,
    )

    private fun isVerified(c: TdApi.Chat): Boolean = when (val t = c.type) {
        is TdApi.ChatTypePrivate -> store.user(t.userId)?.verificationStatus?.isVerified == true
        is TdApi.ChatTypeSecret -> store.user(t.userId)?.verificationStatus?.isVerified == true
        is TdApi.ChatTypeSupergroup -> store.supergroup(t.supergroupId)?.verificationStatus?.isVerified == true
        else -> false
    }

    fun message(m: TdApi.Message): Message {
        val chat = store.chat(m.chatId)
        return Message(
            id = m.id,
            chatId = m.chatId,
            // Names label people in groups only; in a private chat or a channel it would just repeat the chat title.
            senderName = if (m.isOutgoing || !isGroup(chat)) null else senderName(m.senderId, chat),
            isOutgoing = m.isOutgoing,
            date = m.date,
            content = content(m.content),
            status = when {
                m.sendingState is TdApi.MessageSendingStatePending -> DeliveryStatus.Sending
                m.sendingState is TdApi.MessageSendingStateFailed -> DeliveryStatus.Failed
                m.isOutgoing && chat != null && m.id <= chat.lastReadOutboxMessageId -> DeliveryStatus.Read
                else -> DeliveryStatus.Sent
            },
            isEdited = m.editDate != 0,
            isPinned = m.isPinned,
            replyTo = reply(m.replyTo),
            forwardedFrom = forwardedFrom(m.forwardInfo),
        )
    }

    private fun forwardedFrom(info: TdApi.MessageForwardInfo?): String? = info?.origin?.let(::originName)

    private fun originName(origin: TdApi.MessageOrigin?): String? = when (origin) {
        is TdApi.MessageOriginUser -> store.user(origin.senderUserId)?.let { u -> "${u.firstName} ${u.lastName}".trim() }
        is TdApi.MessageOriginHiddenUser -> origin.senderName
        is TdApi.MessageOriginChat -> store.chat(origin.senderChatId)?.title
        is TdApi.MessageOriginChannel -> store.chat(origin.chatId)?.title
        else -> null
    }

    private fun reply(r: TdApi.MessageReplyTo?): Reply? {
        val m = r as? TdApi.MessageReplyToMessage ?: return null
        val author = originName(m.origin)
        val preview = m.quote?.text?.text?.takeIf { it.isNotBlank() } ?: m.content?.let(::preview) ?: "Message"
        return Reply(m.messageId, author, preview)
    }

    fun content(c: TdApi.MessageContent): MessageContent =
        when (c) {
            is TdApi.MessageText -> MessageContent.Text(c.text.text, c.linkPreview?.let(::linkPreview))
            is TdApi.MessagePhoto -> photo(c) ?: MessageContent.Unsupported(preview(c))
            is TdApi.MessageVideo -> video(c)
            is TdApi.MessageDocument -> document(c)
            is TdApi.MessageCall -> call(c)
            is TdApi.MessageLocation -> MessageContent.Location(
                latitude = c.location.latitude,
                longitude = c.location.longitude,
            )
            is TdApi.MessageVenue -> MessageContent.Location(
                latitude = c.venue.location.latitude,
                longitude = c.venue.location.longitude,
                title = c.venue.title.takeIf { it.isNotBlank() },
                address = c.venue.address.takeIf { it.isNotBlank() },
            )
            else -> MessageContent.Unsupported(preview(c))
        }

    private fun call(c: TdApi.MessageCall): MessageContent.Call {
        val reason = when (c.discardReason) {
            is TdApi.CallDiscardReasonMissed -> CallEndReason.Missed
            is TdApi.CallDiscardReasonDeclined -> CallEndReason.Declined
            is TdApi.CallDiscardReasonDisconnected -> CallEndReason.Disconnected
            is TdApi.CallDiscardReasonUpgradeToGroupCall -> CallEndReason.UpgradedToGroup
            else -> CallEndReason.Completed
        }
        return MessageContent.Call(
            isVideo = c.isVideo,
            reason = reason,
            durationSeconds = c.duration.coerceAtLeast(0),
        )
    }

    /** Picks the largest size up to ~1280px: sharp enough for a bubble without downloading the original. */
    private fun photo(c: TdApi.MessagePhoto): MessageContent.Photo? {
        val best = bestPhotoSize(c.photo) ?: return null
        val smallId = c.photo.sizes.orEmpty()
            .minByOrNull { it.width * it.height }
            ?.photo?.id
            ?.takeIf { it != best.photo.id }
        return MessageContent.Photo(
            fileId = best.photo.id,
            width = best.width,
            height = best.height,
            caption = c.caption.text,
            thumbnailFileId = smallId,
            miniThumbnail = c.photo.minithumbnail?.data,
        )
    }

    private fun bestPhotoSize(photo: TdApi.Photo): TdApi.PhotoSize? {
        val sizes = photo.sizes.orEmpty()
        return sizes.filter { maxOf(it.width, it.height) <= 1280 }.maxByOrNull { it.width * it.height }
            ?: sizes.minByOrNull { it.width * it.height }
    }

    private fun video(c: TdApi.MessageVideo): MessageContent.Video {
        val v = c.video
        val file = v.video
        val staticVideoThumbId = v.thumbnail
            ?.takeUnless {
                it.format is TdApi.ThumbnailFormatMpeg4 ||
                    it.format is TdApi.ThumbnailFormatTgs ||
                    it.format is TdApi.ThumbnailFormatWebm
            }
            ?.file?.id
        val thumbId = c.cover?.let(::bestPhotoSize)?.photo?.id ?: staticVideoThumbId
        val mini = c.cover?.minithumbnail?.data ?: v.minithumbnail?.data
        val sizeBytes = file.expectedSize.takeIf { it > 0L } ?: file.size
        return MessageContent.Video(
            fileId = file.id,
            thumbnailFileId = thumbId,
            width = v.width,
            height = v.height,
            durationSeconds = v.duration,
            fileSizeBytes = sizeBytes,
            mimeType = v.mimeType,
            fileName = v.fileName,
            caption = c.caption.text,
            miniThumbnail = mini,
            supportsStreaming = v.supportsStreaming,
        )
    }

    private fun document(c: TdApi.MessageDocument): MessageContent.Document {
        val d = c.document
        val file = d.document
        val sizeBytes = file.expectedSize.takeIf { it > 0L } ?: file.size
        return MessageContent.Document(
            fileId = file.id,
            fileName = d.fileName.ifBlank { "Document" },
            mimeType = d.mimeType,
            fileSizeBytes = sizeBytes,
            thumbnailFileId = d.thumbnail?.file?.id,
            caption = c.caption.text,
        )
    }

    private fun linkPreview(lp: TdApi.LinkPreview): UrlPreview {
        val thumbId = when (val t = lp.type) {
            is TdApi.LinkPreviewTypePhoto -> bestPhotoSize(t.photo)?.photo?.id
            is TdApi.LinkPreviewTypeArticle -> t.photo?.let(::bestPhotoSize)?.photo?.id
            is TdApi.LinkPreviewTypeVideo -> t.cover?.let(::bestPhotoSize)?.photo?.id ?: t.video?.thumbnail?.file?.id
            is TdApi.LinkPreviewTypeDocument -> t.document?.thumbnail?.file?.id
            else -> null
        }
        return UrlPreview(
            url = lp.url,
            displayUrl = lp.displayUrl.ifBlank { lp.url },
            siteName = lp.siteName.takeIf { it.isNotBlank() },
            title = lp.title.takeIf { it.isNotBlank() },
            description = lp.description?.text?.takeIf { it.isNotBlank() },
            thumbnailFileId = thumbId,
        )
    }

    private fun isGroup(chat: TdApi.Chat?): Boolean = when (val t = chat?.type) {
        is TdApi.ChatTypeBasicGroup -> true
        is TdApi.ChatTypeSupergroup -> !t.isChannel
        else -> false
    }

    private fun senderName(s: TdApi.MessageSender, chat: TdApi.Chat?): String? = when (s) {
        is TdApi.MessageSenderUser -> store.user(s.userId)?.let { u -> "${u.firstName} ${u.lastName}".trim() }
        is TdApi.MessageSenderChat -> store.chat(s.chatId)?.title
        else -> null
    } ?: chat?.title

    private fun activity(chatId: Long): String? {
        val actions = store.chatActions.value[chatId]?.takeIf { it.isNotEmpty() } ?: return null
        return when (actions.first()) {
            is TdApi.ChatActionTyping -> "typing…"
            is TdApi.ChatActionRecordingVoiceNote -> "recording voice message…"
            is TdApi.ChatActionRecordingVideo, is TdApi.ChatActionRecordingVideoNote -> "recording video…"
            is TdApi.ChatActionUploadingPhoto, is TdApi.ChatActionUploadingVideo,
            is TdApi.ChatActionUploadingDocument, is TdApi.ChatActionUploadingVoiceNote,
            is TdApi.ChatActionUploadingVideoNote -> "sending file…"
            is TdApi.ChatActionChoosingSticker -> "choosing sticker…"
            else -> "active…"
        }
    }

    /** One-line text for the chat list and for media we cannot render yet. */
    fun preview(c: TdApi.MessageContent): String = when (c) {
        is TdApi.MessageText -> c.text.text
        is TdApi.MessagePhoto -> labelled("Photo", c.caption.text)
        is TdApi.MessageVideo -> labelled("Video", c.caption.text)
        is TdApi.MessageAnimation -> labelled("GIF", c.caption.text)
        is TdApi.MessageAudio -> labelled("Audio", c.caption.text)
        is TdApi.MessageDocument -> labelled("File", c.caption.text)
        is TdApi.MessageVoiceNote -> labelled("Voice message", c.caption.text)
        is TdApi.MessageVideoNote -> "Video message"
        is TdApi.MessageSticker -> "${c.sticker.emoji} Sticker".trim()
        is TdApi.MessageLocation -> "Location"
        is TdApi.MessageVenue -> c.venue.title.takeIf { it.isNotBlank() }?.let { "Location · $it" } ?: "Location"
        is TdApi.MessageContact -> "Contact"
        is TdApi.MessagePoll -> "Poll"
        is TdApi.MessageCall -> {
            val base = when (c.discardReason) {
                is TdApi.CallDiscardReasonMissed -> if (c.isVideo) "Missed video call" else "Missed call"
                is TdApi.CallDiscardReasonDeclined -> if (c.isVideo) "Declined video call" else "Declined call"
                is TdApi.CallDiscardReasonUpgradeToGroupCall -> if (c.isVideo) "Group video call" else "Group call"
                else -> if (c.isVideo) "Video call" else "Voice call"
            }
            val dur = formatCallDuration(c.duration)
            if (dur.isNotEmpty() && c.discardReason !is TdApi.CallDiscardReasonMissed && c.discardReason !is TdApi.CallDiscardReasonDeclined) {
                "$base · $dur"
            } else {
                base
            }
        }
        is TdApi.MessageChatSetMessageAutoDeleteTime ->
            if (c.messageAutoDeleteTime <= 0) "Auto-delete timer disabled"
            else "Self-destruct timer: ${formatAutoDeleteDuration(c.messageAutoDeleteTime)}"
        else -> "Message"
    }

    private fun labelled(label: String, caption: String) = if (caption.isBlank()) label else "$label, $caption"
}
