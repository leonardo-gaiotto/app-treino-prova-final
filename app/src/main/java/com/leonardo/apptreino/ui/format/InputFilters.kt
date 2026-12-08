package com.leonardo.apptreino.ui.format

/*
 * Filtros aplicados enquanto o usuário digita nos campos numéricos dos formulários.
 */

/** Mantém só dígitos (idade, altura, séries...). */
fun String.digitsOnly(maxLength: Int): String = filter(Char::isDigit).take(maxLength)

/** Mantém dígitos e UM separador decimal ("72,5" ou "72.5"). */
fun String.decimalOnly(maxLength: Int): String {
    val builder = StringBuilder()
    var hasSeparator = false
    for (char in this) {
        when {
            char.isDigit() -> builder.append(char)
            (char == ',' || char == '.') && !hasSeparator -> {
                hasSeparator = true
                builder.append(char)
            }
        }
    }
    return builder.toString().take(maxLength)
}
