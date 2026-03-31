# 🚀 Java URL Shortener (Framework-Free & Pure Chaos)

Welcome to the **URL Shortener** that your computer teacher warned you about. This isn't your fancy, over-engineered Spring Boot application with a million dependencies. This is **Pure. Java. Standard. Library.**

We’re talkin' `com.sun.net.httpserver` like it's 2004, but running on **Java 21** because we’re sophisticated like that. 🕴️

---

## 🔥 Features (Or why this is better than bit.ly)
- **Zero Frameworks:** No Spring, no Hibernate, no Maven, no Gradle. If it's not in the `java.*` or `com.sun.*` package, it’s not invited.
- **Single-File Power:** The entire server logic is in `UrlShortener.java`. Yes, it’s a bit crowded in there, but they’re all friends.
- **Glassmorphism UI:** A sleek, transparent card UI that looks expensive (thanks to 10 lines of CSS in a String constant). 💎
- **Concurrent Storage:** Uses `ConcurrentHashMap` because maps are cool, but maps that handle multiple users are *cooler*.
- **Dockerized:** Packaged in a Docker container because "it works on my machine" is so last decade.

---

## 🛠 How to Use (The "I'm a Developer" Way)
If you've got Java 11+ installed, just open your terminal and run:
```powershell
java UrlShortener.java
```
Then go to `http://localhost:8080` and start shortening those long, annoying URLs.

---

## 🚀 Deployment (The "I want the world to see" Way)
This project is already set up to be hosted on **Render** (via Docker). 
1. Push this repo to GitHub.
2. Link it to a Render Web Service.
3. Make sure the background image is named `background.jpg` (or the server will be very sad).
4. Watch it come to life at your custom `.onrender.com` URL.

---

## 🏗 Built with:
- **Java 21** (The reliable granddaddy of programming)
- **Docker** (The shipping container for code)
- **Pure Grit** (The determination to not use Spring Boot)

*Built by Carol Pillai — Shortening URLs one character at a time.*
