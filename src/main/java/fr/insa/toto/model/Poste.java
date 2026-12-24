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


public class Poste extends Equipement {

    // refPoste et dPoste sont maintenant hérités de Equipement (refEquipement, dEquipement)
    private ArrayList<Machine> listeMachines;

    public Poste() {
        super();
        this.listeMachines = new ArrayList<>();
    }

    public Poste(String refPoste, String dPoste) {
        super(refPoste, dPoste);
        this.listeMachines = new ArrayList<>();
    }

    public Poste(String refPoste, String dPoste,
                 ArrayList<Machine> listeMachines) {
        super(refPoste, dPoste);
        this.listeMachines = (listeMachines != null) ? listeMachines : new ArrayList<>();
    }

    // Coût horaire d'un poste = somme des coûts horaires de ses machines
    // (hypothèse : toutes les machines du poste tournent pendant l'opération)
    @Override
    public float getCoutHoraire() {
        float total = 0;
        for (Machine m : listeMachines) {
            total += m.getCoutHoraire();
        }
        return total;
    }

    // Modifier la composition du poste
    public void ajouterMachine(Machine machine) {
        if (!listeMachines.contains(machine)) {
            listeMachines.add(machine);
        }
    }

    public void retirerMachine(Machine machine) {
        listeMachines.remove(machine);
    }

    public void affichePoste() {
        System.out.println("Poste " + getRefPoste() + " (" + getdPoste() + ")");
        for (Machine m : listeMachines) {
            System.out.println("   - " + m.getRefMachine() + " : " + m.getdMachine());
        }
    }

    public void modifierPoste() {
        // à faire
    }

    public void supprimerPoste() {
        // à faire
    }

    //getter et setter
    public String getRefPoste() {
        return getRefEquipement();
    }

    public void setRefPoste(String refPoste) {
        setRefEquipement(refPoste);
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

    public void setListeMachines(ArrayList<Machine> listeMachines) {
        this.listeMachines = listeMachines;
    }
    // ajout du poste dans la bdd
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

    // maj de la liste des machines du poste
    private void saveMachines(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Poste_Machine WHERE RefPoste = ?")) {
            pst.setString(1, getRefPoste());
            pst.executeUpdate();
        }

        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO Poste_Machine (RefPoste, RefMachine) VALUES (?, ?)")) {
            for (Machine m : getListeMachines()) {
                pst.setString(1, getRefPoste());
                pst.setString(2, m.getRefMachine());
                pst.executeUpdate();
            }
        }
    }

    // modif du poste
    @Override
    public void updateInDB(Connection con) throws SQLException {
        super.updateInDB(con);
        saveMachines(con);
    }

    // suppr du poste
    @Override
    public void deleteInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Poste_Machine WHERE RefPoste = ?")) {
            pst.setString(1, getRefPoste());
            pst.executeUpdate();
        }

        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Poste WHERE RefEquipement = ?")) {
            pst.setString(1, getRefPoste());
            pst.executeUpdate();
        }

        super.deleteInDB(con);
    }

    // récup du poste et de ses machines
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