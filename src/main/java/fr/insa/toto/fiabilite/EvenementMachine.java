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
package fr.insa.toto.fiabilite;

/**
 *
 * @author Anne-Rose
 */
import java.time.LocalDateTime;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// Un événement du carnet de maintenance : un arrêt ou un redémarrage d'une machine.
// Comparable : permet de trier les événements par date avec Collections.sort(...)
public class EvenementMachine implements Comparable<EvenementMachine> {

    private String refMachine;
    private LocalDateTime dateHeure;
    private TypeEvenement type;
    private String refOperateur;
    private String cause;

    public EvenementMachine(String refMachine, LocalDateTime dateHeure,
                            TypeEvenement type, String refOperateur, String cause) {
        this.refMachine = refMachine;
        this.dateHeure = dateHeure;
        this.type = type;
        this.refOperateur = refOperateur;
        this.cause = cause;
    }

    // Tri par date, du plus ancien au plus récent
    @Override
    public int compareTo(EvenementMachine autre) {
        return this.dateHeure.compareTo(autre.dateHeure);
    }

    public String getRefMachine() {
        return refMachine;
    }

    public LocalDateTime getDateHeure() {
        return dateHeure;
    }

    public TypeEvenement getType() {
        return type;
    }

    public String getRefOperateur() {
        return refOperateur;
    }

    public String getCause() {
        return cause;
    }
    
    // sauvegarde d'un événement
    public void saveInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO EvenementMachine "
                + "(RefMachine, DateHeure, Type, RefOperateur, Cause) "
                + "VALUES (?, ?, ?, ?, ?)")) {

            pst.setString(1, refMachine);
            pst.setTimestamp(2, Timestamp.valueOf(dateHeure));
            pst.setString(3, type.name());
            pst.setString(4, refOperateur);
            pst.setString(5, cause);
            pst.executeUpdate();
        }
    }

    // récupération de l'historique
    public static List<EvenementMachine> findAll(Connection con)
            throws SQLException {

        List<EvenementMachine> resultat = new ArrayList<>();

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT * FROM EvenementMachine ORDER BY DateHeure, idEvenement");
             ResultSet rs = pst.executeQuery()) {

            while (rs.next()) {
                resultat.add(new EvenementMachine(
                        rs.getString("RefMachine"),
                        rs.getTimestamp("DateHeure").toLocalDateTime(),
                        TypeEvenement.valueOf(rs.getString("Type")),
                        rs.getString("RefOperateur"),
                        rs.getString("Cause")
                ));
            }
        }
        return resultat;
    }
}

