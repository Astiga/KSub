package fm.ksub.decompose.splash


interface SplashComponent {
    sealed class Output {
        data object NavigateToLogin : Output()
        data object NavigateToDashboard : Output()
    }
}