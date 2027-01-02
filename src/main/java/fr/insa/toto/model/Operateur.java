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


public class Operateur {

    private String code;
    private String nom;
    private String prenom;
    private EtatOperateur etat;
    private final ArrayList<Machine> machinesCompetentes = new ArrayList<>();

   public Operateur(String code, String nom, String prenom, EtatOperateur etat) {
        this.code = code;
        this.nom = nom;
        this.prenom = prenom;
        this.etat = etat;
    }

    public void ajouterCompetence(Machine machine) {
        if (!estCompetentSur(machine)) {
            machinesCompetentes.add(machine);
        }
    }

    public boolean estCompetentSur(Machine machine) {
        for (Machine m : machinesCompetentes) {
            if (m.getRefMachine() != null && m.getRefMachine().equals(machine.getRefMachine())) {
                return true;
            }
        }
        return false;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public EtatOperateur getEtat() {
        return etat;
    }

    public void setEtat(EtatOperateur etat) {
        this.etat = etat;
    }

    public ArrayList<Machine> getMachinesCompetentes() {
        return machinesCompetentes;
    }

    public void saveInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO Operateur (Code, Nom, Prenom, Occupe, Etat) "
                + "VALUES (?, ?, ?, ?, ?)")) {

            pst.setString(1, getCode());
            pst.setString(2, getNom());
            pst.setString(3, getPrenom());
            pst.setBoolean(4, getEtat() == EtatOperateur.OCCUPE);
            pst.setString(5, getEtat().name());
            pst.executeUpdate();
        }

        saveCompetences(con);
    }

    private void supprimerLiensMachines(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Operateur_Machine WHERE CodeOperateur = ?")) {
            pst.setString(1, getCode());
            pst.executeUpdate();
        }
    }

    private void saveCompetences(Connection con) throws SQLException {
        supprimerLiensMachines(con);

        try (PreparedStatement pst = con.prepareStatement(
                "INSERT INTO Operateur_Machine (CodeOperateur, RefMachine) "
                + "VALUES (?, ?)")) {

            for (Machine m : getMachinesCompetentes()) {
                pst.setString(1, getCode());
                pst.setString(2, m.getRefMachine());
                pst.executeUpdate();
            }
        }
    }

    public void updateInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "UPDATE Operateur SET Nom = ?, Prenom = ?, Occupe = ?, Etat = ? "
                + "WHERE Code = ?")) {

            pst.setString(1, getNom());
            pst.setString(2, getPrenom());
            pst.setBoolean(3, getEtat() == EtatOperateur.OCCUPE);
            pst.setString(4, getEtat().name());
            pst.setString(5, getCode());
            pst.executeUpdate();
        }

        saveCompetences(con);
    }

    public void deleteInDB(Connection con) throws SQLException {
        supprimerLiensMachines(con);

        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Operateur WHERE Code = ?")) {
            pst.setString(1, getCode());
            pst.executeUpdate();
        }
    }

    public static Operateur findByRef(Connection con, String code)
            throws SQLException {

        Operateur o;

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT * FROM Operateur WHERE Code = ?")) {

            pst.setString(1, code);

            try (ResultSet rs = pst.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }

                String etat = rs.getString("Etat");

                o = new Operateur(
                        rs.getString("Code"),
                        rs.getString("Nom"),
                        rs.getString("Prenom"),
                        etat != null
                                ? EtatOperateur.valueOf(etat)
                                : (rs.getBoolean("Occupe")
                                        ? EtatOperateur.OCCUPE
                                        : EtatOperateur.DISPONIBLE));
            }
        }

        try (PreparedStatement pst = con.prepareStatement(
                "SELECT RefMachine FROM Operateur_Machine WHERE CodeOperateur = ?")) {
            pst.setString(1, code);

            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    o.ajouterCompetence(
                            Machine.findByRef(con, rs.getString("RefMachine")));
                }
            }
        }

        return o;
    }
}