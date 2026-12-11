package psp.nominas.comun;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Properties;

/**
 * Lee el fichero transferencias.properties con los nombres de los ficheros
 * de salida, el del fichero de bloqueo y el carácter delimitador.
 *
 * Si el fichero no existe o le falta alguna clave, se usan los valores por
 * defecto de la clase Constantes.
 *
 * Parámetros: ninguno (el fichero se busca en el directorio de trabajo).
 * Salidas: cada getter devuelve un valor de la configuración.
 */
public class Configuracion {

    private Properties propiedades = new Properties();

    /**
     * Constructor: carga el fichero de propiedades.
     * Se lee en UTF-8 para que no haya problemas con las tildes.
     */
    public Configuracion() {
        try (InputStreamReader lector = new InputStreamReader(
                new FileInputStream(Constantes.FICHERO_PROPIEDADES), Constantes.CHARSET)) {
            propiedades.load(lector);
        } catch (IOException e) {
            // No es grave: se usarán los valores por defecto
            System.out.println("Aviso: no se pudo leer " + Constantes.FICHERO_PROPIEDADES
                    + ", se usan los valores por defecto.");
        }
    }

    /** @return nombre del fichero de transferencias internas */
    public String getFicheroInternas() {
        return propiedades.getProperty(Constantes.PROP_FICHERO_INTERNAS, Constantes.DEF_FICHERO_INTERNAS);
    }

    /** @return nombre del fichero de transferencias externas */
    public String getFicheroExternas() {
        return propiedades.getProperty(Constantes.PROP_FICHERO_EXTERNAS, Constantes.DEF_FICHERO_EXTERNAS);
    }

    /** @return nombre del fichero de transferencias sin saldo */
    public String getFicheroSinSaldo() {
        return propiedades.getProperty(Constantes.PROP_FICHERO_SIN_SALDO, Constantes.DEF_FICHERO_SIN_SALDO);
    }

    /** @return nombre del fichero de bloqueo */
    public String getFicheroBloqueo() {
        return propiedades.getProperty(Constantes.PROP_FICHERO_BLOQUEO, Constantes.DEF_FICHERO_BLOQUEO);
    }

    /** @return carácter delimitador entre la cuenta y el importe */
    public String getDelimitador() {
        return propiedades.getProperty(Constantes.PROP_DELIMITADOR, Constantes.DEF_DELIMITADOR);
    }
}