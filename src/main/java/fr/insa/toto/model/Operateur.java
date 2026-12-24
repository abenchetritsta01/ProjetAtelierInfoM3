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


public class Operateur {

    private String code;
    private String nom;
    private String prenom;
    private String competences;     // ANCIEN champ (texte) : à supprimer quand les tables seront validées
    private boolean occupe;         // ANCIEN champ : remplacé par etat
    private EtatOperateur etat = EtatOperateur.DISPONIBLE;                  // disponible / occupé / absent
    private ArrayList<Machine> machinesCompetentes = new ArrayList<>();     // machines que l'opérateur sait utiliser

    public Operateur() {
    }

    // Ancien constructeur : conservé pour ne rien casser
    public Operateur(String code, String nom, String prenom,
                     String competences, boolean occupe) {
        this.code = code;
        this.nom = nom;
        this.prenom = prenom;
        this.competences = competences;
        this.occupe = occupe;
        this.etat = occupe ? EtatOperateur.OCCUPE : EtatOperateur.DISPONIBLE;
    }

    // Nouveau constructeur
    public Operateur(String code, String nom, String prenom, EtatOperateur etat) {
        this.code = code;
        this.nom = nom;
        this.prenom = prenom;
        this.etat = etat;
    }

    // Ajoute une machine à la liste des compétences (sans doublon)
    public void ajouterCompetence(Machine machine) {
        if (!estCompetentSur(machine)) {
            machinesCompetentes.add(machine);
        }
    }

    // Vrai si l'opérateur sait utiliser cette machine (on compare les références)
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

    public String getCompetences() {
        return competences;
    }

    public void setCompetences(String competences) {
        this.competences = competences;
    }

    public boolean isOccupe() {
        return etat == EtatOperateur.OCCUPE;
    }

   
        public void setOccupe(boolean occupe) {
    this.occupe = occupe;
    this.etat = occupe ? EtatOperateur.OCCUPE : EtatOperateur.DISPONIBLE;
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

    public void setMachinesCompetentes(ArrayList<Machine> machinesCompetentes) {
        this.machinesCompetentes = machinesCompetentes;
    }
    // ajout de l'opérateur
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

    // maj des compétences
    private void saveCompetences(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Operateur_Machine WHERE CodeOperateur = ?")) {
            pst.setString(1, getCode());
            pst.executeUpdate();
        }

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

    // modif de l'opérateur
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

    // suppr de l'opérateur
    public void deleteInDB(Connection con) throws SQLException {
        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Operateur_Machine WHERE CodeOperateur = ?")) {
            pst.setString(1, getCode());
            pst.executeUpdate();
        }

        try (PreparedStatement pst = con.prepareStatement(
                "DELETE FROM Operateur WHERE Code = ?")) {
            pst.setString(1, getCode());
            pst.executeUpdate();
        }
    }

    // récup de l'opérateur et de ses compétences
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
