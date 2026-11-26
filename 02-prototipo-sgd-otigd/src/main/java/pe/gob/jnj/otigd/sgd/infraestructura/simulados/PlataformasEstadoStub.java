package pe.gob.jnj.otigd.sgd.infraestructura.simulados;

import org.springframework.stereotype.Component;
import pe.gob.jnj.otigd.sgd.dominio.puertos.IPlataformaEstadoStub;

import java.util.List;
import java.util.Map;

/**
 * Componentes simulados (stubs) de las plataformas del Estado según D.S. 098-2025-PCM y alcance del proyecto (RNF10).
 */
@Component
public class PlataformasEstadoStub implements IPlataformaEstadoStub {

    @Override
    public List<Map<String, Object>> consultarEstadoPlataformas() {
        return List.of(
                Map.of(
                        "plataforma", "PIDE",
                        "protocolo", "REST/SOAP (Simulado)",
                        "estado", "STUB_ACTIVO",
                        "normativa", "D.S. N.° 098-2025-PCM, art. 87"
                ),
                Map.of(
                        "plataforma", "MESA DIGITAL PERÚ",
                        "protocolo", "REST/JSON (Simulado)",
                        "estado", "STUB_ACTIVO",
                        "normativa", "D.S. N.° 098-2025-PCM, art. 87"
                ),
                Map.of(
                        "plataforma", "CASILLA ÚNICA PERÚ",
                        "protocolo", "REST/JSON (Simulado)",
                        "estado", "STUB_ACTIVO",
                        "normativa", "D.S. N.° 098-2025-PCM, art. 87"
                ),
                Map.of(
                        "plataforma", "SGD PERÚ",
                        "protocolo", "REST/JSON (Simulado)",
                        "estado", "STUB_ACTIVO",
                        "normativa", "D.S. N.° 098-2025-PCM, art. 45-A"
                )
        );
    }
}
