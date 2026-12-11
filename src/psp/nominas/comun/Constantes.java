package psp.nominas.comun;

/**
 * Clase que agrupa todas las constantes de la aplicación "Pago de nóminas".
 * La usan la ApPrinc, la SubApGenFT y la SubApProcFT.
 *
 * Parámetros: ninguno.
 * Salidas: ninguna (sólo contiene constantes).
 */
public class Constantes {

    // ----------------- Fichero de propiedades -----------------
    public static final String FICHERO_PROPIEDADES = "transferencias.properties";

    // Claves del fichero de propiedades
    public static final String PROP_FICHERO_INTERNAS = "fichero.internas";
    public static final String PROP_FICHERO_EXTERNAS = "fichero.externas";
    public static final String PROP_FICHERO_SIN_SALDO = "fichero.sinsaldo";
    public static final String PROP_FICHERO_BLOQUEO = "fichero.bloqueo";
    public static final String PROP_DELIMITADOR = "delimitador";

    // Valores por defecto si no se puede leer el fichero de propiedades
    public static final String DEF_FICHERO_INTERNAS = "transferencias_internas.txt";
    public static final String DEF_FICHERO_EXTERNAS = "transferencias_externas.txt";
    public static final String DEF_FICHERO_SIN_SALDO = "transferencias_sin_saldo.txt";
    public static final String DEF_FICHERO_BLOQUEO = "transferencias.bloqueo";
    public static final String DEF_DELIMITADOR = ";";

    // Valores por defecto si el usuario pulsa Enter sin escribir nada
    public static final String DEF_NOMBRE_FICHERO = "transfer_data";
    public static final String DEF_RUTA = "./";

    // Juego de caracteres para la comunicación entre procesos
    public static final String CHARSET = "UTF-8";

    // ----------------- Lanzamiento de los procesos hijos -----------------
    // Carpeta donde Eclipse deja los .class compilados
    public static final String CARPETA_CLASES = "bin";
    public static final String CLASE_GENERADOR = "psp.nominas.generador.SubApGenFT";
    public static final String CLASE_PROCESADOR = "psp.nominas.procesador.SubApProcFT";

    // ----------------- SubApGenFT -----------------
    public static final int GEN_ESPERA_MIN_MS = 1000;            // espera inicial mínima (1 s)
    public static final int GEN_ESPERA_MAX_MS = 5000;            // espera inicial máxima (5 s)
    public static final int GEN_PROBABILIDAD_ERROR = 30;         // aleatorio <= 30 -> error
    public static final int GEN_ESPERA_ENTRE_TRANSFERENCIAS_MS = 10;
    public static final int CUENTA_MIN = 10000000;               // 8 últimos dígitos de la cuenta
    public static final int CUENTA_MAX = 99999999;
    public static final double IMPORTE_MIN = 1500.0;             // importe de la nómina
    public static final double IMPORTE_MAX = 3000.0;

    // ----------------- SubApProcFT -----------------
    public static final int PROC_ESPERA_FICHERO_MS = 1000;       // cada cuánto se mira si llegó el fichero
    public static final int PROC_RETARDO_INTERNA_MS = 1000;      // validaciones de una transferencia interna
    public static final double SALDO_MIN = 1500.0;               // saldo = aleatorio(1500, 2700) x nº transf.
    public static final double SALDO_MAX = 2700.0;
    public static final int LONGITUD_CUENTA = 9;
    public static final char DIGITO_INTERNA = '1';
    public static final char DIGITO_EXTERNA = '2';

    // ----------------- Códigos de salida -----------------
    // ApPrinc
    public static final int AP_OK = 0;
    public static final int AP_ERROR_PROCESADOR = -1;
    public static final int AP_ERROR_GENERADOR = -2;
    public static final int AP_ERROR_LANZAMIENTO = -3;

    // SubApGenFT
    public static final int GEN_OK = 0;
    public static final int GEN_ERROR_ALEATORIO = 1;
    public static final int GEN_ERROR_ES = 2;
    public static final int GEN_ERROR_PARAMETROS = 3;
    public static final int GEN_ERROR_YA_EXISTE = 4;

    // SubApProcFT
    public static final int PROC_OK = 0;
    public static final int PROC_ERROR_PARAMETROS = 1;
    public static final int PROC_ERROR_LECTURA = 2;
    public static final int PROC_ERROR_FORMATO = 3;
    public static final int PROC_ERROR_VACIO = 4;
    public static final int PROC_ERROR_ESCRITURA = 5;
    public static final int PROC_ERROR_INTERRUPCION = 6;
}