package psp.nominas.comun;

/**
 * Métodos de ayuda que usan las tres aplicaciones.
 *
 * Parámetros: ninguno.
 * Salidas: ninguna (sólo métodos estáticos).
 */
public class Utilidades {

    /**
     * Si el texto está vacío (el usuario pulsó Enter) devuelve el valor por defecto.
     *
     * @param texto      texto introducido
     * @param porDefecto valor a usar si el texto está vacío
     * @return el texto sin espacios a los lados o el valor por defecto
     */
    public static String valorODefecto(String texto, String porDefecto) {
        if (texto == null || texto.trim().isEmpty()) {
            return porDefecto;
        }
        return texto.trim();
    }

    /**
     * Redondea una cantidad de dinero a 2 decimales.
     * Ej. 2755.2349 -> 2755.23
     * Se usa después de cada suma o resta porque los double acumulan
     * pequeños errores (0.1 + 0.2 = 0.30000000000000004).
     *
     * @param cantidad cantidad a redondear
     * @return cantidad con 2 decimales
     */
    public static double redondear(double cantidad) {
        return Math.round(cantidad * 100) / 100.0;
    }

    /**
     * Da formato a una cantidad de dinero para mostrarla al usuario.
     * Ej. 227377.99 -> "227.377,99" (en un equipo configurado en español)
     *
     * @param cantidad cantidad a mostrar
     * @return texto con separador de miles y 2 decimales
     */
    public static String formatearDinero(double cantidad) {
        return String.format("%,.2f", cantidad);
    }
}