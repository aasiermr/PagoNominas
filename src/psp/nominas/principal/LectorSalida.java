package psp.nominas.principal;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import psp.nominas.comun.Constantes;

/**
 * Tarea que lee línea a línea la salida de un proceso hijo y la muestra
 * por la consola de la ApPrinc.
 *
 * Se ejecuta en un hilo aparte porque, mientras tanto, la ApPrinc tiene que
 * estar pendiente de la SubApGenFT (y matar a la SubApProcFT si aquella falla).
 *
 * Parámetros: el InputStream del proceso hijo (proceso.getInputStream()).
 * Salidas: las líneas leídas, por System.out.
 */
public class LectorSalida implements Runnable {

    private InputStream flujo;

    /**
     * Constructor.
     *
     * @param flujo salida del proceso hijo que hay que leer
     */
    public LectorSalida(InputStream flujo) {
        this.flujo = flujo;
    }

    /**
     * Lee hasta que el flujo se acaba, que es cuando el proceso hijo termina
     * (o lo matamos). Se lee en UTF-8, que es como escriben los hijos.
     */
    @Override
    public void run() {
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(flujo, Constantes.CHARSET))) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                System.out.println(linea);
            }
        } catch (IOException e) {
            // Es normal si el proceso hijo se destruye mientras leemos
        }
    }
}