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
import fr.insa.toto.model.*;
import fr.insa.toto.recherches.Recherches;
import java.util.List;


public class TestExtensions {

    private static void verifier(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        Atelier a = AtelierDemo.creer();
        Produit p = a.trouverProduit("Prod_1");
        verifier(Recherches.gammeMoinsChere(p, a.getGammes()) == a.trouverGamme("Gamme_3"), "Coût");
        verifier(Recherches.gammePlusRapide(p, a.getGammes()) == a.trouverGamme("Gamme_1"), "Durée");
        verifier(Recherches.gammePlusRapide(p, List.of()) == null, "Aucune gamme");
        a.creerGamme("Egalite", "Prod_1", List.of("Op_1", "Op_2"));
        verifier(Recherches.gammePlusRapide(p, a.getGammes()) == a.trouverGamme("Gamme_1"), "Égalité");

        Machine scie = a.trouverMachine("Mach_1");
        Machine panne = a.trouverMachine("Mach_2");
        verifier(Recherches.machinesRemplacement(panne, a.getMachines()).equals(List.of(scie)), "Remplacement");
        verifier(Recherches.machinesRemplacement(scie, a.getMachines()).isEmpty(), "Panne ou même machine");
        a.changerEtatMachine("Mach_1", EtatMachine.OCCUPE);
        verifier(Recherches.machinesRemplacement(panne, a.getMachines()).isEmpty(), "Machine occupée");
        a.ajouterMachine(new Machine("M6", "Tour", "Tournage", 1, 0, 0, EtatMachine.DISPONIBLE));
        verifier(Recherches.machinesCritiques(a.getMachines(), a.getOperations()).equals(List.of(
                a.trouverMachine("Mach_3"), a.trouverMachine("Mach_4"), a.trouverMachine("Mach_5"))), "Criticité");
        verifier(!new Utilisateur("v", "Visiteur", "", Utilisateur.Profil.STANDARD).peutModifier(), "Visiteur");
        verifier(new Utilisateur("a", "Admin", "", Utilisateur.Profil.ADMINISTRATEUR).peutModifier(), "Admin");
        System.out.println("Tests des extensions réussis.");
    }
}