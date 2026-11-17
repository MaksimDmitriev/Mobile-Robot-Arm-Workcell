package sg.maksim.robot.workcell.ui.theme

import androidx.compose.ui.graphics.Color

const val CARD_BORDER_ALPHA = 0.35f

// Primary (Cyan)
val Cyan500 = Color(0xFF06B6D4)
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
val Slate50 = Color(0xFFF8FAFC) // Primary text

// Light theme neutrals (kept slightly off pure white)
val Slate0 = Color(0xFFFFFFFF) // Surface
val Slate100 = Color(0xFFF1F5F9) // Surface variant / controls
val Slate300 = Color(0xFFCBD5E1) // Outline variant
val Slate200Light = Color(0xFFE2E8F0) // Outline

// Robot link states; red remains reserved for emergency/error actions.
val LinkDisconnected = Color(0xFFFBBF24)
val LinkConnecting = Color(0xFF38B2C8)
val LinkConnected = Color(0xFF34D399)
val LinkDisconnectedOnLight = Color(0xFF805500)
val LinkConnectingOnLight = Color(0xFF156675)
val LinkConnectedOnLight = Color(0xFF166534)
val LinkConnectedOnDark = Color(0xFF86EFAC)
val LinkConnectedSurfaceLight = Color(0xFFDCFCE7)
val LinkConnectedSurfaceDark = Color(0xFF052E16)

// Semantic
val Red500 = Color(0xFFEF4444) // Error
