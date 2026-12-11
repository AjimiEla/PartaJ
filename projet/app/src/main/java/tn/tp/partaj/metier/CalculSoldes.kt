package tn.tp.partaj.metier

/** Une dépense réduite à ce qui sert au calcul : qui a payé, combien, pour qui. */
data class DepenseCalc(val payeurId: Long, val montant: Long, val participants: List<Long>)

/** Un remboursement déjà effectué : [deId] a versé [montant] millimes à [versId]. */
data class ReglementCalc(val deId: Long, val versId: Long, val montant: Long)

/** Un remboursement proposé : [deId] doit verser [montant] millimes à [versId]. */
data class Virement(val deId: Long, val versId: Long, val montant: Long)

/**
 * Règles métier de PartaJ (pur Kotlin, sans Android : testable avec JUnit).
 */
object CalculSoldes {

    /**
     * Partage [montant] entre les participants sans perdre un seul millime.
     * Chacun reçoit montant / n ; le reste (< n millimes) est réparti, 1 millime
     * chacun, sur les premiers participants (ordre croissant des identifiants).
     */
    fun repartir(montant: Long, participants: List<Long>): Map<Long, Long> {
        require(montant > 0) { "Le montant doit être positif" }
        require(participants.isNotEmpty()) { "Il faut au moins un participant" }
        val ids = participants.distinct().sorted()
        val base = montant / ids.size
        val reste = (montant % ids.size).toInt()
        return ids.mapIndexed { i, id -> id to base + if (i < reste) 1L else 0L }.toMap()
    }

    /**
     * Solde de chaque membre = ce qu'il a payé - ce qu'il doit.
     * Un remboursement effectué augmente le solde de celui qui paie et diminue
     * celui qui reçoit. La somme de tous les soldes vaut toujours 0.
     */
    fun soldes(
        membres: List<Long>,
        depenses: List<DepenseCalc>,
        reglements: List<ReglementCalc>
    ): Map<Long, Long> {
        val soldes = LinkedHashMap<Long, Long>()
        membres.forEach { soldes[it] = 0L }
        for (d in depenses) {
            soldes[d.payeurId] = (soldes[d.payeurId] ?: 0L) + d.montant
            for ((id, part) in repartir(d.montant, d.participants)) {
                soldes[id] = (soldes[id] ?: 0L) - part
            }
        }
        for (r in reglements) {
            soldes[r.deId] = (soldes[r.deId] ?: 0L) + r.montant
            soldes[r.versId] = (soldes[r.versId] ?: 0L) - r.montant
        }
        return soldes
    }

    private class Ligne(val id: Long, var reste: Long)

    /**
     * Propose des remboursements qui remettent tous les soldes à 0.
     * Méthode gloutonne : le plus gros débiteur rembourse le plus gros créditeur,
     * jusqu'à épuisement. Il y a au plus (nombre de membres - 1) remboursements.
     */
    fun remboursements(soldes: Map<Long, Long>): List<Virement> {
        val creanciers = soldes.filter { it.value > 0 }
            .map { Ligne(it.key, it.value) }.sortedByDescending { it.reste }
        val debiteurs = soldes.filter { it.value < 0 }
            .map { Ligne(it.key, -it.value) }.sortedByDescending { it.reste }
        val resultat = mutableListOf<Virement>()
        var i = 0
        var j = 0
        while (i < debiteurs.size && j < creanciers.size) {
            val montant = minOf(debiteurs[i].reste, creanciers[j].reste)
            resultat.add(Virement(debiteurs[i].id, creanciers[j].id, montant))
            debiteurs[i].reste -= montant
            creanciers[j].reste -= montant
            if (debiteurs[i].reste == 0L) i++
            if (creanciers[j].reste == 0L) j++
        }
        return resultat
    }
}
