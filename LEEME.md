# Arcan Symphony 0.1 (Minecraft 1.20.1, Forge 47)

## Compilar
IMPORTANTE: este proyecto todavía NO se ha compilado (en mi entorno no hay acceso a los servidores de Forge). Puede salir algún error la primera vez.

1. Instala el JDK 17.
2. Abre una terminal en esta carpeta:
   - Windows: `gradlew.bat build`
   - Mac/Linux: `sh gradlew build`
3. El mod queda en `build/libs/`. Cópialo a tu carpeta `mods`.
   Para probar sin copiar nada: `gradlew runClient`.
4. Alternativa sin instalar nada: sube la carpeta a GitHub; la pestaña Actions compila sola (.github/workflows/build.yml).
5. Si da error, pásame el texto del error (las líneas con `error:`).

## Cómo probarlo
1. Modo creativo, pestaña "Arcan Symphony": coge la Varita arcana y el Grimorio arcano.
2. Clic derecho con el grimorio: muestra las formas y un punto que enseña cómo dibujarlas.
3. Con la varita en la mano: UN clic derecho = modo apuntar (aparece una mirilla, la varita sigue al ratón).
4. Lleva el puntero cerca del borde izquierdo/derecho (o arriba/abajo): la cámara gira.
5. Mantén clic izquierdo y dibuja (estela de partículas). Al soltar se lanza el hechizo.
6. Clic derecho otra vez (o Esc) = salir.

| Forma | Hechizo |
|---|---|
| Círculo | Luz (visión nocturna y brillo a criaturas cercanas) |
| Zigzag (Z o rayo) | Rayo (daño hacia donde apuntas) |
| V | Impulso (empuja a lo que tienes delante) |

Bien dibujado = hechizo entero; parecido = débil (40%); muy distinto = se desvanece.
Receta de la varita: amatista + 2 palos en diagonal. Grimorio: libro + amatista + lapislázuli.

## Pendiente
Conexión con Chunky, calderos, más varitas, artefactos, Sinfony (flauta, laúd, lira), voz.
