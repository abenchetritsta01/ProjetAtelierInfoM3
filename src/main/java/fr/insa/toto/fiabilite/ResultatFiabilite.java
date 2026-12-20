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
package fr.insa.toto.fiabilite;

/**
 *
 * @author Utilisateur
 */
// Le résultat du calcul pour une machine
public class ResultatFiabilite {

    private String refMachine;
    private long minutesArret;     // temps d'arrêt, en minutes d'ouverture
    private double fiabilite;      // entre 0 et 1 (1 = 100 %)

    public ResultatFiabilite(String refMachine, long minutesArret, double fiabilite) {
        this.refMachine = refMachine;
        this.minutesArret = minutesArret;
        this.fiabilite = fiabilite;
    }

    public String getRefMachine() {
        return refMachine;
    }

    public long getMinutesArret() {
        return minutesArret;
    }

    public double getFiabilite() {
        return fiabilite;
    }
}
