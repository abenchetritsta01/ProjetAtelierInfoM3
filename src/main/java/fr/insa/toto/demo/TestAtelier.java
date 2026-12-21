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
import fr.insa.toto.model.Machine;

public class TestAtelier {

    public static void main(String[] args) {
        Atelier atelier = new Atelier("Atelier de démonstration", "1 rue de l'Industrie, Strasbourg");
        System.out.println("Atelier : " + atelier.getNom() + " (" + atelier.getAdresse() + ")");
        System.out.println("Machines : " + atelier.getNombreMachines());

        System.out.println();
        System.out.println("=== Ajouts");
        atelier.ajouterMachine(new Machine("Mach_1", "Scie sauteuse", "Découpe", 7f, 3f, 4f, EtatMachine.DISPONIBLE));
        atelier.ajouterMachine(new Machine("Mach_2", "Perceuse", "Perçage", 5f, 9f, 8f, EtatMachine.DISPONIBLE));
        System.out.println("Machines : " + atelier.getNombreMachines());
        afficherMachines(atelier);

        System.out.println();
        System.out.println("=== Erreurs de l'utilisateur (aucune ne doit planter le programme)");
        try {
            atelier.ajouterMachine(new Machine("mach_1", "Doublon", "Découpe", 1f, 0f, 0f, EtatMachine.DISPONIBLE));
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.ajouterMachine(new Machine("  ", "Sans référence", "Découpe", 1f, 0f, 0f, EtatMachine.DISPONIBLE));
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.ajouterMachine(new Machine("Mach_3", "Coût négatif", "Découpe", -2f, 0f, 0f, EtatMachine.DISPONIBLE));
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.supprimerMachine("Mach_9");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        System.out.println("Machines : " + atelier.getNombreMachines() + " (inchangé)");

        System.out.println();
        System.out.println("=== Modification et changement d'état");
        atelier.modifierMachine("Mach_1", "Scie sauteuse pro", "Découpe", 8.5f, 3f, 4f);
        atelier.changerEtatMachine("Mach_2", EtatMachine.PANNE);
        afficherMachines(atelier);

        System.out.println();
        System.out.println("=== Suppression");
        atelier.supprimerMachine("Mach_2");
        System.out.println("Machines : " + atelier.getNombreMachines());
        afficherMachines(atelier);

        System.out.println();
        System.out.println("=== La liste renvoyée est en lecture seule");
        try {
            atelier.getMachines().clear();
        } catch (UnsupportedOperationException e) {
            System.out.println("Impossible de vider la liste directement : il faut passer par supprimerMachine().");
        }
    }

    private static void afficherMachines(Atelier atelier) {
        for (Machine m : atelier.getMachines()) {
            System.out.println("  - " + m.getRefMachine() + " : " + m.getdMachine() + ", type " + m.getType()
                    + ", coût horaire " + m.getCout() + ", état " + m.getEtat());
        }
    }
}