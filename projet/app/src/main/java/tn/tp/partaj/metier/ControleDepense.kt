package tn.tp.partaj.metier

/** Résultat du contrôle d'une dépense saisie : valide (avec son montant en millimes) ou refusée. */
sealed class ControleDepense {
    data class Valide(val montant: Long) : ControleDepense()
    data class Refuse(val erreur: Erreur) : ControleDepense()

    enum class Erreur { MONTANT_INVALIDE, MONTANT_NON_POSITIF, PAYEUR_ABSENT, AUCUN_PARTICIPANT }

    companion object {
        /**
         * Règles : montant lisible et > 0, un payeur choisi, au moins un participant.
         */
        fun verifier(montantTexte: String, payeurId: Long?, participants: Collection<Long>): ControleDepense {
            val montant = Montant.analyser(montantTexte)
                ?: return Refuse(Erreur.MONTANT_INVALIDE)
            if (montant <= 0) return Refuse(Erreur.MONTANT_NON_POSITIF)
            if (payeurId == null) return Refuse(Erreur.PAYEUR_ABSENT)
            if (participants.isEmpty()) return Refuse(Erreur.AUCUN_PARTICIPANT)
            return Valide(montant)
        }
    }
}
