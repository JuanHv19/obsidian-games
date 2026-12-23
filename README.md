# Obsidian Games

Tienda de videojuegos desarrollada en equipo con Java, Spring Boot, Thymeleaf y MySQL. Permite explorar un catálogo de 14 juegos, cambiar cantidades en el carrito, simular la compra y consultar el pedido.

**Mi participación**  
Trabajé en el carrito y la finalización de la compra. El flujo conecta la selección del juego con la revisión de cantidades, el cálculo del total y la confirmación del pedido.

| Parte del proyecto | Implementación |
| --- | --- |
| Interfaz | [Carrito](src/main/resources/templates/carrito.html) y [formulario de compra](src/main/resources/templates/compra.html) con Thymeleaf y Bootstrap |
| Lógica de compra | [CarritoService](src/main/java/com/obsidiangames/service/CarritoService.java) y [PedidoService](src/main/java/com/obsidiangames/service/PedidoService.java) |
| Gestión | Panel de administración para productos, categorías y pedidos |
| API | [Controlador REST](src/main/java/com/obsidiangames/controller/ApiController.java), autenticación JWT y permisos por rol |

## Ejecutar en Windows

Se necesita un JDK 21, MySQL 8 y conexión para la primera descarga de Maven y las dependencias.

1. Crea una base vacía y exclusiva para la demo. El arranque actualiza el esquema y puede modificar tablas preexistentes.

   ```sql
   CREATE DATABASE obsidian_games CHARACTER SET utf8mb4;
   ```

2. Abre PowerShell en la carpeta de `pom.xml`. Asigna un usuario con permisos sobre esa base y define una clave nueva para la cuenta administradora. Estos valores se usan en la sesión actual.

   ```powershell
   $env:DB_USER = Read-Host "Usuario de MySQL"
   $env:DB_PASSWORD = (Get-Credential -UserName $env:DB_USER -Message "Clave de MySQL").GetNetworkCredential().Password
   $env:ADMIN_EMAIL = "admin@example.org"
   $env:ADMIN_PASSWORD = (Get-Credential -UserName $env:ADMIN_EMAIL -Message "Nueva clave de administrador").GetNetworkCredential().Password
   .\mvnw.cmd spring-boot:run
   ```

3. Abre [localhost:8080](http://localhost:8080). Crea un cliente en `/registro`, añade un juego al carrito y cambia su cantidad antes de confirmar. Usa únicamente datos ficticios. Los pagos son simulados.
4. Para revisar la gestión del catálogo, entra con la cuenta administradora en `/admin`. La clave inicial se aplica al crear la cuenta.

Si MySQL usa otro servidor o puerto, define `DB_URL` con la URL JDBC. Si no se especifica `JWT_SECRET`, el servicio genera una clave temporal en cada arranque.

## Pruebas

Ejecuta `.\mvnw.cmd test` en Windows o `sh mvnw test` en Linux y macOS. Las [pruebas](src/test/java/com/obsidiangames) utilizan H2 en memoria, con cuentas ficticias independientes de MySQL. Cubren el catálogo inicial, el carrito, los pedidos y los permisos de la API.

## Trabajo en equipo

El proyecto se distribuyó entre navegación, catálogo, carrito, diseño de interfaz e integración.
