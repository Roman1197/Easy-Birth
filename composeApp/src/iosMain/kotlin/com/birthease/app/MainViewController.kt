package com.birthease.app

import androidx.compose.ui.window.ComposeUIViewController
import com.birthease.app.ui.App
import platform.UIKit.UIViewController

/** Hosted by SwiftUI in iosApp (ContentView.swift). Call doInitKoinIos first. */
@Suppress("FunctionName", "unused")
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
