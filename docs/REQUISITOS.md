# Requerimientos (resumen de la Tarea #2)

## Funcionales
| ID | Nombre |
|---|---|
| RF-01 | Autenticación de usuarios |
| RF-02 | Gestión de usuarios (registrar, consultar, actualizar, desactivar) |
| RF-03 | Gestión de productos (registrar, consultar, actualizar, desactivar) |
| RF-04 | Creación de pedidos (usuario + uno o más productos) |
| RF-05 | Consulta de pedidos (productos, cantidades, estado, fechas) |
| RF-06 | Actualización del estado de pedidos (autorizada) |
| RF-07 | Notificaciones transaccionales por correo ante eventos del pedido |
| RF-08 | Control de acceso (autenticación y autorización) |
| RF-09 | Acceso mediante API Gateway |
| RF-10 | Registro del resultado de las notificaciones |

## No funcionales
| ID | Categoría | Descripción |
|---|---|---|
| RNF-01 | Seguridad | Operaciones protegidas requieren autenticación y autorización |
| RNF-02 | Rendimiento | Autenticación/autorización < 200 ms |
| RNF-03 | Persistencia | Cada microservicio con su propia base PostgreSQL |
| RNF-04 | Interoperabilidad | Interfaces RESTful |
| RNF-05 | Mantenibilidad | Responsabilidades separadas por dominio |
| RNF-06 | Escalabilidad | Componentes ampliables de forma independiente |
| RNF-07 | Usabilidad | Interfaces y respuestas consistentes y comprensibles |
| RNF-08 | Pruebas | Cobertura mínima del 80% en flujos principales |
| RNF-09 | Notificaciones | Correo mediante SMTP |
| RNF-10 | Desacoplamiento | Ningún servicio accede a tablas de otro |

## Casos de uso
| ID | Caso | Actor | RF |
|---|---|---|---|
| CU-01 | Autenticarse | Usuario / Admin | RF-01, RF-08 |
| CU-02 | Gestionar usuarios | Admin | RF-02, RF-08 |
| CU-03 | Gestionar productos | Admin | RF-03, RF-08 |
| CU-04 | Crear pedido | Usuario | RF-04, RF-08 |
| CU-05 | Consultar pedido | Usuario / Admin | RF-05, RF-08 |
| CU-06 | Actualizar estado | Admin | RF-06, RF-08 |
| CU-07 | Enviar notificación | Sistema | RF-07, RF-10 |
| CU-08 | Consultar notificación | Admin / Sistema | RF-10 |

## Reglas de negocio
| ID | Regla |
|---|---|
| RN-01 | Autenticación requerida para operaciones protegidas |
| RN-02 | El acceso depende del rol |
| RN-03 | Todo pedido está asociado a un usuario |
| RN-04 | Un pedido tiene al menos un producto con cantidad válida |
| RN-05 | Los productos se referencian por identificador lógico |
| RN-06 | Solo actores autorizados cambian el estado de un pedido |
| RN-07 | Los cambios de estado notificables generan una notificación |
| RN-08 | Las notificaciones se envían por correo SMTP |
| RN-09 | Cada microservicio es dueño de los datos de su dominio |
| RN-10 | Sin claves foráneas entre bases de distintos servicios |
