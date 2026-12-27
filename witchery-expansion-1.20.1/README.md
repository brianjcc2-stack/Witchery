# Witchery Expansion (Minecraft 1.20.1 - Forge 47)

Addon / expansión obligatoria (`mandatory=true`) para **AuramMods/Witchery `v1.0.7`** en **Minecraft 1.20.1 (Forge 47)** que porta tu contenido de `1.7.10` e integra un sistema profundo de **progresión por XP, 8 Vocaciones de Especialista y 6 Sendas Mayores en 3 Ejes Simétricos (Niveles 1–10)**, 100% fiel a la brujería física y ritual de Witchery, *Harry Potter*, *El Mago de Oz / Baba Yaga* y el ocultismo histórico.

## Conectar AuramMods/Witchery
1. Descarga `witchery-1.0.7.jar` desde [AuramMods/Witchery Releases](https://github.com/AuramMods/Witchery/releases/tag/v1.0.7) (no requiere Architectury API).
2. Cópialo en `witchery-expansion-1.20.1/libs/` y en tu carpeta `mods/` (cliente y servidor).
3. El addon se integra mediante `mandatory=true`, IDs exactos estilo 1.7.10 y APIs públicas (`InfusionEnergy`, `TaglockItem`) sin copiar ni redistribuir código/assets *All Rights Reserved* del mod base.

## Sistemas de Progresión Universal (Todo progresa con XP)
* **8 Vocaciones Brujas (Rangos `1–10` por XP + Especialidad Principal y Secundaria + 32 Nodos):**
  1. **Maestro de Pociones (`alchemy`):** Caldero, `Custom Brews`, `Dispersals` (`Chain`, `Mantle`, `Spirit`), ahorro de frascos y *Piedra Filosofal*.
  2. **Herbologista (`herbology`):** `Boline` astral, mutación guiada en `Mesa de Herbolaria`, cepas consagradas, rosas guardianas e inmunidad pasiva al veneno.
  3. **Hechicero (`sorcery`):** `Rama Mística`, **27 conjuros de trazo** (Grados `I–V`), combos elementales, *Priori Incantatem* y lanzamiento no verbal.
  4. **Ritualista (`rituals`):** Geometría de círculos, descuento de Altar, *Fidelio*, `Red Flu`, `Tarot` y sastrería arcana en la `Rueca`.
  5. **Malefactor (`curses`):** Artes Oscuras, *Silencio* a distancia, *Amnesia*, *Marca Tenebrosa* y *Beso del Dementor*.
  6. **Médium (`spirit`):** Infusiones del Alma, `Espejo de Azogue`, `Mansión del Espejo`, *Legeremancia* y *Lienzo de Dorian Gray*.
  7. **Vudú y Pactos (`blood`):** `Taglocks`, `Muñecos Vudú`, *Juramento Inquebrantable*, *Contrato Faustiano* y `Horrocrux` físico.
  8. **Domador (`nature`):** Familiares Inmortales (Nivel `1–10` con XP propia), `Flauta de Hueso`, `Escobas` y `Mortero Volador de Baba Yaga`.
  * *Especialización:* cualquier brujo aprende los Tiers `1–2` de todas las vocaciones, consagra **1 Especialidad Secundaria** (acceso a Maestría Tier `3` y `+10%` XP) y **1 Especialidad Principal** (acceso a Gran Maestría Tier `4`, `+25%` XP, bonos maestros y **Aura de Especialista** personalizable con `/especialista aura`).

* **6 Sendas Mayores en 3 Ejes Simétricos (Niveles `1–10` con barra de XP propia, purificables con el *Rito de la Llama Blanca*):**
  * **Eje 1 — Orden del Alba vs. Marca Tenebrosa:**
    * **Brujo Blanco / Auror (`/auror`):** `Revelio` oscuro, Vuelo de Luz Blanca (`V`), `Cadenas de Luz` (destransforma Animagos/Murciélagos), `Custodio del Alba`, `Égida del Patronus`, rastreo de `Horrocruxes` físicos (Niv. 8) y `Juicio del Alba` (Niv. 10).
    * **Brujo Tenebroso / Mortífago (`/tenebroso`, `/mortifago`):** iniciado con el *Rito del Juramento Tenebroso*. `Oclumancia Sombría`, Vuelo de Humo Negro (`V`), convocatoria de `Acólitos de la Marca`, `Aura de Pavor`, `Decreto de Silencio` (Niv. 6), `Sifón de Almas`, alerta y TP defensivo a tu `Relicario de Horrocrux` (Niv. 8), mando sobre no-muertos y `Eclipse del Señor Tenebroso` (Niv. 10).
  * **Eje 2 — Maldiciones Góticas Nocturnas:**
    * **Vampiro (`/vampire`):** reserva de sangre (`0–500`), `feed`, `mesmerize`, `speed`, `mist`, vuelo de `bat` (`V`, drena sangre) y `storm` (Niv. 10); arde bajo el sol directo.
    * **Licántropo (`/werewolf`):** *Rito de la Luna de Sangre*, Bestia forzosa en Luna Llena hasta dominar el Nivel 6, formas `wolf` y `beast` (`V`), `leap`, `scent`, `howl` y `pack` (Sabuesos Lunares).
  * **Eje 3 — Naturaleza Viva vs. Velo Espiritual:**
    * **Animago (`/animago`):** *Elixir Animago* madurado en Luna Llena y bebido en Tormenta Eléctrica. 5 espíritus animales (`Búho`, `Gato Negro`, `Ciervo Blanco`, `Sabueso Grim`, `Salamandra`), hitbox `1×1` y HP animal real (sin varita en cuerpo animal), `talk` (*Lengua Salvaje*), `ability` (*Instinto*), **`pack` (invoca `2 → 4 → 6` animales aliados de tu mismo tipo)**, `hunt` (orden de ataque a la manada), `totem` (pulso curativo), **`form` en Nivel 9 (cambio libre entre las 5 formas)** y `stampede` Alfa en Nivel 10.
    * **Caminante Espiritual (`/spirit`, `/espiritu`):** iniciado con el *Rito de Trascendencia del Velo* (sube del Nivel 1 al 10 por XP espiritual). `sight` (*Ojos del Velo*), caída lenta ectoplásmica y tregua con Phantoms, Vuelo de Humo (`V`, drena Energía), `wisps` (Allays astrales), `summon` (`3 → 5` Espectros Guardianes), `stealth`, `siphon`, **Bóveda del Vacío propia de 54 slots (`vault`)**, `phase` (atravesar muros) y `possess` (posesión de criaturas en Niv. 10).

* **Subsistemas con Progresión e Interfaz Completa (`Tecla G`):**
  * **Grimorio Maestro (`Tecla G`):** 6 pestañas interactivas (`Resumen`, `Vocaciones`, `Simbología`, `Sendas`, `Códice`, `Aquelarre`) con descriptores nivel por nivel (`1–10`) de las 6 Sendas, las 8 Vocaciones, paginación y botones de acción directa.
  * **Familiar Inmortal (`/pet`, `/familiar`, `/mascota`):** sube de **Nivel 1 a 10** ganando XP junto a ti, con *Bolsillo Espiritual* (`pocket`) y órdenes tácticas.
  * **Horrocrux Físico (`Relicario de Horrocrux`):** bloque ocultable en el mundo con `3` cargas de resurrección y contrajuego real entre Aurores y Tenebrosos.

## Atajos y Comandos Principales
* **Tecla `G`:** Abrir el `Grimorio Maestro del Aquelarre`.
* **Tecla `V`:** Metamorfosis Rápida (Animago, Vuelo Espiritual, Luz de Auror, Humo de Mortífago, Murciélago/Niebla, Lobo/Bestia).
* `/especialista` (`/maestria`) `status | elegir <rama> | secundaria <rama> | hitos | aura [on|off|color|densidad]`
* `/animago` `talk | ability | pack | hunt | totem | stampede | form <owl|cat|stag|grim|salamander> | human | guia`
* `/spirit` (`/espiritu`) `sight | smoke | wisps | summon | stealth | siphon | vault | phase | possess | human | guia`
* `/auror` (`/brujoblanco`) `sense | smoke | bind | sentinel | patronus | judgment | guia`
* `/tenebroso` (`/mortifago`) `smoke | summon | dread | silence | horrocrux | command | eclipse | guia`
* `/vampire` `feed | vision | mesmerize | speed | mist | bat | storm | guia`
* `/werewolf` `wolf | beast | human | leap | scent | howl | pack | guia`
* `/pet` (`/familiar`, `/mascota`) `bind | pocket | follow | stay | attack | goto | summon | status`
* `/coven` `task | newtask | deliver | weekly | raid`  |  `/floo list | /floo <destino>`
