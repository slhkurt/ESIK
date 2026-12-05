package com.esik.app.ui.screens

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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

@Composable
fun LoginScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = remember { runCatching { FirebaseAuth.getInstance() }.getOrNull() }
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
                runCatching {
                    val firebaseAuth = auth ?: throw IllegalStateException("Firebase yapılandırılmadı. google-services.json dosyasını eklemelisin.")
                    if (tab == 0) firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
                    else firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
                }.onSuccess { onFinished() }.onFailure { error = authMessage(it) }
                busy = false
            }
        }, Modifier.fillMaxWidth(), enabled = !busy && email.contains("@") && password.length >= 6) {
            Text(if (tab == 0) "E-posta ile giriş yap" else "Hesap oluştur")
        }
        OutlinedButton(onClick = {
            val clientIdResource = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (clientIdResource == 0) {
                error = "Google girişi için Firebase google-services.json yapılandırması gerekli."
            } else {
                scope.launch {
                    busy = true
                    error = null
                    runCatching {
                        val googleOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(context.getString(clientIdResource))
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
                        (auth ?: throw IllegalStateException("Firebase yapılandırılmadı."))
                            .signInWithCredential(GoogleAuthProvider.getCredential(googleToken, null)).await()
                    }.onSuccess { onFinished() }.onFailure { error = authMessage(it) }
                    busy = false
                }
            }
        }, Modifier.fillMaxWidth(), enabled = !busy) { Text("Google ile Giriş") }
        TextButton(onClick = {
            scope.launch {
                busy = true
                runCatching { (auth ?: throw IllegalStateException("Firebase yapılandırılmadı. google-services.json dosyasını eklemelisin.")).signInAnonymously().await() }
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