# Ajedrez en Java

Juego de ajedrez completo con interfaz gráfica (Swing), reglas oficiales e IA. Sin dependencias externas (Java 11 o superior).

## Ejecutar

- **Más rápido:** `java -jar ajedrez.jar` (o doble clic en el JAR).
- **Desde el código:** `compilar.bat` y luego `ejecutar.bat` (Windows), o `./compilar.sh` y `./ejecutar.sh` (Linux/macOS).
- **Pruebas del motor (perft):** `java -cp out ajedrez.Perft`

## Funciones

- Todas las reglas: enroque (corto y largo), captura al paso, promoción con selector de pieza, jaque, jaque mate, rey ahogado, material insuficiente, regla de 50 movimientos y triple repetición.
- Modos: dos jugadores, humano (blancas) vs IA, humano (negras) vs IA.
- IA con tres dificultades (negamax + poda alfa-beta + búsqueda de quietud).
- Movimientos legales resaltados, último movimiento, jaque en rojo, notación algebraica (SAN), deshacer, voltear tablero.

## Estructura

| Archivo | Responsabilidad |
|---|---|
| `Piece.java` | Pieza inmutable (tipo, color, símbolo) |
| `Move.java` | Movimiento (origen, destino, promoción) |
| `Board.java` | Reglas y generación de movimientos legales |
| `Game.java` | Partida: historial, deshacer, estado y notación |
| `Ai.java` | Motor de IA (búsqueda y evaluación) |
| `ChessPanel.java` | Tablero gráfico e interacción con el mouse |
| `Main.java` | Ventana principal y controles |
| `Perft.java` | Validación del generador de movimientos con valores oficiales |

## Ideas para ampliarlo

Tablas de apertura, reloj de ajedrez, guardar/cargar partidas (FEN/PGN), juego en red con sockets, tablas de transposición para una IA más profunda.
