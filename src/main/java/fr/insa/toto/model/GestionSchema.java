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

            // 1. Atelier
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Atelier (
                    idAtelier INT PRIMARY KEY,
                    Nom VARCHAR(100) NOT NULL,
                    Adresse VARCHAR(255)
                )
                """);

            // 2. Equipement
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

            // 3. Machine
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

            // 4. Poste
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Poste (
                    RefEquipement VARCHAR(30) PRIMARY KEY,
                    CONSTRAINT fk_poste_equipement
                        FOREIGN KEY (RefEquipement)
                        REFERENCES Equipement(RefEquipement)
                )
                """);

            // 5. Poste_Machine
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

            // 6. Operateur
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Operateur (
                    Code VARCHAR(30) PRIMARY KEY,
                    Nom VARCHAR(100) NOT NULL,
                    Prenom VARCHAR(100) NOT NULL,
                    Occupe TINYINT NOT NULL
                )
                """);

            // 7. Operateur_Machine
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

            // 8. Produit
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Produit (
                    CodeProduit VARCHAR(30) PRIMARY KEY,
                    dProduit VARCHAR(255) NOT NULL
                )
                """);

            // 9. Operation
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Operation (
                    RefOperation VARCHAR(30) PRIMARY KEY,
                    dOperation VARCHAR(255) NOT NULL,
                    DureeOperation FLOAT NOT NULL,
                    RefEquipement VARCHAR(30),
                    CONSTRAINT fk_operation_equipement
                        FOREIGN KEY (RefEquipement)
                        REFERENCES Equipement(RefEquipement)
                )
                """);

            // 10. Gamme
            st.executeUpdate("""
                CREATE TABLE IF NOT EXISTS Gamme (
                    RefGamme VARCHAR(30) PRIMARY KEY,
                    CodeProduit VARCHAR(30),
                    CONSTRAINT fk_gamme_produit
                        FOREIGN KEY (CodeProduit)
                        REFERENCES Produit(CodeProduit)
                )
                """);

            // 11. Gamme_Operation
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
            st.executeUpdate("DROP TABLE IF EXISTS Machine");
            st.executeUpdate("DROP TABLE IF EXISTS Equipement");
            st.executeUpdate("DROP TABLE IF EXISTS Atelier");

            System.out.println("Schema supprime.");
        }
    }

    public static void razBdd() throws SQLException {
        deleteSchema();
        creeSchema();
    }
}