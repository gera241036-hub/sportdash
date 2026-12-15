# Ficha de Google Play — Sport Dash

**Nombre (máx. 30):** Sport Dash: Launcher para Auto
**Paquete:** com.fimma.sportdash (no se puede cambiar después de publicar)
**Categoría:** Automóviles y vehículos · **Precio:** Gratis, sin anuncios ni compras

**Descripción breve (máx. 80):**
Launcher deportivo para pantallas Android del auto: velocímetro, mapa, música y OBD-II.

**Descripción completa:**
Convierte la pantalla Android de tu auto en un tablero deportivo.

• Tema Sport Red: carro rojo que avanza a tu velocidad real (GPS), ruedas que giran, tacómetro y animación de arranque.
• Faros y modo noche: se encienden cuando el auto enciende las luces (en estéreos compatibles) o por horario.
• Datos reales con un adaptador OBD-II ELM327 Bluetooth: RPM, presión del turbo (boost), temperatura del motor y voltaje.
• Mapa en la pantalla de inicio y acceso directo a tu app de navegación favorita.
• Reproductor de música grande con carátula y controles.
• Accesos a Android Auto y CarPlay inalámbrico, barra de apps y recordatorios de mantenimiento.
• Funciona en pantallas Android de 1280x720 o 1024x600. Gratis, sin anuncios, sin cuentas ni rastreadores.

Software libre (GPL-3.0), basado en el proyecto StradaOS. Sport Dash no está afiliado a ningún fabricante de automóviles.

**Etiquetas sugeridas:** launcher, auto, car, OBD2, ELM327, velocímetro, tablero, pantalla Android.

**Gráficos listos:** play-store/icono-512.png · play-store/grafico-1024x500.png
**Capturas:** toma 2-8 en la pantalla/emulador en horizontal (1280x720).

## Declaraciones en Play Console
- Anuncios: No. Datos: ubicación (solo en el equipo y para el clima/mapa), sin cuentas. Política de privacidad: URL pública (publica PRIVACY.md en GitHub Pages o tu web).
- Ubicación en segundo plano / permisos de Bluetooth: se usan para el velocímetro y el adaptador OBD-II; explícalo en el video/formulario de permisos.
- Servicio en primer plano (connectedDevice): conexión continua con el adaptador OBD-II.
- Acceso a la lista de apps (queries): mostrar el cajón de apps y abrir la app de navegación.
- Apps de launcher (categoría Inicio): se declara por el filtro HOME; no requiere formulario extra.
- Requisito de cuenta personal: 12-20 probadores durante 14 días antes de producción; las cuentas de organización no lo necesitan.
