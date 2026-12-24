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
package fr.insa.toto.model;

/**
 *
 * @author Anne-Rose
 */
import java.util.ArrayList;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Gamme {

    private String refGamme;
    private Produit produit;   // le produit fabriqué avec cette gamme
    private ArrayList<Operation> listeOperations;
    private ArrayList<Equipement> listeEquipements;

    public Gamme() {
        this.listeOperations = new ArrayList<>();
        this.listeEquipements = new ArrayList<>();
    }

    public Gamme(String refGamme) {
        this.refGamme = refGamme;
        this.listeOperations = new ArrayList<>();
        this.listeEquipements = new ArrayList<>();
    }

    public Gamme(String refGamme,
                 ArrayList<Operation> listeOperations,
                 ArrayList<Equipement> listeEquipements) {
        this.refGamme = refGamme;
        this.listeOperations = (listeOperations != null) ? listeOperations : new ArrayList<>();
        this.listeEquipements = (listeEquipements != null) ? listeEquipements : new ArrayList<>();
    }

    // Ajoute une opération, et son équipement s'il n'est pas déjà dans la liste
    public void ajouterOperation(Operation operation) {
        listeOperations.add(operation);
        Equipement eq = operation.getEquipement();
        if (eq != null && !listeEquipements.contains(eq)) {
            listeEquipements.add(eq);
        }
    }

    public void creerGamme() {
        // à faire
    }

    public void modifierGamme() {
        // à faire
    }

    public void supprimerGamme() {
        // à faire
    }

    // Affiche la liste des équipements utilisés par la gamme
    public void afficheGamme() {
        System.out.println("Gamme " + refGamme
                + (produit != null ? " (produit : " + produit.getCodeProduit() + ")" : ""));
        for (Equipement eq : listeEquipements) {
            System.out.println("   - " + eq.getRefEquipement() + " : " + eq.getdEquipement());
        }
    }

    // Coût de la gamme = somme des coûts de ses opérations
    public float coutGamme() {
        float total = 0;
        for (Operation op : listeOperations) {
            total += op.getCout();
        }
        return total;
    }

    // Durée de la gamme = somme des durées de ses opérations (opérations l'une après l'autre)
    public float dureeGamme() {
        float total = 0;
        for (Operation op : listeOperations) {
            total += op.getDureeOperation();
        }
        return total;
    }

    //getter et setter
    public String getRefGamme() {
        return refGamme;
    }

    public void setRefGamme(String refGamme) {
        this.refGamme = refGamme;
    }

    public Produit getProduit() {
        return produit;
    }

    public void setProduit(Produit produit) {
        this.produit = produit;
    }

    public ArrayList<Operation> getListeOperations() {
        return listeOperations;
    }

    public void setListeOperations(ArrayList<Operation> listeOperations) {
        this.listeOperations = listeOperations;
    }

    public ArrayList<Equipement> getListeEquipements() {
        return listeEquipements;
    }

    public void setListeEquipements(ArrayList<Equipement> listeEquipements) {
        this.listeEquipements = listeEquipements;
    }
    // ajout de la gamme
    public void saveInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO Gamme (RefGamme, CodeProduit) VALUES (?, ?)")) {

            pst.setString(1, getRefGamme());
            pst.setString(2, getProduit() == null
                    ? null : getProduit().getCodeProduit());
            pst.executeUpdate();
        }

        saveOperations(con);
    }

    // maj des opérations et de leur ordre
    private void saveOperations(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Gamme_Operation WHERE RefGamme = ?")) {
            pst.setString(1, getRefGamme());
            pst.executeUpdate();
        }

        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO Gamme_Operation "
                + "(RefGamme, RefOperation, OrdreOperation) VALUES (?, ?, ?)")) {

            int ordre = 1;

            for (Operation op : getListeOperations()) {
                pst.setString(1, getRefGamme());
                pst.setString(2, op.getRefOperation());
                pst.setInt(3, ordre);
                pst.executeUpdate();

                ordre++;
            }
        }
    }

    // modif de la gamme
    public void updateInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "UPDATE Gamme SET CodeProduit = ? WHERE RefGamme = ?")) {

            pst.setString(1, getProduit() == null
                    ? null : getProduit().getCodeProduit());
            pst.setString(2, getRefGamme());
            pst.executeUpdate();
        }

        saveOperations(con);
    }

    // suppr de la gamme
    public void deleteInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Gamme_Operation WHERE RefGamme = ?")) {
            pst.setString(1, getRefGamme());
            pst.executeUpdate();
        }

        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Gamme WHERE RefGamme = ?")) {
            pst.setString(1, getRefGamme());
            pst.executeUpdate();
        }
    }

    // récup de la gamme et de ses opérations
    public static Gamme findByRef(Connection con, String ref)
            throws SQLException {

        Gamme g;

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT * FROM Gamme WHERE RefGamme = ?")) {

            pst.setString(1, ref);

            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                g = new Gamme(ref);

                String code = rs.getString("CodeProduit");

                if (code != null) {
                    g.setProduit(Produit.findByRef(con, code));
                }
            }
        }

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT RefOperation FROM Gamme_Operation "
                + "WHERE RefGamme = ? ORDER BY OrdreOperation")) {

            pst.setString(1, ref);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    g.ajouterOperation(
                            Operation.findByRef(con, rs.getString("RefOperation")));
                }
            }
        }

        return g;
    }
}