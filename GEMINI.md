---
description: Reglas de diseño y arquitectura para Witchery Expansion 1.20.1 (proyecto definitivo)
---

# Principios de Diseño — Witchery Expansion (1.20.1 Definitivo)

## Proyecto Activo y Proyectos Retirados
- **Proyecto definitivo activo:** `witchery-expansion-1.20.1/` (addon Forge 1.20.1 sobre `AuramMods/Witchery v1.0.7`, desplegado en el servidor privado del Mac mini).
- **Retirados / no usar:** `src/` (**Witchery 1.7.10** legacy, solo referencia de lectura histórica) y `arcane-witchery-1.20.1/` (prototipo standalone descartado — no desarrollar ni enlazar nuevo contenido allí).

## Identidad de Brujería (no duplicar sistemas nativos)
- **No crear sistemas genéricos paralelos** (como una "Forja de Hechizos" o varita de maná independiente) que dupliquen mecánicas existentes de Witchery.
- Todo el *spellcrafting* y la magia modular deben integrarse **dentro del sistema nativo de Witchery**: **Custom Brews en el Caldero**, **Dispersals** (`Chain`, `Mantle`, `Spirit`, etc.), **Rituales y patrones de círculo**, **Maldiciones**, **Muñecos Vudú (Poppets)**, **Familiares**, **Infusiones**, **Aquelarre** y **Bruja Suprema**.
- Al tomar inspiración de otros mods (por ejemplo, **Ars Magica**), adoptar únicamente **estructuras de estrategia y progresión** (árbol de habilidades, ramas con especialización y trade-offs, afinidades, nivel mágico, XP por disciplina), nunca reemplazar la fantasía de brujería física/ritual de Witchery.
- **Integración estructural obligatoria (nunca sistemas sueltos):** Todo nuevo efecto de brebaje o hechizo debe quedar siempre vinculado de forma simultánea a la estructura nativa de Witchery:
  1. Registro (`ModEffects` o `SymbologyRegistry`).
  2. Receta física / ingrediente simbólico en el Caldero (`GuidedHerbologyAndAlchemyEvents`) o trazo de varita.
  3. Entrada en el Códice del Grimorio (`CodexRegistry`) con su descripción e ingrediente.
  4. Localización sincronizada en `es_es.json` (y variantes `es_*`) y `en_us.json`.
  5. Sin duplicar ni crear efectos casi idénticos: consolidar efectos similares en uno general y claro.
- **Prioridad al mod base Witchery:** Tanto en diseño, progresión y recetas como en la base de conocimiento de Baba Yaga (`BabaYagaKnowledgeBase`), **priorizar siempre primero el mod base Witchery** (altar, horno de humos, destilería, caldero, tizas, poppets, rituales, brebajes y jefes clásicos) por encima de los sistemas del addon. No copiar ni redistribuir código ni assets *All Rights Reserved* de `AuramMods/Witchery`.

## Lore, Folclore y Referencias Culturales (esencia Witchery)
- Dar fuerte presencia a conexiones, nombres, mecánicas e ítems inspirados en la magia clásica del cine, la literatura y el ocultismo histórico, reinterpretados con la estética táctil y ritualista de Witchery:
  - **Harry Potter:** Red Flu (`Floo Network`), Horrocrux, Juramento Inquebrantable (`Unbreakable Vow`), Encantamiento Fidelio, Legeremancia, Marca Tenebrosa (`Morsmordre`), Maldiciones Imperdonables (`Imperio`, `Crucio`, `Avada Kedavra`), Trasladores (`Portkey`), Beso del Dementor, Piedra Filosofal y hechizos de trazo de la Rama Mística.
  - **El Mago de Oz y cuentos clásicos:** brujas rivales, escobas, Baba Yaga, mortero volador, simios/familiares alados, zapatillas de rubí/hielo, reliquias encantadas y espejos.
  - **Mundodisco (*Terry Pratchett*):** la Muerte con su túnica, capucha, guadaña y mano espectral, junto a su caballo esquelético **Binky** (`Binky's Skull`).
  - ***Macbeth* (*William Shakespeare*):** las tres brujas e ingredientes clásicos del caldero (`Wool of Bat`, `Tongue of Dog`, `Toe of Frog`, mandrágoras, sapos).
  - ***El Señor de los Anillos* / Tolkien y fantasía clásica:** **Ents** (`EntityEnt`, `Bark Belt`), hobgoblins mineros, **Koboldite** y los jefes hermanos **Mog** y **Gulg**.
  - **Ciencia ficción y literatura clásica:** **Treefyd** (*El día de los trífidos* de John Wyndham), **Polynesia Charm** (*Doctor Dolittle* de Hugh Lofting), **Critter Snare** (plantas carnívoras estilo *La tiendita de los horrores*).
  - **Vampiros, licántropos y cazadores góticos:** tradición de *Drácula* / *Van Helsing* / *Supernatural* / *The Witcher* (cáliz de sangre, espada bastón, ataúd, ajo, plata, hipnosis, **Lilith**, **Witch Hunters/Inquisidores**).
  - **La Cacería Salvaje (*Wild Hunt*) y mitología celta/nórdica/irlandesa:** **Horned Huntsman** (Cernunnos / *Wild Hunt*), cuerno y lanza de caza, *Banshee*, *Poltergeist*, *Spectre* y *Hellhound* (sabuesos infernales).
  - **Espejos, reflejos y terror onírico:** *Blancanieves* (`Mirror, mirror on the wall`), *Alicia a través del espejo* (Lewis Carroll), *Bloody Mary* (mundo del espejo y doppelgängers) y *Pesadilla en Elm Street* (*Spirit World* y *Curse of Waking Nightmare*).
  - **Terror folclórico (*The Wicker Man*), demonología y plagas bíblicas:** `Bloodied Wicker Bundle` (*The Wicker Man*), `Lord of Torment` / dimensión de *Torment* (*Hellraiser* / *Infierno de Dante*), **Maître Léonard** (`Leonard's Urn`, *Dictionnaire Infernal*), lluvia de sapos (Plagas de Egipto / *Magnolia*) y eclipses rituales.
  - **Wicca y brujería moderna (*The Craft*, *Charmed*, *Practical Magic*):** `Arthana`, `Boline`, cáliz, candelabro, `Taglock Kit`, atadura de fetiches y el **Aquelarre (`Coven`)** como unidad ritual.
  - **Folclore, ocultismo y demonología histórica:** geometría de círculos y sellos rituales, pactos de sangre, aquelarres, inquisición/caza de brujas (`Heretic's Trial`), vudú/poppets, adivinación con espejos/bolas de cristal, grimorios antiguos y simbología tradicional (sin perder el tono propio de Minecraft/Witchery).
  - **Cine y series clásicas de brujería:** priorizar siempre rituales con preparación, ingredientes con significado simbólico, reglas estrictas y consecuencias/costes reales frente a magia genérica "de botón".

## Arquitectura del Port 1.20.1 (`witchery-expansion-1.20.1/`)
- El mod 1.20.1 es un **addon que depende obligatoriamente (`mandatory=true`) de `witchery`** (**AuramMods/Witchery** `v1.0.7`, colocado en `libs/` como `witchery-1.0.7.jar`, sin dependencia de Architectury). **No debe diseñarse como mod standalone** ni duplicar ítems, bloques, recetas o sistemas que ya existan en `witchery:*`: todo debe extender y mejorar el mod base (usando sus ingredientes, herramientas, caldero, tizas, altares y rituales nativos).
- **Integración limpia respetando licencia:** `AuramMods/Witchery` declara `All Rights Reserved` (con código público en GitHub); la integración se hace siempre como addon separado (`mandatory=true` en `mods.toml`, `implementation fg.deobf(...)` desde `libs/`), llamando a sus APIs públicas (`InfusionEnergy`, `TaglockItem`, `LeonardsUrnItem`), IDs exactos estilo 1.7.10 (`witchhand`, `mysticbranch`, `taglockkit`, `spectralstone`, `embermoss`, `spanishmoss`, `bat_wool`, `dog_tongue`, `seedsbelladonna`, `seedsartichoke`, `brew_of_grotesque`, `witchwood`, `witchwoodslab`, `spinningwheel`, `crystalball`, `enchanted_broom`), recetas JSON con `witchery:*`, eventos de Forge y **hooks mínimos en tiempo de ejecución vía SpongePowered Mixin** (`BrewMixture`, `GuideBookPages`, `LeonardsUrnMenu`) únicamente para interoperabilidad total en el servidor privado — nunca copiando, modificando el JAR ni redistribuyendo código/assets de `witchery-1.0.7.jar`.
- **Experiencia de un solo mod (`WitcheryCompat` + Mixins):** Toda herramienta, caldero, brebaje, libro nativo (`cauldronbook`, `book_circle_magic`, `book_symbology`, `book_herbology`), tiza, ritual, Urna de Léonard o varita del addon debe funcionar de forma unificada con su equivalente nativo de `witchery:*` mediante helpers en `WitcheryCompat` (`isWitchHand`, `isMysticBranch`, `isBoline`, `isTaglockKit`, `isVoodooPoppet`, `isWitchCauldron`, `isWitchChalkOrCandle`, `grantBothInfusions`, `syncInfusionFromBaseIfNeeded`, `readNativeTaglock*`, `getWitchWoodType`) y los Mixins de registro en tiempo de ejecución (`NativeBrewBridge`, `GuideBookPagesMixin`, `LeonardsUrnMenuSlotMixin`).
- **Hoja de ruta de unificación definitiva:**
  1. Todos los `ModEffects` únicos (72 total, sin duplicados contra `witchery-1.0.7.jar`) se inyectan en `BrewMixture.INGREDIENTS` (caldero nativo, modificadores nativos, `witchery:cauldronbook` y las 4 runas de `witchery:leonardsurn`).
  2. Todos los rituales (`RiteRegistry`), hechizos de trazo (`SymbologyRegistry`) y guías de santuario/naturaleza se proyectan en los libros nativos (`book_circle_magic`, `book_symbology`, `book_herbology`) con diagramas de círculo nativos.
  3. Despliegue determinista en el Mac mini vía `./deploy-macmini.sh` (`save-all` → verificación SHA-256 → reemplazo directo en `mods/` → `stop` para reinicio limpio con `launchd` → verificación de `latest.log`).
- Mantener la localización sincronizada en `es_es.json` (y variantes `es_*`) y `en_us.json`.

## Despliegue en el Servidor Remoto (Mac mini)
- El servidor activo de **Witchery Expansion 1.20.1** ya corre en el **Mac mini** (`imac@100.78.62.79`, ruta `/Users/imac/servicios/witchery-server-1.20.1`).
- Después de completar cualquier cambio de código, UI o localización en `witchery-expansion-1.20.1/`, **siempre** compilar, subir el nuevo JAR y reiniciar limpiamente el servidor ejecutando `./deploy-macmini.sh` (por defecto espera `15` s con `save-all` vía RCON) para que los cambios surtan efecto.
- Si también se pide publicar la actualización online en GitHub Releases (`release-1.20.1/`), usar `./publish-1.20.1.sh` (con `--bump-patch` si corresponde).
