# Chat Box consumer guide

Chat Box lets you create an account, connect with people you know, and exchange text messages in private or group conversations.

## Create an account and sign in

1. Open the application and choose **Register**.
2. Enter your phone number, username, display name, email address, and password.
3. Sign in with your email address and password.
4. Use **Logout** to end the session on the current browser.

The browser keeps the login in a server-issued HTTP-only cookie. Reloading the page asks the server to restore the current account. The cookie expires after the configured session lifetime (12 hours by default).

## Add a friend and start a private chat

Use the add-friend action and enter the person’s phone number. Friends and conversations available to your account appear in the sidebar. Select a person or conversation to open it. The application does not provide a public directory in the normal sidebar flow.

To message someone, open the private conversation, enter text, and press **Send** or **Enter**. New messages are saved by the server and delivered to active conversation subscribers. Conversation history is loaded from the server when opened and after a page reload.

## Create a group

Use **Create Group Chat**, enter a name, and choose participants from your friends. The group then appears with your other conversations in the sidebar. Open it to send a message to its participants.

## Presence and message status

Online status is updated when the authenticated client connects or disconnects and may lag during abrupt network loss until the server detects the disconnect. The checkmark in the current UI means **sent and saved on server**. The UI does not currently expose a dependable per-recipient delivered or read receipt, even though the database has status-related schema.

## Current feature boundaries

- The UI supports account registration and login, adding friends, private chats, group creation, text messages, history, and presence.
- There is no supported consumer workflow for editing/deleting an account or removing/unfriending a friend.
- Password recovery, account deletion, message editing/deletion, and read receipts are not presented as supported user features.
- Contact discovery uses phone number. Share it only with people you intend to connect with.

## Help and issue reporting

If the conversation stops updating, reload the page to reconnect and reload saved history. If login does not restore, sign in again. Provide support with the approximate time, browser, and affected conversation; never send your password or session cookie.
