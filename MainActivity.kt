
package com.abhi.calcvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal

private val Background = Color(0xFFF5F5F7)
private val Dark = Color(0xFF202124)
private val Orange = Color(0xFFFF9500)
private val LightButton = Color(0xFFE5E5EA)
private val White = Color.White

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CalculatorVault()
        }
    }
}

@Composable
fun CalculatorVault() {
    var expression by remember { mutableStateOf("0") }
    var result by remember { mutableStateOf("") }
    var unlocked by remember { mutableStateOf(false) }
    var passcode by remember { mutableStateOf("1234") }
    var enteredCode by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Calculator",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = Dark
                    )
                    TextButton(onClick = { unlocked = !unlocked }) {
                        Text(if (unlocked) "Calculator" else "🔒 Vault")
                    }
                }

                if (!unlocked) {
                    Spacer(Modifier.height(30.dp))

                    Text(
                        expression,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 48.sp,
                        color = Dark,
                        textAlign = TextAlign.End,
                        maxLines = 2
                    )

                    Text(
                        result,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 25.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.End
                    )

                    Spacer(Modifier.height(15.dp))

                    val rows = listOf(
                        listOf("AC", "±", "%", "÷"),
                        listOf("7", "8", "9", "×"),
                        listOf("4", "5", "6", "−"),
                        listOf("1", "2", "3", "+"),
                        listOf("⌫", "0", ".", "=")
                    )

                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            row.forEach { key ->
                                val special = key in listOf(
                                    "÷", "×", "−", "+", "="
                                )
                                val utility = key in listOf(
                                    "AC", "±", "%"
                                )

                                Button(
                                    onClick = {
                                        when (key) {
                                            "AC" -> {
                                                expression = "0"
                                                result = ""
                                            }
                                            "⌫" -> {
                                                expression =
                                                    if (expression.length > 1)
                                                        expression.dropLast(1)
                                                    else "0"
                                            }
                                            "=" -> {
                                                val answer = evaluate(expression)
                                                if (answer == "Error") {
                                                    result = "Error"
                                                } else {
                                                    result = answer
                                                    expression = answer
                                                }
                                            }
                                            "±" -> {
                                                expression =
                                                    if (expression.startsWith("-"))
                                                        expression.drop(1)
                                                    else "-$expression"
                                            }
                                            "%" -> {
                                                expression += "%"
                                            }
                                            else -> {
                                                if (expression == "0" &&
                                                    key.first().isDigit()
                                                ) {
                                                    expression = key
                                                } else {
                                                    expression += key
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(68.dp),
                                    shape = RoundedCornerShape(35.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            special -> Orange
                                            utility -> Color(0xFFD1D1D6)
                                            else -> LightButton
                                        },
                                        contentColor = when {
                                            special -> White
                                            utility -> Dark
                                            else -> Dark
                                        }
                                    ),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        key,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            unlocked = true
                            enteredCode = ""
                            message = ""
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Open Private Vault", color = Orange)
                    }
                } else {
                    Text(
                        "Private Vault",
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = Dark
                    )

                    if (enteredCode != passcode) {
                        Text("Enter your passcode", color = Color.Gray)

                        OutlinedTextField(
                            value = enteredCode,
                            onValueChange = {
                                enteredCode = it.filter(Char::isDigit)
                                    .take(8)
                            },
                            label = { Text("Passcode") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                if (enteredCode == passcode) {
                                    message = "Vault unlocked"
                                } else {
                                    message = "Incorrect passcode"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Orange
                            )
                        ) {
                            Text("Unlock")
                        }

                        Text(message, color = Orange)

                    } else {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Private notes") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        )

                        Button(
                            onClick = {
                                getSharedPreferences(
                                    "vault",
                                    MODE_PRIVATE
                                ).edit().putString("notes", notes).apply()
                                message = "Notes saved"
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Orange
                            )
                        ) {
                            Text("Save Notes")
                        }

                        Button(
                            onClick = {
                                val newCode = enteredCode
                                if (newCode.length >= 4) {
                                    passcode = newCode
                                    getSharedPreferences(
                                        "vault",
                                        MODE_PRIVATE
                                    ).edit().putString(
                                        "passcode", newCode
                                    ).apply()
                                    message = "Passcode changed"
                                } else {
                                    message = "Enter at least 4 digits"
                                }
                            }
                        ) {
                            Text("Change Passcode")
                        }

                        Button(onClick = { unlocked = false }) {
                            Text("Lock Vault")
                        }
                        Text(message, color = Orange)
                    }
                }
            }
        }
    }
}

private fun evaluate(expression: String): String {
    return try {
        val input = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(" ", "")

        var pos = 0

        fun number(): Double {
            if (pos < input.length && input[pos] == '-') {
                pos++
                return -number()
            }
            if (pos < input.length && input[pos] == '+') {
                pos++
                return number()
            }

            val start = pos
            var dot = false

            while (pos < input.length) {
                val c = input[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !dot) {
                    dot = true
                    pos++
                } else {
                    break
                }
            }

            if (start == pos) error("Number expected")
            return input.substring(start, pos).toDouble()
        }

        fun term(): Double {
            var value = number()
            while (pos < input.length) {
                when (input[pos]) {
                    '*' -> {
                        pos++
                        value *= number()
                    }
                    '/' -> {
                        pos++
                        val divisor = number()
                        if (divisor == 0.0) error("Division by zero")
                        value /= divisor
                    }
                    '%' -> {
                        pos++
                        value %= 100.0
                    }
                    else -> break
                }
            }
            return value
        }

        fun calculate(): Double {
            var value = term()
            while (pos < input.length) {
                when (input[pos]) {
                    '+' -> {
                        pos++
                        value += term()
                    }
                    '-' -> {
                        pos++
                        value -= term()
                    }
                    else -> break
                }
            }
            return value
        }

        val answer = calculate()
        if (pos != input.length || !answer.isFinite()) {
            "Error"
        } else {
            BigDecimal.valueOf(answer)
                .stripTrailingZeros()
                .toPlainString()
        }
    } catch (e: Exception) {
        "Error"
    }
}
