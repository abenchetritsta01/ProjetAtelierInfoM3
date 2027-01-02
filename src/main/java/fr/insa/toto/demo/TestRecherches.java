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
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operateur;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Produit;
import fr.insa.toto.recherches.Recherches;
import java.util.List;
import java.util.Locale;


public class TestRecherches {

    public static void main(String[] args) {
        Atelier demo = DonneesDemo.creerBase(EtatMachine.OCCUPE, EtatMachine.PANNE);

        System.out.println("=== Coût et durée des gammes");
        for (Gamme g : demo.getGammes()) {
            System.out.println(String.format(Locale.FRANCE, "%s (%s) : coût = %.2f €, durée = %.2f h",
                    g.getRefGamme(), g.getProduit().getDproduit(), g.coutGamme(), g.dureeGamme()));
        }

        System.out.println("\n=== Machines disponibles pour chaque opération");
        for (Operation op : demo.getOperations()) {
            List<Machine> dispo = Recherches.machinesDisponibles(op, demo.getMachines());
            System.out.println(op.getRefOperation() + " (" + op.getType() + ") : "
                    + (dispo.isEmpty() ? "aucune machine disponible" : nomsMachines(dispo)));
        }

        System.out.println("\n=== Opérateurs pour Mach_1");
        Machine mach1 = demo.trouverMachine("Mach_1");
        System.out.println("tous les compétents       : " + nomsOperateurs(Recherches.operateursPour(mach1, demo.getOperateurs(), false)));
        System.out.println("seulement les disponibles : " + nomsOperateurs(Recherches.operateursPour(mach1, demo.getOperateurs(), true)));

        System.out.println("\n=== Recherche de produits");
        System.out.println("texte \"skate\"        : " + nomsProduits(Recherches.rechercherProduits(demo.getProduits(), "skate")));
        System.out.println("texte \"prod\"         : " + nomsProduits(Recherches.rechercherProduits(demo.getProduits(), "prod")));
        System.out.println("coût de gamme <= 50   : " + nomsProduits(Recherches.produitsParCoutMax(demo.getGammes(), 50f)));
        System.out.println("durée de gamme <= 5 h : " + nomsProduits(Recherches.produitsParDureeMax(demo.getGammes(), 5f)));
    }

    private static String nomsMachines(List<Machine> machines) {
        return machines.stream().map(Machine::getRefMachine).toList().toString();
    }

    private static String nomsOperateurs(List<Operateur> operateurs) {
        return operateurs.stream().map(Operateur::getCode).toList().toString();
    }

    private static String nomsProduits(List<Produit> produits) {
        return produits.stream().map(Produit::getDproduit).toList().toString();
    }
}