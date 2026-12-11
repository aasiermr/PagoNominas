package psp.nominas.procesador;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import psp.nominas.comun.Configuracion;
import psp.nominas.comun.Constantes;
import psp.nominas.comun.Utilidades;

/**
 * SubApProcFT - Sub-Aplicación de Procesamiento del Fichero de Transferencias.
 *
 * Simula un programa del banco que está siempre esperando (un demonio):
 *  1. Espera hasta que exista el fichero de transferencias y NO exista el de bloqueo.
 *  2. Lee el fichero a una colección (ArrayList de Transferencia), comprobando el formato.
 *  3. Calcula el saldo inicial: aleatorio(1500, 2700) x nº de transferencias.
 *  4. Procesa las transferencias con un pool de hilos (ExecutorService).
 *  5. Muestra el resumen general y el de cada hilo por la salida estándar
 *     (la ApPrinc lo lee y se lo enseña al usuario).
 *
 * Entrada: por argumentos -> ruta, nombre, nº de transferencias y nº de hilos.
 *          Si se ejecuta sin argumentos, los pide por teclado (para probarla sola).
 * Salidas (código de finalización):
 *   0 -> todo correcto
 *   1 -> parámetros incorrectos
 *   2 -> error al leer el fichero de transferencias
 *   3 -> el fichero tiene un formato erróneo
 *   4 -> el fichero está vacío
 *   5 -> error al crear los ficheros de salida
 *   6 -> el proceso ha sido interrumpido
 */
public class SubApProcFT {

    /**
     * Método principal de la SubApProcFT.
     *
     * @param args ruta, nombre del fichero, nº de transferencias y nº de hilos
     */
    public static void main(String[] args) {
        Configuracion config = new Configuracion();

        // ---------- 1. Parámetros ----------
        if (args.length < 4) {
            args = pedirParametros(); // ejecución aislada: se piden por teclado
        }
        String ruta = Utilidades.valorODefecto(args[0], Constantes.DEF_RUTA);
        String nombre = Utilidades.valorODefecto(args[1], Constantes.DEF_NOMBRE_FICHERO);
        int numTransferencias = 0;
        int numHilos = 0;
        try {
            numTransferencias = Integer.parseInt(args[2].trim());
            numHilos = Integer.parseInt(args[3].trim());
        } catch (NumberFormatException e) {
            System.out.println("El número de transferencias y el de hilos deben ser números enteros");
            System.exit(Constantes.PROC_ERROR_PARAMETROS);
        }
        if (numTransferencias <= 0 || numHilos <= 0) {
            System.out.println("El número de transferencias y el de hilos deben ser mayores que 0");
            System.exit(Constantes.PROC_ERROR_PARAMETROS);
        }

        File fichero = new File(ruta, nombre);
        File bloqueo = new File(ruta, config.getFicheroBloqueo());

        // ---------- 2. Esperar a que llegue el fichero ----------
        esperarFichero(fichero, bloqueo);
        System.out.println("Procesando el fichero de transferencias…");

        // ---------- 3. Leer el fichero a memoria ----------
        ArrayList<Transferencia> transferencias = new ArrayList<>();
        int codigo = leerFichero(fichero, config.getDelimitador(), transferencias);
        if (codigo != Constantes.PROC_OK) {
            System.exit(codigo);
        }
        if (transferencias.size() != numTransferencias) {
            // No se considera un error: se procesan las que tenga el fichero
            System.out.println("Aviso: se esperaban " + numTransferencias + " transferencias y el fichero tiene "
                    + transferencias.size());
        }

        // ---------- 4. Saldo inicial aleatorio ----------
        double aleatorio = Utilidades.redondear(
                ThreadLocalRandom.current().nextDouble(Constantes.SALDO_MIN, Constantes.SALDO_MAX));
        double saldoInicial = Utilidades.redondear(aleatorio * transferencias.size());

        // ---------- 5. Procesar con un pool de hilos ----------
        ArrayList<ProcesadorTransferencias> procesadores = new ArrayList<>();
        double saldoFinal = 0;

        // try-with-resources: los 3 ficheros se cierran al salir del try,
        // es decir, cuando todos los hilos ya han terminado
        try (BufferedWriter internas = new BufferedWriter(new FileWriter(new File(ruta, config.getFicheroInternas())));
             BufferedWriter externas = new BufferedWriter(new FileWriter(new File(ruta, config.getFicheroExternas())));
             BufferedWriter sinSaldo = new BufferedWriter(new FileWriter(new File(ruta, config.getFicheroSinSaldo())))) {

            Banco banco = new Banco(transferencias, saldoInicial, internas, externas, sinSaldo, config.getDelimitador());

            ExecutorService pool = Executors.newFixedThreadPool(numHilos);
            for (int i = 1; i <= numHilos; i++) {
                ProcesadorTransferencias p = new ProcesadorTransferencias(i, banco);
                procesadores.add(p);
                pool.execute(p);
            }
            pool.shutdown();                                 // no se admiten más tareas
            pool.awaitTermination(1, TimeUnit.HOURS);       // esperamos a que acaben todos los hilos

            saldoFinal = banco.getSaldo();

        } catch (IOException e) {
            System.out.println("Error al crear los ficheros de salida: " + e.getMessage());
            System.exit(Constantes.PROC_ERROR_ESCRITURA);
        } catch (InterruptedException e) {
            System.out.println("El procesamiento ha sido interrumpido");
            System.exit(Constantes.PROC_ERROR_INTERRUPCION);
        }

        System.out.println("Procesado el fichero de transferencias");

        // ---------- 6. Informe ----------
        mostrarResumen(saldoInicial, saldoFinal, procesadores);
        System.exit(Constantes.PROC_OK);
    }

    /**
     * Pide los 4 parámetros por teclado. Sólo se usa cuando la SubApProcFT
     * se ejecuta ella sola, sin argumentos.
     *
     * @return array con ruta, nombre, nº de transferencias y nº de hilos
     */
    private static String[] pedirParametros() {
        String[] preguntas = {"Ruta del fichero: ", "Nombre del fichero: ",
            "Número de transferencias: ", "Número de hilos: "};
        String[] respuestas = new String[4];
        BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in));
        try {
            for (int i = 0; i < preguntas.length; i++) {
                System.out.print(preguntas[i]);
                respuestas[i] = teclado.readLine();
                if (respuestas[i] == null) {
                    respuestas[i] = "";
                }
            }
        } catch (IOException e) {
            System.out.println("No se pudieron leer los parámetros");
            System.exit(Constantes.PROC_ERROR_PARAMETROS);
        }
        return respuestas;
    }

    /**
     * Espera indefinidamente hasta que exista el fichero de transferencias
     * y ya no exista el fichero de bloqueo. Lo comprueba cada segundo.
     *
     * @param fichero fichero de transferencias
     * @param bloqueo fichero de bloqueo
     */
    private static void esperarFichero(File fichero, File bloqueo) {
        boolean avisado = false;
        while (!fichero.exists() || bloqueo.exists()) {
            if (!avisado) {
                System.out.println("Esperando a que llegue el fichero de transferencias…");
                avisado = true;
            }
            try {
                Thread.sleep(Constantes.PROC_ESPERA_FICHERO_MS);
            } catch (InterruptedException e) {
                System.out.println("Interrumpido mientras esperaba el fichero");
                System.exit(Constantes.PROC_ERROR_INTERRUPCION);
            }
        }
        System.out.println("Ya llegó el fichero de transferencias…");
    }

    /**
     * Lee el fichero de transferencias y las guarda en la lista.
     * Las líneas en blanco se ignoran.
     *
     * @param fichero        fichero de transferencias
     * @param delimitador    carácter separador
     * @param transferencias lista donde se guardan las transferencias leídas
     * @return PROC_OK, PROC_ERROR_LECTURA, PROC_ERROR_FORMATO o PROC_ERROR_VACIO
     */
    private static int leerFichero(File fichero, String delimitador, ArrayList<Transferencia> transferencias) {
        try (BufferedReader lector = new BufferedReader(new FileReader(fichero))) {
            String linea;
            int numLinea = 0;
            while ((linea = lector.readLine()) != null) {
                numLinea++;
                if (linea.trim().isEmpty()) {
                    continue; // línea en blanco, se salta
                }
                Transferencia t = Transferencia.desdeLinea(linea, delimitador);
                if (t == null) {
                    System.out.println("El fichero de transferencias tiene un formato erróneo (línea "
                            + numLinea + ": \"" + linea + "\")");
                    return Constantes.PROC_ERROR_FORMATO;
                }
                transferencias.add(t);
            }
        } catch (IOException e) {
            System.out.println("Error al leer el fichero de transferencias: " + e.getMessage());
            return Constantes.PROC_ERROR_LECTURA;
        }

        if (transferencias.isEmpty()) {
            System.out.println("El fichero de transferencias está vacío, no hay nada que procesar");
            return Constantes.PROC_ERROR_VACIO;
        }
        return Constantes.PROC_OK;
    }

    /**
     * Muestra el resumen general y el resumen de cada procesador (hilo).
     *
     * @param saldoInicial saldo inicial de la cuenta
     * @param saldoFinal   saldo final de la cuenta
     * @param procesadores procesadores que ya han terminado
     */
    private static void mostrarResumen(double saldoInicial, double saldoFinal,
            ArrayList<ProcesadorTransferencias> procesadores) {
        // Totales: suma de lo que ha hecho cada procesador
        int procesadas = 0, internas = 0, externas = 0, sinSaldo = 0, pagadas = 0;
        double importeProcesado = 0, importePagado = 0;
        for (ProcesadorTransferencias p : procesadores) {
            procesadas += p.getProcesadas();
            internas += p.getInternas();
            externas += p.getExternas();
            sinSaldo += p.getSinSaldo();
            pagadas += p.getPagadas();
            importeProcesado = Utilidades.redondear(importeProcesado + p.getImporteProcesado());
            importePagado = Utilidades.redondear(importePagado + p.getImportePagado());
        }

        System.out.println();
        System.out.println("Resumen del procesamiento general:");
        System.out.println("  Saldo inicial de la cuenta: " + Utilidades.formatearDinero(saldoInicial));
        System.out.println("  Número de transferencias procesadas: " + procesadas);
        System.out.println("  Número de transferencias internas: " + internas);
        System.out.println("  Número de transferencias externas: " + externas);
        System.out.println("  Número de transferencias sin saldo: " + sinSaldo);
        System.out.println("  Número de transferencias pagadas: " + pagadas);
        System.out.println("  Importe total de las transferencias procesadas: " + Utilidades.formatearDinero(importeProcesado));
        System.out.println("  Importe total de las transferencias pagadas: " + Utilidades.formatearDinero(importePagado));
        System.out.println("  Saldo final de la cuenta: " + Utilidades.formatearDinero(saldoFinal));

        for (ProcesadorTransferencias p : procesadores) {
            System.out.println();
            System.out.println("Resumen del procesamiento del procesador " + p.getNumero()
                    + " (hilo " + p.getNumero() + "):");
            System.out.println("  Número de transferencias procesadas: " + p.getProcesadas());
            System.out.println("  Número de transferencias internas: " + p.getInternas());
            System.out.println("  Número de transferencias externas: " + p.getExternas());
            System.out.println("  Número de transferencias sin saldo: " + p.getSinSaldo());
            System.out.println("  Número de transferencias pagadas: " + p.getPagadas());
            System.out.println("  Importe de las transferencias procesadas: " + Utilidades.formatearDinero(p.getImporteProcesado()));
            System.out.println("  Importe total de las transferencias pagadas: " + Utilidades.formatearDinero(p.getImportePagado()));
        }
    }
}