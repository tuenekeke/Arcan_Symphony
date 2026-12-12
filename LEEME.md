# Arcan Symphony 0.2 (Minecraft 1.20.1, Forge 47)

Compilar: `gradlew build` (JDK 17). El .jar sale en `build/libs/`. También compila solo en GitHub Actions.

## Cómo se juega
- Con una varita en el slot de la mano ya estás en modo varita (sin clic derecho).
- El ratón mueve la varita. Llévala hacia los lados (o arriba/abajo) y la cámara gira.
- Mantén clic izquierdo y dibuja. Al soltar se lanza el hechizo.
- Se puede andar, saltar, abrir inventario/chat, cambiar de hueco (teclas y rueda). Esc abre el menú de pausa.
- Para usar bloques o atacar con normalidad, cambia de hueco a otro objeto.
- Ajustes de velocidad en `client/AimScreen.java`: GAIN, EDGE_X/EDGE_Y, TURN_X/TURN_Y.

## Hechizos
| Forma | Hechizo |
|---|---|
| Círculo | Luz |
| Zigzag (Z o rayo) | Rayo |
| V | Impulso |
| Triángulo con la punta arriba | Escudo |
| Raya horizontal (recta) | Fuego |

## Objetos
Varita arcana, Varita de fresno y cristal, Varita de ébano y rubí, Grimorio arcano (clic derecho para abrirlo).
