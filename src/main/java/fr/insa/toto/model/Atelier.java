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
import fr.insa.toto.fiabilite.AnalyseFiabilite;
import fr.insa.toto.fiabilite.EvenementMachine;
import fr.insa.toto.fiabilite.ResultatFiabilite;
import fr.insa.toto.fiabilite.TypeEvenement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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

    // Identifiant de l'atelier dans la bdd
    private int idAtelier = 1;

    // Le contenu de l'atelier. Le nombre de machines (ou d'opérateurs) n'est écrit nulle part :
    // c'est simplement la taille de la liste, donc il évolue quand on ajoute ou supprime.
    private final ArrayList<Machine> machines = new ArrayList<>();
    private final ArrayList<Poste> postes = new ArrayList<>();
    private final ArrayList<Produit> produits = new ArrayList<>();
    private final ArrayList<Operation> operations = new ArrayList<>();
    private final ArrayList<Gamme> gammes = new ArrayList<>();
    private final ArrayList<Operateur> operateurs = new ArrayList<>();

    // Le journal des pannes : un événement à chaque arrêt ou redémarrage d'une machine
    private final ArrayList<EvenementMachine> evenements = new ArrayList<>();

    public Atelier(String nom, String adresse) {
        exigerTexte(nom, "Le nom de l'atelier");
        exigerTexte(adresse, "L'adresse de l'atelier");
        this.nom = nom.trim();
        this.adresse = adresse.trim();
    }

    // ===================== Paramètres généraux =====================

    public int getIdAtelier() {
        return idAtelier;
    }

    public void setIdAtelier(int idAtelier) {
        this.idAtelier = idAtelier;
    }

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

    public List<EvenementMachine> getEvenements() {
        return Collections.unmodifiableList(evenements);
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
        if (!memeRef(m.getType(), type)) {
            for (Poste poste : postes) {
                if (poste.getListeMachines().contains(m)) {
                    verifierRemplacementMachine(poste, m);
                }
            }
        }
        m.setdMachine(designation.trim());
        m.setType(type.trim());
        m.setCout(coutHoraire);
        m.setX(x);
        m.setY(y);
    }

    // Change l'état d'une machine, à l'instant présent
    public void changerEtatMachine(String ref, EtatMachine etat) {
        changerEtatMachine(ref, etat, null, null, LocalDateTime.now());
    }

    /**
     * Change l'état d'une machine à une date donnée. Si la machine s'arrête (panne ou maintenance)
     * ou redémarre, un événement est enregistré automatiquement dans le journal des pannes.
     * Le code de l'opérateur et la cause sont facultatifs (on peut passer null).
     */
    public void changerEtatMachine(String ref, EtatMachine etat, String codeOperateur,
                                   String cause, LocalDateTime quand) {
        Machine m = trouverMachine(ref);
        if (m == null) {
            throw new IllegalArgumentException("Machine introuvable : " + ref);
        }
        if (etat == null) {
            throw new IllegalArgumentException("L'état de la machine est obligatoire.");
        }
        if (quand == null) {
            throw new IllegalArgumentException("La date du changement d'état est obligatoire.");
        }
        boolean etaitArretee = estArretee(m.getEtat());
        boolean devientArretee = estArretee(etat);

        // Un événement n'existe que si la machine passe de « en marche » à « arrêtée » ou l'inverse
        // (disponible <-> occupée, ou panne <-> maintenance, ne changent rien pour la fiabilité)
        if (etaitArretee != devientArretee) {
            EvenementMachine dernier = dernierEvenement(m.getRefMachine());
            if (dernier != null && quand.isBefore(dernier.getDateHeure())) {
                DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                throw new IllegalArgumentException("La date " + quand.format(format)
                        + " est antérieure au dernier événement de la machine " + m.getRefMachine()
                        + " (" + dernier.getDateHeure().format(format) + ").");
            }
            TypeEvenement type = devientArretee ? TypeEvenement.ARRET : TypeEvenement.DEMARRAGE;
            String causeFinale;
            if (cause != null && !cause.trim().isEmpty()) {
                causeFinale = cause.trim();
            } else if (devientArretee) {
                causeFinale = etat.name().toLowerCase(); // « panne » ou « maintenance »
            } else {
                causeFinale = "x"; // comme dans le carnet de l'énoncé
            }
            String operateur = (codeOperateur == null || codeOperateur.trim().isEmpty())
                    ? null : codeOperateur.trim();
            evenements.add(new EvenementMachine(m.getRefMachine(), quand, type, operateur, causeFinale));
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
        // Son journal de pannes disparaît avec elle
        for (int i = evenements.size() - 1; i >= 0; i--) {
            if (memeRef(evenements.get(i).getRefMachine(), m.getRefMachine())) {
                evenements.remove(i);
            }
        }
        machines.remove(m);
    }

    // ===================== Postes =====================
    // Un poste est un groupe de machines. On le crée à partir des références des machines.

    // Renvoie le poste de cette référence, ou null s'il n'existe pas
    public Poste trouverPoste(String ref) {
        for (Poste p : postes) {
            if (memeRef(p.getRefPoste(), ref)) {
                return p;
            }
        }
        return null;
    }

    public Poste creerPoste(String ref, String designation, List<String> refsMachines) {
        exigerTexte(ref, "La référence du poste");
        exigerTexte(designation, "La désignation du poste");
        if (referenceEquipementExiste(ref)) {
            throw new IllegalArgumentException("La référence « " + ref.trim()
                    + " » existe déjà (une machine ou un poste l'utilise).");
        }
        if (refsMachines == null || refsMachines.isEmpty()) {
            throw new IllegalArgumentException("Un poste doit contenir au moins une machine.");
        }
        Poste poste = new Poste(ref.trim(), designation.trim());
        for (String refMachine : refsMachines) {
            Machine m = trouverMachine(refMachine);
            if (m == null) {
                throw new IllegalArgumentException("Machine introuvable : " + refMachine);
            }
            poste.ajouterMachine(m);
        }
        postes.add(poste);
        return poste;
    }

    public void modifierPoste(String ref, String designation) {
        Poste p = trouverPoste(ref);
        if (p == null) {
            throw new IllegalArgumentException("Poste introuvable : " + ref);
        }
        exigerTexte(designation, "La désignation du poste");
        p.setdPoste(designation.trim());
    }

    public void ajouterMachineAuPoste(String refPoste, String refMachine) {
        Poste p = trouverPoste(refPoste);
        if (p == null) {
            throw new IllegalArgumentException("Poste introuvable : " + refPoste);
        }
        Machine m = trouverMachine(refMachine);
        if (m == null) {
            throw new IllegalArgumentException("Machine introuvable : " + refMachine);
        }
        if (p.getListeMachines().contains(m)) {
            throw new IllegalArgumentException("La machine " + m.getRefMachine()
                    + " fait déjà partie du poste " + p.getRefPoste() + ".");
        }
        p.ajouterMachine(m);
    }

    public void retirerMachineDuPoste(String refPoste, String refMachine) {
        Poste p = trouverPoste(refPoste);
        if (p == null) {
            throw new IllegalArgumentException("Poste introuvable : " + refPoste);
        }
        Machine m = trouverMachine(refMachine);
        if (m == null || !p.getListeMachines().contains(m)) {
            throw new IllegalArgumentException("La machine " + refMachine
                    + " ne fait pas partie du poste " + p.getRefPoste() + ".");
        }
        if (p.getListeMachines().size() == 1) {
            throw new IllegalArgumentException("Un poste doit garder au moins une machine : "
                    + "supprime plutôt le poste " + p.getRefPoste() + ".");
        }
        verifierRemplacementMachine(p, m);
        p.retirerMachine(m);
    }

    // Avant un retrait ou un changement de type, vérifier que les opérations
    // du poste qui dépendent de l'ancien type restent réalisables.
    private void verifierRemplacementMachine(Poste poste, Machine machine) {
        for (Machine autre : poste.getListeMachines()) {
            if (autre != machine && memeRef(autre.getType(), machine.getType())) {
                return;
            }
        }
        for (Operation op : operations) {
            if (memeRef(op.getRefEquipement(), poste.getRefPoste())
                    && memeRef(op.getType(), machine.getType())) {
                throw new IllegalArgumentException("La machine " + machine.getRefMachine()
                        + " est la seule du poste " + poste.getRefPoste()
                        + " capable de réaliser l'opération " + op.getRefOperation()
                        + " (type « " + op.getType() + " »).");
            }
        }
    }

    public void supprimerPoste(String ref) {
        Poste p = trouverPoste(ref);
        if (p == null) {
            throw new IllegalArgumentException("Poste introuvable : " + ref);
        }
        for (Operation op : operations) {
            if (memeRef(op.getRefEquipement(), p.getRefPoste())) {
                throw new IllegalArgumentException("Impossible de supprimer le poste "
                        + p.getRefPoste() + " : l'opération " + op.getRefOperation() + " l'utilise.");
            }
        }
        postes.remove(p);
    }

    // ===================== Produits =====================

    // Renvoie le produit de ce code, ou null s'il n'existe pas
    public Produit trouverProduit(String code) {
        for (Produit p : produits) {
            if (memeRef(p.getCodeProduit(), code)) {
                return p;
            }
        }
        return null;
    }

    public void ajouterProduit(Produit produit) {
        if (produit == null) {
            throw new IllegalArgumentException("Il n'y a pas de produit à ajouter.");
        }
        exigerTexte(produit.getCodeProduit(), "Le code du produit");
        exigerTexte(produit.getDproduit(), "La désignation du produit");
        if (trouverProduit(produit.getCodeProduit()) != null) {
            throw new IllegalArgumentException("Le code produit « " + produit.getCodeProduit().trim()
                    + " » existe déjà.");
        }
        produit.setCodeProduit(produit.getCodeProduit().trim());
        produits.add(produit);
    }

    // Le code ne change pas : c'est lui qui identifie le produit
    public void modifierProduit(String code, String designation) {
        Produit p = trouverProduit(code);
        if (p == null) {
            throw new IllegalArgumentException("Produit introuvable : " + code);
        }
        exigerTexte(designation, "La désignation du produit");
        p.setDproduit(designation.trim());
    }

    public void supprimerProduit(String code) {
        Produit p = trouverProduit(code);
        if (p == null) {
            throw new IllegalArgumentException("Produit introuvable : " + code);
        }
        for (Gamme g : gammes) {
            if (g.getProduit() != null && memeRef(g.getProduit().getCodeProduit(), p.getCodeProduit())) {
                throw new IllegalArgumentException("Impossible de supprimer le produit "
                        + p.getCodeProduit() + " : la gamme " + g.getRefGamme() + " le fabrique.");
            }
        }
        produits.remove(p);
    }

    // ===================== Opérateurs =====================

    // Renvoie l'opérateur de ce code, ou null s'il n'existe pas
    public Operateur trouverOperateur(String code) {
        for (Operateur o : operateurs) {
            if (memeRef(o.getCode(), code)) {
                return o;
            }
        }
        return null;
    }

    public void ajouterOperateur(Operateur operateur) {
        if (operateur == null) {
            throw new IllegalArgumentException("Il n'y a pas d'opérateur à ajouter.");
        }
        exigerTexte(operateur.getCode(), "Le code de l'opérateur");
        exigerTexte(operateur.getNom(), "Le nom de l'opérateur");
        exigerTexte(operateur.getPrenom(), "Le prénom de l'opérateur");
        if (operateur.getEtat() == null) {
            throw new IllegalArgumentException("L'état de l'opérateur est obligatoire.");
        }
        if (trouverOperateur(operateur.getCode()) != null) {
            throw new IllegalArgumentException("Le code opérateur « " + operateur.getCode().trim()
                    + " » existe déjà.");
        }
        // Les machines qu'il sait utiliser doivent exister dans l'atelier
        for (Machine m : operateur.getMachinesCompetentes()) {
            if (trouverMachine(m.getRefMachine()) == null) {
                throw new IllegalArgumentException("Machine introuvable : " + m.getRefMachine());
            }
        }
        operateur.setCode(operateur.getCode().trim());
        operateurs.add(operateur);
    }

    // Le code ne change pas : c'est lui qui identifie l'opérateur
    public void modifierOperateur(String code, String nom, String prenom) {
        Operateur o = trouverOperateur(code);
        if (o == null) {
            throw new IllegalArgumentException("Opérateur introuvable : " + code);
        }
        exigerTexte(nom, "Le nom de l'opérateur");
        exigerTexte(prenom, "Le prénom de l'opérateur");
        o.setNom(nom.trim());
        o.setPrenom(prenom.trim());
    }

    public void changerEtatOperateur(String code, EtatOperateur etat) {
        Operateur o = trouverOperateur(code);
        if (o == null) {
            throw new IllegalArgumentException("Opérateur introuvable : " + code);
        }
        if (etat == null) {
            throw new IllegalArgumentException("L'état de l'opérateur est obligatoire.");
        }
        o.setEtat(etat);
    }

    public void ajouterCompetence(String codeOperateur, String refMachine) {
        Operateur o = trouverOperateur(codeOperateur);
        if (o == null) {
            throw new IllegalArgumentException("Opérateur introuvable : " + codeOperateur);
        }
        Machine m = trouverMachine(refMachine);
        if (m == null) {
            throw new IllegalArgumentException("Machine introuvable : " + refMachine);
        }
        if (o.estCompetentSur(m)) {
            throw new IllegalArgumentException(o.getCode() + " sait déjà utiliser la machine "
                    + m.getRefMachine() + ".");
        }
        o.ajouterCompetence(m);
    }

    public void retirerCompetence(String codeOperateur, String refMachine) {
        Operateur o = trouverOperateur(codeOperateur);
        if (o == null) {
            throw new IllegalArgumentException("Opérateur introuvable : " + codeOperateur);
        }
        ArrayList<Machine> competences = o.getMachinesCompetentes();
        for (int i = competences.size() - 1; i >= 0; i--) {
            if (memeRef(competences.get(i).getRefMachine(), refMachine)) {
                competences.remove(i);
                return;
            }
        }
        throw new IllegalArgumentException(o.getCode() + " ne sait pas utiliser la machine " + refMachine + ".");
    }

    public void supprimerOperateur(String code) {
        Operateur o = trouverOperateur(code);
        if (o == null) {
            throw new IllegalArgumentException("Opérateur introuvable : " + code);
        }
        operateurs.remove(o);
    }

    // ===================== Opérations =====================
    // Une opération est réalisée par une machine ou un poste (l'« équipement »).

    // Renvoie l'opération de cette référence, ou null si elle n'existe pas
    public Operation trouverOperation(String ref) {
        for (Operation op : operations) {
            if (memeRef(op.getRefOperation(), ref)) {
                return op;
            }
        }
        return null;
    }

    public Operation creerOperation(String ref, String designation, String type,
                                    String refEquipement, float duree) {
        exigerTexte(ref, "La référence de l'opération");
        if (trouverOperation(ref) != null) {
            throw new IllegalArgumentException("La référence d'opération « " + ref.trim()
                    + " » existe déjà.");
        }
        Equipement equipement = verifierChampsOperation(designation, type, refEquipement, duree);
        Operation op = new Operation(ref.trim(), designation.trim(), type.trim(), equipement, duree);
        operations.add(op);
        return op;
    }

    // La référence ne change pas : c'est elle qui identifie l'opération
    public void modifierOperation(String ref, String designation, String type,
                                  String refEquipement, float duree) {
        Operation op = trouverOperation(ref);
        if (op == null) {
            throw new IllegalArgumentException("Opération introuvable : " + ref);
        }
        Equipement equipement = verifierChampsOperation(designation, type, refEquipement, duree);
        op.setdOperation(designation.trim());
        op.setType(type.trim());
        op.setEquipement(equipement);
        op.setDureeOperation(duree);
        // Si l'équipement a changé, la liste des équipements des gammes concernées doit suivre
        for (Gamme g : gammes) {
            recalculerEquipements(g);
        }
    }

    public void supprimerOperation(String ref) {
        Operation op = trouverOperation(ref);
        if (op == null) {
            throw new IllegalArgumentException("Opération introuvable : " + ref);
        }
        for (Gamme g : gammes) {
            for (Operation o : g.getListeOperations()) {
                if (memeRef(o.getRefOperation(), op.getRefOperation())) {
                    throw new IllegalArgumentException("Impossible de supprimer l'opération "
                            + op.getRefOperation() + " : la gamme " + g.getRefGamme() + " l'utilise.");
                }
            }
        }
        operations.remove(op);
    }

    // ===================== Gammes =====================
    // Une gamme fabrique un produit grâce à une suite ordonnée d'opérations.

    // Renvoie la gamme de cette référence, ou null si elle n'existe pas
    public Gamme trouverGamme(String ref) {
        for (Gamme g : gammes) {
            if (memeRef(g.getRefGamme(), ref)) {
                return g;
            }
        }
        return null;
    }

    // Les opérations sont données dans l'ordre où elles s'enchaînent
    public Gamme creerGamme(String ref, String codeProduit, List<String> refsOperations) {
        exigerTexte(ref, "La référence de la gamme");
        if (trouverGamme(ref) != null) {
            throw new IllegalArgumentException("La référence de gamme « " + ref.trim()
                    + " » existe déjà.");
        }
        Produit produit = trouverProduit(codeProduit);
        if (produit == null) {
            throw new IllegalArgumentException("Produit introuvable : " + codeProduit);
        }
        if (refsOperations == null || refsOperations.isEmpty()) {
            throw new IllegalArgumentException("Une gamme doit contenir au moins une opération.");
        }
        Gamme gamme = new Gamme(ref.trim());
        gamme.setProduit(produit);
        for (String refOperation : refsOperations) {
            Operation op = trouverOperation(refOperation);
            if (op == null) {
                throw new IllegalArgumentException("Opération introuvable : " + refOperation);
            }
            if (gamme.getListeOperations().contains(op)) {
                throw new IllegalArgumentException("L'opération " + op.getRefOperation()
                        + " apparaît deux fois dans la gamme.");
            }
            gamme.ajouterOperation(op);
        }
        gammes.add(gamme);
        return gamme;
    }

    // Change le produit fabriqué par la gamme
    public void modifierGamme(String ref, String codeProduit) {
        Gamme g = trouverGamme(ref);
        if (g == null) {
            throw new IllegalArgumentException("Gamme introuvable : " + ref);
        }
        Produit produit = trouverProduit(codeProduit);
        if (produit == null) {
            throw new IllegalArgumentException("Produit introuvable : " + codeProduit);
        }
        g.setProduit(produit);
    }

    // L'opération est ajoutée à la fin de la gamme
    public void ajouterOperationALaGamme(String refGamme, String refOperation) {
        Gamme g = trouverGamme(refGamme);
        if (g == null) {
            throw new IllegalArgumentException("Gamme introuvable : " + refGamme);
        }
        Operation op = trouverOperation(refOperation);
        if (op == null) {
            throw new IllegalArgumentException("Opération introuvable : " + refOperation);
        }
        if (g.getListeOperations().contains(op)) {
            throw new IllegalArgumentException("L'opération " + op.getRefOperation()
                    + " fait déjà partie de la gamme " + g.getRefGamme() + ".");
        }
        g.ajouterOperation(op);
    }

    public void retirerOperationDeLaGamme(String refGamme, String refOperation) {
        Gamme g = trouverGamme(refGamme);
        if (g == null) {
            throw new IllegalArgumentException("Gamme introuvable : " + refGamme);
        }
        Operation op = trouverOperation(refOperation);
        if (op == null || !g.getListeOperations().contains(op)) {
            throw new IllegalArgumentException("L'opération " + refOperation
                    + " ne fait pas partie de la gamme " + g.getRefGamme() + ".");
        }
        if (g.getListeOperations().size() == 1) {
            throw new IllegalArgumentException("Une gamme doit garder au moins une opération : "
                    + "supprime plutôt la gamme " + g.getRefGamme() + ".");
        }
        g.getListeOperations().remove(op);
        recalculerEquipements(g);
    }

    public void supprimerGamme(String ref) {
        Gamme g = trouverGamme(ref);
        if (g == null) {
            throw new IllegalArgumentException("Gamme introuvable : " + ref);
        }
        gammes.remove(g);
    }

    // ===================== Fiabilité des machines =====================
    // Le calcul est dans AnalyseFiabilite : ici on lui donne les machines de l'atelier et le journal.

    public List<ResultatFiabilite> calculerFiabilite(LocalDate debut, LocalDate fin) {
        return AnalyseFiabilite.calculer(refsMachines(), evenements, debut, fin);
    }

    public List<ResultatFiabilite> calculerFiabiliteMois(int annee, int mois) {
        return AnalyseFiabilite.calculerMois(refsMachines(), evenements, annee, mois);
    }

    public List<ResultatFiabilite> calculerFiabiliteAnnee(int annee) {
        return AnalyseFiabilite.calculerAnnee(refsMachines(), evenements, annee);
    }

    // ===================== Base de données (MySQL) =====================

    // Ajout de l'atelier dans la bdd
    public void saveInDB(Connection con) throws SQLException {
        try (PreparedStatement insert = con.prepareStatement(
                "INSERT INTO Atelier (idAtelier, Nom, Adresse) VALUES (?, ?, ?)")) {
            insert.setInt(1, this.getIdAtelier());
            insert.setString(2, this.getNom());
            insert.setString(3, this.getAdresse());
            insert.executeUpdate();
        }
    }

    // Modif des infos de l'atelier
    public void updateInDB(Connection con) throws SQLException {
        try (PreparedStatement update = con.prepareStatement(
                "UPDATE Atelier SET Nom = ?, Adresse = ? WHERE idAtelier = ?")) {
            update.setString(1, this.getNom());
            update.setString(2, this.getAdresse());
            update.setInt(3, this.getIdAtelier());
            update.executeUpdate();
        }
    }

    // Suppr de l'atelier dans la bdd
    public void deleteInDB(Connection con) throws SQLException {
        try (PreparedStatement delete = con.prepareStatement(
                "DELETE FROM Atelier WHERE idAtelier = ?")) {
            delete.setInt(1, this.getIdAtelier());
            delete.executeUpdate();
        }
    }

    // Récup d'un atelier à partir de son id
    public static Atelier findById(Connection con, int id) throws SQLException {
        try (PreparedStatement select = con.prepareStatement(
                "SELECT * FROM Atelier WHERE idAtelier = ?")) {
            select.setInt(1, id);
            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    Atelier atelier = new Atelier(
                            rs.getString("Nom"),
                            rs.getString("Adresse"));
                    atelier.setIdAtelier(rs.getInt("idAtelier"));
                    return atelier;
                }
            }
        }
        return null;
    }

    // ===================== Outils internes =====================

    // Renvoie l'équipement (machine ou poste) de cette référence, ou null s'il n'existe pas
    public Equipement trouverEquipement(String ref) {
        Machine m = trouverMachine(ref);
        if (m != null) {
            return m;
        }
        return trouverPoste(ref);
    }

    // Vérifie les champs d'une opération et renvoie l'équipement qui la réalise
    private Equipement verifierChampsOperation(String designation, String type,
                                               String refEquipement, float duree) {
        exigerTexte(designation, "La désignation de l'opération");
        exigerTexte(type, "Le type de l'opération");
        if (duree <= 0) {
            throw new IllegalArgumentException("La durée de l'opération doit être supérieure à 0.");
        }
        Equipement equipement = trouverEquipement(refEquipement);
        if (equipement == null) {
            throw new IllegalArgumentException("Équipement introuvable : " + refEquipement);
        }
        // Une machine ne réalise qu'un seul type d'opération : le type doit correspondre
        if (equipement instanceof Machine) {
            Machine m = (Machine) equipement;
            if (!memeRef(m.getType(), type)) {
                throw new IllegalArgumentException("La machine " + m.getRefMachine() + " est de type « "
                        + m.getType() + " » : elle ne peut pas réaliser une opération de type « "
                        + type.trim() + " ».");
            }
        } else if (equipement instanceof Poste) {
            Poste p = (Poste) equipement;
            boolean trouve = false;
            for (Machine m : p.getListeMachines()) {
                if (memeRef(m.getType(), type)) {
                    trouve = true;
                }
            }
            if (!trouve) {
                throw new IllegalArgumentException("Le poste " + p.getRefPoste()
                        + " ne contient aucune machine de type « " + type.trim() + " ».");
            }
        }
        return equipement;
    }

    // Remet la liste des équipements d'une gamme d'accord avec ses opérations
    private void recalculerEquipements(Gamme g) {
        ArrayList<Equipement> equipements = g.getListeEquipements();
        equipements.clear();
        for (Operation op : g.getListeOperations()) {
            Equipement e = op.getEquipement();
            if (e != null && !equipements.contains(e)) {
                equipements.add(e);
            }
        }
    }

    // Une machine est « arrêtée » en panne ou en maintenance ; disponible ou occupée, elle est en marche
    private static boolean estArretee(EtatMachine etat) {
        return etat == EtatMachine.PANNE || etat == EtatMachine.MAINTENANCE;
    }

    // Le plus récent événement de cette machine, ou null s'il n'y en a pas
    private EvenementMachine dernierEvenement(String refMachine) {
        EvenementMachine dernier = null;
        for (EvenementMachine e : evenements) {
            if (memeRef(e.getRefMachine(), refMachine)
                    && (dernier == null || e.getDateHeure().isAfter(dernier.getDateHeure()))) {
                dernier = e;
            }
        }
        return dernier;
    }

    private List<String> refsMachines() {
        List<String> refs = new ArrayList<>();
        for (Machine m : machines) {
            refs.add(m.getRefMachine());
        }
        return refs;
    }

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