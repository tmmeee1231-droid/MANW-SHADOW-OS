# 🦅 MANW 👻 — SHADOW OS

Android-native personal assistant and tools workspace.

## Current MVP
- Dark crimson MANW dashboard with bottom navigation.
- SHADOW CORE local command router in Arabic and English: help, time, date, network status, and file-picker guidance.
- SHADOW LAB with device network diagnostics.
- FILE VAULT using Android's Storage Access Framework picker; no broad storage permission.
- Settings persisted locally with SharedPreferences.
- GitHub Actions workflow for a debug APK build artifact.

## Build
Open the Actions tab and run **Build MANW SHADOW OS APK**. The workflow prepares Gradle and builds the debug APK.

## Important
SHADOW CORE is currently a local command assistant, not a connected LLM. A production AI integration needs a secure backend proxy and a provider API key. Never commit API keys to this repository or embed private keys in the APK.

ROOT MODE is an advanced UI preference only. It does not grant Android root privileges or bypass platform security. Device operations must use documented Android APIs and explicit user authorization.
