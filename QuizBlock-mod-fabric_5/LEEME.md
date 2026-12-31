# QuizBlock (Fabric, Minecraft 1.21 a 26.4.1)

Para romper un bloque hay que responder una pregunta. Si fallas o se acaba el tiempo,
ese bloque se elimina de todo el mundo.

**Pruébalo primero en un mundo nuevo o haz copia de seguridad: la eliminación no se puede deshacer.**

## Compilar

**Solo para 26.4 (lo más fácil):** doble clic en `COMPILAR_26.4.bat`. Descarga Java 25 la primera vez,
deja el .jar en `salida/` y, si algo falla, guarda el error en `registro.txt`.

Sale un .jar por cada versión de Minecraft (`quizblock-mc<versión>-1.4.1.jar`).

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

## Sala de espera y votación
1. Al entrar aparece la **sala de espera** con la lista de jugadores. No se pueden romper bloques ni se recibe daño.
2. El **anfitrión** pulsa **Jugar** cuando estén todos. Es el primero que entra, o el que pongas en
   `"anfitrion"` dentro de `config/quizblock.json` (si no está conectado, vale el primero que entró).
3. Todos **votan** el modo (30 s). Se puede cambiar el voto hasta que termine; acaba antes si ya votaron todos.
4. Gana el modo con más votos; si hay **empate** (o nadie vota), se elige al azar. En Heart Risk se usa
   la dificultad más votada, y si empatan, una de ellas al azar.

El modo se decide **una sola vez por mundo**. Quien entre después juega directamente.

## Modos de juego

### Block Unlock
Picas como siempre; cuando el bloque iba a romperse aparece la pregunta.
- En multijugador, los demás ven quién quiere desbloquear qué y, hasta que responda, **no pueden
  romper, golpear ni usar** ese tipo de bloque.
- **Aciertas:** se rompe y ese tipo de bloque queda desbloqueado para siempre (para todos en el mundo).
- **Fallas o se acaba el tiempo:** ese bloque se elimina de todo el mundo (colocado, inventarios,
  cofres que abras, crafteos y suelo). La eliminación avanza poco a poco desde donde estás.
- El mineral normal y el de pizarra profunda cuentan por separado: cada uno tiene su propia pregunta.

| Dificultad | Tiempo | Bloques |
|---|---|---|
| Fácil | 10 s | tierra, piedra, madera y el resto |
| Intermedia | 13 s | carbón, hierro, cobre, oro, redstone, lapislázuli, cuarzo |
| Difícil | 16 s | diamante, esmeralda, obsidiana, mesa de encantamientos, cofre de ender, generadores |
| Muy difícil | 20 s | escombros ancestrales, bloque de netherita, faro |

### Heart Risk
Los bloques se rompen con normalidad y las preguntas llegan sin avisar: entre **1 y 4 minutos**
de juego después de responder la anterior, al azar y por separado para cada jugador.

| Dificultad | Preguntas | Tiempo para responder | Racha para recuperar un corazón |
|---|---|---|---|
| Fácil | fáciles | 10 s | 5 |
| Normal | intermedias | 13 s | 4 |
| Difícil | difíciles y muy difíciles | 16 o 20 s | 3 |

Si fallas pierdes un corazón de vida máxima y la racha vuelve a cero. Al perder el décimo mueres
y vuelves a empezar con los diez. La racha solo cuenta mientras te falte algún corazón.

En ambos modos: no recibes daño mientras respondes, salir con una pregunta abierta cuenta como
fallo, y en espectador no pregunta.

## Anti-trampas (siempre activo)
- **Comandos:** los jugadores solo pueden usar `/msg`, `/tell`, `/w`, `/me`, `/say`, `/teammsg`, `/tm`,
  `/help`, `/list`, `/trigger` y los de administrar un servidor (`/kick`, `/ban`, `/ban-ip`, `/banlist`,
  `/pardon`, `/pardon-ip`, `/whitelist`, `/save-all`, `/save-on`, `/save-off`, `/stop`). Todo lo demás se cancela,
  también los de otros mods, y se avisa a todos. La consola del servidor y los bloques de comandos no se tocan.
- **Aviso:** cada jugador lo ve en el idioma de su juego (47 variantes; el resto, en inglés).
- **Crear mundo:** "Dificultad" queda fija en Normal (Difícil en Extremo), "Permitir trucos" apagado,
  y no se puede elegir Creativo.
- **Dentro del mundo:** la dificultad queda bloqueada, y quien pase a creativo o espectador vuelve a
  supervivencia (salvo el espectador tras morir en Extremo).

## Ajustes (`config/quizblock.json`, se crea al arrancar)
```json
{
  "segundosFacil": 10,
  "segundosIntermedio": 13,
  "segundosDificil": 16,
  "segundosMuyDificil": 20,
  "minutosMaximos": 4,
  "segundosDeEspera": 60,
  "rachaFacil": 5,
  "rachaNormal": 4,
  "rachaDificil": 3,
  "corazonesPorFallo": 1,
  "anfitrion": "",
  "segundosVotacion": 30,
  "preguntarEnBloquesInstantaneos": true,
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
