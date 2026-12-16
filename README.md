# LocalizatorBar (Fabric, Minecraft Java 26.4, solo cliente)

Radar circular, radar cuadrado o barra direccional que muestran a los jugadores
cargados cerca de ti (sin incluirte) con su nombre y distancia, p. ej. `Steve (24m)`.
Gira con tu mirada: arriba del radar / centro de la barra = hacia donde miras.

## Teclas (Opciones > Controles > LocalizatorBar)
| Acción | Por defecto |
|---|---|
| Activar/desactivar HUD | `R` |
| Menú de ajustes | `K` |
| Editor visual (arrastrar y redimensionar) | `J` |

## Cómo compilar el .jar
1. Instala **JDK 25** (por ejemplo Temurin 25) y comprueba con `java -version` que dice 25.
2. Haz doble clic en `compilar.bat` (Windows) o ejecuta `./compilar.sh` (Linux/macOS).
   Equivale a `./gradlew build`. La primera vez descarga Gradle 9.8.0, Loom y Minecraft (necesita internet).
3. El mod queda en `build/libs/localizatorbar-1.0.0.jar` (NO uses el `-sources.jar`).
4. Cópialo a `.minecraft/mods/` con Fabric Loader 0.20.1+ y **Fabric API 0.169.4+26.4** instalados.

## Dónde ajustar radio y tamaño en el código
- Valores por defecto y límites: `LocalizatorConfig.java` (`radio`, `tamanoRadar`, `anchoBarra`, `altoBarra`, `RADIO_MAX`...).
- En el juego: menú de ajustes (radio, colores, visualizador) y editor visual (posición y tamaño).
- Se guarda en `.minecraft/config/localizatorbar.json`.

## Si falla la compilación
Minecraft 26.x cambia nombres de API con frecuencia y este código no pudo compilarse contra
26.4 al escribirlo. Los puntos más probables de ajuste están comentados en el código:
- `LocalizatorBarClient.abrir(...)`: `Minecraft.getInstance().gui.setScreen(...)` vs `Minecraft.getInstance().setScreen(...)`.
- Registro de teclas (`KeyMappingHelper`, `KeyMapping.Category.register`).
- Firmas de ratón en `EditorScreen` (`MouseButtonEvent`).
