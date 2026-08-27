package fm.ksub.decompose.login

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.getOrCreate
import fm.ksub.ui.login.LoginViewModel
import fm.ksub.domain.usecases.AuthenticationUseCase

/**
 * Implementation of the LoginComponent interface.
 */
class LoginComponentImpl(
    componentContext: ComponentContext,
    private val authenticationUseCase: AuthenticationUseCase,
    val output: (LoginComponent.Output) -> Unit,
) : LoginComponent, ComponentContext by componentContext {

    override val viewModel: LoginViewModel
        get() = instanceKeeper.getOrCreate {
            LoginViewModel(authenticationUseCase)
        }

    override fun onOutPut(output: LoginComponent.Output) {
        output(output)
    }
}