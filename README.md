# Sistema de Gestión de Pedidos — Microservicios

Proyecto final de Lenguajes de Programación (UTP, II semestre 2026).
Integrantes: Francisco Candanedo y Edgar Mora.

Backend: API Gateway y cinco microservicios en Java (Auth, User, Product,
Order, Notification), cada uno con su propia base de datos PostgreSQL. Se
despliega con Docker Compose en Linux. El frontend se hace más adelante.

- Decisiones técnicas y plan: [docs/DECISIONES.md](docs/DECISIONES.md)
- Contrato de la API (Backend ↔ QA): [docs/CONTRATO_API.md](docs/CONTRATO_API.md)
- Requerimientos (resumen de la Tarea #2): [docs/REQUISITOS.md](docs/REQUISITOS.md)
- Reglas para quien trabaje en el repo: [CLAUDE.md](CLAUDE.md)

> Las instrucciones de arranque (`docker compose up`) se agregan cuando exista
> el primer servicio.
