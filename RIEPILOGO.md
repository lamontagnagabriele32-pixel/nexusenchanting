> **Corretto di nuovo: ogni riga ora porta la sua etichetta, non solo la prima riga di una categoria**
>
> Col giro precedente, una categoria con tanti incantesimi (es. Arma, 23) riempiva più righe ma
> l'etichetta compariva solo sulla prima - le righe successive sembravano "staccate" dalla
> categoria. Corretto: ora ogni singola riga porta all'inizio l'etichetta della sua categoria (es.
> "Incantesimi Arma" si ripete su tutte e 3 le righe che servono per contenere i suoi 23
> incantesimi), quindi scorrendo non c'è mai ambiguità su quale riga appartiene a quale categoria.
> Tra una categoria e la successiva resta la riga vuota di separazione.
>
> **Aggiunta una riga vuota di separazione tra una categoria e l'altra**
>
> Dopo il tuo "fai che è a righe es: Bow / Vuoto / Chestplate / ecc": ora tra un blocco categoria e
> il successivo c'è sempre una riga intera completamente vuota, non solo l'allineamento a inizio
> riga di prima. Quindi scorrendo si vede: riga/e con l'etichetta e i libri di una categoria, una
> riga vuota, poi la categoria successiva - ripetuto per tutte e 9 le categorie più il blocco
> materiali iniziale. Verificato via calcolo che l'intero elenco (24 righe totali) resta allineato
> dall'inizio alla fine.
>
> **Righe allineate: ogni blocco categoria ora riempie righe intere, niente più taglio a metà riga**
>
> La griglia della creativa è larga 9 caselle. Prima, un blocco (etichetta + libri di quella
> categoria) poteva finire a metà riga, facendo iniziare l'etichetta della categoria successiva in
> un punto a caso della riga invece che all'inizio. Corretto riempiendo ogni blocco con caselle
> vuote "di riempimento" (un pannello di vetro senza nome visibile) fino alla fine della riga, così
> ogni etichetta di categoria comincia sempre all'inizio di una nuova riga. Verificato via calcolo
> che tutti i blocchi (materiali + le 9 categorie) risultano allineati a fine riga.
>
> **Corretto: la suddivisione per categoria va DENTRO l'unico tab, non in 9 tab separati**
>
> Avevo capito male la richiesta precedente e avevo creato 9 tab separati nella barra laterale
> della creativa. Corretto: ora c'è di nuovo un solo tab "Nexus Enchanting" (cristallo + 5 tavoli +
> tutti i 75 libri), ma dentro quel tab i libri sono raggruppati a blocchi per categoria d'uso
> (Arma, Attrezzo, Arco, Elmo, Corazza, Stivali, Scudo, Canna da Pesca, Armatura), e prima di ogni
> blocco compare un pannello di vetro grigio con il nome della categoria scritto sopra (in giallo
> grassetto, es. "Incantesimi Arma") che funge da etichetta/separatore visivo - non è un oggetto
> vero, serve solo a marcare dove inizia ogni gruppo scorrendo l'inventario creativo. Verificato di
> nuovo che i 75 incantesimi finiscano tutti in esattamente un blocco, nessuno perso o duplicato.
>
> **Icone "usabile su..." sostituite con quelle che hai mandato tu, e per gli incantesimi validi su tutta l'armatura ora compaiono tutte e 4 le icone**
>
> - Sostituite le icone di spada, piccone, arco, elmo, corazza, stivali con le 7 texture che hai
>   inviato (stile diamante vanilla), più una nuova icona gambali che prima non veniva usata.
> - Per i 3 incantesimi davvero validi su qualsiasi pezzo di armatura (Soulbound, Nexus Resonance,
>   Ashbound — unici con il tag reale #minecraft:enchantable/armor) ora compaiono tutte e 4 le
>   icone insieme (elmo+corazza+gambali+stivali) invece di una sola a rappresentare le altre. Gli
>   altri incantesimi che la tua mod elenca come "corazza" restano con la sola icona corazza: ho
>   controllato il tag reale (#minecraft:enchantable/chest_armor) ed è davvero solo quel pezzo, non
>   tutta l'armatura — mostrare 4 icone lì sarebbe stato sbagliato.
> - Scudo e canna da pesca restano con l'icona precedente (non sostituite in questo giro, non
>   incluse tra le immagini inviate).
>
> **Icona "usabile su..." spostata dentro il tooltip: ora accanto al nome dell'incantesimo, e icone poco chiare ridisegnate**
>
> Segnalato che alcune icone non si riconoscevano bene e che il formato voluto era "{nome incantesimo} {icona}". Fatto così:
> - L'icona non è più un badge separato sopra lo slot dell'oggetto: ora è un piccolo simbolo scritto
>   subito dopo il nome, sulla stessa riga del tooltip (es. "Vibrant Mark V [icona spada]") — tecnica
>   standard di Minecraft per inserire piccole immagini dentro al testo (un font bitmap personalizzato,
>   un carattere per categoria), non un disegno sopra lo slot. Essendo testo, è sempre nitido a
>   qualsiasi dimensione, a differenza delle versioni precedenti.
> - Funziona automaticamente sia sui libri incantati sia sull'arma/attrezzo/armatura vera una volta
>   incantata, perché in entrambi i casi il nome compare nel tooltip — nessuna registrazione speciale
>   necessaria.
> - Ridisegnate le 4 icone meno chiare: piccone (ora si vede testa+manico, non solo una riga),
>   corazza (ora ha una forma da gilet/busto riconoscibile, non più un bicchiere), arco (arco+corda+
>   freccia visibili) e canna da pesca (asta più spessa + lenza + galleggiante rosso/bianco).
> - Rimosso il precedente overlay a schermo (IItemDecorator) e la sua registrazione, non più
>   necessari con questo approccio.
>
> **Icona "usabile su..." di nuovo rifatta: tornata all'overlay a schermo, ma ora si vede anche sull'arma/oggetto incantato**
>
> Avevi segnalato due problemi con l'approccio precedente (icona incorporata nella texture del
> libro): non si vedeva bene, e soprattutto non compariva mai sull'arma/attrezzo/armatura una volta
> incantato davvero (solo sul libro). Ho analizzato entrambi i problemi:
> - "Non si vede bene": l'iconcina era incollata dentro una texture di soli 16x16 pixel a una scala
>   di appena 6x6 — a quella dimensione il sistema di Minecraft che sfoca le texture degli oggetti in
>   lontananza (mipmapping) la rendeva quasi illeggibile nello slot dell'inventario. Non era un
>   problema risolvibile restando su quella strada.
> - "Deve vedersi anche sull'arma": qui il problema era strutturale, non di dettaglio. Il trucco della
>   texture-con-layer funziona SOLO per il libro incantato, perché serve un modello 3D diverso per
>   ogni combinazione di oggetto base (spada di legno, di ferro, di netherite, piccone, elmo...) e
>   categoria di icona — centinaia di varianti da creare a mano, non praticabile.
> - Soluzione: tornato all'overlay disegnato a schermo (IItemDecorator, lo stesso approccio del giro
>   precedente a questo, che compilava correttamente), ma con due correzioni rispetto ad allora:
>   icona più piccola (8x8 invece di piena dimensione) e posizionata in alto a sinistra sullo slot,
>   lontana sia dal contatore quantità sia dalla barra di durabilità (entrambi in basso); e registrata
>   su OGNI oggetto del gioco (non solo sui libri), controllando sia gli incantesimi "immagazzinati"
>   nei libri sia quelli davvero applicati all'oggetto — quindi ora l'iconcina compare anche su
>   spada/piccone/armatura incantati per davvero, non solo sul libro.
> - Rimossi tutti i file del tentativo precedente (modelli/texture del libro con layer, l'override
>   del modello vanilla del libro incantato) per non lasciare codice morto in giro.
>
> **Icona "usabile su..." rifatta da zero: ora è dentro la texture del libro, non più disegnata a schermo**
>
> Hai chiesto di rimpicciolirla ancora e di provare un approccio diverso: prendere la texture del
> libro incantato e metterci l'icona "accanto", con una texture diversa per ogni tipo di
> incantesimo. Fatto esattamente così, ed è un approccio migliore di quello precedente:
> - Niente più overlay disegnato a runtime sopra lo slot (quello si vedeva sempre un po' grande e
>   "appiccicato"). Ora ogni libro incantato con un nostro incantesimo usa un vero e proprio
>   modello/texture diverso, con l'iconcina (circa 6x6 pixel, in basso a destra) incorporata
>   direttamente nella texture del libro stesso tramite il sistema di layer di Minecraft (lo stesso
>   meccanismo delle macchie sugli spawn egg o della tinta del cuoio) — quindi niente conflitti con
>   la barra di durabilità o il contatore quantità.
> - 8 varianti (spada, piccone, arco, elmo, corazza, stivali, scudo, canna da pesca — "armatura
>   generica" usa l'icona della corazza come prima). La texture base del libro resta quella vera di
>   Minecraft: non sovrascriviamo i pixel del libro, aggiungiamo solo un layer con l'iconcina sopra.
> - La scelta della variante avviene impostando un piccolo numero (custom_model_data) sul libro nel
>   momento in cui viene creato (comando /nexustest books e tab creativa); un libro già esistente
>   creato da una versione precedente della mod non lo riceve automaticamente — andrebbe dato di
>   nuovo con /nexustest books per avere l'icona aggiornata.
> - Rimosso il vecchio sistema a overlay (IItemDecorator) visto che non serve più: EnchantUsageIcons
>   ora sceglie sia la categoria dell'icona sia il modello giusto in un colpo solo.
>
> **Icona "usabile su..." rimpicciolita e spostata**
>
> Su richiesta: l'icona era 7x7 ed era in basso a sinistra, sovrapposta al disegno del libro. Ora è
> 5x5 e sta in alto a destra, accanto al libro invece che sopra, e non si sovrappone più al
> contatore/barra di durabilità che vanilla disegna in basso a destra.
>
> **Fix di compilazione sull'icona "usabile su..." (il giro precedente non compilava)**
>
> Il giro precedente ti ho consegnato uno zip che in realtà NON compilava: avevo usato un metodo
> (`IClientItemExtensions#renderItemDecorations`) e un evento (`RegisterClientExtensionsEvent`) che
> non esistono davvero in questa versione di NeoForge — per questo l'icona non si vedeva per
> niente, non era un problema di posizionamento. Ho controllato la documentazione reale di NeoForge
> 1.21.x per questo giro specifico (invece di andare a memoria) e corretto con l'interfaccia e
> l'evento che esistono davvero:
> - `client/EnchantUsageDecorator.java` ora implementa `net.neoforged.neoforge.client.IItemDecorator`
>   (metodo `render(GuiGraphics, Font, ItemStack, int, int)`), fatto apposta da NeoForge per
>   disegnare qualcosa extra su uno slot oggetto dopo la barra di durabilità/contatore.
> - `ClientSetup.java` lo registra tramite `RegisterItemDecorationsEvent` (quello vero) invece
>   dell'evento inventato.
> - Corretto anche un secondo errore di compilazione reale: `ParticleTypes.OBSIDIAN_TEAR` non
>   esiste (il nome vero è `FALLING_OBSIDIAN_TEAR`), usato dalla particella di Dimensional Anchor.
>
> Con questi due fix il progetto dovrebbe compilare; l'icona comparirà in basso a sinistra sullo
> slot di ogni libro/oggetto incantato con uno dei nostri incantesimi (vicino al nome dell'oggetto,
> non sovrapposta al testo).
>
> **Nuovo: icona "usabile su..." + tutti gli incantesimi visibili in creativa, e giro di bugfix sulle segnalazioni**
>
> **Icona sotto i libri incantati**: ogni libro incantato (inventario, creativa, casse) ora mostra
> una piccolissima icona (spada/piccone/arco/elmo/corazza/gambali/stivali/scudo/canna da pesca) in
> basso a sinistra per capire a colpo d'occhio su che tipo di oggetto va usato quell'incantesimo.
> La categoria di ognuno dei 75 incantesimi è in EnchantUsageIcons.java, verificata via script
> contro i file JSON reali (75/75, nessuna discrepanza). Il disegno effettivo è in
> client/EnchantUsageDecorator.java, registrato su Items.ENCHANTED_BOOK tramite
> RegisterClientExtensionsEvent — usa la firma reale con GuiGraphics di questa versione, non quella
> abbozzata (e non funzionante) di un giro precedente.
>
> **Tutti i 75 incantesimi visibili nella tab creativa**: prima la tab mostrava solo i materiali e
> i 5 tavoli; ora elenca anche un libro incantato (al livello massimo) per ciascuno dei 75
> incantesimi, raggruppati per tavolo (Ocean, Nether, Void, Skulk, Nexus) nello stesso ordine dei
> pool.
>
> **Bugfix dalle segnalazioni più recenti:**
> - **Singularity — bug vero trovato**: il "tiraggio" debole (hit 1-4 della sequenza) veniva
>   applicato lato server ma senza marcare `hurtMarked`, quindi il client non riceveva mai la
>   sincronizzazione della velocità — il mob si muoveva sul server ma sembrava non muoversi affatto
>   a schermo. Per questo sembrava "non funzionare". Corretto copiando lo stesso pattern già
>   funzionante di Gravity Well; aggiunta anche una particella ad ogni colpo che costruisce la
>   sequenza, non solo all'esplosione finale.
> - **Dimensional Anchor vs Time Break — duplicazione confermata e risolta**: avevi ragione,
>   erano funzionalmente lo stesso incantesimo (entrambi "chance di Slowness al colpo"). Dimensional
>   Anchor ora non applica più nessun debuff di movimento: segna il bersaglio come "ancorato" per
>   qualche secondo e durante quella finestra blocca davvero il teletrasporto (cancella l'evento
>   EntityTeleportEvent — copre teletrasporto di Enderman, Perla dell'Ender, Frutto Chorus), che è
>   letteralmente quello che la descrizione dell'incantesimo dice da sempre. Time Break resta
>   invariato (Slowness al colpo, tavolo Nexus, il più raro della mod).
> - **Vibrant Mark — riprogettato come richiesto**: prima marcava su QUALSIASI colpo; ora marca solo
>   su un colpo in melee fatto accovacciati, oppure su una freccia sparata da accovacciati (la
>   freccia viene "timbrata" al momento dello sparo perché potresti non essere più accovacciato
>   quando colpisce). Per rendere utile l'opzione arco, ho anche aggiunto l'arco agli oggetti su cui
>   Vibrant Mark può essere incantato (prima era solo spade/mazza/tridente).
> - **Warden's Challenge — bug vero trovato**: il contatore "tempo senza subire danni" partiva da 0
>   per chi non era ancora mai stato colpito in quella sessione, quindi il bonus era SEMPRE al
>   massimo dal primissimo colpo invece di aumentare col tempo come previsto. Corretto inizializzando
>   il contatore al primo tick del giocatore invece di lasciarlo a 0. Aggiunta anche una particella +
>   messaggio a schermo quando il bonus scatta, prima non c'era alcun segnale.
> - **Soul Fire Aspect**: non è possibile ricolorare la fiamma sul corpo del mob (il motore di gioco
>   usa sempre la texture arancione per qualsiasi entità in fiamme, non esiste un aggancio generico
>   per renderla "blu" senza modificare il renderer stesso — limite del motore, non del codice).
>   Quello che invece era davvero migliorabile: le particelle blu delle fiamme dell'anima prima
>   apparivano solo una volta al colpo iniziale (facili da perdere); ora continuano per tutta la
>   durata della bruciatura.
> - **Infernal Barrage**: aggiunto un indicatore visivo (particelle di fiamma + critico) quando
>   scatta il secondo colpo automatico, come richiesto, non essendoci alcun segnale prima.
> - **Core Destruction**: gli Slime/Magma Cube XL continuano tecnicamente a generare i figli piccoli
>   per una frazione di tick (limite del motore: non esiste un modo per cancellare lo split prima
>   che accada), ma ora vengono rimossi appena entrano nel mondo (invece che al prossimo tick del
>   giocatore), rendendo lo split molto meno visibile di prima. Segnalato da te come problema minore,
>   non un vero bug.
> - **Gravity Well**: nessun bug — il comportamento segnalato (i mob vanilla si raggruppano comunque
>   da soli) è una limitazione dell'IA vanilla dei mob, non dell'incantesimo; resta utile contro mob
>   con IA più elaborata, come osservato.
> - **Magnetize**: confermato, la descrizione visibile con Shift dice già "No Infinity." — nessuna
>   modifica necessaria.
>
> **Nuovo: descrizioni con Shift + avviso importante sul sandbox**
>
> Tenendo premuto **Shift** mentre passi il mouse su un oggetto o un libro con i nostri
> incantesimi, ora appare una riga di descrizione (grigia, corsivo) sotto ognuno che spiega cosa
> fa. Senza Shift premuto, appare un suggerimento "Hold SHIFT for enchantment info". Le 75
> descrizioni sono in EnchantDescriptions.java; l'aggancio e in client/EnchantmentTooltipHandler.java
> (evento ItemTooltipEvent, solo lato client).
>
> **Nota tecnica non legata al mod**: a meta di questo giro l'ambiente in cui lavoro si e
> resettato e ho perso la cartella di lavoro locale (non il tuo codice: l'ultimo zip che ti avevo
> consegnato era ancora disponibile ed e da li che ho ripreso, estraendolo di nuovo prima di
> continuare). Se in futuro un cambiamento sembra "sparito" da un giro all'altro, e utile che tu
> mi confermi di aver ricevuto l'ultimo zip cosi posso ripartire da quello.

> **Nuovo: /nexustest chest**
>
> Spawna una cassa doppia davanti al giocatore con 9 oggetti reali gia incantati (non libri):
> spada, elmo, corazza, gambali, stivali, scudo, arco, canna da pesca, piccone — ognuno con TUTTI
> gli incantesimi che quel tipo di oggetto supporta, tutti insieme, al livello massimo. I 75
> incantesimi entrano cosi in soli 9 oggetti pronti da indossare/usare subito, invece che in 75
> libri da combinare uno per uno all'incudine. Ho verificato riga per riga che ogni incantesimo
> finisca sull'oggetto giusto confrontando il comando con i 75 file JSON reali (nessuna
> discrepanza trovata). "/nexustest books" resta disponibile per chi preferisce i libri singoli.

> **Giro di bugfix su segnalazioni puntuali + comando di test.**
>
> - **Waterpierce**: ricontrollava l'oggetto in mano ad ogni tick della freccia — se nel frattempo
>   cambiavi arma, smetteva di funzionare. Ora l'incantesimo viene "timbrato" sulla freccia una
>   sola volta al momento dello sparo.
> - **Depth Angler**: usava la posizione DEL GIOCATORE per calcolare la profondità, ma quando peschi
>   sei quasi sempre a livello del mare o sopra — la profondità era sempre ~0. Ora misura la vera
>   profondità dell'acqua sotto il galleggiante.
> - **Sinking Strike**: spinta verso il basso triplicata (era troppo debole per notarsi).
> - **Upstream**: prima riduceva la velocità in modo generico (rallentando anche il nuoto normale);
>   ora annulla proprio il vettore di corrente dell'acqua, in modo più mirato.
> - **Dredger**: richiedeva la testa completamente sott'acqua (isUnderWater); ora basta essere in
>   acqua (isInWater), molto più permissivo per il mining normale.
> - **Cinderstep**: convertiva solo il blocco esatto sotto i piedi e solo se lava "sorgente" — per
>   questo si "fermava"/cadeva appena la lava era di tipo flowing. Ora converte un'area 3x3/5x5
>   intorno ai piedi (come Frost Walker vero) e accetta anche lava flowing.
> - **Infernal Recall**: la finestra per il doppio scatto era di soli 0.5 secondi (quasi impossibile
>   da centrare) — portata a 1.25s, più aggiunto un messaggio a schermo quando segni/torni al punto.
> - **Core Destruction**: gli Slime/Magma Cube piccoli venivano rimossi silenziosamente (niente
>   loot). Ora prima di farli sparire gli si dà comunque il drop equivalente (slimeball/magma cream).
> - **Hellfire**: bonus raddoppiato (0.3 -> 0.6 per stack) + particella di fuoco, era troppo debole
>   per accorgersene.
> - **Obsidian Aegis**: funzionava ma senza nessun segnale — ora una particella + messaggio a
>   schermo ad ogni stack guadagnato.
> - **Soulbound — bug vero trovato**: l'XP "conservata" veniva restituita al respawn SENZA ridurre
>   gli orb di XP che vanilla droppa comunque sul terreno alla morte — raccogliendo quegli orb più
>   l'XP restituita, si finiva con PIÙ XP di quanta se ne avesse prima di morire. Ora gli orb
>   droppati vengono ridotti della stessa percentuale trattenuta.
> - **Echo**: prima solo particelle (facile non accorgersi che stesse facendo qualcosa); ora dà
>   anche Glowing ai mob ostili rilevati, come chiesto.
> - **Hellbane**: controllato riga per riga, nessun bug trovato — funziona solo su mob "immuni al
>   fuoco" (Blaze, Wither, Wither Scheletro, Magma Cube, Ghast, Strider, Ender Dragon). Se l'hai
>   testato su uno zombie/scheletro normale, è per quello che sembrava non fare nulla.
>
> **Nuovo comando di test**: /nexustest books da un libro incantato al livello massimo per
> ognuno dei 75 incantesimi (in inventario, organizzati per tavolo); /nexustest books
> <ocean|nether|void|skulk|nexus> ne da solo uno dei 5 gruppi. Non esegue le meccaniche
> automaticamente (servirebbe un vero framework di test in un mondo dedicato), ma toglie la
> fatica di dover craftare/trovare ogni volta l'oggetto giusto per testare a mano.

> **Sciolto 'Arcane': ora sono davvero solo i 5 temi del documento.**
>
> Il vecchio tavolo "Arcane"/"Beyond" non esiste più. Il suo cristallo e blocco sono diventati
> **Ocean Crystal** / **Ocean Enchanting Table** (Ocean non aveva mai avuto un tavolo dedicato -
> i suoi incantesimi vivevano tutti lì insieme al resto). I 13 incantesimi originali che non
> venivano dal tuo documento sono stati sciolti e redistribuiti nei 4 temi restanti dove avevano
> più senso:
> - **→ Nether**: Life Steal, Critical Force, Soulbound, Regeneration
> - **→ Void**: Shadow Step, Magnetize, Velocity, Lightning Strike
> - **→ Skulk**: Echo, Last Stand
> - **→ Nexus**: Time Break
>
> (Hydrodynamics e Aquatic Vision erano già tematicamente Ocean, quindi sono confluiti lì insieme
> ai 12 incantesimi Ocean che già esistevano, per un totale di 14.)
>
> Distribuzione finale: **Ocean 14, Nether 20, Void 21, Skulk 15, Nexus 5 = 75** (invariato).
>
> **GUI**: su richiesta, tolte le 4 texture a tema generate per Nether/Void/Skulk/Nexus — tutti e
> 5 i tavoli usano di nuovo **un'unica GUI**, quella originale che avevi caricato tu.

> **Fix critico dopo il tuo crash creando un mondo**: `echolocation.json` e `deep_listener.json`
> avevano `"slots": ["helmet"]`, ma il valore valido è `"head"` — "helmet" non esiste come
> gruppo di slot per gli incantesimi e faceva fallire il caricamento dell'INTERO registro
> incantesimi al momento di creare un mondo ("Failed to load registries due to above errors"),
> non solo quei due incantesimi. Corretto in entrambi i file; controllato sistematicamente anche
> tutti gli altri 73 file per lo stesso tipo di errore (nessun altro trovato).

# Nexus Enchanting — NeoForge 1.21.1 — Riepilogo (v12)

> **Dodicesimo giro — GUI custom per ogni tavolo**
>
> Ogni tavolo ora ha il suo sfondo GUI generato appositamente (stessa struttura/layout di slot e
> barre della texture originale che avevi caricato tu — così le coordinate calibrate restano
> valide — ma palette colori diversa per tema): Arcane (grigio chiaro/viola, la tua texture
> originale, invariata), Nether (rosso scuro/arancio), Void (viola scuro/nero), Skulk
> (verde-blu/ciano), Nexus (magenta/rosa). Anche il colore del testo delle 3 opzioni si adatta
> automaticamente (scuro sullo sfondo chiaro di Arcane, chiaro sugli altri 4 sfondi scuri).
>
> **Nota di trasparenza**: nel generare le 4 nuove texture ho per sbaglio sovrascritto per un
> istante anche quella vera che avevi caricato tu per il tavolo Arcane — me ne sono accorto subito
> e l'ho ripristinata dall'upload originale prima di consegnare, quindi nello zip che ricevi è di
> nuovo la tua texture originale, non un mio placeholder.



> **Undicesimo giro — aggiunti i 22 "one-liner" rimasti di Ocean/Void/Skulk/Nexus. Totale: 75
> incantesimi su 5 tavoli.**
>
> Distribuzione: Arcane 25 (+5 Ocean extra), Nether 16, Void 17 (+10 extra), Skulk 13 (+6 extra),
> Nexus 4 (+1, "Barrier"; "Time Break" del documento saltato perché duplica l'incantesimo Arcane
> già esistente).
>
> **Rinominato**: l'"Hydrodynamics" del one-liner Ocean (proiettili non rallentati in acqua) è
> diventato **Waterpierce** — il nome Hydrodynamics era già usato dall'incantesimo esistente
> (velocità di nuoto), meccanica diversa.
>
> **3 nuovi tag** creati per supportare questi incantesimi: arco/balestra, scudo, canna da pesca.
>
> **Semplificazioni dichiarate aggiuntive**:
> - **Silent Step, Silent Touch** (Skulk): stessa limitazione già nota per Silence/Sculkstep —
>   nessun hook pulito per silenziare davvero le vibrazioni vanilla senza Mixin; registrati ma
>   inerti su questo punto specifico.
> - **Chorus Piercing**: invece di far letteralmente attraversare i blocchi alle frecce (rischioso),
>   applica il piercing vanilla attraverso più entità.
> - **Dimensional Anchor**: non esiste un modo pulito per disabilitare genericamente il
>   teletrasporto di un mob; applica invece un forte debuff di lentezza/fatica come "non può
>   scappare efficacemente" al posto del vero blocco teletrasporto.
> - **Void Snipe / Ender Gaze**: frecce che si spostano istantaneamente al punto d'impatto /
>   virano verso il nemico più vicino — scritte a memoria contro eventi (`EntityJoinLevelEvent`,
>   `EntityTickEvent`) su cui ho meno certezza, come altri punti recenti del progetto.
> - **Upstream**: riduce un po' anche il nuoto normale, non solo la spinta indesiderata della
>   corrente — non riuscivo a isolare in modo sicuro l'input del giocatore dalla spinta esterna.
> - **Sonic Cleave**: "ignora l'armatura" approssimato con danno bonus proporzionale al valore
>   armatura del bersaglio, non una vera disattivazione della riduzione danno.
>
> Come sempre: nessuna di queste implementazioni è stata testata in game da parte mia.

> **Fix di compilazione dopo il tuo ultimo test**: `setPierceLevel` è privato in `AbstractArrow`,
> non richiamabile da fuori — Chorus Piercing ora annulla invece l'evento di impatto della
> freccia contro un'entità (`ProjectileImpactEvent`), così la freccia continua a volare invece di
> fermarsi (stesso risultato pratico, strada diversa). Corretto anche `PlayerEvent.BreakSpeed`,
> che non ha un metodo `getPos()`: uso la posizione del giocatore come approssimazione per
> Obsidian Shatter.

## Cronologia giri precedenti

>
> Nuovi tavoli: **Void Enchanting Table** (7 incantesimi), **Skulk Enchanting Table** (7),
> **Nexus Enchanting Table** (3 — nel documento la sezione Nexus aveva solo 3 voci numerate
> complete su 5, le altre 2 mancavano). Tutti e 3 riusano l'aspetto vanilla del tavolo di
> incantamento, stessa tecnica del tavolo Nether.
>
> **Nota sui nomi**: su richiesta esplicita, da questo giro **i nomi degli incantesimi non sono
> più tradotti in italiano** — `it_it.json` ora usa la stessa stringa inglese di `en_us.json` per
> ogni incantesimo (i nomi di blocchi/tavoli restano tradotti). Ho anche corretto retroattivamente
> le traduzioni italiane dei temi precedenti (Ocean, Nether) per uniformità.
>
> **Semplificazioni dichiarate per questo giro** (in aggiunta a quelle già note):
> - **Nullstep, Phase, Endstep** (Void): teleport/fase attraverso i muri implementati con lo stesso
>   controllo di sicurezza "mai dentro un blocco solido" già usato per Shadow Step — non un vero
>   noclip continuo, per non rischiare di intrappolare il giocatore.
> - **Silence e Sculkstep** (Skulk): la parte "nascondersi dai Sculk Sensor/Warden" NON è cablata
>   (stesso limite già dichiarato per Silent Step — nessun hook pulito senza Mixin). Sono
>   registrati ma quella specifica funzione resta inerte.
> - **Nexus Resonance**: invece di rilevare incantesimi su OGGETTI VICINI nel mondo (troppo
>   complesso/costoso da scansionare in modo affidabile), rileva i temi presenti sul TUO stesso
>   equipaggiamento e dà un piccolo bonus a tema — stesso spirito, ambito ridotto.
> - **Paradox**: tiene uno storico delle tue posizioni (~6 secondi) e ti riporta indietro nel
>   tempo quando subiresti un colpo letale, annullando il danno; cooldown molto lungo.
> - **Core Destruction**: non c'è un modo pulito per annullare lo split di uno Slime alla morte;
>   uso un workaround che elimina gli Slime/Magma Cube piccoli appena generati vicino al punto
>   dell'uccisione — funziona ma è un trucco, non una vera cancellazione.
> - **Soul Fire Aspect**: vanilla non ha un "fuoco d'anima" come stato a parte per le entità, quindi
>   incendia normalmente + un danno bonus una tantum, non un vero danno-nel-tempo al secondo.
> - **Wither Protection**: guarigione periodica mentre l'effetto Wither è attivo (approssima
>   "riduce la frequenza del danno"), non accorcia davvero la durata dell'effetto.
>
> Come sempre: nessuna di queste implementazioni è stata testata in game da parte mia.

## Cronologia giri precedenti

> **Nono giro — aggiunto il tema Nether su un tavolo separato**
>
> Riportato un sistema di "pool per tavolo" (`ModEnchantmentPool` ora indicizza più liste, non più
> una sola) per poter avere più tavoli fisici, ciascuno con il proprio sottoinsieme di incantesimi.
> `RestrictedEnchantingMenu`, `CustomEnchantingTableBlock`, `ModBlocks`, `ModMenus` e la Screen sono
> stati generalizzati per supportare N tavoli invece di uno fisso.
>
> **Nuovo blocco "Nether Enchanting Table"** — usa il modello che hai fornito (identico
> all'aspetto del tavolo vanilla), con le texture vanilla referenziate esplicitamente
> (`minecraft:block/enchanting_table_top` ecc. — senza il prefisso `minecraft:` avrebbero puntato
> al nostro namespace, dove quelle texture non esistono). Craftabile con tavolo vanilla + blaze rod
> + ossidiana.
>
> **7 nuovi incantesimi** dal tema Nether del documento (Cinderstep, Hellbound, Soulflare,
> Magmaheart, Infernal Recall, Pyroclasm, Ashbound) — solo sul tavolo Nether, mai su quello
> principale né su quello vanilla.
>
> **Nota sui nomi**: il documento aveva un "Soulbound" anche nel tema Nether, con una meccanica
> completamente diversa da quella già esistente nel mod (diventare un'anima temporaneamente invece
> di morire, contro: mantenere XP alla morte). Rinominato in **Ashbound** per evitare il conflitto
> — se preferisci un nome diverso, dimmelo.
>
> Il tavolo principale ("Arcane Enchanting Table", rinominato anche lui per coerenza — prima diceva
> ancora "Beyond Enchanting Table" da rinomine precedenti) ora ha 20 incantesimi; il nuovo tavolo
> Nether ne ha 7. Totale: **27 incantesimi**.

# Nexus Enchanting — NeoForge 1.21.1 — Riepilogo (v8)

> **Ottavo giro — rinominato di nuovo, questa volta in "Nexus Enchanting" (modid `nexus_enchanting`)**,
> e un giro di bugfix mirati su segnalazioni specifiche:
>
> - **Critical Force**: passato da un rilevamento "sono in caduta quindi è un crit" (impreciso, e
>   probabilmente il motivo per cui sembrava non funzionare) all'evento NeoForge dedicato
>   `CriticalHitEvent`, che riflette la decisione REALE del gioco su cosa è un colpo critico.
> - **Time Break**: semplificato a dare solo Slowness (non più anche Mining Fatigue) alla persona
>   colpita, con livello scalato sull'incantesimo.
> - **Undertow / Abyssal Bond**: riscritti senza dipendere da `LivingKnockBackEvent` (l'evento che
>   avevo segnalato come "meno sicuro" fin dall'inizio) — ora usano lo stesso meccanismo affidabile
>   già testato altrove nel mod, con spinta rinforzata e sincronizzazione esplicita al client per i
>   giocatori.
> - **Hydrodynamics**: l'attributo "velocità movimento" ha poco effetto sulla velocità di nuoto in
>   vanilla — passato a una spinta diretta sulla velocità orizzontale mentre nuoti, molto più
>   percepibile.
> - **Leviathan's Wake**: la soglia di velocità per attivarsi era troppo alta (0.2, quasi mai
>   raggiunta nuotando normalmente) — abbassata a 0.05. Aggiunto anche, come richiesto, un suono
>   (riuso `SoundEvents.DOLPHIN_SPLASH` di vanilla, nessun file audio da creare) e l'effetto
>   Glowing sulle creature spinte dalla scia.
> - **Soulbound**: trovato il bug vero — il respawn crea un **nuovo** oggetto giocatore; i dati
>   salvati sul vecchio (morto) andavano persi prima che `PlayerRespawnEvent` potesse leggerli.
>   Passato a `PlayerEvent.Clone`, l'evento pensato apposta per portare dati dal vecchio al nuovo
>   giocatore attraverso la morte.
> - **Void Walker e Feather Glide**: rimossi del tutto su richiesta.
>
> Nota di onestà: non ho potuto testare in game nessuna di queste correzioni (stesso limite di
> sempre). Sono la mia migliore ricostruzione delle cause più probabili, non certezze verificate.

# Arcane Enchants — NeoForge 1.21.1 — Riepilogo (v7)

> **Settimo giro — trovate e corrette le vere cause di "texture rotte" e "incantesimi che non
> funzionano"**
>
> Ho analizzato pixel per pixel la texture GUI che avevi caricato e trovato 3 problemi concreti:
>
> 1. **Le PNG erano in modalità "indicizzata/palette" (P)**, non RGBA. Minecraft si aspetta PNG
>    RGBA vere; le palette possono causare texture mancanti o corrotte. Convertite tutte in RGBA
>    (le 3 texture del blocco + lo sfondo GUI).
> 2. **Il metodo `blit()` non sapeva che il file GUI è un foglio 256x256** (leggeva solo l'area
>    visibile 176x166 come se fosse tutta la dimensione del file, causando stiramento/lettura
>    UV sbagliata). Corretto usando la versione di `blit()` con le dimensioni reali del foglio.
> 3. **Le coordinate delle 3 barre degli incantesimi erano indovinate, non misurate** — il testo
>    veniva disegnato a sinistra (x≈5) mentre le barre marroni vere della tua texture sono a
>    x=80-166. Risultato pratico: probabilmente cliccavi le barre visibili ma il codice ascoltava
>    i click in tutt'altra zona → sembrava che "gli incantesimi non funzionassero". Ho misurato le
>    coordinate esatte analizzando i pixel della tua immagine (slot oggetto a (14,46), slot
>    lapislazzuli a (34,46), le 3 barre a x=80-166 con bande y 15-31/34-50/53-69) e ricalibrato sia
>    il disegno del testo sia la zona cliccabile su questi valori reali. Ho anche verificato con un
>    mockup visivo (vedi sotto) che ora combaciano.
>
> Il testo delle 3 opzioni ora è disegnato in scala ridotta (nome su una riga, livello+costo sulla
> riga sotto) per stare dentro le barre da 17px di altezza reali.

# Arcane Enchants — NeoForge 1.21.1 — Riepilogo (v6)

> **Sesto giro — rinominato il mod in "Arcane Enchants" (modid `arcane_enchants`)**
>
> Su richiesta esplicita, tutto il progetto è stato rinominato da `customenchants`/"Beyond
> Enchantments" a **`arcane_enchants`/"Arcane Enchants"**. Attenzione: `arcane_enchants` era anche
> il modid del *mod fantasma* (`com.example.moreenchant.MoreEnchant`) che causava i crash risolti
> qualche giro fa — quello era un file completamente estraneo e cancellato, non collegato in alcun
> modo a questa rinomina. Questo è semplicemente il nuovo nome scelto per il NOSTRO mod.
>
> Cosa è cambiato concretamente:
> - `gradle.properties`: `mod_id=arcane_enchants`, `mod_name=Arcane Enchants`
> - Cartelle risorse: `assets/customenchants` → `assets/arcane_enchants`,
>   `data/customenchants` → `data/arcane_enchants`
> - Ogni riferimento namespace nei JSON (`supported_items`, texture, modelli, ricette, loot table,
>   chiavi di traduzione) aggiornato da `customenchants:` a `arcane_enchants:`
> - Chiavi di traduzione (`enchantment.arcane_enchants.*`, `item.arcane_enchants.*`,
>   `itemGroup.arcane_enchants`, `key.categories.arcane_enchants`, ecc.) in EN e IT
> - **Il package Java resta `com.example.customenchants`** — l'ho lasciato invariato di proposito:
>   il nome del package Java è un dettaglio interno che NON deve corrispondere al modid (sono due
>   concetti indipendenti in Minecraft/NeoForge), e rinominarlo avrebbe richiesto spostare tutti i
>   23 file in una nuova struttura di cartelle con un rischio di errore molto più alto per zero
>   beneficio pratico. Se lo vuoi comunque rinominato, dimmelo e lo faccio in un giro dedicato.
>
> Ho anche confermato che il tab creativo dedicato ("Arcane Enchants" in game) è correttamente
> cablato in `CustomEnchantsMod.java` (`ModCreativeTabs.TABS.register(...)`) — il motivo per cui i
> blocchi sembravano "spariti" nel giro precedente era quasi certamente che la build falliva del
> tutto per il file stale `EnchantingTableType.java` (vedi turno precedente): con la build che
> fallisce, il mod non si carica affatto, quindi ovviamente in creativa non c'era nulla. Non era un
> problema del tab in sé.

# Beyond Enchantments — NeoForge 1.21.1 — Riepilogo (v5)

> **Quinto giro — consolidamento a UN tavolo + texture vere + fix del bug "niente incanta più"**
>
> Tre cambi importanti:
> 1. **Rimosso l'esperimento rischioso su Frost Walker/armatura da cavallo.** Sospetto fortemente
>    fosse la causa del bug "non funziona più nessun incantesimo": avevo scritto a memoria
>    `"slots": ["feet", "body"]` in un override del file vanilla `frost_walker.json`, e se "body"
>    non è un valore di slot valido per il sistema di incantesimi 1.21.1, l'intero registro degli
>    incantesimi può fallire il caricamento — con l'effetto "zero incantesimi ovunque" che hai visto.

>    Tolto del tutto, non solo il valore sospetto ma l'intera funzionalità, per tornare a uno stato
>    sicuro. Se la vuoi ancora, ripartiamo da zero più cauti in un giro dedicato.
> 2. **Un solo tavolo** ("Beyond Enchanting Table"), non più 3 varianti Arcane/Shadow/Aquatic.
>    Un solo cristallo ("Beyond Crystal") per craftarlo. Tutti i 15 incantesimi sono disponibili
>    sull'unico tavolo (mai su quello vanilla).
> 3. **GUI con texture vere**, quelle che hai caricato tu: le 3 texture del blocco
>    (`beyond_enchanting_table_top/side/bottom.png`) e lo sfondo della schermata
>    (`beyond_enchanting_table.png`, il file GUI 256x256 in stile Minecraft) sono ora nel progetto
>    al posto delle texture placeholder generate da me.
>
> Ho anche sostituito il controllo "l'oggetto è compatibile con questo incantesimo?" con un ciclo
> manuale invece del metodo `ItemStack#is(HolderSet)` che avevo usato prima — non era la causa più
> probabile del bug (compilava, quindi il metodo esiste), ma la versione a ciclo manuale è più
> difficile da sbagliare e quindi più sicura.

## 1. Come funziona ora

Un solo blocco, "Beyond Enchanting Table", craftabile con un tavolo di incantamento vanilla +
diamanti + ossidiana + 1 Beyond Crystal (a sua volta craftabile con diamanti + lapislazzuli).
Tasto destro → si apre la stessa meccanica di sempre (lapislazzuli + librerie + livelli XP, GUI con
la texture vera che hai fornito), ma le 3 opzioni proposte pescano da **tutti e 15** gli incantesimi
custom, filtrati solo per compatibilità con l'oggetto nello slot (una spada non proporrà mai
Hydrodynamics, che è per gli stivali, eccetera).

## 2. Gli incantesimi (75 totali, su 5 tavoli — vedi elenco completo chiesto in chat per il dettaglio di ognuno)

**Tavolo "Arcane Enchanting Table" (20)** — gruppo originale (13): Lightning Strike, Life Steal,
Critical Force, Time Break, Magnetize, Shadow Step, Echo, Soulbound, Last Stand, Hydrodynamics,
Aquatic Vision, Regeneration, Velocity — più tema Ocean (7):
- **Undertow** (I-III) — colpendo un nemico mentre è in acqua, lo attira brevemente verso di te
- **Tidal Step** (I-III) — sprintando in acqua, scatto in avanti con cooldown
- **Depthbound** (I) — più sei in profondità, più effetti: resistenza al knockback (profondo),
  resistenza al fuoco (molto profondo), scatti di visione notturna (profondità estrema)
- **Leviathan's Wake** (I) — nuotando veloce, spingi lateralmente creature vicine e dai una spinta
  alle barche dietro di te, con suono e Glowing sulle creature colpite
- **Dredger** (I-III) — rompendo blocchi sott'acqua, possibilità di attirare oggetti vicini verso
  di te (semplificato: solo oggetti droppati, non blocchi come ghiaia/sabbia — vedi §3)
- **Abyssal Bond** (I) — sott'acqua, più è buio più il tuo attacco respinge con forza
- **Saltblood** (I) — subire danno mentre sei sommerso rende luminescenti le creature acquatiche
  nascoste nelle vicinanze

**Tavolo "Nether Enchanting Table" (7, nuovo in questo giro)** — aspetto identico al tavolo
vanilla:
- **Cinderstep** (I-III) — camminare su lava sorgente crea un blocco temporaneo di ossidiana sotto
  i piedi, che poi torna lava; livelli più alti = dura di più
- **Hellbound** (I) — la prima volta che prendi danno da fuoco dopo il cooldown, il danno viene
  azzerato e ricevi immunità al fuoco per qualche secondo; poi lungo cooldown
- **Soulflare** (I-III) — uccidendo un nemico, possibilità di lasciare una fiamma d'anima a terra;
  camminandoci sopra, il tuo prossimo attacco incendia extra il bersaglio
- **Magmaheart** (I) — vicino a lava/magma, il danno subito si accumula come "Calore"; il tuo
  prossimo attacco rilascia il Calore accumulato come danno bonus
- **Infernal Recall** (I) — doppio scatto accovacciato per segnare un punto, doppio scatto di
  nuovo per teletrasportarti lì
- **Pyroclasm** (I-III) — atterrando da una caduta alta nel Nether, crea un'onda d'urto che lancia
  via i nemici vicini e ti spegne se sei in fiamme (semplificato: non distrugge blocchi come nella
  spec originale — vedi §3)
- **Ashbound** (I, ex "Soulbound" nel documento — rinominato per evitare conflitto col Soulbound
  già esistente) — morendo nel Nether, sopravvivi con danno annullato e diventi temporaneamente
  quasi invulnerabile/invisibile invece di una vera fase "attraverso i muri" (troppo rischiosa —
  vedi §3); lungo cooldown

**Nether Enchanting Table (16 totali)** — i 7 già descritti sopra, più i 9 "one-liner" aggiunti in
questo giro:
- **Piglin Deception** — i Piglin non possono farti danno (senza bisogno di armatura dorata)
- **Hellbane** — danno aumentato contro creature immuni al fuoco
- **Soul Fire Aspect** — incendia il bersaglio + danno bonus una tantum (non un vero DoT al
  secondo — vedi §3)
- **Core Destruction** — gli Slime/Magma Cube uccisi non si dividono (workaround, non una vera
  cancellazione — vedi §3)
- **Wither Protection** — guarigione periodica mentre l'effetto Wither è attivo
- **Pyro Mending** — ripara un po' di durabilità dell'armatura quando subisci danno da fuoco
- **Hellfire** — colpire ripetutamente accumula danno bonus che decade se smetti
- **Obsidian Aegis** — subire danno accumula armatura bonus temporanea che decade nel tempo
- **Infernal Barrage** — possibilità di un secondo attacco automatico quando colpisci

**Void Enchanting Table (7, nuovo)**:
- **Event Horizon** — accovacciandoti, gli oggetti a terra vicini orbitano intorno a te
- **Nullstep** — doppio scatto accovacciato per un breve teleport in avanti, mai dentro i muri
- **Voidwalk** — cadendo nel vuoto, torni all'ultimo blocco solido toccato (perdendo un po' di XP)
- **Singularity** — colpire ripetutamente lo stesso bersaglio attira i nemici vicini, poi li respinge
- **Phase** — stando fermo per qualche secondo, puoi attraversare un blocco (semplificato: stesso
  controllo di sicurezza di Shadow Step, non un vero noclip — vedi §3)
- **Gravity Well** — accovacciato + attacco, attira i nemici vicini verso il bersaglio colpito
- **Endstep** — doppio salto per segnare un punto, doppio salto di nuovo per tornarci

**Skulk Enchanting Table (7, nuovo)**:
- **Echolocation** — accovacciato, rende luminescenti le creature vicine per un attimo
- **Silence** — riduce le vibrazioni che produci muovendoti (nascondersi da Sculk Sensor/Warden non
  è cablato — vedi §3)
- **Resonance** — subire danno/minare carica una "risonanza" che il tuo prossimo attacco rilascia
  come danno + spinta bonus
- **Deep Listener** — un suono ti avvisa quando mostri ostili sono nei paraggi
- **Sculkstep** — dovrebbe nasconderti dai Sculk Sensor sullo sculk, non cablato (vedi §3)
- **Vibrant Mark** — colpire un nemico lo marca: resta luminescente periodicamente per un po'
- **Warden's Challenge** — colpire un Warden senza aver subito danno di recente dà danno bonus

**Nexus Enchanting Table (3, nuovo — il documento ne aveva solo 3 completi su 5)**:
- **Reality Anchor** — doppio scatto per salvare vita/fame/inventario; doppio scatto di nuovo
  entro qualche minuto per ripristinarli
- **Paradox** — un colpo letale viene annullato e ti riporta alla posizione di ~3 secondi prima;
  cooldown molto lungo
- **Nexus Resonance** — se hai altri incantesimi a tema (Ocean/Nether/Void/Skulk) sul tuo
  equipaggiamento, ricevi un piccolo bonus legato a quel tema (semplificato rispetto a "rileva
  oggetti incantati nelle vicinanze nel mondo" — vedi §3)

## 3. Limiti dichiarati di questa implementazione

- **Abyssal Bond usa `LivingKnockBackEvent`**, un evento di cui sono meno sicuro rispetto ad altri
  usati nel mod (nome/firma scritti a memoria) — è il candidato più probabile per un errore di
  compilazione in questo giro, se ce n'è uno.
- **Dredger** attira solo gli oggetti droppati vicini, non i "blocchi sciolti" (ghiaia/sabbia)
  come nella spec originale — spostare blocchi a distanza in modo sicuro avrebbe richiesto molto
  più codice a rischio, quindi ho tenuto la versione più semplice.
- **Depthbound** usa `level.getSeaLevel()` per calcolare la profondità: in dimensioni senza un
  livello del mare "normale" (es. Nether) il calcolo potrebbe non avere senso, ma l'incantesimo si
  attiva solo se il giocatore è sott'acqua, quindi il caso pratico è comunque quasi sempre l'Overworld.
- **Formula del costo XP semplificata**: non usa il valore di "enchantability" dell'oggetto.
- **Conteggio librerie semplificato**: scansiona un anello 5x5 intorno al tavolo, senza replicare
  la regola esatta vanilla del "gap d'aria di un blocco".
- **Livello dell'incantesimo pescato**: calcolato con `1 + costo/10` limitato al livello massimo.
- **Testo al posto delle rune animate**: stesso sfondo/slot veri, ma le 3 opzioni sono nome+livello+
  costo in testo semplice invece dei glifi runici animati di vanilla.
- **Silent Step** resta fuori (nessun hook pulito senza Mixin).
- **Frost Walker su cavallo**: tolto in questo giro per il motivo spiegato sopra. Se lo rivuoi,
  ripartiamo da zero con più cautela (magari testando prima solo il cambio di `supported_items`
  senza toccare "slots", per isolare quale parte causava il problema).
- Nessun audio da nessuna parte (rimosso su richiesta in un giro precedente).
- Come sempre: **non ho potuto compilare/testare in game** in questo ambiente (niente accesso ai
  server Maven Mojang/NeoForge) — il codice è scritto a mano seguendo le API reali 1.21.1 il più
  fedelmente possibile, ma la verifica finale è sempre la tua build.

## 4. File principali cambiati in questo giro

- `enchantment/ModEnchantmentPool.java` (nuovo) — sostituisce `block/EnchantingTableType.java` (rimosso)
- `block/CustomEnchantingTableBlock.java`, `block/ModBlocks.java` — un solo blocco, non più parametrizzato
- `menu/RestrictedEnchantingMenu.java`, `menu/ModMenus.java` — un solo tipo di menu, niente più dato extra da leggere/scrivere in rete
- `client/screen/RestrictedEnchantingScreen.java` — usa `textures/gui/beyond_enchanting_table.png` (la tua texture)
- `item/ModItems.java` — un solo cristallo (`BEYOND_CRYSTAL`)
- Tutte le ricette/loot table/blockstate/modelli/traduzioni aggiornati di conseguenza
- Rimossi: `data/minecraft/enchantment/frost_walker.json` (override), relativo tag

## 5. Come compilare / testare

```
cd customenchants
./gradlew build
./gradlew runClient
```

Come sempre, se la build dà errori mandami l'output — a questo punto del progetto sono quasi
sempre piccoli mismatch di nomi di metodo/classe che sistemo mirati.
