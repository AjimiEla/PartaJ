package tn.tp.partaj.metier

import kotlin.math.abs

/**
 * Outils pour les montants en millimes (entiers).
 * 1 dinar = 1000 millimes : on évite ainsi toute erreur d'arrondi des nombres décimaux.
 */
object Montant {

    private val FORMAT_SAISIE = Regex("""\d{1,9}([.,]\d{1,3})?""")

    /**
     * Convertit une saisie (ex. "12,5" ou "12.500") en millimes.
     * Renvoie null si le texte n'est pas un montant valide (vide, lettres, plus de 3 décimales...).
     */
    fun analyser(texte: String): Long? {
        val t = texte.trim().replace(" ", "")
        if (!FORMAT_SAISIE.matches(t)) return null
        val morceaux = t.replace(',', '.').split('.')
        val dinars = morceaux[0].toLong()
        val millimes = if (morceaux.size == 2) morceaux[1].padEnd(3, '0').toLong() else 0L
        return dinars * 1000 + millimes
    }

    /** Affiche des millimes sous la forme "12,500 DT". */
    fun formater(millimes: Long): String {
        val signe = if (millimes < 0) "-" else ""
        val absolu = abs(millimes)
        return "$signe${absolu / 1000},${(absolu % 1000).toString().padStart(3, '0')} DT"
    }

    /**
     * Texte réutilisable dans un champ de saisie numérique : 30000 -> "30", 12500 -> "12.5".
     * On garde le point (accepté par le clavier numérique) et on retire les zéros inutiles.
     */
    fun versSaisie(millimes: Long): String {
        val decimales = (millimes % 1000).toString().padStart(3, '0').trimEnd('0')
        return if (decimales.isEmpty()) "${millimes / 1000}" else "${millimes / 1000}.$decimales"
    }
}
