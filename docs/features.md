# Features

## Chat list
Folders (from your Telegram account), an archive row, quick filters (All, Groups, Channels, Bots), search, and
multi-select for bulk actions. Each row shows the last message, time, delivery status, mute and pin markers, and
unread badges. A live "typing…" replaces the preview while someone types.

## Conversation
- Send text, photos, videos, files, music, a location or a contact.
- Reply, edit, forward (optionally hiding the sender), delete for me or for everyone, pin, copy text, copy message link.
- In-chat search with next/previous result.
- Delivery states: sending, failed, sent, read.
- Enter sends and Shift+Enter adds a line when a hardware keyboard is attached.

### Attach sheet
The **+** button next to the message field opens the Attach sheet:

| Option | Behavior |
|---|---|
| Gallery | System photo picker for images and videos. Videos are sent with correct size (rotation-aware) and duration. |
| File | Any document, sent under its original file name. |
| Music | Audio files, sent with title, artist and duration read from the file. |
| Location | Asks for location permission, then sends your current position. |
| Contact | System contact picker; sends the chosen name and number. |

Text typed in the field becomes the caption for gallery, file and music. Location and contact have no caption, so the
text stays in the field. Failures (unreadable file, location off, permission denied) show an error message.

Received location, contact and music messages currently show as a text placeholder, such as `[Location]`.

## Secret chats
End-to-end encrypted chats with an encryption-key screen, verification banner when the key is unverified or has changed,
auto-delete timer, and a close action.

## Calls
The Calls tab lists your voice and video call history, newest first, read from Telegram's call messages. Filter with
All or Missed (the same pill chips as the chat list); older calls load as you scroll. Missed incoming calls are shown
in red, and tapping a call opens the chat with that person. Starting calls is not supported yet.

## Profiles and contacts
Other users' profiles (shared info, block, report, delete contact) and a searchable contact list.

## Profile tab (profile and settings)
Your own profile (edit name, username, bio, photo) with the settings underneath it on the same page: account,
appearance (system / light / dark), privacy, notifications, and open-source licenses. Each row opens its own screen
and Back returns to the Profile tab. There is no separate Settings tab.

## Adaptive layout
On narrow windows the chat list and the conversation are separate screens. On wide windows (tablets, foldables,
desktop mode) they sit side by side.

## Not yet supported
Voice and video messages, stickers, polls, calls, stories and a camera shortcut in the Attach sheet. Unsupported
messages appear as an italic placeholder instead of being hidden.
