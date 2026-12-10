# VulnBank — laboratorio de vulnerabilidades web (Java + Spring Boot)

Colección de vulnerabilidades web **introducidas a propósito** sobre un stack real
(Spring Boot + JDBC + base de datos), para estudiarlas desde el punto de vista de quien
programa la aplicación (AppSec / código seguro).

Cada vulnerabilidad es un **mini-proyecto independiente** en su propia carpeta, con su código
ejecutable y un writeup que explica la explotación paso a paso y el arreglo.

> ⚠️ Este proyecto contiene vulnerabilidades a propósito. **No lo despliegues en internet
> ni reutilices su código en producción.**

## Vulnerabilidades

| #  | Vulnerabilidad | OWASP | Carpeta |
|----|----------------|-------|---------|
| 01 | SQL Injection en el login | A03 Injection | [01_sql_injection/](01_sql_injection/writeup/resumen.md) |
| 02 | XSS almacenado (concepto de transferencia) | A03 Injection | [02_xss/](02_xss/writeup/resumen.md) |

*(se irán añadiendo más: control de acceso roto, almacenamiento de contraseñas, config insegura...)*

## Cómo ejecutar una vulnerabilidad

Requisitos: **Java 17+** (no hace falta instalar Maven ni base de datos). Cada carpeta es una
app autocontenida; te metes en ella y la arrancas con el Maven wrapper incluido:

```bash
cd 01_sql_injection
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

Queda en `http://localhost:8080`. Los pasos para reproducir el ataque están en el `writeup`
de cada carpeta.
