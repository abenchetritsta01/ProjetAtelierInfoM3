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
import java.util.Collections;
import java.util.List;

/**
 * L'atelier : ses paramètres généraux (nom, adresse) et tout ce qu'il contient.
 * C'est dans cette classe que se font les ajouts, modifications et suppressions,
 * avec les vérifications (une erreur = une IllegalArgumentException au message clair).
 */
public class Atelier {

    // Paramètres généraux
    private String nom;
    private String adresse;

    // Le contenu de l'atelier. Le nombre de machines (ou d'opérateurs) n'est écrit nulle part :
    // c'est simplement la taille de la liste, donc il évolue quand on ajoute ou supprime.
    private final ArrayList<Machine> machines = new ArrayList<>();
    private final ArrayList<Poste> postes = new ArrayList<>();
    private final ArrayList<Produit> produits = new ArrayList<>();
    private final ArrayList<Operation> operations = new ArrayList<>();
    private final ArrayList<Gamme> gammes = new ArrayList<>();
    private final ArrayList<Operateur> operateurs = new ArrayList<>();

    public Atelier(String nom, String adresse) {
        exigerTexte(nom, "Le nom de l'atelier");
        exigerTexte(adresse, "L'adresse de l'atelier");
        this.nom = nom.trim();
        this.adresse = adresse.trim();
    }

    // ===================== Paramètres généraux =====================

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        exigerTexte(nom, "Le nom de l'atelier");
        this.nom = nom.trim();
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        exigerTexte(adresse, "L'adresse de l'atelier");
        this.adresse = adresse.trim();
    }

    public int getNombreMachines() {
        return machines.size();
    }

    public int getNombreOperateurs() {
        return operateurs.size();
    }

    // ===================== Lecture des listes =====================
    // Les listes renvoyées sont en lecture seule : pour ajouter ou supprimer, on passe
    // obligatoirement par les méthodes de cette classe, qui font les vérifications.

    public List<Machine> getMachines() {
        return Collections.unmodifiableList(machines);
    }

    public List<Poste> getPostes() {
        return Collections.unmodifiableList(postes);
    }

    public List<Produit> getProduits() {
        return Collections.unmodifiableList(produits);
    }

    public List<Operation> getOperations() {
        return Collections.unmodifiableList(operations);
    }

    public List<Gamme> getGammes() {
        return Collections.unmodifiableList(gammes);
    }

    public List<Operateur> getOperateurs() {
        return Collections.unmodifiableList(operateurs);
    }

    // ===================== Machines =====================

    // Renvoie la machine de cette référence, ou null si elle n'existe pas
    public Machine trouverMachine(String ref) {
        for (Machine m : machines) {
            if (memeRef(m.getRefMachine(), ref)) {
                return m;
            }
        }
        return null;
    }

    public void ajouterMachine(Machine machine) {
        if (machine == null) {
            throw new IllegalArgumentException("Il n'y a pas de machine à ajouter.");
        }
        verifierChampsMachine(machine.getRefMachine(), machine.getdMachine(),
                machine.getType(), machine.getCout());
        if (machine.getEtat() == null) {
            throw new IllegalArgumentException("L'état de la machine est obligatoire.");
        }
        if (referenceEquipementExiste(machine.getRefMachine())) {
            throw new IllegalArgumentException("La référence « " + machine.getRefMachine().trim()
                    + " » existe déjà (une machine ou un poste l'utilise).");
        }
        machine.setRefMachine(machine.getRefMachine().trim());
        machines.add(machine);
    }

    // La référence ne change pas : c'est elle qui identifie la machine
    public void modifierMachine(String ref, String designation, String type,
                                float coutHoraire, float x, float y) {
        Machine m = trouverMachine(ref);
        if (m == null) {
            throw new IllegalArgumentException("Machine introuvable : " + ref);
        }
        verifierChampsMachine(ref, designation, type, coutHoraire);

        // On ne change pas le type d'une machine si une opération qui l'utilise a un autre type
        for (Operation op : operations) {
            if (memeRef(op.getRefEquipement(), ref) && !type.trim().equalsIgnoreCase(op.getType())) {
                throw new IllegalArgumentException("Impossible de passer la machine " + m.getRefMachine()
                        + " au type « " + type.trim() + " » : l'opération " + op.getRefOperation()
                        + " l'utilise avec le type « " + op.getType() + " ».");
            }
        }
        m.setdMachine(designation.trim());
        m.setType(type.trim());
        m.setCout(coutHoraire);
        m.setX(x);
        m.setY(y);
    }

    public void changerEtatMachine(String ref, EtatMachine etat) {
        Machine m = trouverMachine(ref);
        if (m == null) {
            throw new IllegalArgumentException("Machine introuvable : " + ref);
        }
        if (etat == null) {
            throw new IllegalArgumentException("L'état de la machine est obligatoire.");
        }
        m.setEtat(etat);
    }

    public void supprimerMachine(String ref) {
        Machine m = trouverMachine(ref);
        if (m == null) {
            throw new IllegalArgumentException("Machine introuvable : " + ref);
        }
        // On refuse si la machine est encore utilisée quelque part
        for (Poste p : postes) {
            for (Machine pm : p.getListeMachines()) {
                if (memeRef(pm.getRefMachine(), m.getRefMachine())) {
                    throw new IllegalArgumentException("Impossible de supprimer la machine "
                            + m.getRefMachine() + " : elle fait partie du poste " + p.getRefPoste() + ".");
                }
            }
        }
        for (Operation op : operations) {
            if (memeRef(op.getRefEquipement(), m.getRefMachine())) {
                throw new IllegalArgumentException("Impossible de supprimer la machine "
                        + m.getRefMachine() + " : l'opération " + op.getRefOperation() + " l'utilise.");
            }
        }
        // Les opérateurs ne la savent plus utiliser (on la retire de leurs compétences)
        for (Operateur o : operateurs) {
            ArrayList<Machine> competences = o.getMachinesCompetentes();
            for (int i = competences.size() - 1; i >= 0; i--) {
                if (memeRef(competences.get(i).getRefMachine(), m.getRefMachine())) {
                    competences.remove(i);
                }
            }
        }
        machines.remove(m);
    }

    // ===================== Outils internes =====================

    // Une référence d'équipement est unique, qu'on soit une machine ou un poste
    private boolean referenceEquipementExiste(String ref) {
        for (Machine m : machines) {
            if (memeRef(m.getRefMachine(), ref)) {
                return true;
            }
        }
        for (Poste p : postes) {
            if (memeRef(p.getRefPoste(), ref)) {
                return true;
            }
        }
        return false;
    }

    private void verifierChampsMachine(String ref, String designation, String type, float coutHoraire) {
        exigerTexte(ref, "La référence de la machine");
        exigerTexte(designation, "La désignation de la machine");
        exigerTexte(type, "Le type de la machine");
        if (coutHoraire < 0) {
            throw new IllegalArgumentException("Le coût horaire ne peut pas être négatif.");
        }
    }

    // Deux références sont identiques si elles sont écrites pareil (majuscules et espaces ignorés)
    private static boolean memeRef(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static void exigerTexte(String valeur, String nomDuChamp) {
        if (valeur == null || valeur.trim().isEmpty()) {
            throw new IllegalArgumentException(nomDuChamp + " ne peut pas être vide.");
        }
    }
}

