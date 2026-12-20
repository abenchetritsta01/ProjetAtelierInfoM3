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
package fr.insa.toto.fiabilite;

/**
 *
 * @author Utilisateur
 */
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TestFiabilite {

    private static EvenementMachine ev(String machine, int jour, int mois, int an, int h, int min,
                                       TypeEvenement type, String operateur, String cause) {
        return new EvenementMachine(machine, LocalDateTime.of(an, mois, jour, h, min), type, operateur, cause);
    }

    private static void afficher(List<ResultatFiabilite> resultats) {
        for (ResultatFiabilite r : resultats) {
            System.out.println(String.format(Locale.FRANCE, "%-7s arrêt : %6d min   fiabilité : %6.2f %%",
                    r.getRefMachine(), r.getMinutesArret(), r.getFiabilite() * 100));
        }
    }

    public static void main(String[] args) {
        List<String> machines = new ArrayList<>();
        machines.add("Mach_1");
        machines.add("Mach_2");
        machines.add("Mach_3");
        machines.add("Mach_4");
        machines.add("Mach_5");

        // Les lignes du carnet de maintenance de l'énoncé de l'étape 3
        List<EvenementMachine> evenements = new ArrayList<>();
        evenements.add(ev("Mach_5", 20, 1, 2020, 6, 42, TypeEvenement.ARRET, "OP102", "panne"));
        evenements.add(ev("Mach_3", 20, 1, 2020, 7, 34, TypeEvenement.ARRET, "OP110", "panne"));
        evenements.add(ev("Mach_5", 20, 1, 2020, 11, 40, TypeEvenement.DEMARRAGE, "OP213", "x"));
        evenements.add(ev("Mach_2", 20, 1, 2020, 12, 18, TypeEvenement.ARRET, "OP103", "accident"));
        evenements.add(ev("Mach_4", 20, 1, 2020, 13, 25, TypeEvenement.ARRET, "OP221", "maintenance"));
        evenements.add(ev("Mach_3", 20, 1, 2020, 15, 12, TypeEvenement.DEMARRAGE, "OP123", "x"));
        evenements.add(ev("Mach_4", 20, 1, 2020, 16, 27, TypeEvenement.DEMARRAGE, "OP114", "x"));
        evenements.add(ev("Mach_5", 15, 3, 2020, 16, 36, TypeEvenement.ARRET, "OP320", "panne"));
        evenements.add(ev("Mach_5", 15, 3, 2020, 18, 20, TypeEvenement.DEMARRAGE, "OP210", "x"));
        evenements.add(ev("Mach_1", 2, 4, 2020, 18, 35, TypeEvenement.ARRET, "OP321", "panne"));
        evenements.add(ev("Mach_1", 2, 4, 2020, 19, 32, TypeEvenement.DEMARRAGE, "OP102", "x"));

        System.out.println("--- Période : le 20/01/2020 seulement");
        afficher(AnalyseFiabilite.calculer(machines, evenements,
                LocalDate.of(2020, 1, 20), LocalDate.of(2020, 1, 20)));

        System.out.println();
        System.out.println("--- Période : du 20/01/2020 au 02/04/2020");
        afficher(AnalyseFiabilite.calculer(machines, evenements,
                LocalDate.of(2020, 1, 20), LocalDate.of(2020, 4, 2)));
    }
}

