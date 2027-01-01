package com.earnapp.rewards

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }
}

@Composable
fun App() {
    val auth = FirebaseAuth.getInstance()
    var loggedIn by remember { mutableStateOf(auth.currentUser != null) }
    if (loggedIn) {
        Dashboard(onLogout = { auth.signOut(); loggedIn = false })
    } else {
        LoginScreen(onDone = { loggedIn = true })
    }
}

@Composable
fun LoginScreen(onDone: () -> Unit) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Earn App", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(pass, { pass = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            auth.signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener { onDone() }
                .addOnFailureListener { msg = it.message ?: "Error" }
        }, modifier = Modifier.fillMaxWidth()) { Text("Login") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            auth.createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener { r ->
                    val uid = r.user!!.uid
                    db.collection("users").document(uid)
                        .set(mapOf("email" to email, "points" to 0))
                    onDone()
                }
                .addOnFailureListener { msg = it.message ?: "Error" }
        }, modifier = Modifier.fillMaxWidth()) { Text("Sign up") }
        Spacer(Modifier.height(8.dp))
        Text(msg)
    }
}

@Composable
fun Dashboard(onLogout: () -> Unit) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val uid = auth.currentUser!!.uid
    var points by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        db.collection("users").document(uid).addSnapshotListener { s, _ ->
            points = s?.getLong("points") ?: 0L
        }
    }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Dashboard", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        Text("Points: $points", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            db.collection("users").document(uid)
                .update("points", com.google.firebase.firestore.FieldValue.increment(10))
        }, modifier = Modifier.fillMaxWidth()) { Text("Daily task: +10 points") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Logout") }
    }
}
