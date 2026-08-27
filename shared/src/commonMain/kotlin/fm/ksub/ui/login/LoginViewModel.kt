package fm.ksub.ui.login

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import fm.ksub.ui.common.UiText
import fm.ksub.domain.usecases.AuthenticationUseCase
import fm.ksub.network.redactCredentials
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.error_credentials_empty
import fm.ksub.shared.generated.resources.error_server_host_required
import fm.ksub.shared.generated.resources.error_unknown

class LoginViewModel(
    private val authenticationUseCase: AuthenticationUseCase
) : InstanceKeeper.Instance {

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, exception ->
        exception.printStackTrace()
        _loginState.value = LoginState.Error(
            exception.message?.let { UiText.Raw(it.redactCredentials()) } ?: UiText.Resource(Res.string.error_unknown)
        )
    }


    private val job = SupervisorJob()
    private val viewModelScope = CoroutineScope(Dispatchers.Main + coroutineExceptionHandler + job)

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Initial)
    val loginState: StateFlow<LoginState> = _loginState

    val isHostFieldVisible: Boolean get() = authenticationUseCase.isHostFieldVisible

    private val _initialHost = MutableStateFlow("")
    val initialHost: StateFlow<String> = _initialHost

    init {
        viewModelScope.launch { _initialHost.value = authenticationUseCase.initialHost() }
    }

    fun login(host: String, username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _loginState.value = LoginState.Error(UiText.Resource(Res.string.error_credentials_empty))
            return
        }
        if (isHostFieldVisible && host.isBlank()) {
            _loginState.value = LoginState.Error(UiText.Resource(Res.string.error_server_host_required))
            return
        }

        _loginState.value = LoginState.Loading
        viewModelScope.launch {
            authenticationUseCase.login(host, username, password)
                .onSuccess {
                    _loginState.value = LoginState.Success
                }
                .onFailure { error ->
                    _loginState.value = LoginState.Error(
                        error.message?.let { UiText.Raw(it.redactCredentials()) } ?: UiText.Resource(Res.string.error_unknown)
                    )
                }
        }
    }

    fun resetState() {
        _loginState.value = LoginState.Initial
    }

    fun showLogoutMessage() {
        _loginState.value = LoginState.LoggedOut
    }

    override fun onDestroy() {
        viewModelScope.cancel()
    }
}

sealed class LoginState {
    data object Initial : LoginState()
    data object Loading : LoginState()
    data object Success : LoginState()
    data object LoggedOut : LoginState()
    data class Error(val message: UiText) : LoginState()
}
