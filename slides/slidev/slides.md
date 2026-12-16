---
theme: default
title: Dart Parser in Xtext
info: |
  Attività progettuale di Linguaggi e Modelli Computazionali M
  Lorenzo De Luca (0001240461)
routerMode: hash
colorSchema: light
transition: slide-left
mdc: true
---

<div class="h-full flex flex-col justify-center items-center text-center">
  <h1 class="!text-5xl !font-bold italic mb-8">Dart Parser in Xtext</h1>
  <div class="text-xl text-gray-700 space-y-1 mt-6">
    <p class="!my-1">Attività progettuale di Linguaggi e Modelli Computazionali M</p>
    <p class="!my-1 font-medium">Lorenzo De Luca</p>
    <p class="!my-1 text-gray-500">0001240461</p>
  </div>
</div>

<!--
[~0:30] Buongiorno. Oggi presento l'attività progettuale da 3 CFU per il corso di Linguaggi e Modelli Computazionali M: la progettazione e implementazione di un parser completo per il linguaggio Dart 3 tramite Xtext, corredato dal relativo metamodello AST Ecore e dal supporto per Eclipse IDE e Language Server Protocol.
-->

---

# Contesto e Obiettivo

Xtext è tipicamente utilizzato per Domain-Specific Languages (DSL); in questo progetto è stato applicato a un linguaggio General-Purpose moderno e completo: **Dart 3**.

**Fonti di riferimento:**

- **Dart Language Specification (PDF)**: traduzione fedele delle produzioni EBNF ufficiali.
- **dart-lang/sdk (ANTLR)**: integrazione delle estensioni Dart 3.0 non ancora incluse nel draft PDF.

<div class="mt-10 p-4 border-l-4 border-sky-600 bg-sky-50/70 rounded-r italic text-lg text-gray-800">
  È possibile mantenere la grammatica fedele alla specifica ufficiale senza sacrificare la leggibilità?
</div>

<div class="abs-bl m-6 text-xs text-gray-400">2</div>

<!--
[~0:50] Nel corso abbiamo visto Xtext soprattutto come strumento per definire Domain-Specific Languages. In questo progetto ho voluto mettere alla prova il framework su un linguaggio General-Purpose reale e moderno: Dart 3. Come riferimento ho utilizzato sia la Dart Language Specification ufficiale in formato EBNF, sia la grammatica ANTLR di riferimento del repository dart-lang/sdk per coprire i costrutti più recenti di Dart 3.0. L'obiettivo era ottenere da un'unica grammatica Xtext un parser completo, il metamodello Ecore per l'AST, l'editor Eclipse e un Language Server Protocol. La domanda progettuale centrale che ha guidato il lavoro è stata: è possibile mantenere le regole fedeli alla specifica ufficiale, evitando riscritture illeggibili?
-->

---

# Architettura Multi-Modulo

Progetto Maven / Tycho 4.0.13 (Xtext 2.41.0, MWE2 2.24.0, Java 21) organizzato in `it.lorenzodeluca.dart.parent`:

<div class="text-sm mt-4">

| Modulo | Ruolo | Contenuto Principale |
| :--- | :--- | :--- |
| `it.lorenzodeluca.dart` | Core Grammar & Parser | `Dart.xtext` (1.359 righe), `GenerateDart.mwe2`, `Dart.ecore`, parser ANTLR |
| `it.lorenzodeluca.dart.ide` | LSP Layer | Language Server standalone (Fat Jar) per VS Code, Theia, Sublime |
| `it.lorenzodeluca.dart.ui` | Eclipse UI Plugin | Editor Eclipse: syntax highlighting, outline, content assist, quickfix |
| `it.lorenzodeluca.dart.tests` | Test Suite | 91 test JUnit 5 in `DartTests.java` (1.433 righe) + `.ui.tests` |
| `it.lorenzodeluca.dart.target` | Target Platform | Definizione piattaforma Eclipse per build riproducibili multi-OS |

</div>

<div class="abs-bl m-6 text-xs text-gray-400">3</div>

<!--
[~0:50] Dal punto di vista architetturale, il progetto segue la struttura multi-modulo di Xtext gestita tramite Maven e Tycho 4.0.13 su Java 21 e Xtext 2.41.0. Il modulo principale it.lorenzodeluca.dart ospita la grammatica Dart.xtext, il workflow GenerateDart.mwe2, il metamodello Ecore generato e gli stub per validazione e scoping. Accanto ad esso abbiamo il modulo .ide per esporre il parser tramite Language Server Protocol, il modulo .ui per l'integrazione nativa in Eclipse, i moduli di test JUnit 5 e infine .target per garantire build riproducibili su Windows, Linux e macOS.
-->

---

# Pipeline Xtext & Scelta MWE2

<div class="flex items-center justify-between gap-2 my-5 text-sm font-semibold">
  <div class="flex-1 text-center py-3 px-2 border-2 border-gray-800 rounded-lg bg-white">Dart.xtext</div>
  <div class="text-xl text-gray-700">➔</div>
  <div class="flex-1 text-center py-3 px-2 border-2 border-gray-800 rounded-lg bg-white">GenerateDart.mwe2</div>
  <div class="text-xl text-gray-700">➔</div>
  <div class="flex-1 text-center py-3 px-2 border-2 border-gray-800 rounded-lg bg-white">ANTLR 3 + Ecore</div>
  <div class="text-xl text-gray-700">➔</div>
  <div class="flex-1 text-center py-3 px-2 border-2 border-gray-800 rounded-lg bg-white">IDE / LSP / Tests</div>
</div>

<div class="grid grid-cols-2 gap-6 mt-4 items-start">
  <div>
    <h3 class="!text-lg font-bold mb-3">LL(1) puro vs Backtracking:</h3>
    <ul class="space-y-3 text-base">
      <li>Tentativo iniziale senza backtracking abbandonato: richiedeva riscritture troppo lontane dalla specifica Dart.</li>
      <li>Scelta finale: <code>backtrack = true</code> + <code>memoize = true</code> (Packrat parsing sui predicati sintattici).</li>
    </ul>
  </div>
  <div>
    <div class="text-sm font-medium text-gray-600 mb-1">GenerateDart.mwe2:</div>

```groovy
language = StandardLanguage {
    name = "it.lorenzodeluca.dart.Dart"
    fileExtensions = "dart"
    parserGenerator = {
        options = {
            backtrack = true
            memoize = true
        }
    }
    serializer = { generateStub = false }
    junitSupport = { junitVersion = "5" }
}
```

  </div>
</div>

<div class="abs-bl m-6 text-xs text-gray-400">4</div>

<!--
[~0:55] La pipeline di generazione parte da Dart.xtext e passa attraverso GenerateDart.mwe2 per produrre il lexer, il parser ANTLR 3, il metamodello Ecore e i moduli IDE. Una scelta progettuale chiave è documentata proprio all'inizio della grammatica: inizialmente avevo provato a progettare una grammatica LL(1) pura senza backtracking. Tuttavia, su un linguaggio complesso come Dart, forzare il determinismo LL(1) imponeva fattorizzazioni molto pesanti che allontanavano le regole dalle produzioni ufficiali, rendendo la grammatica difficile da mantenere e verificare. Ho quindi scelto di abilitare backtrack = true insieme a memoize = true in ANTLR 3: grazie alla memoizzazione dei predicati sintattici, evitiamo il decadimento esponenziale tipico del backtracking ingenuo mantenendo una struttura pulita e fedele allo standard.
-->

---

# Anatomia di Dart.xtext

<div class="text-sm font-medium text-gray-600 mb-3">
  1.359 righe &nbsp;|&nbsp; 193 regole di parsing &nbsp;|&nbsp; 9 regole terminali ed enum (su <code>org.eclipse.xtext.common.Terminals</code>)
</div>

<div class="text-sm">

| Sezione | Regole e Costrutti Principali |
| :--- | :--- |
| **Librerie & Entry** | `DartFile -> LibraryDeclaration \| PartDeclaration`, `import`/`export`, `show`/`hide`, URI configurabili |
| **Variabili & Funzioni** | `late`, `final`, `const`, `var`; parametri opzionali `[...]` e nominati `{required ...}`; `=>`, `async`, `async*`, `sync*` |
| **OOP & Mixin** | `ClassDeclaration`, `MixinDeclaration`, `ExtensionDeclaration`, `Enum`, costruttori `const` / `factory` / redirecting |
| **Tipi & Generics** | `TypeParameters`, `FunctionType`, null-safety (`T?`), tipi Record e generics annidati |
| **Espressioni & Statement** | Cascade (`..`), null-aware (`?.` / `??` / `??=`), collection `if`/`for`, `try`/`on`/`catch`/`finally`, `switch`, `yield` |
| **Lessico (9 terminali)** | `RAW_SINGLE_LINE_STRING`, `RAW_MULTI_LINE_STRING`, `MULTI_LINE_STRING`, esadecimali, commenti |

</div>

<div class="abs-bl m-6 text-xs text-gray-400">5</div>

<!--
[~0:50] Dart.xtext conta 1.359 righe, suddivise in 193 regole di parsing e 9 regole terminali ed enum. La grammatica è organizzata per sezioni che ricalcano i capitoli della specifica ufficiale: dalle dichiarazioni di libreria e direttive import/export, alle dichiarazioni di variabili e funzioni con supporto a modificatori async e generatori sync*/async*, fino a classi, mixin, extension, generics e all'intero insieme di espressioni e statement. A livello lessicale estendiamo i terminali standard di Xtext aggiungendo regole specifiche per stringhe raw, stringhe multi-linea e letterali numerici di Dart.
-->

---

# Espressioni e Ricorsione Sinistra

<div class="grid grid-cols-2 gap-8 mt-10 items-center">
  <div class="space-y-6 text-base">
    <ul class="space-y-5">
      <li><strong>Vincolo ANTLR 3</strong>: la ricorsione sinistra diretta non è supportata.</li>
      <li><strong>AST Rewrite Actions</strong>: uso di <code>{Nodo.left=current}</code> per costruire un AST binario associativo a sinistra.</li>
    </ul>
  </div>
  <div>
    <div class="text-sm font-medium text-gray-600 mb-2">Dart.xtext – AdditiveExpression:</div>

```groovy
AdditiveExpression:
  (SuperTarget ({Additive.left=current}
    operator=('+' | '-') right=MultiplicativeExpression)+)
  | MultiplicativeExpression ({Additive.left=current}
    operator=('+' | '-') right=MultiplicativeExpression)*;
```

  </div>
</div>

<div class="abs-bl m-6 text-xs text-gray-400">6</div>

<!--
[~1:00] Un aspetto tecnico rilevante in Xtext riguarda le espressioni. Poiché Xtext genera un parser ANTLR 3 top-down, la ricorsione sinistra diretta non è ammessa. Per modellare correttamente tutti gli operatori di Dart ho strutturato una gerarchia di precedenza a livelli: si parte da Cascade e operatore ternario, passando per null-coalescing (??), operatori logici, relazionali, shift, additivi e moltiplicativi, fino a unari e postfix. Come si vede nell'estratto a destra, l'utilizzo delle AST rewrite actions di Xtext, come {Additive.left=current} o {MethodInvocation.receiver=current}, permette di mantenere comunque un albero sintattico binario e associativo a sinistra, gestendo in modo pulito anche i casi particolari con super come ricevitore.
-->

---

# Sfide Sintattiche & Disambiguazione

<div class="space-y-4 mt-4 text-base">

1. **Errori locali nei `FunctionBody`**: con `backtrack=true`, se una regola con body precede altre alternative, ANTLR avvolge `FunctionBody` in un predicato sintattico e segnala gli errori sulla firma anziché nel corpo.
   - **Soluzione**: in `TopLevelDeclaration` la regola `VariableDeclaration` precede `TopLevelCallable`, mantenendo gli errori interni al body locali.

2. **Keyword contestuali**: parole chiave come `sealed`, `base`, `interface`, `when`, `async` possono fungere anche da identificatori; gestite tramite `OtherIdentifierNotType` e `BuiltInIdentifierExceptFunction`.

3. **Inlining & Predicati**: inlining in `FieldFormalParameter` e `DeclaredIdentifier` per evitare `error(202)` ANTLR, e predicato `=>({LocalFunctionDeclaration} ...)` in `NonLabelledStatement`.

</div>

<div class="abs-bl m-6 text-xs text-gray-400">7</div>

<!--
[~1:05] Durante lo sviluppo sono emerse tre sfide sintattiche principali. La prima è legata proprio al backtracking: se in TopLevelDeclaration una regola dotata di FunctionBody compare prima di alternative più semplici, ANTLR 3 avvolge l'intero corpo della funzione dentro un predicato sintattico. Di conseguenza, un banale errore di sintassi dentro la funzione fa fallire il predicato e l'errore viene riportato sull'intestazione invece che sulla riga sbagliata. Invertendo l'ordine — mettendo VariableDeclaration prima di TopLevelCallable — abbiamo garantito una diagnostica locale. La seconda sfida riguarda le keyword contestuali di Dart come sealed, base, interface o when, risolte con regole dedicate come OtherIdentifierNotType. Infine, abbiamo applicato inlining mirato per evitare errori ANTLR 202 e un predicato esplicito per distinguere le funzioni locali dagli statement.
-->

---

# Estensioni Dart 3.0

Oltre alla specifica PDF, sono state integrate le novità Dart 3.0 dalla grammatica `dart-lang/sdk`:

<div class="mt-6 space-y-4 text-base">

- **Class & Mixin Modifiers**: `sealed`, `final`, `base`, `interface`, `mixin class`, `base mixin`.
- **Records**: `RecordType` e `RecordLiteral` con campi posizionali e nominati.
- **Patterns**: `PatternVariableDeclaration`, `PatternAssignment`, pattern logici, relazionali, cast (`as`), `?` e `!`.
- **Control Flow**: `SwitchExpression`, guardie `when`, `if-case` e `for-in` con pattern.

</div>

<div class="abs-bl m-6 text-xs text-gray-400">8</div>

<!--
[~0:55] Oltre alle produzioni presenti nel PDF della specifica, ho voluto rendere il parser compatibile con Dart 3.0 allineandolo alla grammatica ANTLR ufficiale di dart-lang/sdk. In particolare sono stati implementati i nuovi modificatori di classe e mixin come sealed, base, final e interface, i Record sia a livello di tipo che di letterale, e tutto il sistema di Pattern Matching. Nell'esempio a destra vediamo un programma Dart 3 valido riconosciuto dal parser: una classe sealed, un tipo di ritorno Record, una switch expression con destrutturazione dell'oggetto e guardia when.
-->

---

# Integrazione Eclipse & LSP

<div class="grid grid-cols-2 gap-8 mt-6">
  <div class="pr-6 border-r border-sky-700/30">
    <h2 class="!text-xl !font-bold text-center mb-5">Eclipse IDE (.ui)</h2>
    <ul class="space-y-3 text-base">
      <li><strong>Editor dedicato</strong>: syntax highlighting automatico su file <code>.dart</code>.</li>
      <li><strong>Outline View</strong>: albero strutturale generato direttamente dal metamodello Ecore.</li>
      <li><strong>Content Assist & Quickfix</strong>: stub configurati in <code>DartProposalProvider</code> e <code>DartQuickfixProvider</code>.</li>
      <li><strong>Runtime Workbench</strong>: eseguibile come Eclipse Application isolata.</li>
    </ul>
  </div>
  <div class="pl-2">
    <h2 class="!text-xl !font-bold text-center mb-5">Language Server (.ide)</h2>
    <ul class="space-y-3 text-base">
      <li><strong>Language Server Protocol</strong>: disaccoppia il parser dall'editor tramite protocollo standard.</li>
      <li><strong>Standalone Fat Jar</strong>: esportabile per VS Code, Sublime Text ed Eclipse Theia.</li>
      <li><strong>Estensibilità semantica</strong>: punti di estensione pronti in <code>DartValidator</code>, <code>DartScopeProvider</code> e <code>DartGenerator</code>.</li>
    </ul>
  </div>
</div>

<div class="abs-bl m-6 text-xs text-gray-400">9</div>

<!--
[~0:45] Uno dei vantaggi principali di Xtext è ottenere due ambienti di esecuzione da un'unica definizione grammaticale. Sul lato sinistro, il modulo .ui fornisce il plugin nativo per Eclipse con syntax highlighting, vista Outline derivata dal metamodello Ecore e gli stub per content assist e quickfix. Sul lato destro, il modulo .ide espone il parser attraverso il Language Server Protocol, permettendo di impacchettare un Fat Jar utilizzabile in editor moderni come VS Code o Theia, mantenendo predisposti i punti di estensione per validazione e scoping.
-->

---

# Testing & Verifica (JUnit 5)

Suite di 91 test automatici JUnit 5 in `DartTests.java` a copertura dell'intera grammatica:

<div class="text-xs mt-3">

| Area / Test Significativo | Obiettivo di Verifica |
| :--- | :--- |
| Dichiarazioni & Funzioni | Variabili (`late`/`final`/`const`/nullable), parametri nominati e opzionali, `async`, arrow `=>` |
| OOP & Generics | Classi, mixin, costruttori `const` e redirecting, generics annidati |
| Espressioni & Statement | Null-aware, cascade complessi, `super` expressions, stringhe raw/multi-linea, `try-catch` |
| `testFunctionVsVariableAmbiguity` | Corretta disambiguazione tra dichiarazioni di variabili e firme di funzioni |
| `testSpecNegativeConstraints` | Verifica che costrutti sintatticamente vietati dalla specifica siano rifiutati |
| `testFunctionHeaderDisambiguationReportsBodyErrorLocally` | Test di regressione: errori dentro il body segnalati localmente e non sull'header |
| Dart 3.0 End-to-End | `testDart3ClassAndMixinModifiers`, `testDart3Records`, `testDart3PatternsAndSwitchExpressions`, `testDart3FullSampleProgram` |

</div>

<div class="abs-bl m-6 text-xs text-gray-400">10</div>

<!--
[~0:55] Per verificare l'affidabilità del parser ho realizzato una suite di 91 test JUnit 5 in DartTests.java, per un totale di 1.433 righe. I test non coprono soltanto i costrutti positivi di Dart 2 e Dart 3 — come cascade, generics annidati, record e pattern matching — ma includono verifiche mirate sui casi critici: testFunctionVsVariableAmbiguity, testSpecNegativeConstraints per verificare il rifiuto di sintassi non valide, e testFunctionHeaderDisambiguationReportsBodyErrorLocally, che garantisce che l'ordinamento delle regole in TopLevelDeclaration continui a segnalare localmente gli errori nei corpi funzione.
-->

---

# Conclusioni & Sviluppi Futuri

<div class="mt-8">

### Risultati raggiunti:

- Parser completo alle specifiche Dart 3 (193 regole)
- Codice mantenibile e facilmente interpretabile
- Suite di test
- Documentazione della grammatica con le basi di Xtext per interpretare il progetto

</div>

<div class="abs-bl m-6 text-xs text-gray-400">11</div>

<!--
[~0:45] In conclusione, il progetto dimostra come Xtext possa gestire efficacemente anche un linguaggio General-Purpose moderno e ricco come Dart 3. La principale lezione progettuale riguarda il compromesso tra purezza LL(1) e manutenibilità: l'uso consapevole del backtracking memoizzato, unito a un ordinamento attento delle alternative e a una suite di 91 test automatici, ha permesso di restare fedeli alla specifica ufficiale senza degradare la diagnostica. Come sviluppi futuri, l'architettura è già predisposta per introdurre validazione semantica e type checking in DartValidator, risoluzione dei riferimenti cross-file in DartScopeProvider, generazione di codice e automazione CI per il server LSP.
-->

---

<div class="h-full flex flex-col justify-center items-center text-center">
  <h1 class="!text-5xl !font-bold mb-10">Domande?</h1>
  <p class="text-2xl font-semibold text-gray-800">Grazie per l'attenzione</p>
</div>

<div class="abs-bl m-6 text-xs text-gray-400">12</div>

<!--
[~0:15] Grazie per l'attenzione. Resto a disposizione per eventuali domande sul parser o sulle scelte implementative.
-->
