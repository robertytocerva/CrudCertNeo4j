package cxt.robertytocerva.crpn

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "CrudCertNeo4J",
    ) {
        App()
    }
}