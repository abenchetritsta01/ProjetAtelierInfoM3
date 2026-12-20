/*
Copyright 2000- Francois de Bertrand de Beuvron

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
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.EtatOperateur;
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operateur;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Poste;
import fr.insa.toto.model.Produit;
import java.util.ArrayList;


// Un petit atelier de démonstration, repris de Atelier_Demo.txt (projet M2 de Lilian) et complété
// (types de machines, opérateurs). Sert aux tests, à la démo, et à remplir la base de données.
public class DonneesDemo {

    public final ArrayList<Machine> machines = new ArrayList<>();
    public final ArrayList<Poste> postes = new ArrayList<>();
    public final ArrayList<Operation> operations = new ArrayList<>();
    public final ArrayList<Produit> produits = new ArrayList<>();
    public final ArrayList<Gamme> gammes = new ArrayList<>();
    public final ArrayList<Operateur> operateurs = new ArrayList<>();

    public DonneesDemo() {
        // Machines : réf, désignation, type, coût horaire, x, y, état
        Machine m1 = new Machine("Mach_1", "Scie sauteuse", "Découpe", 7f, 3f, 4f, EtatMachine.DISPONIBLE);
        Machine m2 = new Machine("Mach_2", "Scie circulaire", "Découpe", 4f, 2f, 5f, EtatMachine.OCCUPE);
        Machine m3 = new Machine("Mach_3", "Perceuse", "Perçage", 5f, 9f, 8f, EtatMachine.DISPONIBLE);
        Machine m4 = new Machine("Mach_4", "Imprimante 3D", "Impression 3D", 12f, 6f, 4f, EtatMachine.PANNE);
        Machine m5 = new Machine("Mach_5", "Sableuse", "Ponçage", 2.5f, 3f, 1f, EtatMachine.DISPONIBLE);
        machines.add(m1);
        machines.add(m2);
        machines.add(m3);
        machines.add(m4);
        machines.add(m5);

        // Un poste : groupe de machines
        Poste poste1 = new Poste("Poste_1", "Découpage");
        poste1.ajouterMachine(m1);
        poste1.ajouterMachine(m2);
        postes.add(poste1);

        // Opérations : réf, désignation, type, équipement, durée (heures)
        Operation op1 = new Operation("Op_1", "Découpage planche", "Découpe", poste1, 1.25f);
        Operation op2 = new Operation("Op_2", "Perçage planche", "Perçage", m3, 2.0f);
        Operation op3 = new Operation("Op_3", "Impression 3D", "Impression 3D", m4, 10.0f);
        Operation op4 = new Operation("Op_4", "Sablage", "Ponçage", m5, 0.5f);
        operations.add(op1);
        operations.add(op2);
        operations.add(op3);
        operations.add(op4);

        // Produits
        Produit skate = new Produit("Prod_1", "Skateboard");
        Produit support = new Produit("Prod_2", "Support téléphone");
        produits.add(skate);
        produits.add(support);

        // Gammes
        Gamme gamme1 = new Gamme("Gamme_1");
        gamme1.setProduit(skate);
        gamme1.ajouterOperation(op1);
        gamme1.ajouterOperation(op2);
        Gamme gamme2 = new Gamme("Gamme_2");
        gamme2.setProduit(support);
        gamme2.ajouterOperation(op3);
        gamme2.ajouterOperation(op4);
        gammes.add(gamme1);
        gammes.add(gamme2);

        // Opérateurs (noms inventés) : code, nom, prénom, état, puis les machines qu'ils savent utiliser
        Operateur o1 = new Operateur("OP102", "Martin", "Léa", EtatOperateur.DISPONIBLE);
        o1.ajouterCompetence(m1);
        o1.ajouterCompetence(m2);
        Operateur o2 = new Operateur("OP110", "Bernard", "Paul", EtatOperateur.OCCUPE);
        o2.ajouterCompetence(m3);
        o2.ajouterCompetence(m5);
        Operateur o3 = new Operateur("OP103", "Durand", "Sofia", EtatOperateur.ABSENT);
        o3.ajouterCompetence(m1);
        o3.ajouterCompetence(m4);
        operateurs.add(o1);
        operateurs.add(o2);
        operateurs.add(o3);
    }
}


