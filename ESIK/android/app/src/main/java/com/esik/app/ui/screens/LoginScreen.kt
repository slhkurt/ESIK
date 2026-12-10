package com.esik.app.ui.screens

import io.github.jan.supabase.auth.auth
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.esik.app.ui.components.EsikLogoMark
import com.esik.app.BuildConfig
import com.esik.app.data.remote.SupabaseClientProvider
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

@Composable
fun LoginScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = remember { SupabaseClientProvider.client.auth }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(0) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EsikLogoMark(size = 76.dp)
        Text("EŞİK", style = MaterialTheme.typography.headlineLarge)
        Text("Gündemi tarafsız takip et.")
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Giriş") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Kayıt") })
        }
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("E-posta") }, singleLine = true)
        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Şifre") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
        Button(onClick = {
            scope.launch {
                busy = true
                error = null
                var emailVerificationRequired = false
                runCatching {
                    if (tab == 0) {
                        auth.signInWith(Email) {
                            this.email = email.trim()
                            this.password = password
                        }
                    } else if (auth.currentUserOrNull()?.isAnonymous == true) {
                        auth.updateUser {
                            this.email = email.trim()
                            this.password = password
                        }
                    } else {
                        auth.signUpWith(Email) {
                            this.email = email.trim()
                            this.password = password
                        }
                        emailVerificationRequired = auth.currentUserOrNull() == null
                    }
                }.onSuccess {
                    if (emailVerificationRequired) {
                        error = "Doğrulama bağlantısı e-posta adresine gönderildi. E-postanı onayladıktan sonra giriş yapabilirsin."
                    } else {
                        onFinished()
                    }
                }.onFailure { error = authMessage(it) }
                busy = false
            }
        }, Modifier.fillMaxWidth(), enabled = !busy && email.contains("@") && password.length >= 6) {
            Text(if (tab == 0) "E-posta ile giriş yap" else "Hesap oluştur")
        }
        OutlinedButton(onClick = {
            val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
            if (webClientId.isBlank()) {
                error = "Google girişi henüz yapılandırılmadı. Google Web Client ID gerekli."
            } else {
                scope.launch {
                    busy = true
                    error = null
                    runCatching {
                        val googleOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(webClientId)
                            .setAutoSelectEnabled(false)
                            .build()
                        val request = GetCredentialRequest.Builder()
                            .addCredentialOption(googleOption)
                            .build()
                        val credential = credentialManager.getCredential(context, request).credential
                        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                            throw IllegalStateException("Google kimlik bilgisi alınamadı.")
                        }
                        val googleToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                        if (auth.currentUserOrNull()?.isAnonymous == true) {
                            auth.linkIdentityWithIdToken(provider = Google, idToken = googleToken)
                        } else {
                            auth.signInWith(IDToken) {
                                idToken = googleToken
                                provider = Google
                            }
                        }
                    }.onSuccess { onFinished() }.onFailure { error = authMessage(it) }
                    busy = false
                }
            }
        }, Modifier.fillMaxWidth(), enabled = !busy) { Text("Google ile Giriş") }
        TextButton(onClick = {
            scope.launch {
                busy = true
                runCatching { auth.signInAnonymously() }
                    .onSuccess { onFinished() }.onFailure { error = authMessage(it) }
                busy = false
            }
        }, enabled = !busy) { Text("Misafir Olarak Göz At") }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/slhkurt/ESIK/blob/main/PRIVACY.md"))) }) { Text("Gizlilik Politikası") }
            TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/slhkurt/ESIK/blob/main/TERMS.md"))) }) { Text("Kullanım Koşulları") }
        }
    }
}

private fun authMessage(error: Throwable): String {
    val value = error.message.orEmpty().lowercase()
    return when {
        "network" in value -> "İnternet bağlantını kontrol et."
        "already in use" in value -> "Bu e-posta ile bir hesap zaten var."
        "user not found" in value || "no user" in value -> "Bu e-posta ile kayıtlı hesap bulunamadı."
        "password" in value -> "Şifre bilgisi hatalı veya 6 karakterden kısa."
        "email" in value -> "Geçerli bir e-posta adresi gir."
        else -> "Giriş tamamlanamadı. Bilgilerini kontrol edip tekrar dene."
    }
}