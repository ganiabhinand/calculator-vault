package com.abhi.calcvault

import android.content.Context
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
import java.math.BigDecimal
import java.math.MathContext
import java.security.MessageDigest

private val CalcBg = Color(0xFF1C1F26)
private val VaultBg = Color(0xFFEEF2F6)
private val OpColor = Color(0xFFF2A541)
private val KeyColor = Color(0xFF2B303B)
private val FnColor = Color(0xFF363C4A)
private val Light = Color(0xFFEEF0F4)

fun sha(s: String): String =
    MessageDigest.getInstance("SHA-256").digest(("calc-vault:" + s).toByteArray())
        .joinToString("") { "%02x".format(it) }

class MainActivity : ComponentActivity() {
    private val unlocked = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("cv", Context.MODE_PRIVATE)
        if (!prefs.contains("hash")) prefs.edit().putString("hash", sha("1234")).apply()
        val notes = mutableStateListOf<String>()
        try {
            val a = JSONArray(prefs.getString("notes", "[]"))
            for (i in 0 until a.length()) notes.add(a.getString(i))
        } catch (_: Exception) {}
        val saveNotes = { prefs.edit().putString("notes", JSONArray(notes.toList()).toString()).apply() }

        setContent {
            MaterialTheme {
                Box(
                    Modifier.fillMaxSize()
                        .background(if (unlocked.value) VaultBg else CalcBg)
                        .systemBarsPadding()
                ) {
                    if (unlocked.value) {
                        Vault(notes, saveNotes,
                            { prefs.edit().putString("hash", sha(it)).apply() },
                            { unlocked.value = false })
                    } else {
                        Calc(
                            onUnlock = { unlocked.value = true },
                            check = { sha(it) == prefs.getString("hash", "") }
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        unlocked.value = false
    }
}

fun evaluate(e: String): String = try {
    val s = e.replace('×', '*').replace('÷', '/').replace('−', '-')
    var i = 0
    fun peek() = if (i < s.length) s[i] else '\u0000'
    fun num(): Double {
        var neg = false
        if (peek() == '-') { neg = true; i++ }
        val st = i
        while (peek().isDigit() || peek() == '.') i++
        var v = s.substring(st, i).toDouble()
        while (peek() == '%') { v /= 100; i++ }
        return if (neg) -v else v
    }
    fun term(): Double {
        var v = num()
        while (peek() == '*' || peek() == '/') {
            val o = peek(); i++
            val r = num()
            v = if (o == '*') v * r else v / r
        }
        return v
    }
    fun sum(): Double {
        var v = term()
        while (peek() == '+' || peek() == '-') {
            val o = peek(); i++
            val r = term()
            v = if (o == '+') v + r else v - r
        }
        return v
    }
    val r = sum()
    if (i != s.length || r.isNaN() || r.isInfinite()) "Error"
    else BigDecimal(r).round(MathContext(12)).stripTrailingZeros().toPlainString()
} catch (x: Exception) { "Error" }

@Composable
fun RowScope.Key(label: String, w: Float, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        Modifier.weight(w).height(72.dp)
            .background(bg, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, color = fg, fontSize = 24.sp, fontWeight = FontWeight.Medium) }
}

@Composable
fun Calc(onUnlock: () -> Unit, check: (String) -> Boolean) {
    var expr by remember { mutableStateOf("") }
    var sub by remember { mutableStateOf("") }

    fun press(k: String) {
        if (expr == "Error") expr = ""
        when (k) {
            "C" -> { expr = ""; sub = "" }
            "⌫" -> expr = expr.dropLast(1)
            "=" -> {
                if (expr.isEmpty()) return
                if (expr.length >= 4 && expr.all { it.isDigit() } && check(expr)) {
                    expr = ""; sub = ""; onUnlock(); return
                }
                sub = "$expr ="
                expr = evaluate(expr)
            }
            else -> expr += k
        }
    }

    val rows = listOf(
        listOf("C", "⌫", "%", "÷"), listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"),
        listOf("0", ".", "=")
    )
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(8.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            Text(sub, color = Color(0xFF8B93A3), fontSize = 18.sp)
            Text(
                if (expr.isEmpty()) "0" else expr, color = Light,
                fontSize = if (expr.length > 9) 36.sp else 56.sp,
                fontWeight = FontWeight.Light, maxLines = 2
            )
        }
        rows.forEach { r ->
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                r.forEach { k ->
                    val isOp = k in listOf("÷", "×", "−", "+", "=")
                    val isFn = k in listOf("C", "⌫", "%")
                    Key(k, if (k == "0") 2f else 1f,
                        if (isOp) OpColor else if (isFn) FnColor else KeyColor,
                        if (isOp) CalcBg else Light) { press(k) }
                }
            }
        }
    }
}

@Composable
fun Vault(notes: MutableList<String>, save: () -> Unit, setPass: (String) -> Unit, lock: () -> Unit) {
    var draft by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Vault", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = lock) { Text("Lock") }
            }
        }
        item { OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), label = { Text("New note") }) }
        item {
            Button(onClick = { if (draft.isNotBlank()) { notes.add(0, draft.trim()); save(); draft = "" } }) { Text("Save note") }
        }
        if (notes.isEmpty()) item { Text("No notes yet. Write one above and save it.") }
        itemsIndexed(notes) { i, n ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(n)
                    TextButton(onClick = { notes.removeAt(i); save() }) { Text("Delete") }
                }
            }
        }
        item { Text("Change passcode", fontWeight = FontWeight.Bold) }
        item {
            OutlinedTextField(
                pass, { pass = it }, Modifier.fillMaxWidth(),
                label = { Text("New passcode (4+ digits)") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
            )
        }
        item {
            Column {
                Button(onClick = {
                    if (pass.length >= 4 && pass.all { it.isDigit() }) { setPass(pass); pass = ""; msg = "Passcode saved." }
                    else msg = "Use at least 4 digits."
                }) { Text("Save passcode") }
                Text(msg)
            }
        }
    }
}
