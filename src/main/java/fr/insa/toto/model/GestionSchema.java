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

import fr.insa.beuvron.utils.database.ConnectionPool;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class GestionSchema {

    public static void creeSchema() throws SQLException {

        try (Connection con = ConnectionPool.getConnection();
             Statement st = con.createStatement()) {

            // Atelier
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Atelier (
                    idAtelier INT PRIMARY KEY,
                    Nom VARCHAR(100) NOT NULL,
                    Adresse VARCHAR(255)
                )
                """);

            //Equipement
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Equipement (
                    RefEquipement VARCHAR(30) PRIMARY KEY,
                    idAtelier INT NOT NULL,
                    dEquipement VARCHAR(255) NOT NULL,
                    CONSTRAINT fk_equipement_atelier
                        FOREIGN KEY (idAtelier)
                        REFERENCES Atelier(idAtelier)
                )
                """);

            //Machine
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Machine (
                    RefEquipement VARCHAR(30) PRIMARY KEY,
                    Type VARCHAR(50) NOT NULL,
                    Cout FLOAT NOT NULL,
                    X FLOAT NOT NULL,
                    Y FLOAT NOT NULL,
                    Etat VARCHAR(20) NOT NULL,
                    CONSTRAINT fk_machine_equipement
                        FOREIGN KEY (RefEquipement)
                        REFERENCES Equipement(RefEquipement)
                )
                """);

            //Poste
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Poste (
                    RefEquipement VARCHAR(30) PRIMARY KEY,
                    CONSTRAINT fk_poste_equipement
                        FOREIGN KEY (RefEquipement)
                        REFERENCES Equipement(RefEquipement)
                )
                """);

            // Poste_Machine
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Poste_Machine (
                    RefPoste VARCHAR(30) NOT NULL,
                    RefMachine VARCHAR(30) NOT NULL,
                    PRIMARY KEY (RefPoste, RefMachine),
                    CONSTRAINT fk_postemachine_poste
                        FOREIGN KEY (RefPoste)
                        REFERENCES Poste(RefEquipement),
                    CONSTRAINT fk_postemachine_machine
                        FOREIGN KEY (RefMachine)
                        REFERENCES Machine(RefEquipement)
                )
                """);

            // Operateur
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Operateur (
                    Code VARCHAR(30) PRIMARY KEY,
                    Nom VARCHAR(100) NOT NULL,
                    Prenom VARCHAR(100) NOT NULL,
                    Occupe TINYINT NOT NULL,
                    Etat VARCHAR(20) NOT NULL DEFAULT 'DISPONIBLE'
                )
                """);

            // Operateur_Machine
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Operateur_Machine (
                    CodeOperateur VARCHAR(30) NOT NULL,
                    RefMachine VARCHAR(30) NOT NULL,
                    PRIMARY KEY (CodeOperateur, RefMachine),
                    CONSTRAINT fk_operateurmachine_operateur
                        FOREIGN KEY (CodeOperateur)
                        REFERENCES Operateur(Code),
                    CONSTRAINT fk_operateurmachine_machine
                        FOREIGN KEY (RefMachine)
                        REFERENCES Machine(RefEquipement)
                )
                """);

            //Produit
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Produit (
                    CodeProduit VARCHAR(30) PRIMARY KEY,
                    dProduit VARCHAR(255) NOT NULL
                )
                """);

            //Operation
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Operation (
                    RefOperation VARCHAR(30) PRIMARY KEY,
                    dOperation VARCHAR(255) NOT NULL,
                    Type VARCHAR(50),
                    DureeOperation FLOAT NOT NULL,
                    RefEquipement VARCHAR(30),
                    CONSTRAINT fk_operation_equipement
                        FOREIGN KEY (RefEquipement)
                        REFERENCES Equipement(RefEquipement)
                )
                """);

            // Gamme
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Gamme (
                    RefGamme VARCHAR(30) PRIMARY KEY,
                    CodeProduit VARCHAR(30),
                    CONSTRAINT fk_gamme_produit
                        FOREIGN KEY (CodeProduit)
                        REFERENCES Produit(CodeProduit)
                )
                """);

            //Gamme_Operation
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Gamme_Operation (
                    RefGamme VARCHAR(30) NOT NULL,
                    RefOperation VARCHAR(30) NOT NULL,
                    OrdreOperation INT NOT NULL,
                    PRIMARY KEY (RefGamme, RefOperation),
                    CONSTRAINT fk_gammeoperation_gamme
                        FOREIGN KEY (RefGamme)
                        REFERENCES Gamme(RefGamme),
                    CONSTRAINT fk_gammeoperation_operation
                        FOREIGN KEY (RefOperation)
                        REFERENCES Operation(RefOperation)
                )
                """);
            //Utilisateur
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Utilisateur (
                    idUtilisateur VARCHAR(30) PRIMARY KEY,
                    Nom VARCHAR(100) NOT NULL,
                    Prenom VARCHAR(100) NOT NULL,
                    Profil VARCHAR(20) NOT NULL
                )
                """);
            //Historique des machines
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS EvenementMachine (
                    idEvenement INT AUTO_INCREMENT PRIMARY KEY,
                    RefMachine VARCHAR(30) NOT NULL,
                    DateHeure DATETIME(6) NOT NULL,
                    Type VARCHAR(20) NOT NULL,
                    RefOperateur VARCHAR(30),
                    Cause VARCHAR(255),
                    FOREIGN KEY (RefMachine)
                        REFERENCES Machine(RefEquipement)
                        ON DELETE CASCADE
                )
                """);
            //Initialisation de l'atelier
            st.executeUpdate("""
                INSERT INTO Atelier (idAtelier, Nom, Adresse)
                VALUES (1, 'Atelier Principal', 'Strasbourg')
                ON DUPLICATE KEY UPDATE idAtelier = idAtelier
                """);

            //Initialisation des utilisateurs
            st.executeUpdate("""
                INSERT INTO Utilisateur (idUtilisateur, Nom, Prenom, Profil)
                VALUES
                    ('admin', 'Admin', 'Atelier', 'ADMINISTRATEUR'),
                    ('user', 'Invite', 'Lecture', 'STANDARD')
                ON DUPLICATE KEY UPDATE idUtilisateur = idUtilisateur
                """);

            System.out.println("Schema disponible.");
        }
    }

    public static void deleteSchema() throws SQLException {

        try (Connection con = ConnectionPool.getConnection();
             Statement st = con.createStatement()) {

            st.executeUpdate("DROP TABLE IF EXISTS Gamme_Operation");
            st.executeUpdate("DROP TABLE IF EXISTS Gamme");
            st.executeUpdate("DROP TABLE IF EXISTS Operation");
            st.executeUpdate("DROP TABLE IF EXISTS Produit");
            st.executeUpdate("DROP TABLE IF EXISTS Operateur_Machine");
            st.executeUpdate("DROP TABLE IF EXISTS Operateur");
            st.executeUpdate("DROP TABLE IF EXISTS Poste_Machine");
            st.executeUpdate("DROP TABLE IF EXISTS Poste");
            st.executeUpdate("DROP TABLE IF EXISTS EvenementMachine");
            st.executeUpdate("DROP TABLE IF EXISTS Machine");
            st.executeUpdate("DROP TABLE IF EXISTS Equipement");
            st.executeUpdate("DROP TABLE IF EXISTS Atelier");
            st.executeUpdate("DROP TABLE IF EXISTS Utilisateur");
            

            System.out.println("Schema supprime.");
        }
    }

    public static void razBdd() throws SQLException {
        deleteSchema();
        creeSchema();
    }
}