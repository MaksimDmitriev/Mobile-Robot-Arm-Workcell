package sg.maksim.robot.workcell.ui.theme

import androidx.compose.ui.graphics.Color

const val CARD_BORDER_ALPHA = 0.35f

// Primary (Cyan)
val Cyan500 = Color(0xFF06B6D4)
val Cyan400 = Color(0xFF22D3EE)
val Cyan700 = Color(0xFF0891B2)
val Cyan50 = Color(0xFFECFEFF) // Light theme container

// Neutrals
// NOTE: These are intentionally *not* pure blacks.
// Slightly lifting the background makes cards read better and feels more "pro tool" than "OLED black".
val Slate950 = Color(0xFF0F1419) // App background
val Slate900 = Color(0xFF161C22) // Card/Surface
val Slate800 = Color(0xFF1F2832) // Surface variant / controls
val Slate700 = Color(0xFF222A33) // Outline variant
val Slate600 = Color(0xFF2A3440) // Outline

val Slate400 = Color(0xFF94A3B8) // Muted text
val Slate200 = Color(0xFFB7C3D0) // Secondary text
val Slate50 = Color(0xFFF8FAFC) // Primary text

// Light theme neutrals (kept slightly off pure white)
val Slate0 = Color(0xFFFFFFFF) // Surface
val Slate100 = Color(0xFFF1F5F9) // Surface variant / controls
val Slate300 = Color(0xFFCBD5E1) // Outline variant
val Slate200Light = Color(0xFFE2E8F0) // Outline

// Disabled
val DisabledContainer = Color(0xFF2A323B)
val DisabledContent = Color(0xFF6B7480)

// Semantic
val Green500 = Color(0xFF22C55E) // Success
val Red500 = Color(0xFFEF4444) // Error
val Amber500 = Color(0xFFF59E0B) // Warning
