package pe.gob.jnj.otigd.sgd.configuracion;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import pe.gob.jnj.otigd.sgd.dominio.eventos.ISujetoDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.eventos.PublicadorEventosDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.puertos.INotificador;
import pe.gob.jnj.otigd.sgd.dominio.reglas.CalendarioLaboral;
import pe.gob.jnj.otigd.sgd.dominio.reglas.IReglaDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorPrioridad;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorTipo;
import pe.gob.jnj.otigd.sgd.dominio.reglas.SelectorEstrategiaDerivacion;
import pe.gob.jnj.otigd.sgd.infraestructura.auditoria.BitacoraAuditoriaObserver;
import pe.gob.jnj.otigd.sgd.infraestructura.notificaciones.NotificadorBandejaObserver;
import pe.gob.jnj.otigd.sgd.presentacion.InterceptorSesion;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Módulo de configuración que compone los puertos, estrategias (Strategy), observadores (Observer),
 * concurrencia (RNF08) y la protección transversal de la API (RNF01).
 */
@Configuration
@EnableScheduling
public class ConfiguracionArquitectura implements WebMvcConfigurer {

    public static final String ATRIBUTO_CORRELACION = "correlationId";
    public static final String CABECERA_CORRELACION = "X-Correlation-Id";
    private static final Pattern CORRELACION_VALIDA = Pattern.compile("[A-Za-z0-9-]{1,64}");

    private final ObjectProvider<InterceptorSesion> interceptorSesion;

    public ConfiguracionArquitectura(ObjectProvider<InterceptorSesion> interceptorSesion) {
        this.interceptorSesion = interceptorSesion;
    }

    /**
     * Reloj único del sistema (B10): todas las fechas de negocio se calculan en hora de Lima.
     */
    @Bean
    public Clock clock(@Value("${sgd.zona-horaria:America/Lima}") String zonaHoraria) {
        return Clock.system(ZoneId.of(zonaHoraria));
    }

    /**
     * Metadatos de la documentación OpenAPI (solo perfil dev): título del contrato v2 y la cabecera de sesión.
     */
    @Bean
    @Profile("dev")
    public OpenAPI documentacionApi() {
        return new OpenAPI()
                .info(new Info().title("SGD-OTIGD API v2 (CU03, CU04, CU11)").version("2.0")
                        .description("Prototipo académico. Detalle y ejemplos en docs/API_V2.md."))
                .components(new Components().addSecuritySchemes("sesion", new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER).name(InterceptorSesion.CABECERA_TOKEN)))
                .addSecurityItem(new SecurityRequirement().addList("sesion"));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptorSesion.getObject())
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login");
    }

    /**
     * Cabeceras de seguridad (B17) e identificador de correlación para trazar errores (ProblemDetail).
     */
    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> filtroCabecerasSeguridad() {
        OncePerRequestFilter filtro = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                String recibido = request.getHeader(CABECERA_CORRELACION);
                String correlacion = recibido != null && CORRELACION_VALIDA.matcher(recibido).matches()
                        ? recibido : UUID.randomUUID().toString();
                request.setAttribute(ATRIBUTO_CORRELACION, correlacion);
                response.setHeader(CABECERA_CORRELACION, correlacion);

                String ruta = request.getRequestURI();
                boolean herramientaDev = ruta.startsWith("/h2-console") || ruta.startsWith("/swagger-ui") || ruta.startsWith("/v3/api-docs");
                if (!herramientaDev) {
                    response.setHeader("Content-Security-Policy",
                            "default-src 'self'; script-src 'self'; object-src 'none'; base-uri 'self'; "
                                    + "frame-ancestors 'none'; form-action 'self'; img-src 'self' data:");
                    response.setHeader("X-Frame-Options", "DENY");
                }
                response.setHeader("X-Content-Type-Options", "nosniff");
                response.setHeader("Referrer-Policy", "same-origin");

                MDC.put(ATRIBUTO_CORRELACION, correlacion);
                try {
                    chain.doFilter(request, response);
                } finally {
                    MDC.remove(ATRIBUTO_CORRELACION);
                }
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> registro = new FilterRegistrationBean<>(filtro);
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE);
        registro.addUrlPatterns("/*");
        return registro;
    }

    /**
     * Pool de notificaciones (RNF08). Si la cola acotada se llena, la tarea se ejecuta en el hilo que la envió
     * (CallerRunsPolicy) en lugar de lanzar RejectedExecutionException dentro de la derivación (B14).
     * Los hilos no son daemon: el apagado ordenado lo hace apagadoOrdenadoNotificaciones.
     */
    @Bean(name = "notificacionExecutor", destroyMethod = "")
    public ThreadPoolExecutor threadPoolExecutor(
            @Value("${sgd.concurrencia.core-pool-size:10}") int corePoolSize,
            @Value("${sgd.concurrencia.max-pool-size:50}") int maxPoolSize) {
        AtomicInteger secuencia = new AtomicInteger();
        return new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(200),
                r -> new Thread(r, "otigd-notif-" + secuencia.incrementAndGet()),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    /**
     * Apagado ordenado del pool (B14): deja de aceptar tareas y espera a que terminen las notificaciones en curso.
     * Depende del notificador para destruirse antes que él y que la persistencia que usa.
     */
    @Bean
    public DisposableBean apagadoOrdenadoNotificaciones(
            @Qualifier("notificacionExecutor") ThreadPoolExecutor executor,
            INotificador notificador,
            @Value("${sgd.concurrencia.espera-apagado-s:10}") long esperaSegundos) {
        return () -> {
            executor.shutdown();
            if (!executor.awaitTermination(esperaSegundos, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        };
    }

    /**
     * Calendario laboral con los feriados de sgd.calendario.feriados (fechas ISO-8601) para el cómputo de días hábiles (B11).
     */
    @Bean
    public CalendarioLaboral calendarioLaboral(Environment environment) {
        List<LocalDate> feriados = Binder.get(environment)
                .bind("sgd.calendario.feriados", Bindable.listOf(String.class))
                .orElse(List.of())
                .stream()
                .map(String::trim)
                .map(LocalDate::parse)
                .toList();
        return new CalendarioLaboral(feriados);
    }

    @Bean
    public SelectorEstrategiaDerivacion selectorEstrategiaDerivacion(CalendarioLaboral calendarioLaboral) {
        List<IReglaDerivacion> reglas = List.of(
                new ReglaPorTipo(calendarioLaboral),
                new ReglaPorPrioridad(calendarioLaboral)
        );
        return new SelectorEstrategiaDerivacion(reglas);
    }

    @Bean
    public ISujetoDerivacion publicadorEventosDerivacion(
            NotificadorBandejaObserver notificadorObserver,
            BitacoraAuditoriaObserver bitacoraObserver) {
        PublicadorEventosDerivacion publicador = new PublicadorEventosDerivacion();
        publicador.suscribir(bitacoraObserver);
        publicador.suscribir(notificadorObserver);
        return publicador;
    }
}
