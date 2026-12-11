package psp.nominas.generador;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.ThreadLocalRandom;

import psp.nominas.comun.Configuracion;
import psp.nominas.comun.Constantes;
import psp.nominas.comun.Utilidades;

/**
 * SubApGenFT - Sub-Aplicación de Generación del Fichero de Transferencias.
 *
 * Simula que llega al banco el fichero de transferencias de la empresa:
 *  1. Espera un tiempo aleatorio entre 1 y 5 segundos.
 *  2. Con un 30 % de probabilidad simula que el fichero llegó con errores y termina.
 *  3. Lee de su entrada estándar: ruta, nombre del fichero y nº de transferencias.
 *  4. Crea el fichero de bloqueo, escribe el fichero de transferencias
 *     y borra el fichero de bloqueo.
 *
 * Entrada (stdin, una línea cada dato): ruta, nombre y nº de transferencias.
 * Salidas (código de finalización):
 *   0 -> fichero generado correctamente
 *   1 -> error simulado (fichero generado con errores, 30 %)
 *   2 -> error de entrada/salida al crear el fichero
 *   3 -> parámetros incorrectos
 *   4 -> el fichero ya existía (no se genera)
 */
public class SubApGenFT {

    /**
     * Método principal de la SubApGenFT.
     *
     * @param args no se usan, los datos llegan por la entrada estándar
     */
    public static void main(String[] args) {
        Configuracion config = new Configuracion();

        // 1. Espera aleatoria entre 1 y 5 segundos (el +1 es porque el máximo no está incluido)
        esperar(ThreadLocalRandom.current().nextInt(Constantes.GEN_ESPERA_MIN_MS, Constantes.GEN_ESPERA_MAX_MS + 1));

        // 2. Simulamos un fichero con errores: número aleatorio entre 1 y 100
        int aleatorio = ThreadLocalRandom.current().nextInt(1, 101);
        if (aleatorio <= Constantes.GEN_PROBABILIDAD_ERROR) {
            System.out.println("[SubApGenFT] El fichero de transferencias se ha generado con errores (aleatorio = "
                    + aleatorio + ")");
            System.exit(Constantes.GEN_ERROR_ALEATORIO);
        }

        // 3. Leemos los parámetros de la entrada estándar
        String ruta = "";
        String nombre = "";
        int numTransferencias = 0;
        try {
            BufferedReader entrada = new BufferedReader(new InputStreamReader(System.in, Constantes.CHARSET));
            ruta = Utilidades.valorODefecto(entrada.readLine(), Constantes.DEF_RUTA);
            nombre = Utilidades.valorODefecto(entrada.readLine(), Constantes.DEF_NOMBRE_FICHERO);
            numTransferencias = Integer.parseInt(entrada.readLine().trim());
        } catch (Exception e) {
            // IOException, NumberFormatException o NullPointerException si falta la línea
            System.out.println("[SubApGenFT] Parámetros incorrectos");
            System.exit(Constantes.GEN_ERROR_PARAMETROS);
        }
        if (numTransferencias < 0) {
            System.out.println("[SubApGenFT] El número de transferencias no puede ser negativo");
            System.exit(Constantes.GEN_ERROR_PARAMETROS);
        }

        File fichero = new File(ruta, nombre);
        File bloqueo = new File(ruta, config.getFicheroBloqueo());

        // El fichero sólo se genera si no existe
        if (fichero.exists()) {
            System.out.println("[SubApGenFT] El fichero " + fichero + " ya existe, no se genera");
            System.exit(Constantes.GEN_ERROR_YA_EXISTE);
        }

        // 4. Generamos el fichero protegido por el fichero de bloqueo
        int codigo = generarFichero(fichero, bloqueo, numTransferencias, config.getDelimitador());
        System.exit(codigo);
    }

    /**
     * Genera el fichero de transferencias. El orden es importante:
     * crear el bloqueo -> escribir las transferencias -> borrar el bloqueo.
     * Así la SubApProcFT nunca ve el fichero de transferencias a medio escribir.
     *
     * @param fichero     fichero de transferencias a crear
     * @param bloqueo     fichero de bloqueo
     * @param numero      número de transferencias a generar
     * @param delimitador carácter que separa la cuenta y el importe
     * @return GEN_OK si todo fue bien o GEN_ERROR_ES si hubo un error de E/S
     */
    private static int generarFichero(File fichero, File bloqueo, int numero, String delimitador) {
        // Si la carpeta indicada no existe, se crea
        File carpeta = fichero.getAbsoluteFile().getParentFile();
        if (carpeta != null && !carpeta.exists()) {
            carpeta.mkdirs();
        }

        try {
            bloqueo.createNewFile(); // primero el bloqueo

            try (BufferedWriter escritor = new BufferedWriter(new FileWriter(fichero))) {
                for (int i = 0; i < numero; i++) {
                    escritor.write(generarCuenta() + delimitador + generarImporte());
                    escritor.newLine();
                    esperar(Constantes.GEN_ESPERA_ENTRE_TRANSFERENCIAS_MS);
                }
            }

            bloqueo.delete(); // a partir de aquí la SubApProcFT ya puede leer el fichero
            System.out.println("[SubApGenFT] Fichero " + fichero + " generado con " + numero + " transferencias");
            return Constantes.GEN_OK;

        } catch (IOException e) {
            System.out.println("[SubApGenFT] Error de E/S al generar el fichero: " + e.getMessage());
            // Se borra el fichero a medio hacer y después el bloqueo
            fichero.delete();
            bloqueo.delete();
            return Constantes.GEN_ERROR_ES;
        }
    }

    /**
     * Genera un número de cuenta de 9 dígitos: el primero es 1 o 2 (al azar)
     * y los otros 8 van de 10000000 a 99999999.
     *
     * @return número de cuenta, ej. "135792458"
     */
    private static String generarCuenta() {
        int primerDigito = ThreadLocalRandom.current().nextInt(1, 3); // 1 o 2
        int resto = ThreadLocalRandom.current().nextInt(Constantes.CUENTA_MIN, Constantes.CUENTA_MAX + 1);
        return "" + primerDigito + resto;
    }

    /**
     * Genera un importe aleatorio entre 1500 y 3000 con 2 decimales.
     *
     * @return importe, ej. 2755.23
     */
    private static double generarImporte() {
        double importe = ThreadLocalRandom.current().nextDouble(Constantes.IMPORTE_MIN, Constantes.IMPORTE_MAX);
        return Utilidades.redondear(importe);
    }

    /**
     * Duerme el hilo actual los milisegundos indicados.
     *
     * @param ms milisegundos de espera
     */
    private static void esperar(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}