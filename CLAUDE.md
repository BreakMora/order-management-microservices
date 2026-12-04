# CLAUDE.md — Sistema de Gestión de Pedidos

Contexto para asistentes de IA (y para cualquier persona nueva) que trabajen en este
repo. El flujo de trabajo del equipo está en [CONTRIBUTING.md](CONTRIBUTING.md).

## Equipo

- **Edgar Mora** (`BreakMora`): dueño del repo, revisa y aprueba los Pull Requests.
- **Francisco Candanedo**: colaborador.
- Nadie hace push directo a `main`: todo entra por Pull Request con el CI en verde.
- Repo remoto: `github.com/BreakMora/order-management-microservices` (público).
  Nunca agregar remotos de la empresa de ningún integrante.

## Reglas

- El alcance es el de la Tarea #2 (`docs/REQUISITOS.md`). Las decisiones están en
  `docs/DECISIONES.md` y el contrato de la API en `docs/CONTRATO_API.md`. Un cambio de
  contrato se actualiza en ese archivo en el mismo PR.
- **Repo público:** sin credenciales, tokens, `.env`, cédulas ni datos personales en
  ningún commit. Los secretos van por variables de entorno; solo se versiona
  `.env.example` con valores de ejemplo. Los entregables con datos personales
  (`docs/entrega/`) están en `.gitignore`.
- Antes de fijar o subir la versión de una dependencia, verificarla en Maven Central
  (`repo1.maven.org/.../maven-metadata.xml`).
- Usar siempre `mvnw` / `mvnw.cmd`: no asumir que `mvn` está en el PATH.
- JDK: cualquier JDK 21 o superior en `JAVA_HOME`. Si existe `~/.m2/toolchains.xml`,
  se activa el perfil `toolchain-jdk25` y se compila con el JDK 25 de ese archivo (la
  máquina de Edgar y el CI). El bytecode es siempre `release 21`.
- Todo debe correr en Linux con `docker compose up` y caber en una VM con poca RAM
  (ver "Restricciones por el despliegue en Proxmox" en `docs/DECISIONES.md`).
- `mvnw verify` debe pasar (incluye JaCoCo: 80 % en la capa de servicio).
- Commits pequeños y descriptivos, en español.
