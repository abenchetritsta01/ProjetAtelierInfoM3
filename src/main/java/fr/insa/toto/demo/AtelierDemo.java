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
 * @author Anne-Rose
 */
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.EtatMachine;
import java.time.LocalDateTime;
import java.util.List;


public class AtelierDemo {

    public static Atelier creer() {
        Atelier a = DonneesDemo.creerBase(EtatMachine.DISPONIBLE, EtatMachine.DISPONIBLE);

        // Rejouer le carnet de maintenance.
        etat(a, "Mach_5", 2020, 1, 20, 6, 42, EtatMachine.PANNE, "OP102", "panne");
        etat(a, "Mach_3", 2020, 1, 20, 7, 34, EtatMachine.PANNE, "OP110", "panne");
        etat(a, "Mach_5", 2020, 1, 20, 11, 40, EtatMachine.DISPONIBLE, "OP213", "x");
        etat(a, "Mach_2", 2020, 1, 20, 12, 18, EtatMachine.PANNE, "OP103", "accident");
        etat(a, "Mach_4", 2020, 1, 20, 13, 25, EtatMachine.MAINTENANCE, "OP221", "maintenance");
        etat(a, "Mach_3", 2020, 1, 20, 15, 12, EtatMachine.DISPONIBLE, "OP123", "x");
        etat(a, "Mach_4", 2020, 1, 20, 16, 27, EtatMachine.DISPONIBLE, "OP114", "x");
        etat(a, "Mach_5", 2020, 3, 15, 16, 36, EtatMachine.PANNE, "OP320", "panne");
        etat(a, "Mach_5", 2020, 3, 15, 18, 20, EtatMachine.DISPONIBLE, "OP210", "x");
        etat(a, "Mach_1", 2020, 4, 2, 18, 35, EtatMachine.PANNE, "OP321", "panne");
        etat(a, "Mach_1", 2020, 4, 2, 19, 32, EtatMachine.DISPONIBLE, "OP102", "x");
        a.changerEtatMachine("Mach_4", EtatMachine.OCCUPE);

        // Comparer deux gammes pour le même produit.
        a.creerOperation("Op_5", "Découpe sur scie seule", "Découpe", "Mach_1", 1.75f);
        a.creerGamme("Gamme_3", "Prod_1", List.of("Op_5", "Op_2"));

        return a;
    }

    private static void etat(Atelier a, String machine, int an, int mois, int jour, int heure, int minute,
                             EtatMachine nouvelEtat, String operateur, String cause) {
        a.changerEtatMachine(machine, nouvelEtat, operateur, cause, LocalDateTime.of(an, mois, jour, heure, minute));
    }
}