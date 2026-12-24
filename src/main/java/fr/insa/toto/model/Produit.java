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
public class Produit {

    private String codeProduit;
    private String dproduit;

    public Produit() {
    }
    
    public Produit(String codeProduit, String dproduit) {
    this.codeProduit = codeProduit;
    this.dproduit = dproduit;
}

    public void afficheProduit() {
    }

    public void modifierProduit() {
    }

    public void supprimerProduit() {
    }
    //getter et setter

    public String getCodeProduit() {
        return codeProduit;
    }

    public void setCodeProduit(String codeProduit) {
        this.codeProduit = codeProduit;
    }

    public String getDproduit() {
        return dproduit;
    }

    public void setDproduit(String dproduit) {
        this.dproduit = dproduit;
    }
    // ajout du produit
    public void saveInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO Produit (CodeProduit, dProduit) VALUES (?, ?)")) {
            pst.setString(1, getCodeProduit());
            pst.setString(2, getDproduit());
            pst.executeUpdate();
        }
    }

    // modif du produit
    public void updateInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "UPDATE Produit SET dProduit = ? WHERE CodeProduit = ?")) {
            pst.setString(1, getDproduit());
            pst.setString(2, getCodeProduit());
            pst.executeUpdate();
        }
    }

    // suppr du produit
    public void deleteInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Produit WHERE CodeProduit = ?")) {
            pst.setString(1, getCodeProduit());
            pst.executeUpdate();
        }
    }

    // récup du produit
    public static Produit findByRef(Connection con, String code)
            throws SQLException {

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT * FROM Produit WHERE CodeProduit = ?")) {

            pst.setString(1, code);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return new Produit(
                            rs.getString("CodeProduit"),
                            rs.getString("dProduit"));
                }
            }
        }

        return null;
    }
}