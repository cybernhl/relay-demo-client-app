package demo.relayclient.desktop

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import demo.shared.ClientApp

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Relay Demo Client") { ClientApp() }
}
