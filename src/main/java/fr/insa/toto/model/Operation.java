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

    private String refOperation;
    private String dOperation;
    private String type;               // type d'opération (Découpe, Perçage...) : une machine ne fait qu'un type
    private Equipement equipement;     // la machine ou le poste qui réalise l'opération
    private float dureeOpreration;     // durée en heures

    public Operation() {
    }

    // Ancien constructeur (sans type) : conservé pour ne rien casser
    public Operation(String refOperation, String dOperation,
                     Equipement equipement, float dureeOpreration) {
        this.refOperation = refOperation;
        this.dOperation = dOperation;
        this.equipement = equipement;
        this.dureeOpreration = dureeOpreration;
    }

    // Nouveau constructeur, avec le type d'opération
    public Operation(String refOperation, String dOperation, String type,
                     Equipement equipement, float dureeOpreration) {
        this(refOperation, dOperation, equipement, dureeOpreration);
        this.type = type;
    }

    // Coût de l'opération = coût horaire de l'équipement x durée de l'opération
    public float getCout() {
        if (equipement == null) {
            return 0;
        }
        return equipement.getCoutHoraire() * dureeOpreration;
    }

    //getter et setter
    public String getRefOperation() {
        return refOperation;
    }

    public void setRefOperation(String refOperation) {
        this.refOperation = refOperation;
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

    // Référence de l'équipement (comme dans la consigne)
    public String getRefEquipement() {
        return (equipement == null) ? null : equipement.getRefEquipement();
    }

    public float getDureeOperation() {
        return dureeOpreration;
    }

    public void setDureeOpreration(float dureeOpreration) {
        this.dureeOpreration = dureeOpreration;
    }
    // ajout de l'opération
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

    // modif de l'opération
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

    // suppr de l'opération
    public void deleteInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Operation WHERE RefOperation = ?")) {
            pst.setString(1, getRefOperation());
            pst.executeUpdate();
        }
    }

    // récup de l'opération
    public static Operation findByRef(Connection con, String ref)
            throws SQLException {

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT * FROM Operation WHERE RefOperation = ?")) {

            pst.setString(1, ref);

            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {

                    String refEq = rs.getString("RefEquipement");
                    Equipement eq = null;

                    // récup de la machine ou du poste associé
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

