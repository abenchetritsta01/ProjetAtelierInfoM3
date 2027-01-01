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

import fr.insa.beuvron.utils.database.ConnectionPool;
import fr.insa.toto.model.*;
import fr.insa.toto.recherches.Recherches;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import fr.insa.toto.fiabilite.EvenementMachine;
import fr.insa.toto.fiabilite.TypeEvenement;

public class TestCOBDD {

    public static void main(String[] args) throws SQLException {

        try (Connection con = ConnectionPool.getConnection()) {

            con.setAutoCommit(false);

            try {
                // génération des ref pour le test
                String ref = "TEST_" + UUID.randomUUID().toString().substring(0, 8);
                int id = ThreadLocalRandom.current().nextInt(100000, 2000000000);

                // test atelier
                Atelier a = new Atelier("Atelier test", "Strasbourg");
                a.setIdAtelier(id);
                a.saveInDB(con);

                a.setNom("Atelier modifie");
                a.updateInDB(con);

                verifier(Atelier.findById(con, id).getNom()
                        .equals("Atelier modifie"), "Atelier");

                // test machines et équipements
                Machine m1 = new Machine(ref + "_M1", "Tour",
                        "Usinage", 25, 10, 20, EtatMachine.DISPONIBLE);

                Machine m2 = new Machine(ref + "_M2", "Fraiseuse",
                        "Usinage", 40, 30, 40, EtatMachine.DISPONIBLE);

                m1.setIdAtelier(id);
                m2.setIdAtelier(id);

                m1.saveInDB(con);
                m2.saveInDB(con);

                m1.setCout(30);
                m1.setEtat(EtatMachine.MAINTENANCE);
                m1.updateInDB(con);

                Machine m = Machine.findByRef(con, m1.getRefMachine());

                verifier(m.getCout() == 30
                        && m.getEtat() == EtatMachine.MAINTENANCE
                        && m.getIdAtelier() == id, "Machine et Equipement");

                // test poste
                Poste p = new Poste(ref + "_P1", "Poste usinage");
                p.setIdAtelier(id);
                p.ajouterMachine(m1);
                p.saveInDB(con);

                p.ajouterMachine(m2);
                p.updateInDB(con);

                verifier(Poste.findByRef(con, p.getRefPoste())
                        .getListeMachines().size() == 2, "Poste");

                // test opérateur
                Operateur o = new Operateur(ref + "_OP1",
                        "Dupont", "Paul", EtatOperateur.DISPONIBLE);

                o.ajouterCompetence(m1);
                o.saveInDB(con);

                o.setEtat(EtatOperateur.ABSENT);
                o.ajouterCompetence(m2);
                o.updateInDB(con);

                Operateur op = Operateur.findByRef(con, o.getCode());

                verifier(op.getEtat() == EtatOperateur.ABSENT
                        && op.getMachinesCompetentes().size() == 2,
                        "Operateur et competences");

                // test produit
                Produit pr = new Produit(ref + "_PR1", "Produit test");
                pr.saveInDB(con);

                pr.setDproduit("Produit modifie");
                pr.updateInDB(con);

                verifier(Produit.findByRef(con, pr.getCodeProduit())
                        .getDproduit().equals("Produit modifie"), "Produit");

                // test opérations
                Operation op1 = new Operation(ref + "_O1",
                        "Usinage", "Usinage", m1, 2);

                Operation op2 = new Operation(ref + "_O2",
                        "Finition", "Usinage", p, 1);

                op1.saveInDB(con);
                op2.saveInDB(con);

                op1.setDureeOperation(3);
                op1.updateInDB(con);

                verifier(Operation.findByRef(con, op1.getRefOperation())
                        .getDureeOperation() == 3, "Operation");

                // test gamme
                Gamme g = new Gamme(ref + "_G1");

                g.setProduit(pr);
                g.ajouterOperation(op1);
                g.ajouterOperation(op2);
                g.saveInDB(con);

                // test ordre des opérations à la création
                Gamme gammeCreee = Gamme.findByRef(con, g.getRefGamme());

                verifier(gammeCreee.getListeOperations().size() == 2
                        && gammeCreee.getListeOperations().get(0)
                                .getRefOperation().equals(op1.getRefOperation())
                        && gammeCreee.getListeOperations().get(1)
                                .getRefOperation().equals(op2.getRefOperation()),
                        "Ordre initial des operations");

                // modif de l'ordre des opérations
                Collections.swap(g.getListeOperations(), 0, 1);
                g.updateInDB(con);

                Gamme gamme = Gamme.findByRef(con, g.getRefGamme());

                verifier(gamme.getListeOperations().size() == 2
                        && gamme.getListeOperations().get(0)
                                .getRefOperation().equals(op2.getRefOperation()),
                        "Gamme et ordre des operations");

                // test recherche produit
                verifier(Recherches.rechercherProduits(con, pr.getCodeProduit())
                        .size() == 1, "Recherche produit");

                // test machines disponibles
                var machinesDispo = Recherches.machinesDisponibles(con, op1, id);

                verifier(machinesDispo.size() == 1
                        && machinesDispo.get(0).getRefMachine()
                                .equals(m2.getRefMachine()),
                        "Machines disponibles");

                // test opérateurs compétents
                verifier(Recherches.operateursPour(con, m1, false)
                        .size() == 1, "Operateurs competents");

                // test opérateur absent
                verifier(Recherches.operateursPour(con, m1, true)
                        .isEmpty(), "Disponibilite operateur");

                // test durée de la gamme
                verifier(Recherches.dureeGamme(con, g.getRefGamme())
                        == 4, "Duree gamme");

                // test coût de la gamme
                verifier(Recherches.coutGamme(con, g.getRefGamme())
                        == 160, "Cout gamme");
                // test historique des pannes
                m1.setEtat(EtatMachine.DISPONIBLE);
                m1.updateInDB(con);

                m1.setEtat(EtatMachine.OCCUPE);
                m1.updateInDB(con);

                var journal = EvenementMachine.findAll(con).stream()
                        .filter(e -> e.getRefMachine().equals(m1.getRefMachine()))
                        .toList();

                verifier(journal.size() == 3
                        && journal.get(0).getType() == TypeEvenement.DEMARRAGE
                        && journal.get(1).getType() == TypeEvenement.ARRET
                        && journal.get(2).getType() == TypeEvenement.DEMARRAGE,
                        "Historique machine");

                // test des suppr dans l'ordre des dépendances
                g.deleteInDB(con);
                op1.deleteInDB(con);
                op2.deleteInDB(con);
                pr.deleteInDB(con);
                o.deleteInDB(con);
                p.deleteInDB(con);
                m1.deleteInDB(con);
                m2.deleteInDB(con);
                a.deleteInDB(con);

                verifier(
                        Gamme.findByRef(con, g.getRefGamme()) == null
                        && Operation.findByRef(con, op1.getRefOperation()) == null
                        && Operation.findByRef(con, op2.getRefOperation()) == null
                        && Produit.findByRef(con, pr.getCodeProduit()) == null
                        && Operateur.findByRef(con, o.getCode()) == null
                        && Poste.findByRef(con, p.getRefPoste()) == null
                        && Machine.findByRef(con, m1.getRefMachine()) == null
                        && Machine.findByRef(con, m2.getRefMachine()) == null
                        && Atelier.findById(con, id) == null,
                        "Suppressions");
                // test utilisateur
                Utilisateur u = new Utilisateur(ref + "_U1",
                        "Dupont", "Paul", Utilisateur.Profil.STANDARD);

                u.saveInDB(con);

                verifier(Utilisateur.findAll(con).contains(u),
                        "Ajout utilisateur");

                Utilisateur u2 = new Utilisateur(u.idUtilisateur(),
                        "Dupont", "Paul", Utilisateur.Profil.ADMINISTRATEUR);

                u2.updateInDB(con);

                verifier(Utilisateur.findAll(con).contains(u2),
                        "Modification utilisateur");

                u2.deleteInDB(con);

                verifier(Utilisateur.findAll(con).stream()
                        .noneMatch(x -> x.idUtilisateur().equals(u.idUtilisateur())),
                        "Suppression utilisateur");

                System.out.println("Tous les tests sont reussis !");

            } finally {

                // annulation des modifs du test dans la bdd
                con.rollback();
                System.out.println("BDD conservee");
            }
        }
    }

    // vérif du résultat du test
    private static void verifier(boolean resultat, String nom)
            throws SQLException {

        if (!resultat) {
            throw new SQLException("Echec du test : " + nom);
        }

        System.out.println(nom + " : OK");
    }
}