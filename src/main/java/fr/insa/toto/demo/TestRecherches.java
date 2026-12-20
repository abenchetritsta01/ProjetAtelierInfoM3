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
        DonneesDemo demo = new DonneesDemo();

        System.out.println("=== Coût et durée des gammes");
        for (Gamme g : demo.gammes) {
            System.out.println(String.format(Locale.FRANCE, "%s (%s) : coût = %.2f €, durée = %.2f h",
                    g.getRefGamme(), g.getProduit().getDproduit(), g.coutGamme(), g.dureeGamme()));
        }

        System.out.println();
        System.out.println("=== Machines disponibles pour chaque opération");
        for (Operation op : demo.operations) {
            List<Machine> dispo = Recherches.machinesDisponibles(op, demo.machines);
            System.out.println(op.getRefOperation() + " (" + op.getType() + ") : "
                    + (dispo.isEmpty() ? "aucune machine disponible" : nomsMachines(dispo)));
        }

        System.out.println();
        System.out.println("=== Opérateurs pour Mach_1");
        Machine mach1 = demo.machines.get(0);
        System.out.println("tous les compétents       : " + nomsOperateurs(Recherches.operateursPour(mach1, demo.operateurs, false)));
        System.out.println("seulement les disponibles : " + nomsOperateurs(Recherches.operateursPour(mach1, demo.operateurs, true)));

        System.out.println();
        System.out.println("=== Recherche de produits");
        System.out.println("texte \"skate\"        : " + nomsProduits(Recherches.rechercherProduits(demo.produits, "skate")));
        System.out.println("texte \"prod\"         : " + nomsProduits(Recherches.rechercherProduits(demo.produits, "prod")));
        System.out.println("coût de gamme <= 50   : " + nomsProduits(Recherches.produitsParCoutMax(demo.gammes, 50f)));
        System.out.println("durée de gamme <= 5 h : " + nomsProduits(Recherches.produitsParDureeMax(demo.gammes, 5f)));
    }

    private static String nomsMachines(List<Machine> l) {
        return l.stream().map(Machine::getRefMachine).toList().toString();
    }

    private static String nomsOperateurs(List<Operateur> l) {
        return l.stream().map(Operateur::getCode).toList().toString();
    }

    private static String nomsProduits(List<Produit> l) {
        return l.stream().map(Produit::getDproduit).toList().toString();
    }
}
