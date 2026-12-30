package com.example.kalkulatorvean

import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import java.math.BigDecimal
import java.math.MathContext

class MainActivity : AppCompatActivity() {

    private lateinit var display: TextView
    private var expr = ""
    private var selesaiHitung = false
    private val operator = "+−×÷"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false

        display = findViewById(R.id.tvDisplay)
        expr = savedInstanceState?.getString("expr") ?: ""
        selesaiHitung = savedInstanceState?.getBoolean("selesai") ?: false
        tampilkan()
        pasangListener(findViewById(R.id.keypad))
    }

    // Supaya angka tidak hilang saat layar diputar
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("expr", expr)
        outState.putBoolean("selesai", selesaiHitung)
    }

    private fun pasangListener(group: ViewGroup) {
        for (i in 0 until group.childCount) {
            when (val v = group.getChildAt(i)) {
                is Button -> v.setOnClickListener { tekan(v.text.toString()) }
                is ViewGroup -> pasangListener(v)
            }
        }
    }

    private fun tekan(tombol: String) {
        if (expr == "Error") expr = ""
        // Setelah "=", mengetik angka berarti mulai hitungan baru
        if (selesaiHitung && (tombol == "." || tombol.all { it.isDigit() })) expr = ""
        selesaiHitung = false

        when (tombol) {
            "C" -> expr = ""
            "⌫" -> expr = expr.dropLast(1)
            "=" -> hitung()
            "%" -> persen()
            "." -> titik()
            "+", "−", "×", "÷" -> tambahOperator(tombol)
            else -> tambahAngka(tombol)
        }
        tampilkan()
    }

    private fun tampilkan() {
        display.text = expr.ifEmpty { "0" }
    }

    private fun angkaTerakhir() = expr.takeLastWhile { it.isDigit() || it == '.' }

    private fun tambahAngka(angka: String) {
        when (angkaTerakhir()) {
            "0" -> if (angka != "0" && angka != "00") expr = expr.dropLast(1) + angka
            "" -> expr += if (angka == "00") "0" else angka
            else -> expr += angka
        }
    }

    private fun titik() {
        val terakhir = angkaTerakhir()
        if ("." !in terakhir) expr += if (terakhir.isEmpty()) "0." else "."
    }

    private fun tambahOperator(op: String) {
        if (expr.isEmpty()) {
            if (op == "−") expr = op // angka negatif
        } else if (expr.last() in operator) {
            if (expr.length > 1) expr = expr.dropLast(1) + op
        } else {
            expr += op
        }
    }

    private fun persen() {
        val terakhir = angkaTerakhir()
        if (terakhir.isEmpty()) return
        val hasil = BigDecimal(terakhir).divide(BigDecimal(100))
        expr = expr.dropLast(terakhir.length) + hasil.toPlainString()
    }

    private fun hitung() {
        var e = expr.trimEnd('+', '−', '×', '÷', '.')
        if (e.isEmpty()) {
            expr = ""
            return
        }

        val negatif = e.startsWith("−")
        if (negatif) e = e.drop(1)

        expr = try {
            val angka = e.split('+', '−', '×', '÷').map { BigDecimal(it) }
            val ops = e.filter { it in operator }
            val mc = MathContext.DECIMAL64

            var total = BigDecimal.ZERO
            var suku = if (negatif) angka[0].negate() else angka[0]

            // × dan ÷ dikerjakan dulu, baru + dan −
            for (i in ops.indices) {
                val n = angka[i + 1]
                when (ops[i]) {
                    '×' -> suku = suku.multiply(n, mc)
                    '÷' -> suku = suku.divide(n, mc)
                    '+' -> { total = total.add(suku, mc); suku = n }
                    '−' -> { total = total.add(suku, mc); suku = n.negate() }
                }
            }

            total.add(suku, mc).stripTrailingZeros().toPlainString().replace("-", "−")
        } catch (ex: ArithmeticException) {
            "Error" // misalnya dibagi nol
        }
        selesaiHitung = true
    }
}