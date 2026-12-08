# CSEN 503 Team Chat

## Team members

- [Michael Adel 64-1220]
- [Mahmoud Alaaeldeen 64-10605]
- [Nourhan reda ahmed 61-16324]
- [Amir Tarek Salah  61-5649]

## Project overview

A Java 21 client-server messaging application. One laptop runs the server, and users open the mobile-friendly web client on devices connected to the same Wi-Fi network.

## Features

- Register an account and sign in with a username and password.
- Store accounts, group memberships, and accepted messages across server restarts.
- Chat in the shared General Chat or send private one-to-one messages.
- Create private groups. Only the creator of group can add registered users or remove members.
- Show registered users as online or offline. Online means they have an active chat connection; a dropped connection is detected by the server heartbeat.
- Replay missed messages when a client reconnects.
- Select between the **CUSTOM** and **JSON-based** application-layer message protocols.

## Design

- **Network/link:** The laptop and client devices connect through the same Wi-Fi network. The server prints a LAN URL for other devices.
- **Transport:** The browser sends requests over HTTP/TCP. Server-Sent Events (SSE) over a long-lived HTTP/TCP connection deliver live messages and presence updates.
- **Application:** CUSTOM and JSON-based message protocols encode and decode chat messages. CUSTOM escapes delimiters, backslashes, and line breaks; JSON uses named message fields.
- **Storage:** `ChatRepository` stores account, group, membership, and message records in `data/chat-data.txt`. Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes, not plain text.

## Tools used for project and language 

- Java 21
- No external libraries

## Run the server

open the repository in vscode and then hit the "run java" for the "ChatWebServer.java" file , terminal shows the current IP Address phones and devices need to connect to to reach the website 

Open `http://localhost:8080` on the server laptop. On phones connected to the same Wi-Fi, open the LAN URL printed by the server. Allow Java through the laptop firewall on the private network if prompted.

Persistent chat data is stored in `data/chat-data.txt`, relative to the server's working directory. Back up this file to preserve accounts, groups, and messages. Login sessions are temporary and users sign in again after a server restart.

## Project structure

- `src/teamchat/ChatWebServer.java` — HTTP endpoints, authentication checks, message delivery, presence, and group management
- `src/teamchat/ChatRepository.java` — accounts, password verification, group ownership and membership, access checks, and persistence
- `src/teamchat/Message.java` — chat message data model
- `src/teamchat/ProtocolCodec.java` — CUSTOM and JSON message encoding and decoding
- `src/teamchat/ServerMetrics.java` — connection and message metrics
- `src/teamchat/WebClientPage.java` — browser HTML, CSS, and JavaScript
- `src/teamchat/MessageStore.java` — unused in-memory store retained from the first draft
- `tools/PerformanceBenchmark.java` — functional and performance benchmark
- `docs/Design-and-Evaluation.pdf` — design, tests, and measured performance

