package com.ownly.app.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ownly.app.R
import com.ownly.app.ui.components.OwnlySurfaceCard
import com.ownly.app.ui.components.ServerEndpointDialog
import com.ownly.app.ui.theme.*

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalNavy),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_ownly_brand),
                contentDescription = "OWNLY",
                modifier = Modifier.size(96.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "OWNLY",
                style = MaterialTheme.typography.displaySmall,
                color = Ivory,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Personal Asset & Document Vault",
                style = MaterialTheme.typography.bodyMedium,
                color = AntiqueGold
            )
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(color = AntiqueGold, strokeWidth = 2.5.dp)
        }
    }
}

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = listOf(
        Triple(
            Icons.Outlined.Inventory2,
            "Complete Asset Registry",
            "Organize properties, vehicles, electronics, jewellery, and valuables with verified valuation history and ownership logs."
        ),
        Triple(
            Icons.Outlined.VerifiedUser,
            "Encrypted Cloud Document Vault",
            "Store purchase deeds, warranties, and sensitive identity documents in AES-256-GCM encrypted MongoDB GridFS storage."
        ),
        Triple(
            Icons.Outlined.NotificationsActive,
            "Proactive Expiry & Service Alerts",
            "Never miss an insurance renewal, warranty deadline, vehicle certificate, or scheduled maintenance check."
        )
    )
    var index by remember { mutableIntStateOf(0) }
    val (icon, title, body) = pages[index]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalNavy)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("OWNLY", style = MaterialTheme.typography.titleLarge, color = AntiqueGold, fontWeight = FontWeight.Bold)
            TextButton(onClick = onFinish) {
                Text("Skip", color = Slate)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(DeepBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = Ivory,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = Slate,
                textAlign = TextAlign.Center
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (i == index) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (i == index) AntiqueGold else DeepBlue)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (index < pages.lastIndex) index++ else onFinish()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = RoyalNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(if (index < pages.lastIndex) "Continue" else "Get Started", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private enum class AuthMode { LOGIN, REGISTER, FORGOT_PASSWORD }

@Composable
fun AuthScreen(viewModel: AuthViewModel) {
    val state by viewModel.state.collectAsState()
    val serverUrl by viewModel.serverUrlFlow.collectAsState(initial = "")
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var showServerDialog by remember { mutableStateOf(false) }

    // Login state
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginRememberMe by remember { mutableStateOf(true) }
    var showLoginPassword by remember { mutableStateOf(false) }

    // Register state
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirm by remember { mutableStateOf("") }
    var showRegPassword by remember { mutableStateOf(false) }
    var acceptedTerms by remember { mutableStateOf(false) }
    var regRememberMe by remember { mutableStateOf(true) }

    // Forgot password state
    var resetEmail by remember { mutableStateOf("") }
    var resetCode by remember { mutableStateOf("") }
    var newResetPass by remember { mutableStateOf("") }
    var confirmResetPass by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_ownly_brand),
                    contentDescription = "OWNLY",
                    modifier = Modifier.size(44.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("OWNLY", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Private Asset & Document Platform", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = { showServerDialog = true }) {
                Icon(Icons.Outlined.Dns, contentDescription = "Server Endpoint", tint = AntiqueGold)
            }
        }

        Spacer(Modifier.height(18.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = mode == AuthMode.LOGIN,
                onClick = { mode = AuthMode.LOGIN; viewModel.clearMessages() },
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) { Text("Sign In") }
            SegmentedButton(
                selected = mode == AuthMode.REGISTER,
                onClick = { mode = AuthMode.REGISTER; viewModel.clearMessages() },
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) { Text("Create Account") }
        }

        Spacer(Modifier.height(16.dp))

        if (state.error != null) {
            OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = CrimsonAlert)
                    Spacer(Modifier.width(8.dp))
                    Text(state.error!!, color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (state.infoMessage != null) {
            OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(state.infoMessage!!, color = MutedEmerald, style = MaterialTheme.typography.bodyMedium)
                    if (!state.devResetCodeHint.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Dev verification code: ${state.devResetCodeHint}", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        OwnlySurfaceCard(modifier = Modifier.fillMaxWidth()) {
            when (mode) {
                AuthMode.LOGIN -> {
                    Text("Welcome back", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text("Access your isolated asset & document vault.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = loginIdentifier,
                        onValueChange = { loginIdentifier = it },
                        label = { Text("Email or Username") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = loginPassword,
                        onValueChange = { loginPassword = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                Icon(if (showLoginPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = loginRememberMe, onCheckedChange = { loginRememberMe = it })
                            Text("Remember session", style = MaterialTheme.typography.bodyMedium)
                        }
                        TextButton(onClick = { mode = AuthMode.FORGOT_PASSWORD; viewModel.clearMessages() }) {
                            Text("Forgot password?")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.login(loginIdentifier, loginPassword, loginRememberMe) },
                        enabled = !state.isLoading && loginIdentifier.isNotBlank() && loginPassword.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (state.isLoading) CircularProgressIndicator(color = AntiqueGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("Sign In")
                    }
                }

                AuthMode.REGISTER -> {
                    Text("Create your private vault", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = fullName, onValueChange = { fullName = it },
                        label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = username, onValueChange = { username = it },
                        label = { Text("Username *") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = email, onValueChange = { email = it },
                        label = { Text("Email Address *") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = phone, onValueChange = { phone = it },
                        label = { Text("Phone Number (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = regPassword, onValueChange = { regPassword = it },
                        label = { Text("Password (min 8 chars) *") }, singleLine = true,
                        visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showRegPassword = !showRegPassword }) {
                                Icon(if (showRegPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = regConfirm, onValueChange = { regConfirm = it },
                        label = { Text("Confirm Password *") }, singleLine = true,
                        visualTransformation = if (showRegPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = acceptedTerms, onCheckedChange = { acceptedTerms = it })
                        Text(
                            "I accept the Privacy Policy and Terms of Service. My records are isolated to my account and encrypted in cloud storage.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = regRememberMe, onCheckedChange = { regRememberMe = it })
                        Text("Keep me signed in on this device", style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            viewModel.register(fullName, username, email, phone, regPassword, regConfirm, acceptedTerms, regRememberMe)
                        },
                        enabled = !state.isLoading && fullName.isNotBlank() && username.isNotBlank() && email.isNotBlank() && regPassword.length >= 8,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (state.isLoading) CircularProgressIndicator(color = AntiqueGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("Create Account")
                    }
                }

                AuthMode.FORGOT_PASSWORD -> {
                    Text("Reset Password", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = resetEmail, onValueChange = { resetEmail = it },
                        label = { Text("Registered Email") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    if (!state.resetCodeSent) {
                        Button(
                            onClick = { viewModel.forgotPassword(resetEmail) },
                            enabled = !state.isLoading && resetEmail.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Send Verification Code") }
                    } else {
                        OutlinedTextField(
                            value = resetCode, onValueChange = { resetCode = it },
                            label = { Text("6-Digit Verification Code") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = newResetPass, onValueChange = { newResetPass = it },
                            label = { Text("New Password") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmResetPass, onValueChange = { confirmResetPass = it },
                            label = { Text("Confirm New Password") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                viewModel.resetPassword(resetEmail, resetCode, newResetPass, confirmResetPass) {
                                    mode = AuthMode.LOGIN
                                }
                            },
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Confirm Password Reset") }
                    }
                    TextButton(onClick = { mode = AuthMode.LOGIN; viewModel.clearMessages() }) {
                        Text("Back to Sign In")
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Connected endpoint: $serverUrl",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (showServerDialog) {
        ServerEndpointDialog(
            currentUrl = serverUrl,
            onDismiss = { showServerDialog = false },
            onSaveUrl = {
                viewModel.saveServerUrl(it)
                showServerDialog = false
            }
        )
    }
}
