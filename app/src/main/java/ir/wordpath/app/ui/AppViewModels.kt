package ir.wordpath.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.wordpath.app.AppContainer
import ir.wordpath.app.ui.viewmodel.WordPathViewModelFactory

@Composable
inline fun <reified T : ViewModel> appViewModel(container: AppContainer): T {
    val factory = remember(container) { WordPathViewModelFactory(container) }
    return viewModel(factory = factory)
}
