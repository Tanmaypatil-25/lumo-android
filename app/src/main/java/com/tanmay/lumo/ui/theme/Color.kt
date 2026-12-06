package com.tanmay.lumo.ui.theme

import androidx.compose.ui.graphics.Color

// Core Background & Surface Tokens
val LumoBg = Color(0xFF0B0B0F)
val LumoBgSoft = Color(0xFF111116)
val LumoSurface = Color(0xFF121318)
val LumoSurfaceGlass = Color(0x0CFFFFFF)

// Core Brand Palette Tokens
val LumoPrimary = Color(0xFF8B5CF6)
val LumoPrimaryHover = Color(0xFF7C3AED)
val LumoPrimarySoft = Color(0x248B5CF6)
val LumoIndigo = Color(0xFF6366F1)
val LumoSky = Color(0xFF38BDF8)
val LumoPink = Color(0xFFEC4899)
val LumoPurpleLight = Color(0xFFC4B5FD)

// Text Tokens
val LumoTextPrimary = Color(0xFFF5F5F7)
val LumoTextSecondary = Color(0xFFA1A1AA)
val LumoTextMuted = Color(0xFF71717A)

// Border Tokens
val LumoBorder = Color(0x14FFFFFF)
val LumoBorderStrong = Color(0x21FFFFFF)

// Status & Feedback Tokens
val LumoSuccess = Color(0xFF4ADE80)
val LumoSuccessBg = Color(0x204ADE80)
val LumoDanger = Color(0xFFF87171)
val LumoDangerBg = Color(0x24F87171)

// Centralized Gradient Token List Definitions
val LumoPrimaryGradient = listOf(LumoPrimary, LumoIndigo)
val LumoLogoGradient = listOf(LumoSky, LumoIndigo, LumoPrimary, LumoPink)
val LumoLogoSubGradient = listOf(Color(0xFF60A5FA), Color(0xFF7C3AED), Color(0xFFD946EF))
val LumoOutgoingBubbleGradient = listOf(Color(0x407C3AED), Color(0x338B5CF6), Color(0x406366F1))
val LumoOutgoingHighlightGradient = listOf(Color(0x667C3AED), Color(0x558B5CF6), Color(0x666366F1))
