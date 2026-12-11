package psp.nominas.principal;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.util.Scanner;

import psp.nominas.comun.Constantes;
import psp.nominas.comun.Utilidades;

/**
 * ApPrinc - Aplicación principal del pago de nóminas.
 *
 *  1. Pide al usuario: nombre del fichero, ruta, nº de transferencias y nº de hilos.
 *     Si en el nombre o la ruta se pulsa Enter, se usa el valor por defecto.
 *  2. Lanza la SubApProcFT pasándole los datos por ARGUMENTOS.
 *  3. Si el fichero de transferencias no existe, lanza la SubApGenFT
 *     pasándole los datos por su ENTRADA ESTÁNDAR.
 *  4. Si la SubApGenFT falla, informa al usuario y mata a la SubApProcFT.
 *  5. Muestra todo lo que escribe la SubApProcFT (incluido el informe final).
 *
 * Entrada: datos del usuario por teclado.
 * Salidas (código de finalización):
 *    0 -> terminó correctamente
 *   -1 -> falló el procesamiento del fichero (SubApProcFT)
 *   -2 -> falló la generación del fichero (SubApGenFT)
 *   -3 -> no se pudo lanzar alguno de los procesos hijos
 */
public class ApPrinc {

    /**
     * Método principal de la aplicación.
     *
     * @param args no se usan
     */
    public static void main(String[] args) {
        Scanner teclado = new Scanner(System.in);

        // ---------- 1. Pedir datos al usuario ----------
        System.out.print("Nombre del fichero de transferencias que se va a generar (Enter = "
                + Constantes.DEF_NOMBRE_FICHERO + "): ");
        String nombre = Utilidades.valorODefecto(teclado.nextLine(), Constantes.DEF_NOMBRE_FICHERO);

        System.out.print("Ubicación donde se creará (Enter = " + Constantes.DEF_RUTA + "): ");
        String ruta = Utilidades.valorODefecto(teclado.nextLine(), Constantes.DEF_RUTA);

        int numTransferencias = pedirNumero(teclado, "Número de transferencias a generar: ");
        int numHilos = pedirNumero(teclado, "Número de hilos que procesarán el fichero: ");

        // Ruta completa del ejecutable java que está usando esta aplicación.
        // Se usa en vez de "java" a secas por si java no está en el PATH del sistema.
        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";

        Process procesador = null;
        Process generador = null;
        Thread hiloLector = null;

        try {
            // ---------- 2. Lanzar la SubApProcFT (datos por argumentos) ----------
            // -Dfile.encoding y -Dstdout.encoding: el hijo escribe en UTF-8 (para las tildes)
            // -cp bin: carpeta donde Eclipse deja los .class
            ProcessBuilder pbProc = new ProcessBuilder(java,
                    "-Dfile.encoding=" + Constantes.CHARSET, "-Dstdout.encoding=" + Constantes.CHARSET,
                    "-cp", Constantes.CARPETA_CLASES, Constantes.CLASE_PROCESADOR,
                    ruta, nombre, String.valueOf(numTransferencias), String.valueOf(numHilos));
            pbProc.redirectErrorStream(true); // los errores llegan junto con la salida normal
            procesador = pbProc.start();

            // Un hilo aparte va mostrando lo que escribe la SubApProcFT,
            // porque el hilo principal tiene que estar pendiente de la SubApGenFT
            hiloLector = new Thread(new LectorSalida(procesador.getInputStream()));
            hiloLector.start();

            // ---------- 3. Lanzar la SubApGenFT (sólo si el fichero no existe) ----------
            File fichero = new File(ruta, nombre);
            if (fichero.exists()) {
                System.out.println("El fichero " + fichero + " ya existe, no se lanza la generación");
            } else {
                ProcessBuilder pbGen = new ProcessBuilder(java,
                        "-Dfile.encoding=" + Constantes.CHARSET, "-Dstdout.encoding=" + Constantes.CHARSET,
                        "-cp", Constantes.CARPETA_CLASES, Constantes.CLASE_GENERADOR);
                pbGen.inheritIO(); // su salida aparece directamente en nuestra consola...
                pbGen.redirectInput(ProcessBuilder.Redirect.PIPE); // ...pero su entrada se la damos nosotros
                generador = pbGen.start();

                // Le enviamos los datos por su entrada estándar, uno por línea
                PrintWriter haciaGenerador = new PrintWriter(new BufferedWriter(
                        new OutputStreamWriter(generador.getOutputStream(), Constantes.CHARSET)), true);
                haciaGenerador.println(ruta);
                haciaGenerador.println(nombre);
                haciaGenerador.println(numTransferencias);
                haciaGenerador.close();
            }

            // ---------- 4. Comprobar cómo ha acabado la SubApGenFT ----------
            if (generador != null) {
                int codigoGen = generador.waitFor();
                if (codigoGen != Constantes.GEN_OK) {
                    procesador.destroy(); // matamos a la SubApProcFT, que seguía esperando
                    procesador.waitFor();
                    hiloLector.join();
                    System.out.println("Error al generar el fichero de transferencias: "
                            + describirErrorGenerador(codigoGen) + " (código " + codigoGen + ")");
                    System.exit(Constantes.AP_ERROR_GENERADOR);
                }
            }

            // ---------- 5. Esperar a que termine la SubApProcFT ----------
            int codigoProc = procesador.waitFor();
            hiloLector.join(); // para asegurarnos de que se ha mostrado toda su salida
            if (codigoProc != Constantes.PROC_OK) {
                System.out.println("Error en el procesamiento del fichero de transferencias (código "
                        + codigoProc + ")");
                System.exit(Constantes.AP_ERROR_PROCESADOR);
            }

        } catch (IOException e) {
            System.out.println("No se pudo lanzar un proceso: " + e.getMessage());
            if (procesador != null) {
                procesador.destroy();
            }
            System.exit(Constantes.AP_ERROR_LANZAMIENTO);
        } catch (InterruptedException e) {
            System.out.println("La aplicación principal ha sido interrumpida");
            procesador.destroy();
            System.exit(Constantes.AP_ERROR_PROCESADOR);
        }

        System.exit(Constantes.AP_OK);
    }

    /**
     * Pide un número entero mayor que 0. Si no lo es, avisa y lo vuelve a pedir.
     *
     * @param teclado  Scanner para leer del teclado
     * @param pregunta texto que se muestra al usuario
     * @return el número introducido
     */
    private static int pedirNumero(Scanner teclado, String pregunta) {
        int numero = 0;
        while (numero <= 0) {
            System.out.print(pregunta);
            String texto = teclado.nextLine().trim();
            try {
                numero = Integer.parseInt(texto);
                if (numero <= 0) {
                    System.out.println("  El número debe ser mayor que 0");
                }
            } catch (NumberFormatException e) {
                System.out.println("  \"" + texto + "\" no es un número entero");
            }
        }
        return numero;
    }

    /**
     * Traduce el código de error de la SubApGenFT a un mensaje para el usuario.
     *
     * @param codigo código devuelto por la SubApGenFT
     * @return descripción del error
     */
    private static String describirErrorGenerador(int codigo) {
        switch (codigo) {
            case Constantes.GEN_ERROR_ALEATORIO:
                return "el fichero llegó con errores";
            case Constantes.GEN_ERROR_ES:
                return "error de entrada/salida al crear el fichero";
            case Constantes.GEN_ERROR_PARAMETROS:
                return "parámetros incorrectos";
            case Constantes.GEN_ERROR_YA_EXISTE:
                return "el fichero ya existía";
            default:
                return "error desconocido";
        }
    }
}