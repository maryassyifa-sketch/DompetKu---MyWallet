package id.dompetku.dompetku.core.util

/**
 * Utilitas normalisasi, validasi, dan pemformatan nomor HP Indonesia (+62).
 */
object PhoneUtils {
    const val COUNTRY_CODE = "+62"
    const val MIN_LOCAL_DIGITS = 9
    const val MAX_LOCAL_DIGITS = 13

    /**
     * Mengekstrak digit lokal (tanpa awalan 0, 62, atau +62).
     * Contoh:
     * - "0812-3456-7890" -> "81234567890"
     * - "+62 812 3456 7890" -> "81234567890"
     * - "6281234567890" -> "81234567890"
     * - "81234567890" -> "81234567890"
     */
    fun extractLocalDigits(rawInput: String): String {
        val digitsOnly = rawInput.filter { it.isDigit() }
        val stripped = when {
            digitsOnly.startsWith("62") -> digitsOnly.drop(2)
            digitsOnly.startsWith("0") -> digitsOnly.drop(1)
            else -> digitsOnly
        }
        return stripped.trimStart('0').take(MAX_LOCAL_DIGITS)
    }

    /**
     * Mengubah input nomor HP apa pun menjadi format E.164 Indonesia (+62...).
     * Mengembalikan null jika panjang digit tidak valid.
     */
    fun toE164(rawInput: String): String? {
        val local = extractLocalDigits(rawInput)
        if (!isValidLocalDigits(local)) return null
        return "$COUNTRY_CODE$local"
    }

    fun isValidLocalDigits(localDigits: String): Boolean {
        return localDigits.length in MIN_LOCAL_DIGITS..MAX_LOCAL_DIGITS &&
            localDigits.all { it.isDigit() } &&
            localDigits.first() != '0'
    }

    /**
     * Memformat digit lokal menjadi kelompok mudah dibaca: 812-3456-7890.
     */
    fun formatLocalForDisplay(localDigits: String): String {
        val clean = localDigits.filter { it.isDigit() }.take(MAX_LOCAL_DIGITS)
        if (clean.length <= 3) return clean
        val sb = StringBuilder()
        clean.forEachIndexed { index, ch ->
            if (index == 3 || index == 7 || index == 11) {
                sb.append('-')
            }
            sb.append(ch)
        }
        return sb.toString()
    }

    /**
     * Menyamarkan nomor E.164 untuk ditampilkan pada layar OTP: +62 812-••••-7890.
     */
    fun maskE164(e164: String): String {
        val local = extractLocalDigits(e164)
        if (local.length < 7) return e164
        val prefix = local.take(3)
        val suffix = local.takeLast(4)
        return "$COUNTRY_CODE $prefix-••••-$suffix"
    }
}
