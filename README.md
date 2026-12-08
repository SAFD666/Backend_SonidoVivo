Sonido Vivo — Backend (API REST)
API REST de la tienda de instrumentos musicales Sonido Vivo. Guarda el catálogo, los usuarios y los pedidos en PostgreSQL (Amazon RDS) y protege las rutas con inicio de sesión JWT y roles.

Asignatura	DSY1104 – Desarrollo Fullstack II (2026) · Sección 005D
Equipo 7	Sebastián Fica · Alonso Valenzuela
Repositorio backend	https://github.com/SAFD666/Backend_SonidoVivo
Repositorio frontend	https://github.com/SAFD666/SonidoVivo
API desplegada (Swagger)	http://44.219.219.225:8080/swagger-ui.html
Base de la API	http://44.219.219.225:8080/api/v1
Tienda desplegada	http://44.219.219.225:5173
Carpeta de Drive (EFT)	PEGAR_ENLACE_CARPETA_DRIVE
Sobre las direcciones públicas: el servidor es una EC2 de AWS Academy. La IP pública cambia cada vez que se reinicia el laboratorio. Si no responde, hay que pedir al equipo la IP del día. Última IP: 44.219.219.225 (08/12/2026).

1. Alcance
El backend reemplaza los datos simulados del frontend (src/data y localStorage) por una base de datos real:

Usuarios y roles: registro, inicio de sesión con JWT, aviso de cuenta desactivada, perfil, CRUD de usuarios (Administrador).
Catálogo: categorías, marcas y productos, con búsqueda, filtro por categoría y ofertas.
Pedidos: compra con descuento de stock, historial del cliente, cambio de estado con historial de estados y código de seguimiento, y cancelación con devolución de stock.
Reportes (EFT): ventas por período (totales, por estado, por día y productos más vendidos) y stock crítico, calculados en la base de datos.
Ubicaciones: regiones y comunas de Chile para la dirección de despacho.
Fuera del alcance (se mantienen en el frontend): carrito (localStorage), blog y formulario de contacto.

2. Decisiones técnicas
Decisión	Elección	Justificación
Lenguaje y framework	Java 21 + Spring Boot 3.5	Spring Web, Data JPA, Validation y Security cubren API REST, acceso a datos, validación y seguridad en un mismo ecosistema.
Ejecución	Amazon EC2 (Ubuntu 24.04, puerto 8080)	Un proceso siempre activo mantiene el pool de conexiones a la base (sin cold start, a diferencia de Lambda).
Base de datos	PostgreSQL en Amazon RDS	Datos relacionales (pedido ↔ producto) que necesitan transacciones; RDS administra respaldos y la base queda privada (Public access: No).
Acceso a datos	Spring Data JPA / Hibernate	Repositorios sin SQL manual; Hibernate crea las tablas desde las entidades (ddl-auto=update).
Validación	Bean Validation (@NotBlank, @Pattern, @Positive…)	El servidor vuelve a validar todo, aunque React ya lo haga.
Contraseñas	BCrypt, costo 12	Ver sección 6.
Tokens	JWT HS256 con librería jjwt	Ver sección 6.
Documentación	springdoc-openapi (Swagger UI)	La documentación se genera del propio código y permite probar las rutas.
3. Diseño de datos
Diagrama Entidad-Relación

Diagrama y material en Drive: https://drive.google.com/drive/folders/1eXd8NFijBfCoC-25je-nII3zIXDd5BaY?usp=sharing

14 tablas: rol, usuario, region, comuna, direccion, marca, categoria, producto, estado_pedido, tipo_entrega, metodo_pago, pedido, detalle_pedido e historial_estado_pedido (agregada en el EFT). El SQL de referencia de las 13 tablas originales está en db/01_modelo_referencia.sql; Hibernate crea la tabla nueva y la columna pedido.codigo_seguimiento al arrancar.

Relaciones principales

Un rol tiene muchos usuarios; un usuario realiza muchos pedidos y registra muchas direcciones.
Región 1:N Comuna 1:N Dirección. Un pedido tiene 0 o 1 dirección (ninguna en Retiro en Tienda).
Pedido N:M Producto, resuelto por detalle_pedido.
Pedido 1:N historial_estado_pedido: cada cambio de estado guarda el estado, la fecha y el rol de quien lo hizo.
Categoría y marca agrupan productos. Estado, tipo de entrega y método de pago son tablas de catálogo referenciadas por el pedido.
Reglas de integridad y decisiones

Únicos: correo, código de producto y de pedido, slug de categoría y los nombres de cada catálogo.
Usuarios y productos no se borran: se desactivan (activo = false) para no dejar pedidos sin dueño o sin producto. Los pedidos se cancelan.
El detalle copia código, nombre y precio del momento de la compra, y el pedido copia el nombre y el correo del cliente: el historial no cambia si después se edita un producto o un perfil.
producto.version aplica bloqueo optimista y la compra hace SELECT … FOR UPDATE para que dos ventas simultáneas no descuenten el mismo stock.
Datos iniciales: al arrancar se cargan (solo si faltan) los roles, los catálogos de pedido, 16 regiones y 44 comunas, 9 categorías, 31 marcas, 50 productos, 3 cuentas demo y 2 pedidos de ejemplo, los mismos de src/data del frontend.
4. Organización del backend
React (Axios) ──HTTP/JSON──▶ controller ──▶ service ──▶ repository ──▶ PostgreSQL (RDS)
                                 │             │
                                dto          security (JWT, roles)
Capa	Paquete	Responsabilidad
Controladores	controller	Reciben la solicitud, validan el DTO (@Valid), aplican permisos (@PreAuthorize) y responden con el estado HTTP.
Servicios	service	Reglas del negocio: stock, total del pedido, estados, propiedad de los datos.
Acceso a datos	repository	Interfaces JpaRepository; consultas por nombre de método.
Modelos	model	Entidades JPA = tablas del DER.
DTO	dto	*Request (lo que entra, con validaciones) y *Response (lo que sale, sin contraseñas).
Seguridad	security, config	Emisión y verificación del JWT, filtro por solicitud, BCrypt, CORS.
Errores	exception	Respuesta uniforme { mensaje, detalles } para 400, 401, 403, 404, 409 y 429.
Responsabilidades del equipo

Sebastián Fica: estructura del proyecto, usuarios y autenticación JWT, productos y pedidos con regla de stock, README y Postman inicial.
Alonso Valenzuela: ajuste del código al DER (marca, slug de categoría, catálogos de pedido, regiones/comunas/direcciones y nombres de columnas), documento del DER y conexión del frontend.
5. API
Todas las rutas van bajo /api/v1. En Swagger: POST /auth/login → copiar accessToken → botón Authorize.

Recurso	Método y ruta	Permiso	Pantalla del frontend
Auth	POST /auth/register	Público (crea siempre Cliente)	Crear cuenta
POST /auth/login	Público	Login
GET /auth/me	Autenticado	Mi perfil
Usuarios	GET /usuarios · POST /usuarios	Administrador	Admin → Usuarios
GET /usuarios/{id} · PUT /usuarios/{id}	Administrador o el propio usuario	Mi perfil
PATCH /usuarios/{id}/rol · DELETE /usuarios/{id} · PATCH /usuarios/{id}/reactivar	Administrador	Admin → Usuarios
Categorías	GET /categorias · GET /categorias/slug/{slug}	Público	Inicio, Categorías
POST /categorias · PUT /categorias/{id}	Administrador o Vendedor	Admin → Categorías
Marcas	GET /marcas	Público	Filtro de Ofertas
Productos	GET /productos?categoria=&oferta=&q= · GET /productos/{codigo}	Público	Catálogo, Ofertas, Detalle, búsqueda
POST /productos · PUT /productos/{codigo} · PATCH /productos/{codigo}/stock · DELETE /productos/{codigo}	Administrador o Vendedor	Admin → Productos, Stock crítico
Ubicaciones	GET /regiones	Público	Checkout (Región → Comuna)
Pedidos	GET /pedidos/opciones	Público	Checkout
POST /pedidos	Cliente	Checkout
GET /pedidos · GET /pedidos/{codigo}	Cliente: solo los suyos · Admin/Vendedor: todos	Mis pedidos, Admin → Pedidos, Comprobante
PATCH /pedidos/{codigo}/estado { estado, codigoSeguimiento? }	Administrador o Vendedor	Admin → Pedidos
PATCH /pedidos/{codigo}/cancelar	Dueño del pedido (solo En preparación)	Mis pedidos
Reportes	GET /reportes/ventas?desde=&hasta=	Administrador o Vendedor	Admin → Reportes
GET /reportes/stock-critico?umbral=	Administrador o Vendedor	Admin → Stock crítico
Ejemplo: crear un pedido (el servidor calcula precios, total, fecha y estado)

POST /api/v1/pedidos
{
  "nombre": "Cliente Prueba",
  "telefono": "+56912345678",
  "direccion": { "calle": "Av. Libertad", "numero": "450", "depto": "", "idComuna": 8 },
  "tipoEntrega": "Despacho Starken",
  "metodoPago": "Tarjeta de débito",
  "items": [ { "codigo": "GA001", "cantidad": 1 } ]
}
Respuesta 201 con id (PED-1003), fecha, estado: "En preparación", total e items. La dirección es obligatoria salvo en Retiro en Tienda.

Seguimiento: cada pedido responde además codigoSeguimiento e historial ([{ estado, fecha, responsable }]). Al pasar a Enviado un pedido con despacho se usa el código indicado o se genera uno SV-xxxx-aammdd.

Reportes: desde/hasta en formato yyyy-MM-dd (por defecto los últimos 30 días, máximo 366 días; los pedidos cancelados no suman). Stock crítico: productos activos con stock ≤ umbral (por defecto 3), ordenados por stock.

Códigos de error: 400 datos inválidos · 401 sin token, token alterado o vencido, o credenciales incorrectas · 403 sin permiso, datos de otra persona o cuenta desactivada · 404 no existe · 409 correo duplicado o stock insuficiente · 429 demasiados intentos de login.

6. Seguridad
Contraseñas: BCrypt (costo 12)
Es un algoritmo lento a propósito y con sal aleatoria: cada hash es distinto aunque dos personas usen la misma contraseña, y probar millones de combinaciones se vuelve muy costoso.
El costo 12 (2¹² rondas) tarda unos cientos de milisegundos por intento: imperceptible para un usuario, pero muy caro para un atacante.
Biblioteca: BCryptPasswordEncoder de Spring Security. Solo se guarda usuario.password_hash; nunca se devuelve en la API.
Fuentes: OWASP Password Storage Cheat Sheet · Spring Security – Password Storage
Inicio de sesión con JWT
PostgreSQL
API (Spring Boot)
React
PostgreSQL
API (Spring Boot)
React
alt
[correcta y cuenta activa]
[correcta pero cuenta desactivada]
[incorrecta o inexistente]
POST /auth/login {correo, password}
buscar usuario por correo
usuario + password_hash
BCrypt compara la contraseña
200 {accessToken, tokenType: Bearer, expiresIn: 3600, usuario}
403 "Tu cuenta está desactivada. Comunícate con un administrador…"
401 "Correo o contraseña incorrectos" (mensaje genérico)
GET /pedidos Authorization: Bearer <token>
verifica firma, algoritmo HS256, exp, iss y aud
busca el usuario del token (debe seguir activo)
@PreAuthorize revisa el rol y la propiedad
200 datos · 401 token inválido o vencido · 403 sin permiso
Decisión	Valor
Emite y verifica	El backend (React nunca ve la clave)
Algoritmo	HS256, clave JWT_SECRET de 32+ caracteres en variable de entorno, fuera del repositorio
Campos del token	sub (id del usuario), iss (sonido-vivo-api), aud (sonido-vivo-frontend), iat, exp y rol. Sin contraseñas ni datos sensibles.
Vigencia	60 minutos: suficiente para una compra y limita el daño si el token se filtra. Sin refresh token: al vencer se vuelve a iniciar sesión.
En el frontend	El token se guarda en sessionStorage; al recargar, GET /auth/me recupera la sesión. Se borra al cerrar sesión, al cerrar la pestaña o con un 401.
Cerrar sesión	El frontend borra el token. Una copia ya emitida sigue siendo válida hasta su exp.
Cuenta desactivada	En cada solicitud se comprueba que el usuario siga activo: sus tokens dejan de servir de inmediato. Al iniciar sesión, si la contraseña es correcta responde 403 con el aviso de contactar a un administrador; con la contraseña incorrecta sigue el 401 genérico, así no se revela el estado de una cuenta sin conocer su clave.
Intentos de login	5 fallos → bloqueo de 5 minutos para ese correo (429).
Permisos
Ocultar botones en React no basta: cada ruta comprueba el rol en el backend (@PreAuthorize).
El registro público siempre crea Cliente; solo un Administrador asigna roles.
Datos ajenos: un Cliente que cambia el id o el código en la URL para ver un usuario o pedido de otra persona recibe 403.
CORS solo permite el origen del frontend (CORS_ALLOWED_ORIGINS). CORS no reemplaza la autorización.
En producción las credenciales y tokens deben viajar por HTTPS; en el laboratorio se usa HTTP con datos ficticios.
7. Cómo ejecutar
Requisitos: Java 21, acceso a un PostgreSQL (RDS en la misma VPC que la EC2, puerto 5432 abierto solo para el grupo de seguridad de la EC2) y el puerto 8080 abierto en la EC2.

git clone https://github.com/SAFD666/Backend_SonidoVivo.git && cd Backend_SonidoVivo
cp .env.example .env        # completar con los valores reales (no se sube a GitHub)
set -a; source .env; set +a
./mvnw spring-boot:run      # o: ./mvnw clean package -DskipTests && java -jar target/*.jar
Variable	Ejemplo / descripción
DB_URL	jdbc:postgresql://ENDPOINT_RDS:5432/sonidovivo?sslmode=require
DB_USER / DB_PASSWORD	Usuario y contraseña de la base
JWT_SECRET	Clave aleatoria de 32 caracteres o más
JWT_EXPIRATION_MINUTES	60
CORS_ALLOWED_ORIGINS	URL del frontend, por ejemplo http://localhost:5173
DEMO_PASSWORD	Contraseña de las cuentas demo
Cuentas demo: admin@sonidovivo.cl, vendedor@sonidovivo.cl y cliente@correo.cl, con la contraseña de DEMO_PASSWORD.

Si cambia la estructura de las tablas (datos de prueba): DROP SCHEMA public CASCADE; CREATE SCHEMA public; y volver a arrancar; los datos iniciales se cargan solos.

8. Pruebas realizadas (Swagger)
Caso	Resultado obtenido
Login válido (admin, vendedor, cliente)	✅ 200 con token de 60 min
Login con contraseña incorrecta	✅ 401 mensaje genérico
Ruta protegida sin token	✅ 401
Cliente lista usuarios / crea categoría	✅ 403
Registro con correo repetido	✅ 409
GET /productos, /categorias, /marcas, /regiones	✅ 50 productos, 9 categorías (con slug), 31 marcas, 16 regiones
GET /productos?categoria=bajos	✅ Solo bajos
Cliente crea pedido con dirección	✅ 201, stock descontado
Pedido de despacho sin dirección	✅ 400
Admin cambia estado de PED-1002 a Enviado	✅ 200, con código de seguimiento e historial
GET /reportes/ventas (vendedor) / mismo endpoint como cliente	✅ 200 con totales, por estado, por día y top 5 / 403
GET /reportes/ventas con desde > hasta	✅ 400
GET /reportes/stock-critico?umbral=3	✅ Solo productos con 3 unidades o menos
Login de cuenta desactivada: clave correcta / clave incorrecta	✅ 403 con aviso / 401 genérico
Tablas y FK en PostgreSQL (Database Client)	✅ 14 tablas con datos iniciales (incluye historial_estado_pedido)
Integración con React (instancia desplegada, http://44.219.219.225:5173): catálogo, login con recarga, rutas por rol, checkout con Región → Comuna, Mis pedidos, CRUD de productos, categorías y usuarios, y cambio de estado de pedidos. Las pruebas Vitest del frontend (214, 89,87 % de cobertura) simulan los services y pasan todas.

9. Estado del trabajo
Funcionalidad	Diseñado	Implementado	Probado
Usuarios, roles y JWT	✅	✅	✅
Catálogo (categorías, marcas, productos)	✅	✅	✅
Pedidos con regla de stock	✅	✅	✅
Historial de estados y código de seguimiento	✅	✅	✅
Reportes de ventas y stock crítico	✅	✅	✅
Aviso de cuenta desactivada (403)	✅	✅	✅
Regiones, comunas y direcciones	✅	✅	✅
Modelo igual al DER	✅	✅	✅
Frontend consume la API (Axios)	✅	✅	✅
Despliegue en EC2 (API :8080 + frontend :5173)	✅	✅	✅
Dificultades: la EC2 t3.micro (1 GB) se quedaba sin memoria al compilar → se agregó swap de 2 GB y límites de memoria a Maven/Java. Hibernate no renombra columnas → para cambios de estructura con datos de prueba se recrea el esquema.

Próximos pasos: HTTPS con un dominio propio e IP fija (Elastic IP), y refresh token para no pedir login cada 60 minutos.

10. Checklist (Guía 19)
Repositorio exclusivo para el backend, separado del frontend.
README con proyecto, alcance e integrantes.
Enlace al backend en el README del frontend.
Tecnología, ejecución en EC2 y motor de base de datos justificados.
Diagrama entidad-relación actualizado y enlace de Drive con acceso de lectura.
Responsabilidades del backend y del equipo.
Estructura, conexión a datos y endpoints implementados.
API documentada con Swagger.
Integración con el frontend y despliegue con direcciones públicas.
Protección de contraseñas investigada y justificada.
Flujo JWT, permisos y diagrama de secuencia, con casos de rechazo.
Pruebas reales registradas y pendientes separados.
Pasos para ejecutar y comprobar.
