# Chat
Basic Chat System backend

@startuml
title Chat System Model (Supports 1-to-1 and Group Chat)

class User {
+ Long id
+ String username
+ String password
+ String displayName
}

class ChatRoom {
+ Long id
+ String name
+ Boolean isGroupChat
+ LocalDateTime createdAt
}

class ChatRoomUser {
+ Long id
+ LocalDateTime joinedAt
}

class Message {
+ Long id
+ String content
+ LocalDateTime timestamp
}

User "1" --> "0..*" ChatRoomUser : participates in
ChatRoom "1" --> "0..*" ChatRoomUser : has participants
ChatRoom "1" --> "0..*" Message : contains
Message "1" --> "1" User : sender

@enduml
