package fm.ksub.ui.login

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.ksub.decompose.login.LoginComponent
import fm.ksub.theme.spacingLarge
import fm.ksub.theme.spacingMedium
import fm.ksub.theme.spacingSmall
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.action_sign_in
import fm.ksub.shared.generated.resources.prompt_server_host
import fm.ksub.shared.generated.resources.service_name_template
import fm.ksub.shared.generated.resources.dismiss
import fm.ksub.shared.generated.resources.logged_out
import fm.ksub.shared.generated.resources.login_successful
import fm.ksub.ui.common.UiText
import fm.ksub.ui.common.resolve
import fm.ksub.brand.BrandConfig
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun LoginScreen(loginComponent: LoginComponent) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val initialHost by loginComponent.viewModel.initialHost.collectAsState()
    var host by remember { mutableStateOf("") }
    LaunchedEffect(initialHost) { if (host.isBlank()) host = initialHost }
    val brandConfig = koinInject<BrandConfig>()
    val serviceName = brandConfig.serviceName

    val loginFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSecondary,
        unfocusedTextColor = MaterialTheme.colorScheme.onSecondary,
        focusedLabelColor = MaterialTheme.colorScheme.onSecondary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.7f),
        focusedBorderColor = MaterialTheme.colorScheme.onSecondary,
        unfocusedBorderColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.5f),
        cursorColor = MaterialTheme.colorScheme.onSecondary
    )

    val hostFocus = remember { FocusRequester() }
    val usernameFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }

    val loginState by loginComponent.viewModel.loginState.collectAsState()

    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<UiText?>(null) }

    LaunchedEffect(loginState) {
        when (loginState) {
            is LoginState.Error -> {
                showError = true
                errorMessage = (loginState as LoginState.Error).message
            }

            is LoginState.Success -> {
                showError = true
                errorMessage = UiText.Resource(Res.string.login_successful)
                loginComponent.onOutPut(LoginComponent.Output.OnLoginSuccessful)
            }

            is LoginState.LoggedOut -> {
                showError = true
                errorMessage = UiText.Resource(Res.string.logged_out)
            }

            else -> {
                showError = false
            }
        }
    }

    LaunchedEffect(showError) {
        if (showError) {
            kotlinx.coroutines.delay(3000)
            showError = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.secondary),
                        start = Offset(0f, 0f),
                        end = Offset(0f, Float.POSITIVE_INFINITY)
                    )
                )
                .padding(spacingMedium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            brandConfig.loginWordmark?.let { wordmark ->
                Image(
                    painter = painterResource(wordmark),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .padding(spacingLarge),
                    contentScale = ContentScale.Fit
                )
            }

            // Service name comes from the bound BrandConfig.
            Text(
                text = stringResource(Res.string.service_name_template, serviceName),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            brandConfig.loginFooterSlot?.invoke()

                if (loginComponent.viewModel.isHostFieldVisible) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text(stringResource(Res.string.prompt_server_host)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions.Default.copy(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { usernameFocus.requestFocus() }
                    ),
                    colors = loginFieldColors,
                    modifier = Modifier
                        .focusRequester(hostFocus)
                        .fillMaxWidth()
                        .padding(top = spacingSmall)
                )
            }

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text(stringResource(brandConfig.strings.loginUsernameLabel)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = brandConfig.loginUsernameKeyboardType,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { passwordFocus.requestFocus() }
                ),
                colors = loginFieldColors,
                modifier = Modifier
                    .focusRequester(usernameFocus)
                    .fillMaxWidth()
                    .padding(top = spacingSmall)
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(brandConfig.strings.loginPasswordLabel)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { loginComponent.viewModel.login(host, username, password) }
                ),
                visualTransformation = PasswordVisualTransformation(),
                colors = loginFieldColors,
                modifier = Modifier
                    .focusRequester(passwordFocus)
                    .fillMaxWidth()
                    .padding(top = spacingSmall)
            )

            Button(
                onClick = { loginComponent.viewModel.login(host, username, password) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacingMedium),
                enabled = loginState !is LoginState.Loading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    disabledContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    disabledContentColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.5f)
                )
            ) {
                Text(text = stringResource(Res.string.action_sign_in))
            }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (showError) {
            Snackbar(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(spacingMedium),
                action = {
                    TextButton(onClick = { showError = false }) {
                        Text(stringResource(Res.string.dismiss))
                    }
                }
            ) {
                Text(errorMessage?.resolve() ?: "")
            }
        }

        if (loginState is LoginState.Loading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
            )
        }
    }
}
