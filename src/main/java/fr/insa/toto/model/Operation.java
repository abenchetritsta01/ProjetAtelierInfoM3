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


public class Operation {

    private final String refOperation;
    private String dOperation;
    private String type;
    private Equipement equipement;
    private float dureeOperation; // en heures

    public Operation(String refOperation, String dOperation, String type,
                     Equipement equipement, float dureeOperation) {
        this.refOperation = refOperation;
        this.dOperation = dOperation;
        this.equipement = equipement;
        this.dureeOperation = dureeOperation;
        this.type = type;
    }

    public float getCout() {
        return equipement == null ? 0 : equipement.getCoutHoraire() * dureeOperation;
    }

    public String getRefOperation() {
        return refOperation;
    }

    public String getdOperation() {
        return dOperation;
    }

    public void setdOperation(String dOperation) {
        this.dOperation = dOperation;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Equipement getEquipement() {
        return equipement;
    }

    public void setEquipement(Equipement equipement) {
        this.equipement = equipement;
    }

    public String getRefEquipement() {
        return (equipement == null) ? null : equipement.getRefEquipement();
    }

    public float getDureeOperation() {
        return dureeOperation;
    }

    public void setDureeOperation(float dureeOperation) {
        this.dureeOperation = dureeOperation;
    }

    public void saveInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO Operation "
                + "(RefOperation, dOperation, DureeOperation, RefEquipement, Type) "
                + "VALUES (?, ?, ?, ?, ?)")) {

            pst.setString(1, getRefOperation());
            pst.setString(2, getdOperation());
            pst.setFloat(3, getDureeOperation());
            pst.setString(4, getRefEquipement());
            pst.setString(5, getType());
            pst.executeUpdate();
        }
    }

    public void updateInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "UPDATE Operation SET dOperation = ?, DureeOperation = ?, "
                + "RefEquipement = ?, Type = ? WHERE RefOperation = ?")) {

            pst.setString(1, getdOperation());
            pst.setFloat(2, getDureeOperation());
            pst.setString(3, getRefEquipement());
            pst.setString(4, getType());
            pst.setString(5, getRefOperation());
            pst.executeUpdate();
        }
    }

    public void deleteInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Operation WHERE RefOperation = ?")) {
            pst.setString(1, getRefOperation());
            pst.executeUpdate();
        }
    }

    public static Operation findByRef(Connection con, String ref)
            throws SQLException {

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT * FROM Operation WHERE RefOperation = ?")) {

            pst.setString(1, ref);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {

                    String refEq = rs.getString("RefEquipement");
                    Equipement eq = null;

                    if (refEq != null) {
                        eq = Machine.findByRef(con, refEq);

                        if (eq == null) {
                            eq = Poste.findByRef(con, refEq);
                        }
                    }

                    return new Operation(
                            rs.getString("RefOperation"),
                            rs.getString("dOperation"),
                            rs.getString("Type"),
                            eq,
                            rs.getFloat("DureeOperation"));
                }
            }
        }

        return null;
    }
    }