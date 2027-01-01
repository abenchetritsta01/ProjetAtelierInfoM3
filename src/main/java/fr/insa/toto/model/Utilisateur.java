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

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public record Utilisateur(String idUtilisateur, String nom, String prenom, Profil profil) {
    public enum Profil { STANDARD, ADMINISTRATEUR }

    public Utilisateur {
        if (idUtilisateur == null || idUtilisateur.isBlank() || profil == null) {
            throw new IllegalArgumentException("Identifiant et profil obligatoires.");
        }
    }

    public boolean peutModifier() {
        return profil == Profil.ADMINISTRATEUR;
    }
    
        // ajout utilisateur
        public void saveInDB(Connection con) throws SQLException {
            try (PreparedStatement pst = con.prepareStatement(
                    "INSERT INTO Utilisateur VALUES (?, ?, ?, ?)")) {
                pst.setString(1, idUtilisateur);
                pst.setString(2, nom);
                pst.setString(3, prenom);
                pst.setString(4, profil.name());
                pst.executeUpdate();
            }
        }

        // modification utilisateur
        public void updateInDB(Connection con) throws SQLException {
            try (PreparedStatement pst = con.prepareStatement(
                    "UPDATE Utilisateur SET Nom = ?, Prenom = ?, Profil = ? WHERE idUtilisateur = ?")) {
                pst.setString(1, nom);
                pst.setString(2, prenom);
                pst.setString(3, profil.name());
                pst.setString(4, idUtilisateur);
                pst.executeUpdate();
            }
        }

        // suppression utilisateur
        public void deleteInDB(Connection con) throws SQLException {
            try (PreparedStatement pst = con.prepareStatement(
                    "DELETE FROM Utilisateur WHERE idUtilisateur = ?")) {
                pst.setString(1, idUtilisateur);
                pst.executeUpdate();
            }
        }

        // récupération des utilisateurs
        public static List<Utilisateur> findAll(Connection con)
                throws SQLException {
            List<Utilisateur> resultat = new ArrayList<>();

            try (PreparedStatement pst = con.prepareStatement(
                    "SELECT * FROM Utilisateur");
                 ResultSet rs = pst.executeQuery()) {

                while (rs.next()) {
                    resultat.add(new Utilisateur(
                            rs.getString("idUtilisateur"),
                            rs.getString("Nom"),
                            rs.getString("Prenom"),
                            Profil.valueOf(rs.getString("Profil"))
                    ));
                }
            }
            return resultat;
        }
}