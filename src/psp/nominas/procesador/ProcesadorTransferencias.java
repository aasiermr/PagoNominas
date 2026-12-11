package psp.nominas.procesador;

import psp.nominas.comun.Constantes;
import psp.nominas.comun.Utilidades;

/**
 * Tarea que ejecuta cada hilo del pool. Va pidiendo transferencias al Banco
 * (objeto compartido) y las procesa hasta que no quedan más.
 *
 * Cada procesador lleva sus propias cuentas. Esos contadores sólo los cambia
 * su propio hilo, por eso no hace falta sincronizarlos. El hilo principal los
 * lee cuando todos los hilos ya han terminado.
 *
 * Parámetros: número del procesador y el objeto Banco compartido.
 * Salidas: estadísticas del procesador a través de los getters.
 */
public class ProcesadorTransferencias implements Runnable {

    private int numero;
    private Banco banco;

    // Cuentas que lleva este procesador
    private int internas = 0;
    private int externas = 0;
    private int sinSaldo = 0;
    private double importeProcesado = 0;  // incluye las que no se pudieron pagar
    private double importePagado = 0;     // sólo las pagadas

    /**
     * Constructor.
     *
     * @param numero número del procesador (1, 2, 3...)
     * @param banco  objeto compartido por todos los hilos
     */
    public ProcesadorTransferencias(int numero, Banco banco) {
        this.numero = numero;
        this.banco = banco;
    }

    /**
     * Código que ejecuta el hilo: pide una transferencia, la procesa y repite
     * hasta que el Banco devuelve null (no quedan transferencias).
     */
    @Override
    public void run() {
        Transferencia t = banco.siguienteTransferencia();
        while (t != null) {
            if (t.esInterna()) {
                // Simula las validaciones del banco. El sleep está FUERA de los métodos
                // synchronized del Banco para no tener bloqueados al resto de hilos.
                try {
                    Thread.sleep(Constantes.PROC_RETARDO_INTERNA_MS);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }

            boolean pagada = banco.pagar(t);

            // El importe se cuenta como procesado aunque no haya saldo
            importeProcesado = Utilidades.redondear(importeProcesado + t.getImporte());
            if (!pagada) {
                sinSaldo++;
            } else {
                importePagado = Utilidades.redondear(importePagado + t.getImporte());
                if (t.esInterna()) {
                    internas++;
                } else {
                    externas++;
                }
            }

            t = banco.siguienteTransferencia();
        }
    }

    /** @return número del procesador */
    public int getNumero() {
        return numero;
    }

    /** @return nº de transferencias internas pagadas */
    public int getInternas() {
        return internas;
    }

    /** @return nº de transferencias externas pagadas */
    public int getExternas() {
        return externas;
    }

    /** @return nº de transferencias sin saldo */
    public int getSinSaldo() {
        return sinSaldo;
    }

    /** @return nº total de transferencias procesadas */
    public int getProcesadas() {
        return internas + externas + sinSaldo;
    }

    /** @return nº de transferencias pagadas */
    public int getPagadas() {
        return internas + externas;
    }

    /** @return suma de los importes procesados */
    public double getImporteProcesado() {
        return importeProcesado;
    }

    /** @return suma de los importes pagados */
    public double getImportePagado() {
        return importePagado;
    }
}