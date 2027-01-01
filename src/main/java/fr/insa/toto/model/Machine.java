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
import fr.insa.toto.fiabilite.EvenementMachine;
import fr.insa.toto.fiabilite.TypeEvenement;
import java.time.LocalDateTime;

public class Machine extends Equipement {

    // refMachine et dMachine sont maintenant hérités de Equipement (refEquipement, dEquipement)
    private String type;
    private float cout;   // coût horaire
    private float x;
    private float y;
    private EtatMachine etat;

    public Machine() {
        super();
        this.etat = EtatMachine.DISPONIBLE;
    }

    public Machine(String refMachine, String dMachine,
                   String type, float cout, float x, float y, EtatMachine etat) {
        super(refMachine, dMachine);   // on transmet la référence et la désignation à la classe mère
        this.type = type;
        this.cout = cout;
        this.x = x;
        this.y = y;
        this.etat = etat;
    }

    @Override
    public float getCoutHoraire() {
        return cout;
    }

    public void afficheMachine() {
        System.out.println("Machine " + getRefMachine() + " (" + getdMachine() + "), type = " + type
                + ", coût horaire = " + cout + ", position = (" + x + ", " + y + "), état = " + etat);
    }

    public void modifierMachine() {
        // à faire
    }

    public void supprimerMachine() {
        // à faire
    }

    //getter et setter
    public String getRefMachine() {
        return getRefEquipement();
    }

    public void setRefMachine(String refMachine) {
        setRefEquipement(refMachine);
    }

    public String getdMachine() {
        return getdEquipement();
    }

    public void setdMachine(String dMachine) {
        setdEquipement(dMachine);
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public float getCout() {
        return cout;
    }

    public void setCout(float cout) {
        this.cout = cout;
    }

    public float getX() {
        return x;
    }

    public void setX(float x) {
        this.x = x;
    }

    public float getY() {
        return y;
    }

    public void setY(float y) {
        this.y = y;
    }

    public EtatMachine getEtat() {
        return etat;
    }

    public void setEtat(EtatMachine etat) {
        this.etat = etat;
    }
    // ajout de la machine dans la bdd
    @Override
    public void saveInDB(Connection con) throws SQLException {

        // ajout dans la table équipement
        super.saveInDB(con);

        // ajout dans la table machine
        try (PreparedStatement insert = con.prepareStatement(
                "INSERT INTO Machine (RefEquipement, Type, Cout, X, Y, Etat) VALUES (?, ?, ?, ?, ?, ?)")) {

            insert.setString(1, this.getRefMachine());
            insert.setString(2, this.getType());
            insert.setFloat(3, this.getCout());
            insert.setFloat(4, this.getX());
            insert.setFloat(5, this.getY());
            insert.setString(6, this.getEtat().name());
            insert.executeUpdate();
        }
        enregistrerEtat(con);
    }

    // modif de la machine
    @Override
    public void updateInDB(Connection con) throws SQLException {
        Machine ancienne = Machine.findByRef(con, getRefMachine());
        super.updateInDB(con);

        try (PreparedStatement update = con.prepareStatement(
                "UPDATE Machine SET Type = ?, Cout = ?, X = ?, Y = ?, Etat = ? WHERE RefEquipement = ?")) {

            update.setString(1, this.getType());
            update.setFloat(2, this.getCout());
            update.setFloat(3, this.getX());
            update.setFloat(4, this.getY());
            update.setString(5, this.getEtat().name());
            update.setString(6, this.getRefMachine());
            update.executeUpdate();
        }
        if (ancienne != null
        && estArretee(ancienne.getEtat()) != estArretee(getEtat())) {
        enregistrerEtat(con);
        }
    }

    // suppr de la machine
    @Override
    public void deleteInDB(Connection con) throws SQLException {

        try (PreparedStatement delete = con.prepareStatement(
                "DELETE FROM Machine WHERE RefEquipement = ?")) {

            delete.setString(1, this.getRefMachine());
            delete.executeUpdate();
        }

        // suppr dans la table équipement
        super.deleteInDB(con);
    }

    // récup d'une machine à partir de sa ref
    public static Machine findByRef(Connection con, String ref)
            throws SQLException {

        String sql = "SELECT * FROM Machine m "
                + "JOIN Equipement e ON m.RefEquipement = e.RefEquipement "
                + "WHERE m.RefEquipement = ?";

        try (PreparedStatement select = con.prepareStatement(sql)) {

            select.setString(1, ref);

            try (ResultSet rs = select.executeQuery()) {

                if (rs.next()) {
                    Machine machine = new Machine(
                            rs.getString("RefEquipement"),
                            rs.getString("dEquipement"),
                            rs.getString("Type"),
                            rs.getFloat("Cout"),
                            rs.getFloat("X"),
                            rs.getFloat("Y"),
                            EtatMachine.valueOf(rs.getString("Etat")));

                    machine.setIdAtelier(rs.getInt("idAtelier"));

                    return machine;
                }
            }
        }

        return null;
    }
    private static boolean estArretee(EtatMachine etat) {
    return etat == EtatMachine.PANNE
            || etat == EtatMachine.MAINTENANCE;
    }

    private void enregistrerEtat(Connection con) throws SQLException {
        EvenementMachine evenement = new EvenementMachine(
                getRefMachine(),
                LocalDateTime.now(),
                estArretee(getEtat()) ? TypeEvenement.ARRET
                        : TypeEvenement.DEMARRAGE,
                null,
                getEtat().name()
        );

        evenement.saveInDB(con);
    }
}