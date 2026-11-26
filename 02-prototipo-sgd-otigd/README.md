# Prototipo Vertical — `CU03: Derivar expediente` (OTIGD – JNJ)

Prototipo funcional del **vertical slice** para el curso *Diseño de Sistemas de Información* (UNMSM – FISI, 2026-2, Grupo 3, Caso A).

> **Alcance estricto (Guía, Sección 6):** Implementa exclusivamente el caso de uso crítico `CU03: Derivar expediente` junto con `CU04: Notificar al destinatario` y `CU11: Autenticar usuario` (sesión de 15 min y RBAC), manteniendo las plataformas del Estado (PIDE, MESA DIGITAL PERÚ, CASILLA ÚNICA PERÚ, SGD PERÚ) como stubs simulados.

## Ejecución rápida (H2 embebido, cero configuración)
```bash
cd 02-prototipo-sgd-otigd
mvn spring-boot:run
```
Luego abrir `http://localhost:8080`.

## Ejecución con Docker Compose (PostgreSQL 15 + API)
```bash
cd 02-prototipo-sgd-otigd
mvn clean package -DskipTests
docker compose up --build
```

## Pruebas (Caja Negra + Caja Blanca) y Cobertura JaCoCo
```bash
cd 02-prototipo-sgd-otigd
mvn clean test jacoco:report
```
Reporte HTML generado en `target/site/jacoco/index.html`.
