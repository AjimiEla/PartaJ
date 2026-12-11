package tn.tp.partaj

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.tp.partaj.metier.CalculSoldes
import tn.tp.partaj.metier.ControleDepense
import tn.tp.partaj.metier.DepenseCalc
import tn.tp.partaj.metier.Montant
import tn.tp.partaj.metier.ReglementCalc
import tn.tp.partaj.metier.Virement

/** Tests unitaires des règles métier (exécutables sans émulateur). */
class MetierTest {

    @Test
    fun repartition_ne_perd_aucun_millime() {
        // 10,000 DT à 3 : 3334 + 3333 + 3333
        val parts = CalculSoldes.repartir(10_000, listOf(3, 1, 2))
        assertEquals(10_000L, parts.values.sum())
        assertEquals(3334L, parts[1])
        assertEquals(3333L, parts[2])
        assertEquals(3333L, parts[3])
    }

    @Test
    fun soldes_somme_nulle_et_valeurs_correctes() {
        // Ela(1) paie 30 DT pour 3, Isra(2) paie 15 DT pour Isra et Sami
        val depenses = listOf(
            DepenseCalc(1, 30_000, listOf(1, 2, 3)),
            DepenseCalc(2, 15_000, listOf(2, 3))
        )
        val s = CalculSoldes.soldes(listOf(1, 2, 3), depenses, emptyList())
        assertEquals(20_000L, s[1])
        assertEquals(-2_500L, s[2])   // Isra : 15 payés - 10 - 7,5 dus
        assertEquals(-17_500L, s[3])  // Sami : 10 + 7,5 dus
        assertEquals(0L, s.values.sum())
    }

    @Test
    fun remboursements_remettent_les_soldes_a_zero() {
        val soldes = mapOf(1L to 20_000L, 2L to -5_000L, 3L to -15_000L)
        val virements = CalculSoldes.remboursements(soldes)
        assertTrue(virements.size <= 2)
        val apres = soldes.toMutableMap()
        for (v in virements) {
            apres[v.deId] = apres[v.deId]!! + v.montant
            apres[v.versId] = apres[v.versId]!! - v.montant
        }
        assertTrue(apres.values.all { it == 0L })
    }

    @Test
    fun reglement_met_les_soldes_a_jour() {
        val depenses = listOf(DepenseCalc(1, 20_000, listOf(1, 2)))
        // Isra(2) doit 10 DT à Ela(1)
        val avant = CalculSoldes.soldes(listOf(1, 2), depenses, emptyList())
        assertEquals(10_000L, avant[1])
        assertEquals(-10_000L, avant[2])
        val apres = CalculSoldes.soldes(listOf(1, 2), depenses, listOf(ReglementCalc(2, 1, 10_000)))
        assertEquals(0L, apres[1])
        assertEquals(0L, apres[2])
        assertTrue(CalculSoldes.remboursements(apres).isEmpty())
    }

    @Test
    fun montant_analyse_et_formate() {
        assertEquals(12_500L, Montant.analyser("12,5"))
        assertEquals(12_500L, Montant.analyser("12.500"))
        assertEquals(7_000L, Montant.analyser("7"))
        assertEquals("12,500 DT", Montant.formater(12_500))
        assertEquals("-0,050 DT", Montant.formater(-50))
    }

    // ----- Cas négatifs -----
    @Test
    fun montant_invalide_est_refuse() {
        assertNull(Montant.analyser("abc"))
        assertNull(Montant.analyser(""))
        assertNull(Montant.analyser("1,2345"))
        assertNull(Montant.analyser("-5"))
    }

    @Test
    fun depense_refusee_si_montant_nul_ou_sans_participant() {
        assertEquals(
            ControleDepense.Refuse(ControleDepense.Erreur.MONTANT_NON_POSITIF),
            ControleDepense.verifier("0", 1L, listOf(1L))
        )
        assertEquals(
            ControleDepense.Refuse(ControleDepense.Erreur.AUCUN_PARTICIPANT),
            ControleDepense.verifier("10", 1L, emptyList<Long>())
        )
        assertEquals(
            ControleDepense.Refuse(ControleDepense.Erreur.PAYEUR_ABSENT),
            ControleDepense.verifier("10", null, listOf(1L))
        )
        assertEquals(ControleDepense.Valide(10_000L), ControleDepense.verifier("10", 1L, listOf(1L)))
    }
}
