package com.example.app_nueva_panchovilla.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(
    mensaje: String?,
    onMensajeMostrado: () -> Unit,
    onLoginJefe: (String) -> Unit,
    onLoginTrabajador: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var esJefe by remember { mutableStateOf(true) }
    var clave by remember { mutableStateOf("") }
    var cedula by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            onMensajeMostrado()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🤠", style = MaterialTheme.typography.displayLarge)
            Text(
                text = "Sombreros Pancho Villa",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Ingresa según tu rol",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (esJefe) {
                    Button(onClick = { esJefe = true }, modifier = Modifier.weight(1f)) {
                        Text("Jefe")
                    }
                    OutlinedButton(onClick = { esJefe = false }, modifier = Modifier.weight(1f)) {
                        Text("Trabajador")
                    }
                } else {
                    OutlinedButton(onClick = { esJefe = true }, modifier = Modifier.weight(1f)) {
                        Text("Jefe")
                    }
                    Button(onClick = { esJefe = false }, modifier = Modifier.weight(1f)) {
                        Text("Trabajador")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (esJefe) {
                OutlinedTextField(
                    value = clave,
                    onValueChange = { clave = it },
                    label = { Text("Clave maestra") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { onLoginJefe(clave) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Entrar como Jefe")
                }
            } else {
                OutlinedTextField(
                    value = cedula,
                    onValueChange = { cedula = it.filter { c -> c.isDigit() } },
                    label = { Text("Número de cédula") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { onLoginTrabajador(cedula) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Entrar como Trabajador")
                }
            }
        }
    }
}