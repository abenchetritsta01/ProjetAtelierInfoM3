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
import fr.insa.toto.model.Equipement;
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Produit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TestOperationsGammes {

    public static void main(String[] args) {
        Atelier atelier = new Atelier("Atelier de démonstration", "1 rue de l'Industrie, Strasbourg");
        atelier.ajouterMachine(new Machine("Mach_1", "Scie sauteuse", "Découpe", 7f, 3f, 4f, EtatMachine.DISPONIBLE));
        atelier.ajouterMachine(new Machine("Mach_2", "Scie circulaire", "Découpe", 4f, 2f, 5f, EtatMachine.DISPONIBLE));
        atelier.ajouterMachine(new Machine("Mach_3", "Perceuse", "Perçage", 5f, 9f, 8f, EtatMachine.DISPONIBLE));
        atelier.ajouterMachine(new Machine("Mach_4", "Sableuse", "Ponçage", 2.5f, 3f, 1f, EtatMachine.DISPONIBLE));
        List<String> refsPoste = new ArrayList<>();
        refsPoste.add("Mach_1");
        refsPoste.add("Mach_2");
        atelier.creerPoste("Poste_1", "Découpage", refsPoste);
        atelier.ajouterProduit(new Produit("Prod_1", "Skateboard"));

        // ---------------- OPÉRATIONS ----------------
        System.out.println("=== Opérations");
        atelier.creerOperation("Op_1", "Découpage planche", "Découpe", "Poste_1", 1.25f);
        atelier.creerOperation("Op_2", "Perçage planche", "Perçage", "Mach_3", 2.0f);
        afficherOperations(atelier);

        System.out.println("-- erreurs");
        try {
            atelier.creerOperation("Op_9", "Mauvais type", "Perçage", "Mach_1", 1f);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.creerOperation("Op_9", "Poste sans perceuse", "Perçage", "Poste_1", 1f);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.creerOperation("Op_9", "Équipement inconnu", "Découpe", "Mach_9", 1f);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.creerOperation("Op_9", "Durée nulle", "Découpe", "Mach_1", 0f);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.creerOperation("op_1", "Doublon", "Découpe", "Mach_1", 1f);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        System.out.println("Opérations : " + atelier.getOperations().size() + " (inchangé)");

        // ---------------- GAMMES ----------------
        System.out.println();
        System.out.println("=== Gammes");
        List<String> refsOperations = new ArrayList<>();
        refsOperations.add("Op_1");
        refsOperations.add("Op_2");
        atelier.creerGamme("Gamme_1", "Prod_1", refsOperations);
        afficherGamme(atelier.trouverGamme("Gamme_1"));

        System.out.println("-- erreurs");
        try {
            atelier.creerGamme("Gamme_2", "Prod_9", refsOperations);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.creerGamme("Gamme_2", "Prod_1", new ArrayList<String>());
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        List<String> doublon = new ArrayList<>();
        doublon.add("Op_1");
        doublon.add("Op_1");
        try {
            atelier.creerGamme("Gamme_2", "Prod_1", doublon);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        System.out.println("Gammes : " + atelier.getGammes().size() + " (inchangé)");

        System.out.println();
        System.out.println("=== Modifier une opération change le coût de la gamme");
        atelier.modifierOperation("Op_1", "Découpage planche", "Découpe", "Poste_1", 1.5f);
        afficherGamme(atelier.trouverGamme("Gamme_1"));

        System.out.println();
        System.out.println("=== Ajouter puis retirer une opération de la gamme");
        atelier.creerOperation("Op_3", "Sablage", "Ponçage", "Mach_4", 0.5f);
        atelier.ajouterOperationALaGamme("Gamme_1", "Op_3");
        afficherGamme(atelier.trouverGamme("Gamme_1"));
        atelier.retirerOperationDeLaGamme("Gamme_1", "Op_3");
        afficherGamme(atelier.trouverGamme("Gamme_1"));

        System.out.println();
        System.out.println("=== Les suppressions interdites tant que la gamme existe");
        try {
            atelier.supprimerOperation("Op_1");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.supprimerPoste("Poste_1");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.supprimerProduit("Prod_1");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.supprimerMachine("Mach_3");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
        try {
            atelier.modifierMachine("Mach_3", "Perceuse", "Soudage", 5f, 9f, 8f);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }

        System.out.println();
        System.out.println("=== On supprime dans le bon ordre : gamme, opérations, poste, produit");
        atelier.supprimerGamme("Gamme_1");
        atelier.supprimerOperation("Op_1");
        atelier.supprimerOperation("Op_2");
        atelier.supprimerOperation("Op_3");
        atelier.supprimerPoste("Poste_1");
        atelier.supprimerProduit("Prod_1");
        System.out.println("Gammes : " + atelier.getGammes().size() + ", opérations : " + atelier.getOperations().size()
                + ", postes : " + atelier.getPostes().size() + ", produits : " + atelier.getProduits().size());
    }

    private static void afficherOperations(Atelier atelier) {
        for (Operation op : atelier.getOperations()) {
            System.out.println("  - " + op.getRefOperation() + " (" + op.getdOperation() + ") : type " + op.getType()
                    + ", équipement " + op.getRefEquipement() + ", durée " + op.getDureeOperation() + " h");
        }
    }

    private static void afficherGamme(Gamme g) {
        StringBuilder ops = new StringBuilder();
        for (Operation op : g.getListeOperations()) {
            ops.append(op.getRefOperation()).append(" ");
        }
        StringBuilder eqs = new StringBuilder();
        for (Equipement e : g.getListeEquipements()) {
            eqs.append(e.getRefEquipement()).append(" ");
        }
        System.out.println(String.format(Locale.FRANCE,
                "  %s (produit %s) : opérations %s| équipements %s| coût %.2f €, durée %.2f h",
                g.getRefGamme(), g.getProduit().getCodeProduit(), ops, eqs, g.coutGamme(), g.dureeGamme()));
    }
}

