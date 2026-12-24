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
import java.sql.SQLException;

public abstract class Equipement {

    private String refEquipement;
    private String dEquipement;
    // id de l'atelier associé
    private int idAtelier = 1;

    public int getIdAtelier() {
        return idAtelier;
    }

    public void setIdAtelier(int idAtelier) {
        this.idAtelier = idAtelier;
    }

    public Equipement() {
    }

    public Equipement(String refEquipement, String dEquipement) {
        this.refEquipement = refEquipement;
        this.dEquipement = dEquipement;
    }

    // Coût horaire de l'équipement : chaque sous-classe (Machine, Poste) le calcule à sa façon
    public abstract float getCoutHoraire();

    //getter
    public String getRefEquipement() {
        return refEquipement;
    }

    public String getdEquipement() {
        return dEquipement;
    }

    //setter
    public void setRefEquipement(String refEquipement) {
        this.refEquipement = refEquipement;
    }

    public void setdEquipement(String dEquipement) {
        this.dEquipement = dEquipement;
    }
    // ajout de l'équipement dans la bdd
    public void saveInDB(Connection con) throws SQLException {
        try (PreparedStatement insert = con.prepareStatement(
                "INSERT INTO Equipement (RefEquipement, idAtelier, dEquipement) VALUES (?, ?, ?)")) {

            insert.setString(1, this.getRefEquipement());
            insert.setInt(2, this.getIdAtelier());
            insert.setString(3, this.getdEquipement());
            insert.executeUpdate();
        }
    }

    // modif de l'équipement
    public void updateInDB(Connection con) throws SQLException {
        try (PreparedStatement update = con.prepareStatement(
                "UPDATE Equipement SET idAtelier = ?, dEquipement = ? WHERE RefEquipement = ?")) {

            update.setInt(1, this.getIdAtelier());
            update.setString(2, this.getdEquipement());
            update.setString(3, this.getRefEquipement());
            update.executeUpdate();
        }
    }

    // suppr de l'équipement
    public void deleteInDB(Connection con) throws SQLException {
        try (PreparedStatement delete = con.prepareStatement(
                "DELETE FROM Equipement WHERE RefEquipement = ?")) {

            delete.setString(1, this.getRefEquipement());
            delete.executeUpdate();
        }
    }
}