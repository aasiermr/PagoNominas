package psp.nominas.procesador;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.ArrayList;

import psp.nominas.comun.Utilidades;

/**
 * Objeto compartido por todos los hilos (la "ClaseCompartida" del modelo
 * productor-consumidor visto en clase).
 *
 * Guarda:
 *  - la colección de transferencias y la posición de la siguiente a procesar,
 *  - el saldo de la cuenta de la empresa,
 *  - los 3 ficheros de salida (internas, externas y sin saldo).
 *
 * Los métodos son synchronized: sólo un hilo a la vez puede ejecutarlos
 * (todos usan el monitor del mismo objeto Banco). Así:
 *  - una transferencia nunca se entrega a dos hilos,
 *  - el saldo nunca lo modifican dos hilos a la vez.
 *
 * Parámetros: transferencias, saldo inicial, ficheros de salida y delimitador.
 * Salidas: siguiente transferencia, si se ha podido pagar y el saldo.
 */
public class Banco {

    private ArrayList<Transferencia> transferencias;
    private int siguiente = 0;   // posición de la siguiente transferencia a repartir
    private double saldo;        // saldo de la cuenta de la empresa
    private BufferedWriter internas;
    private BufferedWriter externas;
    private BufferedWriter sinSaldo;
    private String delimitador;

    /**
     * Constructor.
     *
     * @param transferencias todas las transferencias leídas del fichero
     * @param saldo          saldo inicial de la cuenta de la empresa
     * @param internas       fichero de transferencias internas
     * @param externas       fichero de transferencias externas
     * @param sinSaldo       fichero de transferencias sin saldo
     * @param delimitador    carácter separador para los ficheros de salida
     */
    public Banco(ArrayList<Transferencia> transferencias, double saldo, BufferedWriter internas,
            BufferedWriter externas, BufferedWriter sinSaldo, String delimitador) {
        this.transferencias = transferencias;
        this.saldo = saldo;
        this.internas = internas;
        this.externas = externas;
        this.sinSaldo = sinSaldo;
        this.delimitador = delimitador;
    }

    /**
     * Devuelve la siguiente transferencia pendiente.
     * Al ser synchronized, dos hilos no pueden coger la misma transferencia.
     *
     * @return la siguiente transferencia o null si ya no quedan
     */
    public synchronized Transferencia siguienteTransferencia() {
        if (siguiente >= transferencias.size()) {
            return null;
        }
        Transferencia t = transferencias.get(siguiente);
        siguiente++;
        return t;
    }

    /**
     * Intenta pagar una transferencia:
     *  - si hay saldo, lo resta y la escribe en el fichero de internas o externas,
     *  - si no hay saldo, la escribe en el fichero de sin saldo.
     * Comprobar el saldo, restarlo y escribir se hace todo dentro del mismo
     * método synchronized para que ningún otro hilo se cuele en medio.
     *
     * @param t transferencia a pagar
     * @return true si se ha pagado, false si no había saldo
     */
    public synchronized boolean pagar(Transferencia t) {
        boolean pagada = false;
        try {
            if (saldo >= t.getImporte()) {
                saldo = Utilidades.redondear(saldo - t.getImporte());
                pagada = true;
                if (t.esInterna()) {
                    internas.write(t.aLinea(delimitador));
                    internas.newLine();
                } else {
                    externas.write(t.aLinea(delimitador));
                    externas.newLine();
                }
            } else {
                sinSaldo.write(t.aLinea(delimitador));
                sinSaldo.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error al escribir la transferencia " + t.getCuenta() + ": " + e.getMessage());
        }
        return pagada;
    }

    /** @return saldo actual de la cuenta de la empresa */
    public synchronized double getSaldo() {
        return saldo;
    }
}