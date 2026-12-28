# QuizBlock (Fabric, Minecraft 1.21 a 26.4.1)

Para romper un bloque hay que responder una pregunta. Si fallas o se acaba el tiempo,
ese bloque se elimina de todo el mundo.

**Pruébalo primero en un mundo nuevo o haz copia de seguridad: la eliminación no se puede deshacer.**

## Compilar

Sale un .jar por cada versión de Minecraft (`quizblock-mc<versión>-1.0.0.jar`).

### Opción A: GitHub Actions
1. Crea un repositorio y sube **el contenido** de esta carpeta a la raíz (incluida `.github`).
2. Pestaña **Actions** > *Compilar QuizBlock* (arranca solo al subir).
3. Al terminar, descarga **QuizBlock-todas-las-versiones**.

### Opción B: en tu PC
1. Instala un JDK 25.
2. Doble clic en `compilar.bat` (todas) o `compilar.bat 26.4.1` (una sola).
   En Linux/macOS: `./gradlew build -Pmc=26.4.1`
3. Los .jar quedan en `salida/`.

## Instalar
Fabric Loader 0.20.1 o superior + Fabric API + el .jar **de tu versión exacta** en `mods/`.
En multijugador lo necesitan el servidor y todos los jugadores.

## Cómo funciona
| Dificultad | Tiempo | Bloques |
|---|---|---|
| Fácil | 10 s | tierra, piedra, madera y el resto |
| Intermedia | 13 s | carbón, hierro, cobre, oro, redstone, lapislázuli, cuarzo |
| Difícil | 16 s | diamante, esmeralda, obsidiana, mesa de encantamientos, cofre de ender, generadores |
| Muy difícil | 20 s | escombros ancestrales, bloque de netherita, faro |

- Picas el bloque como siempre; cuando iba a romperse aparece la pregunta. Si aciertas, se rompe.
- Mientras respondes no recibes daño. No se puede cerrar la pantalla con Esc.
- Salir del mundo con una pregunta abierta cuenta como fallo.
- En creativo y espectador no pregunta.
- Al fallar desaparecen los bloques colocados (poco a poco, desde donde estás; las zonas lejanas
  al acercarte) y el objeto en inventarios, cofres que abras, crafteos, intercambios y suelo.
- Los minerales normal y de pizarra profunda caen juntos. Lo que ya se obtuvo del mineral
  (diamantes, lingotes) no se borra.

## Ajustes (`config/quizblock.json`, se crea al arrancar)
```json
{
  "segundosFacil": 10,
  "segundosIntermedio": 13,
  "segundosDificil": 16,
  "segundosMuyDificil": 20,
  "preguntarEnBloquesInstantaneos": true,
  "preguntarEnCreativo": false,
  "dificultadPorBloque": { "minecraft:stone": "intermedio" }
}
```
`preguntarEnBloquesInstantaneos: false` evita preguntas al romper hierba, flores o antorchas.

## Añadir preguntas
Crea `config/quizblock_preguntas.txt`, una por línea (niveles 1 a 4; la primera respuesta es la correcta):
```
P|1|¿Pregunta?|Correcta|Mala|Mala|Mala
```

## Lista de eliminados
Está en `quizblock_eliminados.txt`, dentro de la carpeta del mundo. Si la borras con el mundo
cerrado, el mod deja de eliminar esos bloques, pero los ya borrados no vuelven.
