package fm.ksub.decompose.dashboard

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.instancekeeper.getOrCreate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import fm.ksub.ui.dashboard.DashboardViewModel
import fm.ksub.ui.dashboard.BrowserState
import fm.ksub.domain.models.TrackItem
import fm.ksub.domain.usecases.AuthenticationUseCase
import fm.ksub.domain.usecases.BrowserNavigationUseCase
import fm.ksub.localpersistence.LocalPersistenceComponents


interface DashboardComponent {
    val viewModel: DashboardViewModel
    fun onOutPut(output: Output)
    sealed class Output {
        data class OnPlayAllSelected(val playlist: List<TrackItem>) : Output()
        data class OnTrackSelected(val trackId: String, val playlist: List<TrackItem>) : Output()
        data class OnPlayNow(val track: TrackItem) : Output()
        data class OnAddToQueue(val track: TrackItem) : Output()
        data class OnPlayAllTracksInFolder(val tracks: List<TrackItem>) : Output()
        data class OnAddAllTracksToQueue(val tracks: List<TrackItem>) : Output()
        data object OnLogout : Output()
    }

    @Serializable
    sealed interface Input {

        @Serializable
        data class TrackUpdated(val trackId: String) : Input
    }
}

class DashboardComponentImpl(
    componentContext: ComponentContext,
    val output: (DashboardComponent.Output) -> Unit,
    private val browserNavigationUseCase: BrowserNavigationUseCase,
    val input: SharedFlow<DashboardComponent.Input>,
    private val localPersistenceComponents: LocalPersistenceComponents,
    private val authenticationUseCase: AuthenticationUseCase
) : DashboardComponent, ComponentContext by componentContext {

    private val backCallback = BackCallback {
        CoroutineScope(Dispatchers.Main).launch {
            browserNavigationUseCase.navigateBack()
        }
    }

    init {
        backHandler.register(backCallback)
        CoroutineScope(Dispatchers.Main).launch {
            browserNavigationUseCase.browserState.collectLatest { state ->
                backCallback.isEnabled =
                    state is BrowserState.Success && state.navigationStack.isNotEmpty()
            }
        }
    }

    override val viewModel: DashboardViewModel
        get() = instanceKeeper.getOrCreate {
            DashboardViewModel(
                chatDetailsInput = input,
                browserNavigationUseCase = browserNavigationUseCase,
                localPersistenceComponents = localPersistenceComponents,
                authenticationUseCase = authenticationUseCase
            )
        }

    override fun onOutPut(output: DashboardComponent.Output) {
        output(output)
    }
}
