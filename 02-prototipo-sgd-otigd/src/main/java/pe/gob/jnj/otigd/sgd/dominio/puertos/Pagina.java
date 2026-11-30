package pe.gob.jnj.otigd.sgd.dominio.puertos;

import java.util.List;

/**
 * Resultado paginado devuelto por los puertos de consulta, sin depender de Spring Data.
 */
public record Pagina<T>(List<T> contenido, int pagina, int tamano, long total) {
    public Pagina {
        contenido = List.copyOf(contenido);
    }
}
