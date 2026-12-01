package pe.gob.jnj.otigd.sgd;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Prueba de humo del cliente web (hallazgos T4 y C8): la interfaz se sirve completa desde el propio servidor,
 * sin CDN ni recursos externos, y respeta las reglas del cliente (sin HTML con datos ni manejadores en línea).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class FrontendEstaticoTest {

    private static final Path STATIC = Path.of("src", "main", "resources", "static");
    private static final Pattern RECURSO_HTML = Pattern.compile("(?:src|href)=\"(/[^\"#?]*)\"");
    private static final Pattern IMPORT_JS = Pattern.compile("from\\s+'\\./([\\w-]+\\.js)'");
    private static final Pattern URL_CSS = Pattern.compile("url\\(['\"]?\\.\\./([^'\")]+)['\"]?\\)");
    // Los espacios de nombres SVG y XLink son identificadores, no recursos que se descarguen.
    private static final Pattern URL_EXTERNA = Pattern.compile("https?://(?!www\\.w3\\.org/(?:2000/svg|1999/xlink))[^\\s'\"<>)]+");
    // Bibliotecas de terceros servidas localmente (driver.js, recorrido guiado). Se revisan sus URL, pero no
    // la regla de innerHTML: driver.js la usa internamente y el cliente solo le entrega textos fijos, que
    // además reemplaza con textContent (js/recorrido.js).
    private static final Path VENDOR = STATIC.resolve("vendor");

    @Autowired
    private MockMvc mockMvc;

    private MvcResult servir(String ruta) throws Exception {
        return mockMvc.perform(get(ruta)).andReturn();
    }

    private static String leer(Path archivo) throws IOException {
        return Files.readString(archivo, StandardCharsets.UTF_8);
    }

    private static List<Path> archivosCliente() throws IOException {
        try (Stream<Path> rutas = Files.walk(STATIC)) {
            return rutas.filter(Files::isRegularFile)
                    .filter(p -> p.toString().matches(".*\\.(html|css|js|svg)$"))
                    .toList();
        }
    }

    @Test
    @DisplayName("FE01: la página de inicio y todos los recursos que enlaza responden 200 desde el propio servidor")
    void indexYRecursosLocales() throws Exception {
        // "/" reenvía a index.html (página de bienvenida de Spring); MockMvc no sigue el reenvío.
        MvcResult inicio = servir("/");
        assertThat(inicio.getResponse().getStatus()).isEqualTo(200);
        assertThat(inicio.getResponse().getForwardedUrl()).isEqualTo("index.html");

        MvcResult index = servir("/index.html");
        assertThat(index.getResponse().getStatus()).isEqualTo(200);
        String html = index.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("<script type=\"module\" src=\"/js/main.js\">", "/css/app.css");

        Set<String> rutas = new LinkedHashSet<>();
        Matcher m = RECURSO_HTML.matcher(html);
        while (m.find()) {
            rutas.add(m.group(1));
        }
        assertThat(rutas).contains("/css/app.css", "/js/main.js", "/favicon.svg");
        for (String ruta : rutas) {
            assertThat(servir(ruta).getResponse().getStatus()).as("GET %s", ruta).isEqualTo(200);
        }
    }

    @Test
    @DisplayName("FE02: cada módulo importado por el JS y cada fuente referida por el CSS responde 200")
    void modulosYFuentes() throws Exception {
        List<String> rutas = new ArrayList<>();
        try (Stream<Path> modulos = Files.list(STATIC.resolve("js"))) {
            for (Path js : modulos.toList()) {
                Matcher m = IMPORT_JS.matcher(leer(js));
                while (m.find()) {
                    rutas.add("/js/" + m.group(1));
                }
            }
        }
        Matcher m = URL_CSS.matcher(leer(STATIC.resolve("css/app.css")));
        while (m.find()) {
            rutas.add("/" + m.group(1));
        }
        assertThat(rutas).contains("/js/api.js", "/js/ui.js", "/fonts/public-sans-latin-wght-normal.woff2");
        for (String ruta : rutas) {
            MvcResult r = servir(ruta);
            assertThat(r.getResponse().getStatus()).as("GET %s", ruta).isEqualTo(200);
            assertThat(r.getResponse().getContentAsByteArray()).as("contenido de %s", ruta).isNotEmpty();
        }
    }

    @Test
    @DisplayName("FE03: el cliente no referencia URL externas ni usa innerHTML, manejadores ni estilos en línea")
    void sinRecursosExternosNiHtmlEnLinea() throws Exception {
        List<String> hallazgos = new ArrayList<>();
        for (Path archivo : archivosCliente()) {
            String texto = leer(archivo);
            Matcher externa = URL_EXTERNA.matcher(texto);
            while (externa.find()) {
                hallazgos.add(archivo + ": URL externa " + externa.group());
            }
            if (archivo.toString().endsWith(".js") && !archivo.startsWith(VENDOR) && texto.contains("innerHTML")) {
                hallazgos.add(archivo + ": usa innerHTML");
            }
            if (archivo.toString().endsWith(".html")) {
                if (Pattern.compile("\\son[a-z]+=\"").matcher(texto).find()) {
                    hallazgos.add(archivo + ": manejador de eventos en línea");
                }
                if (Pattern.compile("\\sstyle=\"|<style").matcher(texto).find()) {
                    hallazgos.add(archivo + ": estilos en línea (bloqueados por la CSP)");
                }
                if (Pattern.compile("<script(?![^>]*\\ssrc=)[^>]*>").matcher(texto).find()) {
                    hallazgos.add(archivo + ": script en línea (bloqueado por la CSP)");
                }
            }
        }
        assertThat(hallazgos).isEmpty();
    }
}
