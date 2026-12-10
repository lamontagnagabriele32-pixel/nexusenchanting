# Custom Enchantments (NeoForge 1.21.1)

Mod con 75 incantesimi personalizzati e cinque tavoli specializzati con la schermata di incantamento di Minecraft.

## Comandi

I tasti delle abilità attive si cambiano in **Opzioni → Comandi → Assegnazione tasti → Nexus Enchanting**. Tenendo premuto Shift sul tooltip di un oggetto incantato puoi vedere il tasto attualmente assegnato.

| Abilità | Tasto predefinito |
| --- | --- |
| Shadow Step | V |
| Nullstep | B |
| Phase | G |
| Endstep | H |
| Infernal Recall | J |
| Reality Anchor | N |

Endstep e Infernal Recall usano una pressione per fissare il punto e una seconda per tornare. Reality Anchor usa lo stesso schema per salvare e poi ripristinare lo stato dopo il cooldown. Phase richiede di stare fermi tre secondi di fronte a un muro. Gli effetti che dipendono dal normale movimento o combattimento si attivano quando si verifica la rispettiva condizione.

## Build e test

Usa Java 21 e `./gradlew build` (`gradlew.bat build` su Windows). Il JAR si trova in [build/libs](build/libs). Usa la stessa versione del mod sul server e sui client NeoForge 1.21.1. La suite Gradle `test` esegue i controlli in una JVM separata senza avviare il gioco.

Vedi RIEPILOGO.md per l'elenco completo di cio' che e' stato implementato, come compilare/testare,
e le limitazioni note.
