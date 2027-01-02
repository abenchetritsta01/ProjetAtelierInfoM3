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
import fr.insa.toto.model.EtatOperateur;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operateur;
import fr.insa.toto.model.Poste;
import fr.insa.toto.model.Produit;
import java.util.List;
import static fr.insa.toto.demo.TestAtelier.verifierRefus;


public class TestPostesProduitsOperateurs {

    public static void main(String[] args) {
        Atelier atelier = new Atelier("Atelier de démonstration", "1 rue de l'Industrie, Strasbourg");
        atelier.ajouterMachine(new Machine("Mach_1", "Scie sauteuse", "Découpe", 7f, 3f, 4f, EtatMachine.DISPONIBLE));
        atelier.ajouterMachine(new Machine("Mach_2", "Scie circulaire", "Découpe", 4f, 2f, 5f, EtatMachine.DISPONIBLE));
        atelier.ajouterMachine(new Machine("Mach_3", "Perceuse", "Perçage", 5f, 9f, 8f, EtatMachine.DISPONIBLE));
        atelier.ajouterMachine(new Machine("Mach_4", "Sableuse", "Ponçage", 2.5f, 3f, 1f, EtatMachine.DISPONIBLE));

        System.out.println("=== Postes");
        List<String> refs = List.of("Mach_1", "Mach_2");
        atelier.creerPoste("Poste_1", "Découpage", refs);
        afficherPostes(atelier);

        System.out.println("-- erreurs");
        verifierRefus(() -> atelier.creerPoste("Poste_2", "Inconnu", List.of("Mach_9")));
        verifierRefus(() -> atelier.creerPoste("Poste_3", "Vide", List.of()));
        verifierRefus(() -> atelier.creerPoste("mach_1", "Même référence qu'une machine", refs));
        System.out.println("Postes : " + atelier.getPostes().size() + " (inchangé)");

        System.out.println("-- modification de la composition");
        atelier.modifierPoste("Poste_1", "Poste de découpe et perçage");
        atelier.ajouterMachineAuPoste("Poste_1", "Mach_3");
        atelier.retirerMachineDuPoste("Poste_1", "Mach_2");
        afficherPostes(atelier);
        verifierRefus(() -> atelier.ajouterMachineAuPoste("Poste_1", "Mach_3"));

        System.out.println("-- une machine d'un poste ne peut pas être supprimée");
        verifierRefus(() -> atelier.supprimerMachine("Mach_1"));

        System.out.println("\n=== Produits");
        atelier.ajouterProduit(new Produit("Prod_1", "Skateboard"));
        atelier.ajouterProduit(new Produit("Prod_2", "Support téléphone"));
        verifierRefus(() -> atelier.ajouterProduit(new Produit("PROD_1", "Doublon")));
        verifierRefus(() -> atelier.ajouterProduit(new Produit("Prod_3", "  ")));
        atelier.modifierProduit("Prod_2", "Support de téléphone");
        atelier.supprimerProduit("Prod_1");
        for (Produit p : atelier.getProduits()) {
            System.out.println("  - " + p.getCodeProduit() + " : " + p.getDproduit());
        }

        System.out.println("\n=== Opérateurs");
        atelier.ajouterOperateur(new Operateur("OP102", "Martin", "Léa", EtatOperateur.DISPONIBLE));
        atelier.ajouterCompetence("OP102", "Mach_1");
        atelier.ajouterCompetence("OP102", "Mach_4");
        afficherOperateurs(atelier);
        verifierRefus(() -> atelier.ajouterCompetence("OP102", "Mach_4"));
        verifierRefus(() -> atelier.ajouterCompetence("OP102", "Mach_9"));
        verifierRefus(() -> atelier.ajouterOperateur(new Operateur("op102", "Autre", "Personne", EtatOperateur.DISPONIBLE)));
        atelier.changerEtatOperateur("OP102", EtatOperateur.ABSENT);
        System.out.println("Nombre d'opérateurs : " + atelier.getNombreOperateurs());

        System.out.println("-- supprimer une machine libre la retire des compétences");
        atelier.supprimerMachine("Mach_4");
        afficherOperateurs(atelier);

        System.out.println("\n=== Supprimer le poste libère ses machines");
        atelier.supprimerPoste("Poste_1");
        atelier.supprimerMachine("Mach_1");
        System.out.println("Postes : " + atelier.getPostes().size() + " ; machines : " + atelier.getNombreMachines());
    }

    private static void afficherPostes(Atelier atelier) {
        for (Poste p : atelier.getPostes()) {
            StringBuilder machines = new StringBuilder();
            for (Machine m : p.getListeMachines()) {
                machines.append(m.getRefMachine()).append(" ");
            }
            System.out.println("  - " + p.getRefPoste() + " (" + p.getdPoste() + ") : machines "
                    + machines.toString().trim() + ", coût horaire " + p.getCoutHoraire());
        }
    }

    private static void afficherOperateurs(Atelier atelier) {
        for (Operateur o : atelier.getOperateurs()) {
            StringBuilder machines = new StringBuilder();
            for (Machine m : o.getMachinesCompetentes()) {
                machines.append(m.getRefMachine()).append(" ");
            }
            System.out.println("  - " + o.getCode() + " " + o.getPrenom() + " " + o.getNom() + ", état "
                    + o.getEtat() + ", sait utiliser : " + machines.toString().trim());
        }
    }
}