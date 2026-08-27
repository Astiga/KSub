package fm.ksub.decompose.splash

import com.arkivanov.decompose.ComponentContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import fm.ksub.localpersistence.LocalPersistenceComponents
import org.koin.core.component.KoinComponent

class SplashComponentImpl(
    componentContext: ComponentContext,
    private val localPersistenceComponents: LocalPersistenceComponents,
    private val output: (SplashComponent.Output) -> Unit
) : SplashComponent, ComponentContext by componentContext, KoinComponent {

    private val scope = CoroutineScope(Dispatchers.Main)

    init {
        checkUserLoggedIn()
    }

    private fun checkUserLoggedIn() {
        scope.launch {
            try {
                val username = localPersistenceComponents.readUserName()
                if (username.isNotEmpty()) {
                    output(SplashComponent.Output.NavigateToDashboard)
                } else {
                    output(SplashComponent.Output.NavigateToLogin)
                }
            } catch (e: Exception) {
                output(SplashComponent.Output.NavigateToLogin)
            }
        }
    }
}