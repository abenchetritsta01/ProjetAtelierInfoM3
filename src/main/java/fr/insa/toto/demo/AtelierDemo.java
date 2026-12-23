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
import fr.insa.toto.model.Produit;
import java.util.Arrays;

// Construit un petit atelier de démonstration EN PASSANT PAR LES MÉTHODES D'Atelier :
// toutes les vérifications s'appliquent donc aussi à ces données.
// (Repris de Atelier_Demo.txt du projet M2 de Lilian, avec types de machines et opérateurs.)
public class AtelierDemo {

    public static Atelier creer() {
        Atelier a = new Atelier("Atelier de démonstration", "1 rue de l'Industrie, Strasbourg");

        a.ajouterMachine(new Machine("Mach_1", "Scie sauteuse", "Découpe", 7f, 3f, 4f, EtatMachine.DISPONIBLE));
        a.ajouterMachine(new Machine("Mach_2", "Scie circulaire", "Découpe", 4f, 2f, 5f, EtatMachine.OCCUPE));
        a.ajouterMachine(new Machine("Mach_3", "Perceuse", "Perçage", 5f, 9f, 8f, EtatMachine.DISPONIBLE));
        a.ajouterMachine(new Machine("Mach_4", "Imprimante 3D", "Impression 3D", 12f, 6f, 4f, EtatMachine.PANNE));
        a.ajouterMachine(new Machine("Mach_5", "Sableuse", "Ponçage", 2.5f, 3f, 1f, EtatMachine.DISPONIBLE));

        a.creerPoste("Poste_1", "Découpage", Arrays.asList("Mach_1", "Mach_2"));

        a.creerOperation("Op_1", "Découpage planche", "Découpe", "Poste_1", 1.25f);
        a.creerOperation("Op_2", "Perçage planche", "Perçage", "Mach_3", 2.0f);
        a.creerOperation("Op_3", "Impression 3D", "Impression 3D", "Mach_4", 10.0f);
        a.creerOperation("Op_4", "Sablage", "Ponçage", "Mach_5", 0.5f);

        a.ajouterProduit(new Produit("Prod_1", "Skateboard"));
        a.ajouterProduit(new Produit("Prod_2", "Support téléphone"));

        a.creerGamme("Gamme_1", "Prod_1", Arrays.asList("Op_1", "Op_2"));
        a.creerGamme("Gamme_2", "Prod_2", Arrays.asList("Op_3", "Op_4"));

        // Opérateurs (noms inventés)
        a.ajouterOperateur(new Operateur("OP102", "Martin", "Léa", EtatOperateur.DISPONIBLE));
        a.ajouterCompetence("OP102", "Mach_1");
        a.ajouterCompetence("OP102", "Mach_2");
        a.ajouterOperateur(new Operateur("OP110", "Bernard", "Paul", EtatOperateur.OCCUPE));
        a.ajouterCompetence("OP110", "Mach_3");
        a.ajouterCompetence("OP110", "Mach_5");
        a.ajouterOperateur(new Operateur("OP103", "Durand", "Sofia", EtatOperateur.ABSENT));
        a.ajouterCompetence("OP103", "Mach_1");
        a.ajouterCompetence("OP103", "Mach_4");

        return a;
    }
}