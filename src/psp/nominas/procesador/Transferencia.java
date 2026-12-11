package psp.nominas.procesador;

import psp.nominas.comun.Constantes;

/**
 * Representa una transferencia del fichero: cuenta del empleado e importe.
 * Sus atributos son final (no cambian), así que varios hilos pueden leerla
 * a la vez sin problemas.
 *
 * Parámetros: cuenta (9 dígitos) e importe.
 * Salidas: getters y la transferencia en formato de línea de fichero.
 */
public class Transferencia {

    private final String cuenta;
    private final double importe;

    /**
     * Constructor.
     *
     * @param cuenta  número de cuenta del empleado
     * @param importe cantidad a transferir
     */
    public Transferencia(String cuenta, double importe) {
        this.cuenta = cuenta;
        this.importe = importe;
    }

    /** @return número de cuenta */
    public String getCuenta() {
        return cuenta;
    }

    /** @return importe de la transferencia */
    public double getImporte() {
        return importe;
    }

    /** @return true si la cuenta empieza por 1 (transferencia interna) */
    public boolean esInterna() {
        return cuenta.charAt(0) == Constantes.DIGITO_INTERNA;
    }

    /**
     * Devuelve la transferencia con el mismo formato que el fichero de entrada.
     *
     * @param delimitador carácter separador
     * @return línea del tipo 262198823;2755.23
     */
    public String aLinea(String delimitador) {
        return cuenta + delimitador + importe;
    }

    /**
     * Crea una transferencia a partir de una línea del fichero, comprobando su formato:
     *  - 2 campos separados por el delimitador,
     *  - cuenta de 9 dígitos que empieza por 1 o 2,
     *  - importe numérico mayor que 0.
     *
     * @param linea       línea leída del fichero
     * @param delimitador carácter separador
     * @return la transferencia o null si la línea tiene un formato incorrecto
     */
    public static Transferencia desdeLinea(String linea, String delimitador) {
        String[] campos = linea.trim().split(delimitador);
        if (campos.length != 2) {
            return null;
        }

        String cuenta = campos[0].trim();
        char primero = cuenta.isEmpty() ? ' ' : cuenta.charAt(0);
        if (cuenta.length() != Constantes.LONGITUD_CUENTA
                || (primero != Constantes.DIGITO_INTERNA && primero != Constantes.DIGITO_EXTERNA)) {
            return null;
        }

        try {
            Long.parseLong(cuenta); // si tiene algo que no sea un dígito salta la excepción
            double importe = Double.parseDouble(campos[1].trim());
            if (importe <= 0) {
                return null;
            }
            return new Transferencia(cuenta, importe);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}