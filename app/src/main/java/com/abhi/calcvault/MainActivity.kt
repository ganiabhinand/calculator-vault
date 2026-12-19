
private fun evaluate(e: String): String {
    return try {
        val input = e.replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(" ", "")

        var position = 0

        fun skipSpaces() {
            while (position < input.length &&
                input[position].isWhitespace()) {
                position++
            }
        }

        fun factor(): Double {
            skipSpaces()

            if (position < input.length && input[position] == '-') {
                position++
                return -factor()
            }

            if (position < input.length && input[position] == '+') {
                position++
                return factor()
            }

            val start = position
            var decimalFound = false

            while (position < input.length) {
                val c = input[position]
                if (c.isDigit()) {
                    position++
                } else if (c == '.' && !decimalFound) {
                    decimalFound = true
                    position++
                } else {
                    break
                }
            }

            if (start == position) throw IllegalArgumentException()
            return input.substring(start, position).toDouble()
        }

        fun term(): Double {
            var value = factor()

            while (position < input.length) {
                when (input[position]) {
                    '*' -> {
                        position++
                        value *= factor()
                    }
                    '/' -> {
                        position++
                        val divisor = factor()
                        if (divisor == 0.0) throw ArithmeticException()
                        value /= divisor
                    }
                    '%' -> {
                        position++
                        value %= 100.0
                    }
                    else -> break
                }
            }
            return value
        }

        fun expression(): Double {
            var value = term()

            while (position < input.length) {
                when (input[position]) {
                    '+' -> {
                        position++
                        value += term()
                    }
                    '-' -> {
                        position++
                        value -= term()
                    }
                    else -> break
                }
            }
            return value
        }

        val result = expression()
        skipSpaces()

        if (position != input.length || !result.isFinite()) {
            "Error"
        } else {
            java.math.BigDecimal.valueOf(result)
                .stripTrailingZeros()
                .toPlainString()
        }
    } catch (ex: Exception) {
        "Error"
    }
}
