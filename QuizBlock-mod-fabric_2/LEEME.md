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

## Modos de juego
Al entrar a un mundo se elige uno, **una sola vez por mundo** (en multijugador lo elige el primero
que lo haga). Con Esc puedes salir al menú; el selector vuelve a aparecer hasta que elijas.

### Block Unlock
Picas como siempre; cuando el bloque iba a romperse aparece la pregunta.
- **Aciertas:** se rompe y ese tipo de bloque queda desbloqueado para siempre (para todos en el mundo).
- **Fallas o se acaba el tiempo:** ese bloque se elimina de todo el mundo (colocado, inventarios,
  cofres que abras, crafteos y suelo). La eliminación avanza poco a poco desde donde estás.
- El mineral normal y el de pizarra profunda cuentan juntos.

| Dificultad | Tiempo | Bloques |
|---|---|---|
| Fácil | 10 s | tierra, piedra, madera y el resto |
| Intermedia | 13 s | carbón, hierro, cobre, oro, redstone, lapislázuli, cuarzo |
| Difícil | 16 s | diamante, esmeralda, obsidiana, mesa de encantamientos, cofre de ender, generadores |
| Muy difícil | 20 s | escombros ancestrales, bloque de netherita, faro |

### Heart Risk
Los bloques se rompen con normalidad y cada cierto tiempo de juego aparece una pregunta.

| Dificultad | Cada | Preguntas | Tiempo para responder |
|---|---|---|---|
| Fácil | 3 min | fáciles | 10 s |
| Normal | 5 min | intermedias | 13 s |
| Difícil | 7 min | difíciles y muy difíciles | 16 o 20 s |

Si fallas pierdes un corazón de vida máxima. Al perder el décimo mueres y vuelves a empezar
con los diez. Se avisa 10 segundos antes de cada pregunta.

En ambos modos: no recibes daño mientras respondes, salir con una pregunta abierta cuenta como
fallo, y en creativo y espectador no pregunta.

## Ajustes (`config/quizblock.json`, se crea al arrancar)
```json
{
  "segundosFacil": 10,
  "segundosIntermedio": 13,
  "segundosDificil": 16,
  "segundosMuyDificil": 20,
  "minutosFacil": 3,
  "minutosNormal": 5,
  "minutosDificil": 7,
  "corazonesPorFallo": 1,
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

## Volver a elegir modo
Con el mundo cerrado, borra `quizblock_mundo.json` de la carpeta del mundo (también borra los
desbloqueos y recupera los corazones).
