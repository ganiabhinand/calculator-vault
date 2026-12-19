
package com.abhi.calcvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import java.security.MessageDigest

private val CalcBg = Color(0xFF1C1F26)
private val VaultBg = Color(0xFFEEF2F6)
private val Orange = Color(0xFFF24541)
private val KeyColor = Color(0xFF283848)
private val FunctionColor = Color(0xFF363C4A)

private fun hashPass(value: String): String {
    return MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray())
        .joinToString("") { "%02x".format(it) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("calculator_vault", MODE_PRIVATE)
        if (!prefs.contains("hash")) {
            prefs.edit().putString("hash", hashPass("1234")).apply()
        }

        val notes = mutableStateListOf<String>()
        try {
            val saved = JSONArray(prefs.getString("notes", "[]"))
            for (i in 0 until saved.length()) {
                notes.add(saved.getString(i))
            }
        } catch (_: Exception) {}

        fun saveNotes() {
            prefs.edit().putString(
                "notes",
                JSONArray(notes.toList()).toString()
            ).apply()
        }

        var unlocked by mutableStateOf(false)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (unlocked) {
                        VaultScreen(
                            notes = notes,
                            saveNotes = ::saveNotes,
                            setPasscode = {
                                prefs.edit()
                                    .putString("hash", hashPass(it))
                                    .apply()
                            },
                            lock = { unlocked = false }
                        )
                    } else {
                        CalculatorScreen(
                            onUnlock = { entered ->
                                if (hashPass(entered) ==
                                    prefs.getString("hash", "")
                                ) {
                                    unlocked = true
                                    true
                                } else false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorScreen(onUnlock: (String) -> Boolean) {
    var expression by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val rows = listOf(
        listOf("C", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "=", "🔒")
    )

    fun press(key: String) {
        when (key) {
            "C" -> { expression = ""; message = "" }
            "⌫" -> expression = expression.dropLast(1)
            "🔒" -> {
                if (expression.isNotBlank()) {
                    if (onUnlock(expression)) {
                        expression = ""
                        message = ""
                    } else {
                        message = "Incorrect passcode"
                    }
                }
            }
            "=" -> {
                message = "Calculator ready"
            }
            else -> {
                if (expression.length < 30) {
                    expression += when (key) {
                        "×" -> "*"
                        "÷" -> "/"
                        else -> key
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CalcBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = if (expression.isEmpty()) "Calculator Vault" else expression,
            color = Color.White,
            fontSize = 32.sp,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        )
        Text(message, color = Orange)

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    val color = when (key) {
                        "C", "⌫", "%", "÷", "×", "-", "+", "=" -> Orange
                        "🔒" -> Color(0xFF267B55)
                        else -> KeyColor
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 5.dp)
                            .height(65.dp)
                            .background(color, RoundedCornerShape(16.dp))
                            .clickable { press(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(key, color = Color.White, fontSize = 23.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultScreen(
    notes: MutableList<String>,
    saveNotes: () -> Unit,
    setPasscode: (String) -> Unit,
    lock: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VaultBg)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Private Vault", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Button(onClick = lock) { Text("Lock") }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text("Write a private note") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                if (draft.isNotBlank()) {
                    notes.add(draft.trim())
                    saveNotes()
                    draft = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save note")
        }

        Spacer(Modifier.height(12.dp))
        Text("Your Notes", fontWeight = FontWeight.Bold)

        LazyColumn(modifier = Modifier.weight(1f)) {
            itemsIndexed(notes) { index, note ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(note, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            notes.removeAt(index)
                            saveNotes()
                        }) {
                            Text("Delete")
                        }
                    }
                }
            }
        }

        Divider()
        Spacer(Modifier.height(8.dp))
        Text("Change passcode", fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = newPass,
            onValueChange = { newPass = it },
            label = { Text("New passcode (4+ digits)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                if (newPass.length >= 4 && newPass.all { it.isDigit() }) {
                    setPasscode(newPass)
                    newPass = ""
                    message = "Passcode changed"
                } else {
                    message = "Enter at least 4 digits"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save passcode")
        }

        Text(message)
    }
}
