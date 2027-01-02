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


public class Poste extends Equipement {

    private final ArrayList<Machine> listeMachines = new ArrayList<>();

    public Poste(String refPoste, String dPoste) {
        super(refPoste, dPoste);
    }

    // Compter toutes les machines du poste.
    @Override
    public float getCoutHoraire() {
        float total = 0;
        for (Machine m : listeMachines) {
            total += m.getCoutHoraire();
        }
        return total;
    }

    public void ajouterMachine(Machine machine) {
        if (!listeMachines.contains(machine)) {
            listeMachines.add(machine);
        }
    }

    public void retirerMachine(Machine machine) {
        listeMachines.remove(machine);
    }

    public String getRefPoste() {
        return getRefEquipement();
    }

    public String getdPoste() {
        return getdEquipement();
    }

    public void setdPoste(String dPoste) {
        setdEquipement(dPoste);
    }

    public ArrayList<Machine> getListeMachines() {
        return listeMachines;
    }

    @Override
    public void saveInDB(Connection con) throws SQLException {
        super.saveInDB(con);

        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO Poste (RefEquipement) VALUES (?)")) {
            pst.setString(1, getRefPoste());
            pst.executeUpdate();
        }

        saveMachines(con);
    }

    private void supprimerLiensMachines(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Poste_Machine WHERE RefPoste = ?")) {
            pst.setString(1, getRefPoste());
            pst.executeUpdate();
        }
    }

    private void saveMachines(Connection con) throws SQLException {
        supprimerLiensMachines(con);

        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO Poste_Machine (RefPoste, RefMachine) VALUES (?, ?)")) {
            for (Machine m : getListeMachines()) {
                pst.setString(1, getRefPoste());
                pst.setString(2, m.getRefMachine());
                pst.executeUpdate();
            }
        }
    }

    @Override
    public void updateInDB(Connection con) throws SQLException {
        super.updateInDB(con);
        saveMachines(con);
    }

    @Override
    public void deleteInDB(Connection con) throws SQLException {
        supprimerLiensMachines(con);

        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Poste WHERE RefEquipement = ?")) {
            pst.setString(1, getRefPoste());
            pst.executeUpdate();
        }

        super.deleteInDB(con);
    }

    public static Poste findByRef(Connection con, String ref)
            throws SQLException {

        Poste p;

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT p.*, e.dEquipement, e.idAtelier FROM Poste p "
                + "JOIN Equipement e ON p.RefEquipement = e.RefEquipement "
                + "WHERE p.RefEquipement = ?")) {

            pst.setString(1, ref);

            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                p = new Poste(ref, rs.getString("dEquipement"));
                p.setIdAtelier(rs.getInt("idAtelier"));
            }
        }

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT RefMachine FROM Poste_Machine WHERE RefPoste = ?")) {

            pst.setString(1, ref);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    p.ajouterMachine(
                            Machine.findByRef(con, rs.getString("RefMachine")));
                }
            }
        }

        return p;
    }
}