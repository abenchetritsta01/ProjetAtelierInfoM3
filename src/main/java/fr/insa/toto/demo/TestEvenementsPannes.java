/*
Copyright 2000- Francois de Bertrand de Beuvron

This file is part of CoursBeuvron.

CoursBeuvron is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

CoursBeuvron is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with CoursBeuvron.  If not, see <http://www.gnu.org/licenses/>.
 */
package fr.insa.toto.demo;

/**
 *
 * @author Utilisateur
 */
import fr.insa.toto.fiabilite.EvenementMachine;
import fr.insa.toto.fiabilite.ResultatFiabilite;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.Machine;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class TestEvenementsPannes {

    public static void main(String[] args) {
        Atelier atelier = new Atelier("Atelier de démonstration", "1 rue de l'Industrie, Strasbourg");
        atelier.ajouterMachine(new Machine("Mach_1", "Scie sauteuse", "Découpe", 7f, 3f, 4f, EtatMachine.DISPONIBLE));
        atelier.ajouterMachine(new Machine("Mach_2", "Perceuse", "Perçage", 5f, 9f, 8f, EtatMachine.DISPONIBLE));

        System.out.println("=== Changements d'état : seuls les arrêts et redémarrages créent un événement");
        // Mach_1 tombe en panne le 30/01/2026 à 10h : ARRET
        atelier.changerEtatMachine("Mach_1", EtatMachine.PANNE, "OP102", "panne", LocalDateTime.of(2026, 1, 30, 10, 0));
        // panne -> maintenance : elle est toujours arrêtée, donc aucun événement
        atelier.changerEtatMachine("Mach_1", EtatMachine.MAINTENANCE, null, null, LocalDateTime.of(2026, 1, 31, 9, 0));
        // elle repart le 02/02/2026 à 9h : DEMARRAGE (la panne était à cheval sur deux mois)
        atelier.changerEtatMachine("Mach_1", EtatMachine.DISPONIBLE, "OP102", null, LocalDateTime.of(2026, 2, 2, 9, 0));
        // disponible -> occupée : toujours en marche, aucun événement
        atelier.changerEtatMachine("Mach_1", EtatMachine.OCCUPE, null, null, LocalDateTime.of(2026, 2, 3, 8, 0));
        // Mach_2 : maintenance le 10/02/2026 de 14h à 16h30
        atelier.changerEtatMachine("Mach_2", EtatMachine.MAINTENANCE, "OP110", null, LocalDateTime.of(2026, 2, 10, 14, 0));
        atelier.changerEtatMachine("Mach_2", EtatMachine.DISPONIBLE, "OP110", null, LocalDateTime.of(2026, 2, 10, 16, 30));
        System.out.println("6 changements d'état, " + atelier.getEvenements().size() + " événements enregistrés :");
        afficherJournal(atelier);

        System.out.println();
        System.out.println("=== Erreurs");
        try {
            atelier.changerEtatMachine("Mach_1", EtatMachine.PANNE, null, null, LocalDateTime.of(2026, 1, 1, 8, 0));
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.changerEtatMachine("Mach_9", EtatMachine.PANNE);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.calculerFiabiliteMois(2026, 13);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.calculerFiabilite(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 2, 1));
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        System.out.println(atelier.getEvenements().size() + " événements (inchangé)");

        System.out.println();
        System.out.println("=== Fiabilité de janvier 2026 (la panne commence le 30)");
        afficher(atelier.calculerFiabiliteMois(2026, 1));
        System.out.println("=== Fiabilité de février 2026 (la panne se termine le 2)");
        afficher(atelier.calculerFiabiliteMois(2026, 2));
        System.out.println("=== Fiabilité de l'année 2026");
        afficher(atelier.calculerFiabiliteAnnee(2026));
        System.out.println("=== Fiabilité du 1er au 15 février 2026");
        afficher(atelier.calculerFiabilite(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 15)));
    }

    private static void afficherJournal(Atelier atelier) {
        for (EvenementMachine e : atelier.getEvenements()) {
            System.out.println("  " + e.getDateHeure().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    + "  " + e.getRefMachine() + "  " + e.getType() + "  opérateur " + e.getRefOperateur()
                    + "  cause : " + e.getCause());
        }
    }

    private static void afficher(List<ResultatFiabilite> resultats) {
        for (ResultatFiabilite r : resultats) {
            System.out.println(String.format(Locale.FRANCE, "  %-7s arrêt : %6d min   fiabilité : %6.2f %%",
                    r.getRefMachine(), r.getMinutesArret(), r.getFiabilite() * 100));
        }
    }
}
