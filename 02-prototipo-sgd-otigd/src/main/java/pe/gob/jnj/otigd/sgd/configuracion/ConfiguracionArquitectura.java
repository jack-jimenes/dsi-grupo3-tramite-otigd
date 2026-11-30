package pe.gob.jnj.otigd.sgd.configuracion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.gob.jnj.otigd.sgd.dominio.eventos.ISujetoDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.eventos.PublicadorEventosDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.reglas.IReglaDerivacion;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorPrioridad;
import pe.gob.jnj.otigd.sgd.dominio.reglas.ReglaPorTipo;
import pe.gob.jnj.otigd.sgd.dominio.reglas.SelectorEstrategiaDerivacion;
import pe.gob.jnj.otigd.sgd.infraestructura.auditoria.BitacoraAuditoriaObserver;
import pe.gob.jnj.otigd.sgd.infraestructura.notificaciones.NotificadorBandejaObserver;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Módulo de configuración que compone los puertos, estrategias (Strategy), observadores (Observer) y concurrencia (RNF08).
 */
@Configuration
public class ConfiguracionArquitectura {

    /**
     * Reloj único del sistema (B10): todas las fechas de negocio se calculan en hora de Lima.
     */
    @Bean
    public Clock clock(@Value("${sgd.zona-horaria:America/Lima}") String zonaHoraria) {
        return Clock.system(ZoneId.of(zonaHoraria));
    }

    @Bean(name = "notificacionExecutor", destroyMethod = "shutdown")
    public ThreadPoolExecutor threadPoolExecutor(
            @Value("${sgd.concurrencia.core-pool-size:10}") int corePoolSize,
            @Value("${sgd.concurrencia.max-pool-size:50}") int maxPoolSize) {
        return new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(200),
                r -> {
                    Thread t = new Thread(r, "otigd-notif-worker");
                    t.setDaemon(true);
                    return t;
                }
        );
    }

    @Bean
    public SelectorEstrategiaDerivacion selectorEstrategiaDerivacion() {
        List<IReglaDerivacion> reglas = List.of(
                new ReglaPorTipo(),
                new ReglaPorPrioridad()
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
