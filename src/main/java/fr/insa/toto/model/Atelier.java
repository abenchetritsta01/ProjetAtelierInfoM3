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

/** @author Anne-Rose */
public class Atelier {

    private String nom;
    private String adresse;

    private int idAtelier = 1;

    private final ArrayList<Machine> machines = new ArrayList<>();
    private final ArrayList<Poste> postes = new ArrayList<>();
    private final ArrayList<Produit> produits = new ArrayList<>();
    private final ArrayList<Operation> operations = new ArrayList<>();
    private final ArrayList<Gamme> gammes = new ArrayList<>();
    private final ArrayList<Operateur> operateurs = new ArrayList<>();

    private final ArrayList<EvenementMachine> evenements = new ArrayList<>();

    public Atelier(String nom, String adresse) {
        exigerTexte(nom, "Le nom de l'atelier");
        exigerTexte(adresse, "L'adresse de l'atelier");
        this.nom = nom.trim();
        this.adresse = adresse.trim();
    }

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

    // Consulter les listes sans les modifier.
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

    public Machine trouverMachine(String ref) {
        return machines.stream().filter(m -> memeRef(m.getRefMachine(), ref)).findFirst().orElse(null);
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

    public void modifierMachine(String ref, String designation, String type,
                                float coutHoraire, float x, float y) {
        Machine m = exigerPresent(trouverMachine(ref), "Machine", ref);
        verifierChampsMachine(ref, designation, type, coutHoraire);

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

    public void changerEtatMachine(String ref, EtatMachine etat) {
        changerEtatMachine(ref, etat, null, null, LocalDateTime.now());
    }

    public void changerEtatMachine(String ref, EtatMachine etat, String codeOperateur,
                                   String cause, LocalDateTime quand) {
        Machine m = exigerPresent(trouverMachine(ref), "Machine", ref);
        if (etat == null) {
            throw new IllegalArgumentException("L'état de la machine est obligatoire.");
        }
        if (quand == null) {
            throw new IllegalArgumentException("La date du changement d'état est obligatoire.");
        }
        boolean etaitArretee = estArretee(m.getEtat());
        boolean devientArretee = estArretee(etat);

        // Ignorer les changements sans arrêt ni redémarrage.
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
                causeFinale = etat.name().toLowerCase();
            } else {
                causeFinale = "x";
            }
            String operateur = (codeOperateur == null || codeOperateur.trim().isEmpty())
                    ? null : codeOperateur.trim();
            evenements.add(new EvenementMachine(m.getRefMachine(), quand, type, operateur, causeFinale));
        }
        m.setEtat(etat);
    }

    public void supprimerMachine(String ref) {
        Machine m = exigerPresent(trouverMachine(ref), "Machine", ref);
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
        for (Operateur o : operateurs) {
            o.getMachinesCompetentes().removeIf(machine -> memeRef(machine.getRefMachine(), m.getRefMachine()));
        }
        evenements.removeIf(e -> memeRef(e.getRefMachine(), m.getRefMachine()));
        machines.remove(m);
    }

    public Poste trouverPoste(String ref) {
        return postes.stream().filter(p -> memeRef(p.getRefPoste(), ref)).findFirst().orElse(null);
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
            Machine m = exigerPresent(trouverMachine(refMachine), "Machine", refMachine);
            poste.ajouterMachine(m);
        }
        postes.add(poste);
        return poste;
    }

    public void modifierPoste(String ref, String designation) {
        Poste p = exigerPresent(trouverPoste(ref), "Poste", ref);
        exigerTexte(designation, "La désignation du poste");
        p.setdPoste(designation.trim());
    }

    public void ajouterMachineAuPoste(String refPoste, String refMachine) {
        Poste p = exigerPresent(trouverPoste(refPoste), "Poste", refPoste);
        Machine m = exigerPresent(trouverMachine(refMachine), "Machine", refMachine);
        if (p.getListeMachines().contains(m)) {
            throw new IllegalArgumentException("La machine " + m.getRefMachine()
                    + " fait déjà partie du poste " + p.getRefPoste() + ".");
        }
        p.ajouterMachine(m);
    }

    public void retirerMachineDuPoste(String refPoste, String refMachine) {
        Poste p = exigerPresent(trouverPoste(refPoste), "Poste", refPoste);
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

    // Garder au moins une machine adaptée à chaque opération.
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
        Poste p = exigerPresent(trouverPoste(ref), "Poste", ref);
        for (Operation op : operations) {
            if (memeRef(op.getRefEquipement(), p.getRefPoste())) {
                throw new IllegalArgumentException("Impossible de supprimer le poste "
                        + p.getRefPoste() + " : l'opération " + op.getRefOperation() + " l'utilise.");
            }
        }
        postes.remove(p);
    }

    public Produit trouverProduit(String code) {
        return produits.stream().filter(p -> memeRef(p.getCodeProduit(), code)).findFirst().orElse(null);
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

    public void modifierProduit(String code, String designation) {
        Produit p = exigerPresent(trouverProduit(code), "Produit", code);
        exigerTexte(designation, "La désignation du produit");
        p.setDproduit(designation.trim());
    }

    public void supprimerProduit(String code) {
        Produit p = exigerPresent(trouverProduit(code), "Produit", code);
        for (Gamme g : gammes) {
            if (g.getProduit() != null && memeRef(g.getProduit().getCodeProduit(), p.getCodeProduit())) {
                throw new IllegalArgumentException("Impossible de supprimer le produit "
                        + p.getCodeProduit() + " : la gamme " + g.getRefGamme() + " le fabrique.");
            }
        }
        produits.remove(p);
    }

    public Operateur trouverOperateur(String code) {
        return operateurs.stream().filter(o -> memeRef(o.getCode(), code)).findFirst().orElse(null);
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
        for (Machine m : operateur.getMachinesCompetentes()) {
            exigerPresent(trouverMachine(m.getRefMachine()), "Machine", m.getRefMachine());
        }
        operateur.setCode(operateur.getCode().trim());
        operateurs.add(operateur);
    }

    public void modifierOperateur(String code, String nom, String prenom) {
        Operateur o = exigerPresent(trouverOperateur(code), "Opérateur", code);
        exigerTexte(nom, "Le nom de l'opérateur");
        exigerTexte(prenom, "Le prénom de l'opérateur");
        o.setNom(nom.trim());
        o.setPrenom(prenom.trim());
    }

    public void changerEtatOperateur(String code, EtatOperateur etat) {
        Operateur o = exigerPresent(trouverOperateur(code), "Opérateur", code);
        if (etat == null) {
            throw new IllegalArgumentException("L'état de l'opérateur est obligatoire.");
        }
        o.setEtat(etat);
    }

    public void ajouterCompetence(String codeOperateur, String refMachine) {
        Operateur o = exigerPresent(trouverOperateur(codeOperateur), "Opérateur", codeOperateur);
        Machine m = exigerPresent(trouverMachine(refMachine), "Machine", refMachine);
        if (o.estCompetentSur(m)) {
            throw new IllegalArgumentException(o.getCode() + " sait déjà utiliser la machine "
                    + m.getRefMachine() + ".");
        }
        o.ajouterCompetence(m);
    }

    public void retirerCompetence(String codeOperateur, String refMachine) {
        Operateur o = exigerPresent(trouverOperateur(codeOperateur), "Opérateur", codeOperateur);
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
        Operateur o = exigerPresent(trouverOperateur(code), "Opérateur", code);
        operateurs.remove(o);
    }

    public Operation trouverOperation(String ref) {
        return operations.stream().filter(op -> memeRef(op.getRefOperation(), ref)).findFirst().orElse(null);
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

    public void modifierOperation(String ref, String designation, String type,
                                  String refEquipement, float duree) {
        Operation op = exigerPresent(trouverOperation(ref), "Opération", ref);
        Equipement equipement = verifierChampsOperation(designation, type, refEquipement, duree);
        op.setdOperation(designation.trim());
        op.setType(type.trim());
        op.setEquipement(equipement);
        op.setDureeOperation(duree);
        for (Gamme g : gammes) {
            recalculerEquipements(g);
        }
    }

    public void supprimerOperation(String ref) {
        Operation op = exigerPresent(trouverOperation(ref), "Opération", ref);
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

    public Gamme trouverGamme(String ref) {
        return gammes.stream().filter(g -> memeRef(g.getRefGamme(), ref)).findFirst().orElse(null);
    }

    public Gamme creerGamme(String ref, String codeProduit, List<String> refsOperations) {
        exigerTexte(ref, "La référence de la gamme");
        if (trouverGamme(ref) != null) {
            throw new IllegalArgumentException("La référence de gamme « " + ref.trim()
                    + " » existe déjà.");
        }
        Produit produit = exigerPresent(trouverProduit(codeProduit), "Produit", codeProduit);
        if (refsOperations == null || refsOperations.isEmpty()) {
            throw new IllegalArgumentException("Une gamme doit contenir au moins une opération.");
        }
        Gamme gamme = new Gamme(ref.trim());
        gamme.setProduit(produit);
        for (String refOperation : refsOperations) {
            Operation op = exigerPresent(trouverOperation(refOperation), "Opération", refOperation);
            if (gamme.getListeOperations().contains(op)) {
                throw new IllegalArgumentException("L'opération " + op.getRefOperation()
                        + " apparaît deux fois dans la gamme.");
            }
            gamme.ajouterOperation(op);
        }
        gammes.add(gamme);
        return gamme;
    }

    public void modifierGamme(String ref, String codeProduit) {
        Gamme g = exigerPresent(trouverGamme(ref), "Gamme", ref);
        Produit produit = exigerPresent(trouverProduit(codeProduit), "Produit", codeProduit);
        g.setProduit(produit);
    }

    public void ajouterOperationALaGamme(String refGamme, String refOperation) {
        Gamme g = exigerPresent(trouverGamme(refGamme), "Gamme", refGamme);
        Operation op = exigerPresent(trouverOperation(refOperation), "Opération", refOperation);
        if (g.getListeOperations().contains(op)) {
            throw new IllegalArgumentException("L'opération " + op.getRefOperation()
                    + " fait déjà partie de la gamme " + g.getRefGamme() + ".");
        }
        g.ajouterOperation(op);
    }

    public void retirerOperationDeLaGamme(String refGamme, String refOperation) {
        Gamme g = exigerPresent(trouverGamme(refGamme), "Gamme", refGamme);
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
        Gamme g = exigerPresent(trouverGamme(ref), "Gamme", ref);
        gammes.remove(g);
    }

    public List<ResultatFiabilite> calculerFiabilite(LocalDate debut, LocalDate fin) {
        return AnalyseFiabilite.calculer(refsMachines(), evenements, debut, fin);
    }

    public List<ResultatFiabilite> calculerFiabiliteMois(int annee, int mois) {
        return AnalyseFiabilite.calculerMois(refsMachines(), evenements, annee, mois);
    }

    public List<ResultatFiabilite> calculerFiabiliteAnnee(int annee) {
        return AnalyseFiabilite.calculerAnnee(refsMachines(), evenements, annee);
    }

    public void saveInDB(Connection con) throws SQLException {
        try (PreparedStatement insert = con.prepareStatement(
                "INSERT INTO Atelier (idAtelier, Nom, Adresse) VALUES (?, ?, ?)")) {
            insert.setInt(1, this.getIdAtelier());
            insert.setString(2, this.getNom());
            insert.setString(3, this.getAdresse());
            insert.executeUpdate();
        }
    }

    public void updateInDB(Connection con) throws SQLException {
        try (PreparedStatement update = con.prepareStatement(
                "UPDATE Atelier SET Nom = ?, Adresse = ? WHERE idAtelier = ?")) {
            update.setString(1, this.getNom());
            update.setString(2, this.getAdresse());
            update.setInt(3, this.getIdAtelier());
            update.executeUpdate();
        }
    }

    public void deleteInDB(Connection con) throws SQLException {
        try (PreparedStatement delete = con.prepareStatement(
                "DELETE FROM Atelier WHERE idAtelier = ?")) {
            delete.setInt(1, this.getIdAtelier());
            delete.executeUpdate();
        }
    }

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

    public Equipement trouverEquipement(String ref) {
        Machine m = trouverMachine(ref);
        return m != null ? m : trouverPoste(ref);
    }

    private Equipement verifierChampsOperation(String designation, String type,
                                               String refEquipement, float duree) {
        exigerTexte(designation, "La désignation de l'opération");
        exigerTexte(type, "Le type de l'opération");
        if (duree <= 0) {
            throw new IllegalArgumentException("La durée de l'opération doit être supérieure à 0.");
        }
        Equipement equipement = exigerPresent(trouverEquipement(refEquipement), "Équipement", refEquipement);
        if (equipement instanceof Machine m) {
            if (!memeRef(m.getType(), type)) {
                throw new IllegalArgumentException("La machine " + m.getRefMachine() + " est de type « "
                        + m.getType() + " » : elle ne peut pas réaliser une opération de type « "
                        + type.trim() + " ».");
            }
        } else if (equipement instanceof Poste p) {
            if (p.getListeMachines().stream().noneMatch(m -> memeRef(m.getType(), type))) {
                throw new IllegalArgumentException("Le poste " + p.getRefPoste()
                        + " ne contient aucune machine de type « " + type.trim() + " ».");
            }
        }
        return equipement;
    }

    // Reconstituer la liste après une modification de la gamme.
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

    private static boolean estArretee(EtatMachine etat) {
        return etat == EtatMachine.PANNE || etat == EtatMachine.MAINTENANCE;
    }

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
        return machines.stream().map(Machine::getRefMachine).toList();
    }

    private boolean referenceEquipementExiste(String ref) {
        return trouverEquipement(ref) != null;
    }

    private void verifierChampsMachine(String ref, String designation, String type, float coutHoraire) {
        exigerTexte(ref, "La référence de la machine");
        exigerTexte(designation, "La désignation de la machine");
        exigerTexte(type, "Le type de la machine");
        if (coutHoraire < 0) {
            throw new IllegalArgumentException("Le coût horaire ne peut pas être négatif.");
        }
    }

    // Ignorer la casse et les espaces en début et fin de référence.
    private static boolean memeRef(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static <T> T exigerPresent(T element, String nature, String reference) {
        if (element == null) {
            throw new IllegalArgumentException(nature + " introuvable : " + reference);
        }
        return element;
    }

    private static void exigerTexte(String valeur, String nomDuChamp) {
        if (valeur == null || valeur.trim().isEmpty()) {
            throw new IllegalArgumentException(nomDuChamp + " ne peut pas être vide.");
        }
    }
}