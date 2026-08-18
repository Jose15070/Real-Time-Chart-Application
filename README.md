# FLAMES Chat Application

**FLAMES** is a real-time chat application with a medium purple and milk white interface, Instagram-style chat boxes, and themed conversations.

## Direct Link

**http://localhost:8080**

## Quick Start

```bash
cd ~/queue-chat-app
chmod +x run.sh
./run.sh
```

## Features

- 2-second FLAMES intro animation with Siri-style typing
  - **F** Friend
  - **L** Lover
  - **A** Affair
  - **M** Marriage
  - **E** Enemy
  - **S** Sister
- Username and password login (letters and numbers only)
- Unique User ID for every account (example: `FLM-8K2M9X`)
- Chat with anyone using their User ID
- Instagram-style chat interface
- Send text, photos, GIFs, and stickers
- Chat themes: Friend, Lover, Affair, Marriage, Enemy, Sister
- Profile picture, username change, and default theme settings

## How to Use

1. Start the app and watch the FLAMES animation
2. Register with a username like `Jose12` and a simple password
3. Copy your User ID from the sidebar
4. Share your ID with friends so they can chat with you
5. Enter another user's ID in the search box to start chatting
6. Open profile settings to change username, password, photo, and default theme

## Tech Stack

- Java embedded web server
- HTML/CSS/JavaScript frontend
- JSON file storage in `data/`

## Project Structure

```
src/main/java/com/flames/
├── Main.java
├── model/
├── service/
├── storage/
└── web/

src/main/resources/web/
├── index.html
├── style.css
└── app.js
```
