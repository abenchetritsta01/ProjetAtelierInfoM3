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
 * @author Utilisateur
 */
import java.util.ArrayList;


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
        return occupe;
    }

    public void setOccupe(boolean occupe) {
        this.occupe = occupe;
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
}
