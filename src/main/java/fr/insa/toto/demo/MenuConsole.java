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
package fr.insa.toto.demo;

/**
 *
 * @author Anne-Rose
 */
import fr.insa.beuvron.utils.ConsoleFdB;
import fr.insa.toto.fiabilite.EvenementMachine;
import fr.insa.toto.fiabilite.ResultatFiabilite;
import fr.insa.toto.model.Atelier;
import fr.insa.toto.model.Utilisateur;
import fr.insa.toto.model.StatistiquesAtelier;
import fr.insa.toto.model.EtatMachine;
import fr.insa.toto.model.EtatOperateur;
import fr.insa.toto.model.Gamme;
import fr.insa.toto.model.Machine;
import fr.insa.toto.model.Operateur;
import fr.insa.toto.model.Operation;
import fr.insa.toto.model.Poste;
import fr.insa.toto.model.Produit;
import fr.insa.toto.recherches.Recherches;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Menu en mode texte pour utiliser l'Atelier « à la main », dans la console.
 * Il ne contient aucune règle : il demande des valeurs à l'utilisateur, appelle les méthodes
 * d'Atelier, et affiche le résultat ou le message d'erreur.
 * (Pour les nombres décimaux, taper un POINT : 7.5)
 */
public class MenuConsole {

    private final Utilisateur utilisateur;
    private Atelier atelier;

    private MenuConsole(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        atelier = utilisateur.peutModifier()
                ? new Atelier("Mon atelier", "Adresse à compléter") : AtelierDemo.creer();
    }

    public static void main(String[] args) {
        new MenuConsole(connexion()).menuPrincipal();
    }

    private static Utilisateur connexion() {
        int choix = ConsoleFdB.entreeEntier("1) Consultation de la démo  2) Administration :");
        if (choix == 2) {
            String attendu = System.getenv("ATELIER_ADMIN_PASSWORD");
            if (attendu == null || attendu.isBlank()) {
                ConsoleFdB.println("Administration désactivée. Définir ATELIER_ADMIN_PASSWORD avant le lancement.");
            } else if (motDePasseValide(attendu)) {
                return new Utilisateur("admin", "Administration", "", Utilisateur.Profil.ADMINISTRATEUR);
            } else {
                ConsoleFdB.println("Accès refusé. Passage en consultation.");
            }
        }
        return new Utilisateur("visiteur", "Visiteur", "", Utilisateur.Profil.STANDARD);
    }

    private static boolean motDePasseValide(String attendu) {
        char[] saisie;
        if (System.console() != null) {
            saisie = System.console().readPassword("Mot de passe : ");
        } else if (!java.awt.GraphicsEnvironment.isHeadless()) {
            // NetBeans ne fournit pas toujours une console système.
            javax.swing.JPasswordField champ = new javax.swing.JPasswordField(20);
            int choix = javax.swing.JOptionPane.showConfirmDialog(null, champ,
                    "Mot de passe administrateur", javax.swing.JOptionPane.OK_CANCEL_OPTION);
            if (choix != javax.swing.JOptionPane.OK_OPTION) return false;
            saisie = champ.getPassword();
        } else {
            ConsoleFdB.println("Ouvrir un terminal interactif pour accéder à l'administration.");
            return false;
        }
        if (saisie == null) return false;
        try {
            return attendu.contentEquals(java.nio.CharBuffer.wrap(saisie));
        } finally {
            java.util.Arrays.fill(saisie, ' ');
        }
    }

    // Toutes les rubriques de gestion ont le même choix 1 (lecture) et 0 (retour).
    private int choixGestion(String options) {
        ConsoleFdB.println(utilisateur.peutModifier() ? options : "1) Lister  0) Retour");
        int choix = ConsoleFdB.entreeEntier("Votre choix :");
        if (!utilisateur.peutModifier() && choix != 0 && choix != 1) {
            ConsoleFdB.println("Consultation uniquement.");
            return 0;
        }
        return choix;
    }

    // ============================== MENU PRINCIPAL ==============================

    private void menuPrincipal() {
        ConsoleFdB.println("Profil : " + utilisateur.profil());
        boolean continuer = true;
        while (continuer) {
            ConsoleFdB.println("");
            ConsoleFdB.println("========== " + atelier.getNom() + " : " + atelier.getNombreMachines()
                    + " machine(s), " + atelier.getNombreOperateurs() + " opérateur(s) ==========");
            ConsoleFdB.println("1) Machines");
            ConsoleFdB.println("2) Postes");
            ConsoleFdB.println("3) Produits");
            ConsoleFdB.println("4) Opérateurs");
            ConsoleFdB.println("5) Opérations");
            ConsoleFdB.println("6) Gammes");
            ConsoleFdB.println("7) Recherches");
            if (utilisateur.peutModifier()) ConsoleFdB.println("8) Charger l'atelier de démonstration (remplace le contenu actuel)");
            ConsoleFdB.println("9) Fiabilité et pannes");
            ConsoleFdB.println("10) Statistiques de l’atelier");
            ConsoleFdB.println("0) Quitter");
            int choix = ConsoleFdB.entreeEntier("Votre choix :");
            switch (choix) {
                case 1: menuMachines(); break;
                case 2: menuPostes(); break;
                case 3: menuProduits(); break;
                case 4: menuOperateurs(); break;
                case 5: menuOperations(); break;
                case 6: menuGammes(); break;
                case 7: menuRecherches(); break;
                case 8:
                    if (!utilisateur.peutModifier()) {
                        ConsoleFdB.println("Consultation uniquement.");
                        break;
                    }
                    atelier = AtelierDemo.creer();
                    ConsoleFdB.println("Atelier de démonstration chargé.");
                    break;
                case 9: menuFiabilite(); break;
                case 10: afficherStatistiques(); break;
                case 0: continuer = false; break;
                default: ConsoleFdB.println("Choix inconnu.");
            }
        }
        ConsoleFdB.println("Au revoir.");
    }

    private void afficherStatistiques() {
        StatistiquesAtelier stats = StatistiquesAtelier.calculer(atelier.getMachines(), atelier.getOperateurs());
        ConsoleFdB.println("=== Statistiques de l’atelier ===");
        ConsoleFdB.println("Machines disponibles : " + stats.disponibles() + " | Occupées : " + stats.occupees());
        ConsoleFdB.println("En panne : " + stats.enPanne() + " | En maintenance : " + stats.enMaintenance());
        ConsoleFdB.println(atelier.getNombreMachines() == 0 ? "Aucune machine enregistrée."
                : String.format(Locale.FRANCE, "Machines opérationnelles : %.1f %%", stats.tauxOperationnel()));
        ConsoleFdB.println("Opérateurs disponibles : " + stats.operateursDisponibles()
                + " sur " + atelier.getNombreOperateurs());
    }

    // ============================== MACHINES ==============================

    private void menuMachines() {
        while (true) {
            ConsoleFdB.println("");
            ConsoleFdB.println("--- MACHINES ---");
            int choix = choixGestion("1) Lister  2) Ajouter  3) Modifier  4) Changer l'état  5) Supprimer  0) Retour");
            if (choix == 0) {
                return;
            }
            // Toute erreur de l'utilisateur remonte jusqu'ici et s'affiche, sans arrêter le programme
            try {
                switch (choix) {
                    case 1:
                        afficherMachines(atelier.getMachines(), "Aucune machine.");
                        break;
                    case 2:
                        String ref = ConsoleFdB.entreeString("Référence :");
                        String des = ConsoleFdB.entreeString("Désignation :");
                        String type = ConsoleFdB.entreeString("Type (Découpe, Perçage...) :");
                        float cout = (float) ConsoleFdB.entreeDouble("Coût horaire :");
                        float x = (float) ConsoleFdB.entreeDouble("Position x :");
                        float y = (float) ConsoleFdB.entreeDouble("Position y :");
                        atelier.ajouterMachine(new Machine(ref, des, type, cout, x, y, EtatMachine.DISPONIBLE));
                        ConsoleFdB.println("Machine ajoutée.");
                        break;
                    case 3:
                        String refM = ConsoleFdB.entreeString("Référence de la machine à modifier :");
                        String desM = ConsoleFdB.entreeString("Nouvelle désignation :");
                        String typeM = ConsoleFdB.entreeString("Nouveau type :");
                        float coutM = (float) ConsoleFdB.entreeDouble("Nouveau coût horaire :");
                        float xM = (float) ConsoleFdB.entreeDouble("Nouvelle position x :");
                        float yM = (float) ConsoleFdB.entreeDouble("Nouvelle position y :");
                        atelier.modifierMachine(refM, desM, typeM, coutM, xM, yM);
                        ConsoleFdB.println("Machine modifiée.");
                        break;
                    case 4:
                        String refE = ConsoleFdB.entreeString("Référence de la machine :");
                        EtatMachine etat = lireChoix("Nouvel état :", EtatMachine.values());
                        int avant = atelier.getEvenements().size();
                        atelier.changerEtatMachine(refE, etat);
                        ConsoleFdB.println("État modifié.");
                        if (atelier.getEvenements().size() > avant) {
                            ConsoleFdB.println("Événement enregistré dans le journal des pannes : "
                                    + decrire(atelier.getEvenements().get(avant)));
                        }
                        break;
                    case 5:
                        atelier.supprimerMachine(ConsoleFdB.entreeString("Référence de la machine à supprimer :"));
                        ConsoleFdB.println("Machine supprimée.");
                        break;
                    default:
                        ConsoleFdB.println("Choix inconnu.");
                }
            } catch (IllegalArgumentException e) {
                ConsoleFdB.println("Erreur : " + e.getMessage());
            }
        }
    }

    // ============================== POSTES ==============================

    private void menuPostes() {
        while (true) {
            ConsoleFdB.println("");
            ConsoleFdB.println("--- POSTES ---");
            int choix = choixGestion("1) Lister  2) Créer  3) Modifier la désignation  4) Ajouter une machine"
                    + "  5) Retirer une machine  6) Supprimer  0) Retour");
            if (choix == 0) {
                return;
            }
            try {
                switch (choix) {
                    case 1:
                        for (Poste p : atelier.getPostes()) {
                            ConsoleFdB.println("  " + decrire(p));
                        }
                        if (atelier.getPostes().isEmpty()) {
                            ConsoleFdB.println("  (aucun poste)");
                        }
                        break;
                    case 2:
                        String ref = ConsoleFdB.entreeString("Référence du poste :");
                        String des = ConsoleFdB.entreeString("Désignation :");
                        List<String> refs = lireListe("Références des machines");
                        atelier.creerPoste(ref, des, refs);
                        ConsoleFdB.println("Poste créé.");
                        break;
                    case 3:
                        String refP = ConsoleFdB.entreeString("Référence du poste :");
                        atelier.modifierPoste(refP, ConsoleFdB.entreeString("Nouvelle désignation :"));
                        ConsoleFdB.println("Poste modifié.");
                        break;
                    case 4:
                        String refA = ConsoleFdB.entreeString("Référence du poste :");
                        atelier.ajouterMachineAuPoste(refA, ConsoleFdB.entreeString("Référence de la machine à ajouter :"));
                        ConsoleFdB.println("Machine ajoutée au poste.");
                        break;
                    case 5:
                        String refR = ConsoleFdB.entreeString("Référence du poste :");
                        atelier.retirerMachineDuPoste(refR, ConsoleFdB.entreeString("Référence de la machine à retirer :"));
                        ConsoleFdB.println("Machine retirée du poste.");
                        break;
                    case 6:
                        atelier.supprimerPoste(ConsoleFdB.entreeString("Référence du poste à supprimer :"));
                        ConsoleFdB.println("Poste supprimé.");
                        break;
                    default:
                        ConsoleFdB.println("Choix inconnu.");
                }
            } catch (IllegalArgumentException e) {
                ConsoleFdB.println("Erreur : " + e.getMessage());
            }
        }
    }

    // ============================== PRODUITS ==============================

    private void menuProduits() {
        while (true) {
            ConsoleFdB.println("");
            ConsoleFdB.println("--- PRODUITS ---");
            int choix = choixGestion("1) Lister  2) Ajouter  3) Modifier  4) Supprimer  0) Retour");
            if (choix == 0) {
                return;
            }
            try {
                switch (choix) {
                    case 1:
                        for (Produit p : atelier.getProduits()) {
                            ConsoleFdB.println("  " + p.getCodeProduit() + " : " + p.getDproduit());
                        }
                        if (atelier.getProduits().isEmpty()) {
                            ConsoleFdB.println("  (aucun produit)");
                        }
                        break;
                    case 2:
                        String code = ConsoleFdB.entreeString("Code du produit :");
                        String des = ConsoleFdB.entreeString("Désignation :");
                        atelier.ajouterProduit(new Produit(code, des));
                        ConsoleFdB.println("Produit ajouté.");
                        break;
                    case 3:
                        String codeM = ConsoleFdB.entreeString("Code du produit à modifier :");
                        atelier.modifierProduit(codeM, ConsoleFdB.entreeString("Nouvelle désignation :"));
                        ConsoleFdB.println("Produit modifié.");
                        break;
                    case 4:
                        atelier.supprimerProduit(ConsoleFdB.entreeString("Code du produit à supprimer :"));
                        ConsoleFdB.println("Produit supprimé.");
                        break;
                    default:
                        ConsoleFdB.println("Choix inconnu.");
                }
            } catch (IllegalArgumentException e) {
                ConsoleFdB.println("Erreur : " + e.getMessage());
            }
        }
    }

    // ============================== OPÉRATEURS ==============================

    private void menuOperateurs() {
        while (true) {
            ConsoleFdB.println("");
            ConsoleFdB.println("--- OPÉRATEURS ---");
            int choix = choixGestion("1) Lister  2) Ajouter  3) Modifier  4) Changer l'état  5) Ajouter une compétence"
                    + "  6) Retirer une compétence  7) Supprimer  0) Retour");
            if (choix == 0) {
                return;
            }
            try {
                switch (choix) {
                    case 1:
                        for (Operateur o : atelier.getOperateurs()) {
                            ConsoleFdB.println("  " + decrire(o));
                        }
                        if (atelier.getOperateurs().isEmpty()) {
                            ConsoleFdB.println("  (aucun opérateur)");
                        }
                        break;
                    case 2:
                        String code = ConsoleFdB.entreeString("Code :");
                        String nom = ConsoleFdB.entreeString("Nom :");
                        String prenom = ConsoleFdB.entreeString("Prénom :");
                        atelier.ajouterOperateur(new Operateur(code, nom, prenom, EtatOperateur.DISPONIBLE));
                        ConsoleFdB.println("Opérateur ajouté (état : DISPONIBLE).");
                        break;
                    case 3:
                        String codeM = ConsoleFdB.entreeString("Code de l'opérateur à modifier :");
                        String nomM = ConsoleFdB.entreeString("Nouveau nom :");
                        String prenomM = ConsoleFdB.entreeString("Nouveau prénom :");
                        atelier.modifierOperateur(codeM, nomM, prenomM);
                        ConsoleFdB.println("Opérateur modifié.");
                        break;
                    case 4:
                        String codeE = ConsoleFdB.entreeString("Code de l'opérateur :");
                        EtatOperateur etat = lireChoix("Nouvel état :", EtatOperateur.values());
                        atelier.changerEtatOperateur(codeE, etat);
                        ConsoleFdB.println("État modifié.");
                        break;
                    case 5:
                        String codeA = ConsoleFdB.entreeString("Code de l'opérateur :");
                        atelier.ajouterCompetence(codeA, ConsoleFdB.entreeString("Référence de la machine :"));
                        ConsoleFdB.println("Compétence ajoutée.");
                        break;
                    case 6:
                        String codeR = ConsoleFdB.entreeString("Code de l'opérateur :");
                        atelier.retirerCompetence(codeR, ConsoleFdB.entreeString("Référence de la machine :"));
                        ConsoleFdB.println("Compétence retirée.");
                        break;
                    case 7:
                        atelier.supprimerOperateur(ConsoleFdB.entreeString("Code de l'opérateur à supprimer :"));
                        ConsoleFdB.println("Opérateur supprimé.");
                        break;
                    default:
                        ConsoleFdB.println("Choix inconnu.");
                }
            } catch (IllegalArgumentException e) {
                ConsoleFdB.println("Erreur : " + e.getMessage());
            }
        }
    }

    // ============================== OPÉRATIONS ==============================

    private void menuOperations() {
        while (true) {
            ConsoleFdB.println("");
            ConsoleFdB.println("--- OPÉRATIONS ---");
            int choix = choixGestion("1) Lister  2) Créer  3) Modifier  4) Supprimer  0) Retour");
            if (choix == 0) {
                return;
            }
            try {
                switch (choix) {
                    case 1:
                        for (Operation op : atelier.getOperations()) {
                            ConsoleFdB.println("  " + decrire(op));
                        }
                        if (atelier.getOperations().isEmpty()) {
                            ConsoleFdB.println("  (aucune opération)");
                        }
                        break;
                    case 2:
                        String ref = ConsoleFdB.entreeString("Référence :");
                        String des = ConsoleFdB.entreeString("Désignation :");
                        String type = ConsoleFdB.entreeString("Type d'opération :");
                        String refEq = ConsoleFdB.entreeString("Référence de la machine ou du poste :");
                        float duree = (float) ConsoleFdB.entreeDouble("Durée en heures :");
                        atelier.creerOperation(ref, des, type, refEq, duree);
                        ConsoleFdB.println("Opération créée.");
                        break;
                    case 3:
                        String refM = ConsoleFdB.entreeString("Référence de l'opération à modifier :");
                        String desM = ConsoleFdB.entreeString("Nouvelle désignation :");
                        String typeM = ConsoleFdB.entreeString("Nouveau type :");
                        String refEqM = ConsoleFdB.entreeString("Nouvelle machine ou nouveau poste :");
                        float dureeM = (float) ConsoleFdB.entreeDouble("Nouvelle durée en heures :");
                        atelier.modifierOperation(refM, desM, typeM, refEqM, dureeM);
                        ConsoleFdB.println("Opération modifiée.");
                        break;
                    case 4:
                        atelier.supprimerOperation(ConsoleFdB.entreeString("Référence de l'opération à supprimer :"));
                        ConsoleFdB.println("Opération supprimée.");
                        break;
                    default:
                        ConsoleFdB.println("Choix inconnu.");
                }
            } catch (IllegalArgumentException e) {
                ConsoleFdB.println("Erreur : " + e.getMessage());
            }
        }
    }

    // ============================== GAMMES ==============================

    private void menuGammes() {
        while (true) {
            ConsoleFdB.println("");
            ConsoleFdB.println("--- GAMMES ---");
            int choix = choixGestion("1) Lister (avec coût et durée)  2) Créer  3) Changer le produit"
                    + "  4) Ajouter une opération  5) Retirer une opération  6) Supprimer  0) Retour");
            if (choix == 0) {
                return;
            }
            try {
                switch (choix) {
                    case 1:
                        for (Gamme g : atelier.getGammes()) {
                            ConsoleFdB.println("  " + decrire(g));
                        }
                        if (atelier.getGammes().isEmpty()) {
                            ConsoleFdB.println("  (aucune gamme)");
                        }
                        break;
                    case 2:
                        String ref = ConsoleFdB.entreeString("Référence de la gamme :");
                        String code = ConsoleFdB.entreeString("Code du produit fabriqué :");
                        List<String> ops = lireListe("Références des opérations, dans l'ordre");
                        atelier.creerGamme(ref, code, ops);
                        ConsoleFdB.println("Gamme créée.");
                        break;
                    case 3:
                        String refP = ConsoleFdB.entreeString("Référence de la gamme :");
                        atelier.modifierGamme(refP, ConsoleFdB.entreeString("Code du nouveau produit :"));
                        ConsoleFdB.println("Gamme modifiée.");
                        break;
                    case 4:
                        String refA = ConsoleFdB.entreeString("Référence de la gamme :");
                        atelier.ajouterOperationALaGamme(refA, ConsoleFdB.entreeString("Référence de l'opération à ajouter :"));
                        ConsoleFdB.println("Opération ajoutée à la fin de la gamme.");
                        break;
                    case 5:
                        String refR = ConsoleFdB.entreeString("Référence de la gamme :");
                        atelier.retirerOperationDeLaGamme(refR, ConsoleFdB.entreeString("Référence de l'opération à retirer :"));
                        ConsoleFdB.println("Opération retirée de la gamme.");
                        break;
                    case 6:
                        atelier.supprimerGamme(ConsoleFdB.entreeString("Référence de la gamme à supprimer :"));
                        ConsoleFdB.println("Gamme supprimée.");
                        break;
                    default:
                        ConsoleFdB.println("Choix inconnu.");
                }
            } catch (IllegalArgumentException e) {
                ConsoleFdB.println("Erreur : " + e.getMessage());
            }
        }
    }

    // ============================== RECHERCHES ==============================

    private void menuRecherches() {
        while (true) {
            ConsoleFdB.println("");
            ConsoleFdB.println("--- RECHERCHES ---");
            ConsoleFdB.println("1) Machines disponibles pour une opération  2) Opérateurs pour une machine");
            ConsoleFdB.println("3) Produits par texte  4) Produits par coût de gamme maximum"
                    + "  5) Produits par durée de gamme maximum");
            ConsoleFdB.println("6) Gamme la moins chère  7) Gamme la plus rapide");
            ConsoleFdB.println("8) Machines de remplacement  9) Machines critiques  0) Retour");
            int choix = ConsoleFdB.entreeEntier("Votre choix :");
            if (choix == 0) {
                return;
            }
            try {
                switch (choix) {
                    case 1:
                        Operation op = atelier.trouverOperation(ConsoleFdB.entreeString("Référence de l'opération :"));
                        if (op == null) {
                            throw new IllegalArgumentException("Opération introuvable.");
                        }
                        List<Machine> machines = Recherches.machinesDisponibles(op, atelier.getMachines());
                        afficherMachines(machines, "Aucune machine disponible pour le type " + op.getType());
                        break;
                    case 2:
                        Machine machine = lireMachine();
                        boolean seulementDispos = ConsoleFdB.entreeBooleanON("Seulement les opérateurs disponibles ? (O/N)");
                        List<Operateur> operateurs = Recherches.operateursPour(machine, atelier.getOperateurs(), seulementDispos);
                        if (operateurs.isEmpty()) {
                            ConsoleFdB.println("  Aucun opérateur.");
                        }
                        for (Operateur o : operateurs) {
                            ConsoleFdB.println("  " + decrire(o));
                        }
                        break;
                    case 3:
                        afficherProduits(Recherches.rechercherProduits(atelier.getProduits(),
                                ConsoleFdB.entreeString("Texte à chercher (code ou désignation) :")));
                        break;
                    case 4:
                        afficherProduits(Recherches.produitsParCoutMax(atelier.getGammes(),
                                (float) ConsoleFdB.entreeDouble("Coût maximum de la gamme :")));
                        break;
                    case 5:
                        afficherProduits(Recherches.produitsParDureeMax(atelier.getGammes(),
                                (float) ConsoleFdB.entreeDouble("Durée maximum de la gamme (heures) :")));
                        break;
                    case 6:
                    case 7:
                        Produit produit = atelier.trouverProduit(ConsoleFdB.entreeString("Code produit :"));
                        if (produit == null) throw new IllegalArgumentException("Produit introuvable.");
                        Gamme meilleure = choix == 6
                                ? Recherches.gammeMoinsChere(produit, atelier.getGammes())
                                : Recherches.gammePlusRapide(produit, atelier.getGammes());
                        ConsoleFdB.println(meilleure == null ? "Aucune gamme pour ce produit." : decrire(meilleure));
                        break;
                    case 8:
                        Machine source = lireMachine();
                        afficherMachines(Recherches.machinesRemplacement(source, atelier.getMachines()),
                                "Aucune autre machine disponible du même type.");
                        break;
                    case 9:
                        afficherMachines(Recherches.machinesCritiques(atelier.getMachines(), atelier.getOperations()),
                                "Aucune machine critique.");
                        break;
                    default:
                        ConsoleFdB.println("Choix inconnu.");
                }
            } catch (IllegalArgumentException e) {
                ConsoleFdB.println("Erreur : " + e.getMessage());
            }
        }
    }

    // ============================== FIABILITÉ ET PANNES ==============================

    private void menuFiabilite() {
        while (true) {
            ConsoleFdB.println("");
            ConsoleFdB.println("--- FIABILITÉ ET PANNES ---");
            ConsoleFdB.println("1) Voir le journal des pannes");
            if (utilisateur.peutModifier()) ConsoleFdB.println("2) Changer l'état à une date donnée");
            ConsoleFdB.println("3) Fiabilité d'un mois  4) Fiabilité d'une année  5) Fiabilité entre deux dates  0) Retour");
            int choix = ConsoleFdB.entreeEntier("Votre choix :");
            if (choix == 0) {
                return;
            }
            try {
                switch (choix) {
                    case 1:
                        for (EvenementMachine e : atelier.getEvenements()) {
                            ConsoleFdB.println("  " + decrire(e));
                        }
                        if (atelier.getEvenements().isEmpty()) {
                            ConsoleFdB.println("  (journal vide)");
                        }
                        break;
                    case 2:
                        if (!utilisateur.peutModifier()) {
                            ConsoleFdB.println("Consultation uniquement.");
                            break;
                        }
                        String ref = ConsoleFdB.entreeString("Référence de la machine :");
                        EtatMachine etat = lireChoix("Nouvel état :", EtatMachine.values());
                        LocalDateTime quand = lireDateHeure("Date et heure");
                        String operateur = ConsoleFdB.entreeString("Code de l'opérateur (facultatif, Entrée pour passer) :");
                        String cause = ConsoleFdB.entreeString("Cause (facultatif, Entrée pour passer) :");
                        int avant = atelier.getEvenements().size();
                        atelier.changerEtatMachine(ref, etat, operateur, cause, quand);
                        if (atelier.getEvenements().size() > avant) {
                            ConsoleFdB.println("Événement enregistré : " + decrire(atelier.getEvenements().get(avant)));
                        } else {
                            ConsoleFdB.println("État modifié (pas d'arrêt ni de redémarrage : aucun événement).");
                        }
                        break;
                    case 3:
                        int anneeM = ConsoleFdB.entreeEntier("Année :");
                        int mois = ConsoleFdB.entreeEntier("Mois (1 à 12) :");
                        afficherFiabilite(atelier.calculerFiabiliteMois(anneeM, mois));
                        break;
                    case 4:
                        afficherFiabilite(atelier.calculerFiabiliteAnnee(ConsoleFdB.entreeEntier("Année :")));
                        break;
                    case 5:
                        LocalDate debut = lireDate("Date de début");
                        LocalDate fin = lireDate("Date de fin");
                        afficherFiabilite(atelier.calculerFiabilite(debut, fin));
                        break;
                    default:
                        ConsoleFdB.println("Choix inconnu.");
                }
            } catch (IllegalArgumentException e) {
                ConsoleFdB.println("Erreur : " + e.getMessage());
            }
        }
    }

    // ============================== OUTILS DE SAISIE ==============================

    // Affiche les valeurs possibles numérotées (1, 2, 3...) et renvoie celle que choisit l'utilisateur
    private <E> E lireChoix(String message, E[] valeurs) {
        ConsoleFdB.println(message);
        for (int i = 0; i < valeurs.length; i++) {
            ConsoleFdB.println("  " + (i + 1) + ") " + valeurs[i]);
        }
        int numero = ConsoleFdB.entreeEntier("Votre choix :");
        if (numero < 1 || numero > valeurs.length) {
            throw new IllegalArgumentException("Choix invalide : " + numero);
        }
        return valeurs[numero - 1];
    }

    // Lit une date et une heure écrites jj/mm/aaaa hh:mm
    private LocalDateTime lireDateHeure(String message) {
        String texte = ConsoleFdB.entreeString(message + " (jj/mm/aaaa hh:mm) :");
        try {
            return LocalDateTime.parse(texte.trim(), DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("Date invalide : écris-la sous la forme 20/01/2020 06:42.");
        }
    }

    // Lit une date écrite jj/mm/aaaa
    private LocalDate lireDate(String message) {
        String texte = ConsoleFdB.entreeString(message + " (jj/mm/aaaa) :");
        try {
            return LocalDate.parse(texte.trim(), DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("Date invalide : écris-la sous la forme 20/01/2020.");
        }
    }

    // Lit une ligne contenant plusieurs références séparées par des espaces
    private List<String> lireListe(String message) {
        String ligne = ConsoleFdB.entreeString(message + " (séparées par des espaces) :");
        List<String> refs = new ArrayList<>();
        if (ligne != null) {
            for (String mot : ligne.trim().split("\\s+")) {
                if (!mot.isEmpty()) {
                    refs.add(mot);
                }
            }
        }
        return refs;
    }

    // ============================== OUTILS D'AFFICHAGE ==============================

    private void afficherFiabilite(List<ResultatFiabilite> resultats) {
        int rang = 1;
        for (ResultatFiabilite r : resultats) {
            ConsoleFdB.println(String.format(Locale.FRANCE, "  %d. %s : arrêt %d min, fiabilité %.2f %%",
                    rang, r.getRefMachine(), r.getMinutesArret(), r.getFiabilite() * 100));
            rang++;
        }
        if (resultats.isEmpty()) {
            ConsoleFdB.println("  (aucune machine)");
        }
    }

    private String decrire(EvenementMachine e) {
        String type = (e.getType() == fr.insa.toto.fiabilite.TypeEvenement.ARRET) ? "ARRET     " : "DEMARRAGE ";
        return e.getDateHeure().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + "  " + e.getRefMachine()
                + "  " + type + " opérateur " + (e.getRefOperateur() == null ? "-" : e.getRefOperateur())
                + ", cause : " + e.getCause();
    }

    private Machine lireMachine() {
        Machine m = atelier.trouverMachine(ConsoleFdB.entreeString("Référence de la machine :"));
        if (m == null) throw new IllegalArgumentException("Machine introuvable.");
        return m;
    }

    private void afficherMachines(List<Machine> machines, String messageVide) {
        if (machines.isEmpty()) ConsoleFdB.println(messageVide);
        for (Machine m : machines) ConsoleFdB.println("  " + decrire(m));
    }

    private void afficherProduits(List<Produit> produits) {
        if (produits.isEmpty()) {
            ConsoleFdB.println("  Aucun produit trouvé.");
        }
        for (Produit p : produits) {
            ConsoleFdB.println("  " + p.getCodeProduit() + " : " + p.getDproduit());
        }
    }

    private String decrire(Machine m) {
        return String.format(Locale.FRANCE, "%s : %s, type %s, %.2f €/h, position (%.1f ; %.1f), état %s",
                m.getRefMachine(), m.getdMachine(), m.getType(), m.getCout(), m.getX(), m.getY(), m.getEtat());
    }

    private String decrire(Poste p) {
        StringBuilder machines = new StringBuilder();
        for (Machine m : p.getListeMachines()) {
            machines.append(m.getRefMachine()).append(" ");
        }
        return String.format(Locale.FRANCE, "%s (%s) : machines %s, %.2f €/h",
                p.getRefPoste(), p.getdPoste(), machines.toString().trim(), p.getCoutHoraire());
    }

    private String decrire(Operateur o) {
        StringBuilder machines = new StringBuilder();
        for (Machine m : o.getMachinesCompetentes()) {
            machines.append(m.getRefMachine()).append(" ");
        }
        return o.getCode() + " " + o.getPrenom() + " " + o.getNom() + ", état " + o.getEtat()
                + ", sait utiliser : " + machines.toString().trim();
    }

    private String decrire(Operation op) {
        return String.format(Locale.FRANCE, "%s (%s) : type %s, équipement %s, durée %.2f h",
                op.getRefOperation(), op.getdOperation(), op.getType(), op.getRefEquipement(), op.getDureeOperation());
    }

    private String decrire(Gamme g) {
        StringBuilder ops = new StringBuilder();
        for (Operation op : g.getListeOperations()) {
            if (ops.length() > 0) {
                ops.append(" -> ");
            }
            ops.append(op.getRefOperation());
        }
        return String.format(Locale.FRANCE, "%s (produit %s) : %s | coût %.2f €, durée %.2f h",
                g.getRefGamme(), g.getProduit().getCodeProduit(), ops, g.coutGamme(), g.dureeGamme());
    }
}