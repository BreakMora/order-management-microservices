# CLAUDE.md — Sistema de Gestión de Pedidos

## Organización del equipo

- **Edgar** es el dueño del proyecto y tiene la última palabra.
- **Supervisora** (sesión principal): reparte el trabajo, revisa e integra las ramas
  en `main`. Sus instrucciones se siguen salvo que Edgar diga otra cosa.
- **Backend** trabaja en la rama `feature/backend`.
- **QA** trabaja en la rama `qa/tests`.
- Nadie hace merge a `main` salvo la supervisora. Nadie hace push: el repo es solo
  local por decisión de Edgar. Nunca agregar el remoto de la empresa.

## Reglas

- El alcance es el de la Tarea #2. Las decisiones están en `docs/DECISIONES.md`;
  cualquier cambio de decisión se consulta antes con la supervisora.
- Sin credenciales en el código. Los secretos (clave JWT, passwords de BD) van por
  variables de entorno y un `.env.example` con valores de ejemplo.
- Antes de fijar o subir la versión de una dependencia, verificarla en Maven Central
  (`repo1.maven.org/.../maven-metadata.xml`).
- Usar siempre `mvnw` / `mvnw.cmd`: no asumir que `mvn` está en el PATH.
- JDK: compilar con el JDK 25 LTS (`C:\Program Files\Java\jdk-25`) vía Maven
  Toolchains, con `maven.compiler.release=21`. No tocar `JAVA_HOME`.
- Todo debe correr en Linux con `docker compose up` y caber en una VM con poca RAM
  (ver "Restricciones por el despliegue en Proxmox" en `docs/DECISIONES.md`).
- Commits pequeños y descriptivos, en español.
