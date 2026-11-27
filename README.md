# LANtern

A LAN messaging application written in Java Swing. Computers on the same network chat through a central server.

## Features
Usernames, server/client architecture, group and one-to-one messages, online users list, timestamps, multiple clients, saved chat history, and detection of lost connections.

## Build and run (JDK 17 or newer)
On Windows, double-click `build.bat`, then run `java -jar LANtern.jar`.

## Use
1. On one computer choose **Start Server**, then **Start**.
2. On each client choose **Join Chat** and enter a username, the server's IP address and the port (default 5000).

## Layout
- `src/lantern` - Java source
- `resources` - logo
- `installer` - icon and NSIS scripts for the Windows installer

Messages are not encrypted; use only on a trusted network.
