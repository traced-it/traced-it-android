package app.traced_it.data.extensions

fun Int.toTwoDigitString(): String =
    if (this in 0..9) {
        "0$this"
    } else {
        toString()
    }

fun Double.canonicalString(): String = (this + 0.0).toBits().toString()
