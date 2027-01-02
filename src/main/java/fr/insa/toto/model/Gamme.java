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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

public class Gamme {

    private final String refGamme;
    private Produit produit;
    private final ArrayList<Operation> listeOperations;
    private final ArrayList<Equipement> listeEquipements;

    public Gamme(String refGamme) {
        this.refGamme = refGamme;
        this.listeOperations = new ArrayList<>();
        this.listeEquipements = new ArrayList<>();
    }

    public void ajouterOperation(Operation operation) {
        listeOperations.add(operation);
        Equipement eq = operation.getEquipement();
        if (eq != null && !listeEquipements.contains(eq)) {
            listeEquipements.add(eq);
        }
    }

    public float coutGamme() {
        float total = 0;
        for (Operation op : listeOperations) {
            total += op.getCout();
        }
        return total;
    }

    public float dureeGamme() {
        float total = 0;
        for (Operation op : listeOperations) {
            total += op.getDureeOperation();
        }
        return total;
    }

    public String getRefGamme() {
        return refGamme;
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

    public ArrayList<Equipement> getListeEquipements() {
        return listeEquipements;
    }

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

    private void supprimerLiensOperations(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Gamme_Operation WHERE RefGamme = ?")) {
            pst.setString(1, getRefGamme());
            pst.executeUpdate();
        }
    }

    // Conserver l’ordre de fabrication.
    private void saveOperations(Connection con) throws SQLException {
        supprimerLiensOperations(con);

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

    public void deleteInDB(Connection con) throws SQLException {
        supprimerLiensOperations(con);

        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Gamme WHERE RefGamme = ?")) {
            pst.setString(1, getRefGamme());
            pst.executeUpdate();
        }
    }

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