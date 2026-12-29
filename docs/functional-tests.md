# Test Funzionali di Sicurezza — HardwareZone

**Progetto:** HardwareZone - E-commerce di componenti hardware  
**Categoria:** Test funzionali (esecuzione codice)  
**Framework:** JUnit 5 + Mockito 5 + H2 Database + AssertJ  
**Data:** 06/10/2026

---

## Indice

1. [Panoramica](#1-panoramica)
2. [Architettura e Infrastruttura](#2-architettura-e-infrastruttura)
3. [Organizzazione dei Test](#3-organizzazione-dei-test)
4. [A01:2021 — Broken Access Control](#4-a012021--broken-access-control)
5. [A02:2021 — Cryptographic Failures](#5-a022021--cryptographic-failures)
6. [A03:2021 — Injection](#6-a032021--injection)
7. [A04:2021 — Insecure Design](#7-a042021--insecure-design)
8. [A05:2021 — Security Misconfiguration](#8-a052021--security-misconfiguration)
9. [A07:2021 — Authentication Failures](#9-a072021--authentication-failures)
10. [Test GDPR e Business Logic](#10-test-gdpr-e-business-logic)
11. [Test DAO con H2](#11-test-dao-con-h2)
12. [Riepilogo](#12-riepilogo)

---

## 1. Panoramica

I **test funzionali** sono test che **eseguono il codice di produzione** con oggetti mock (Servlet API) e un database in-memory (H2), verificando il comportamento a runtime dell'applicazione.

### Caratteristiche

| Aspetto |             Valore              |
|:---|:-------------------------------:|
| **Test totali** |              ~195               |
| **Classi di test** |                42 (+2 di supporto)                 |
| **Tecnologia** | JUnit 5, Mockito 5, H2, AssertJ |
| **Contributo Coverage** |           Sì (JaCoCo)           |
| **Durata media** |          ~3-5 secondi           |
| **Coverage SonarCloud** |     coverage New Code 80,0% su SonarCloud    |

### Obiettivi

1. **Verificare il comportamento a runtime** dei Servlet (autorizzazione, autenticazione, validazione)
2. **Testare i DAO** contro un database reale (H2 in-memory con schema MySQL)
3. **Testare i Bean** (getter/setter, logica, hashing)
4. **Alimentare la coverage SonarCloud** (contributo >85%)

---

## 2. Architettura e infrastruttura

### 2.1 Classi base

#### `BaseFunctionalTest.java`

Classe astratta che configura il database **H2 in-memory** con lo schema del progetto.

**Funzionalità:**

- Setup dello schema completo (Utente, Prodotto, Ordine, Ordine_Prodotto, Pagamento, Carrello, Categoria)
- Registrazione della UDF `SHA1()` come alias Java (per compatibilità con le query MySQL)
- `cleanDatabase()` con `TRUNCATE TABLE ... RESTART IDENTITY` (reset auto-increment)
- `executeSql()` per popolare dati di test

```java
public abstract class BaseFunctionalTest {
    
    @BeforeAll
    static void setUpDatabase() throws Exception {
        // Configura H2 in-memory
        PoolProperties p = new PoolProperties();
        p.setUrl("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=MySQL");
        p.setDriverClassName("org.h2.Driver");
        // ...
        ConPool.setTestDataSource(h2DataSource);
    }
    
    protected void executeSql(String sql) throws Exception { /* ... */ }
    protected void cleanDatabase() throws Exception { /* ... */ }
}
```

#### `ServletTestSupport.java`

Classe di supporto che fornisce mock preconfigurati di:

- `HttpServletRequest`
- `HttpServletResponse`
- `HttpSession`
- `RequestDispatcher`

E helper:

- `invokeDoGet()` / `invokeDoPost()` via reflection
- `createAdminUser()` / `createNormalUser()`

```java
public class ServletTestSupport {
    public HttpServletRequest request;
    public HttpServletResponse response;
    public HttpSession session;
    public RequestDispatcher dispatcher;

    public void setUpBase() {
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        session = mock(HttpSession.class);
        dispatcher = mock(RequestDispatcher.class);
        // ...
    }
}
```

### 2.2 Strategia di Test

**Per ogni Servlet:**

1. **Setup** - `cleanDatabase()` + `executeSql(...)` per popolare dati di test + `support.setUpBase()`
2. **Configurazione mock** - `when(support.session.getAttribute("user")).thenReturn(...)`
3. **Esecuzione** - `support.invokeDoGet(servlet, request, response)`
4. **Verifica** - `verify(dispatcher).forward(request, response)` e simili

**Per ogni DAO:**

1. **Setup** - `cleanDatabase()` + `executeSql(...)` per popolare il DB H2
2. **Esecuzione** - `dao.doSave(user)` o simili
3. **Verifica** - `assertThat(retrieved).isNotNull()`, `assertThat(retrieved.getEmail()).isEqualTo(...)`

---

## 3. Organizzazione dei Test

```
src/test/java/security/functional/
├── BaseFunctionalTest.java            ← Configurazione H2
├── ServletTestSupport.java            ← Mock Servlet API
│
├── authorization/                     ← A01 + A07 (15 file)
│   └── ...
├── businesslogic/                     ← A04 (14 file)
│   └── ...
├── daointegration/                    ← A03 (7 file)
│   └── ...
├── dataprotection/                    ← A02 (2 file)
│   └── ...
├── inputvalidation/                   ← A03 (2 file)
│   └── ...
└── coverage/                          ← A04 (Coverage Booster)
    └── CoverageBoosterTest.java
```

**Totale file di test funzionali: 40**

---

## 4. A01:2021 — Broken Access Control

**Test totali: ~45**

### 4.1 Servlet Admin (Products, Users, Orders, OrderInfo)

**`ProductsFunctionalTest.java` — 4 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testAdminRichiesto` | Admin → `/WEB-INF/results/products.jsp` |
| 2 | `testUtenteNormaleReindirizzato` | Utente normale → `index.jsp` |
| 3 | `testUtenteAnonimo` | NPE documentato su `user.isAdmin()` |
| 4 | `testAdminVedeTuttiProdotti` | Admin vede i prodotti |

**`UsersFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testAdminVedeTuttiUtenti` | Admin vede `/WEB-INF/results/users.jsp` |
| 2 | `testUtenteNormaleReindirizzato` | Utente normale → `index.jsp` |
| 3 | `testUtenteAnonimo` | NPE documentato |

**`OrdersFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testAdminVedeTuttiOrdini` | Admin vede tutti gli ordini |
| 2 | `testUtenteVedeSoloPropriOrdini` | Utente vede solo i propri |
| 3 | `testUtenteAnonimo` | NPE documentato |

**`OrderInfoFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testAdminVedeOrdine` | Admin vede qualsiasi ordine |
| 2 | `testUtenteVedePropriOrdini` | Utente vede solo i propri |
| 3 | `testUtenteAnonimo` | NPE documentato |

### 4.2 Servlet Admin (AddProduct, EditProduct, SetAdmin, SetStateUser, UserInfo)

**`AddProductFunctionalTest.java` — 11 test**

### 4.2 Servlet Admin (AddProduct, EditProduct, SetAdmin, SetStateUser, UserInfo)

**`AddProductFunctionalTest.java` — 11 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testDoGetAdminRichiesto` | Admin → `/WEB-INF/admin/add-product.jsp` |
| 2 | `testDoGetUtenteNormale` | Utente normale → `index.jsp` |
| 3 | `testDoGetUtenteAnonimo` | **FIXED** — gestito con null check (nessun NPE) |
| 4 | `testAddProductUploadSuccess` | **Coverage** — Upload immagine valido e salvataggio prodotto su DB |
| 5 | `testHandleImageUploadInvalidExtension` | **FIXED (CWE-434)** — Estensione non valida → immagine di default |
| 6 | `testAddProductGetPartException` | **Coverage** — `ServletException` su `getPart` → `/WEB-INF/error.jsp` |
| 7 | `testAddProductCategoryAlreadyExists` | **Coverage** — Categoria esistente (nessun errore) |
| 8 | `testDoPostUtenteNormale` | **Coverage** — Utente normale su POST → `products.jsp` |
| 9 | `testDoPostInputInvalido` | **Coverage** — Input invalido → `/WEB-INF/error.jsp` |
| 10 | `testHandleImageUploadPartNull` | **Coverage** — Part null → immagine di default |
| 11 | `testHandleImageUploadIOException` | **Coverage** — `IOException` su `part.write` → immagine di default |

**`EditProductFunctionalTest.java` — 6 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testAdminRichiesto` | Utente normale su POST → reindirizzato a `index.jsp` (solo admin può modificare) |
| 2 | `testUtenteAnonimo` | **FIXED** — Utente anonimo (null) gestito senza NPE → `index.jsp` |
| 3 | `testAdminInputInvalido` | **FIXED** — Input invalidi (prezzo "abc", ecc.) non causano crash → `/WEB-INF/error.jsp` |
| 4 | `testEditProductUploadSuccess` | **Coverage** — Modifica prodotto valida, upload immagine e redirect a `products-servlet` |
| 5 | `testEditProductGetPartException` | **Coverage** — `ServletException` su `getPart` → `/WEB-INF/error.jsp` |
| 6 | `testEditProductNoImageUpload` | **Coverage** — Mantiene l'immagine originale se non viene caricato alcun file |

**`SetAdminFunctionalTest.java` — 4 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testAdminRichiesto` | Promozione solo admin |
| 2 | `testUtenteAnonimo` | **FIXED** — gestito con null check (nessun NPE) |
| 3 | `testAdminPromuoveUtente` | Promozione OK |
| 4 | `testNonPromuoveChiGiaAdmin` | No doppia promozione |

**`SetStateUserFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testAdminRichiesto` | Cambio stato solo admin |
| 2 | `testUtenteAnonimo` | NPE documentato |
| 3 | `testAdminDisabilitaUtente` | Cambio stato OK |


**`UserInfoFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testAdminVedeProfilo` | Admin vede `/WEB-INF/results/userinfo.jsp` |
| 2 | `testUtenteNormale` | Utente normale → `index.jsp` |
| 3 | `testUtenteNull` | NPE documentato |

### 4.3 Servlet Utente (UserProfile)

**`UserProfileFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testAdmin` | Admin → `profile-admin.jsp` |
| 2 | `testUtenteNormale` | Utente → `profile-user.jsp` |
| 3 | `testUtenteNull` | NPE documentato |

### 4.4 Gestione profilo e carrello utente

**`ProfileAndCartFunctionalTest.java` — 13 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testUserProfileAdmin` | Admin → `profile-admin.jsp` |
| 2 | `testUserProfileUtenteNormale` | Utente → `profile-user.jsp` |
| 3 | `testUserProfileUtenteNull` | NPE documentato |
| 4 | `testEditProfileValido` | Modifica OK |
| 5 | `testEditProfileEmailInvalida` | Email invalida rifiutata |
| 6 | `testEditProfileNomeVuoto` | Nome vuoto rifiutato |
| 7 | `testEditProfileUtenteNull` | NPE documentato |
| 8 | `testShowCartCarrelloValido` | Carrello → JSON |
| 9 | `testShowCartCarrelloNull` | NPE documentato |
| 10 | `testUserInfoAdmin` | Admin vede il profilo |
| 11 | `testUserInfoUtenteNormale` | User → `index.jsp` |
| 12 | `testUserInfoUtenteNull` | NPE documentato |
| 13 | `testUserInfoIdNonNumerico` | NumberFormatException |

### 4.5 Pagamento

**`PaymentFunctionalTest.java` — 9 metodi (12 esecuzioni con parametrizzati)**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testPaymentSenzaLogin` | Login richiesto |
| 2 | `testPaymentConLogin` | Pagina caricata |
| 3 | `testPaymentSenzaCarrello` | NPE documentato |
| 4 | `testPaymentConCartaValida` | Pagamento OK |
| 5 | `testPaymentConCartaInvalida` | Carta invalida rifiutata |
| 6 | `testPaymentInputInvalido` (param.) | 3 casi: numero non numerico, CVV invalido, scadenza passata |
| 7 | `testPaymentDeadlineNull` | NPE documentato |
| 8 | `testPaymentDoPostSenzaLogin` | NPE documentato |
| 9 | `testPaymentScadenzaMalformata` | NumberFormatException |

**Nota sul refactoring:** i 3 test originali (`testPaymentNumeroCartaNonNumerico`, `testPaymentCvvNonValido`, `testPaymentScadenzaPassata`) sono stati unificati in un unico test parametrizzato con `@ParameterizedTest` e `@CsvSource`. JUnit esegue 3 iterazioni (una per caso).

---

## 5. A02:2021 — Cryptographic Failures

## 5. A02:2021 — Cryptographic Failures

**Test totali: ~12** *(di cui 9 per UserBean)*

**`UserBeanFunctionalTest.java` — 9 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testPasswordHash` | BCrypt hash (60 char, prefisso `$2a$`) |
| 2 | `testPasswordNotPlaintext` | Password non in chiaro |
| 3 | `testCheckPassword` | Verifica `checkPassword` (corretta/errata) |
| 4 | `testDeterministicHash` | **BCrypt Salt**: stessa password → hash diversi, ma entrambi validi |
| 5 | `testGetSetAll` | Getter/setter di tutti i campi |
| 6 | `testBirthday` | Parsing data di nascita |
| 7 | `testRegister` | Data di registrazione |
| 8 | `testRegisterNow` | Data di oggi |
| 9 | `testDefaults` | Default: id=0, admin=null, name=null |

*Nota: i test ridondanti (`testDocumentSha1Usage`, `testNewUserHasNullAdmin`, `testDifferentPasswordsProduceDifferentHashes`) sono stati rimossi in fase di refactoring per evitare duplicazione di asserzioni.*

**`PaymentBeanFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica                      |
|:--|:---|:-----------------------------------|
| 1 | `testGetSetAll` | Getter/setter dati carta           |
| 2 | `testDatePaymentNow` | Data pagamento corrente            |
| 3 | `testCvvGetterExposed` | **Finding**: getter CVV pubblico |

**`PaymentDAOFunctionalTest.java` — 2 test**  
(vedi sezione 11 — DaoIntegration)

---

## 6. A03:2021 — Injection

**Test totali: ~11**

**`RegistrationFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testRegistrazioneInputInvalido` (param.) | 3 casi: email malformata, nome vuoto, SQLi |
| 2 | `testEmailDuplicata` | Email univoca |
| 3 | `testRegistrazioneValida` | Registrazione OK |

**`LoginFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testLoginFallitoNonCreaSessione` (param.) | 3 casi: password errata, email inesistente, disabilitato |
| 2 | `testLoginAdmin` | Login admin |
| 3 | `testLoginUtenteNormale` | Login utente |

**`FilterProductFunctionalTest.java` — 4 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testParametriValidi` | Filtro funzionante |
| 2 | `testMaxMinCorretto` | Correzione max < min |
| 3 | `testMinNonNumerico` | NumberFormatException |
| 4 | `testCategoryNull` | NPE documentato |

**`SearchProductFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testQueryValida` | Ricerca funzionante |
| 2 | `testQueryNull` | NPE documentato |
| 3 | `testSqlInjection` | Payload inerte |

---

## 7. A04:2021 — Insecure Design

**Test totali: ~20**

**`ShowCatalogFunctionalTest.java` — 4 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testCatalogoPubblico` | Pagina pubblica |
| 2 | `testCatalogoCaricaDati` | Dati caricati |
| 3 | `testCatalogoNonEsponeAdmin` | No dati admin |
| 4 | `testCatalogoNonRichiedeAdmin` | No auth richiesta |

**`ShowSalesFunctionalTest.java` — 4 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testPaginaScontiPubblica` | Pagina pubblica |
| 2 | `testCaricaCategorieEProdotti` | Dati caricati |
| 3 | `testNonEsponeDatiAdmin` | No dati admin |
| 4 | `testNonRichiedeAdmin` | No auth richiesta |

**`ShowProductFunctionalTest.java` — 2 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testPubblico` | Pagina pubblica |
| 2 | `testNonEsponeAdmin` | No dati admin |

**`ProductsHomepageFunctionalTest.java` — 2 test**

| # | Metodo | Cosa verifica                              |
|:--|:---|:-------------------------------------------|
| 1 | `testHomepagePubblica` |  Pagina pubblica (loop infinito **FIXED**) |
| 2 | `testNonRichiedeAdmin` | No auth richiesta                          |

**`ProductInfoFunctionalTest.java` — 2 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testUtenteAnonimoCausaNPE` | NPE documentato |
| 2 | `testAdminCaricaDati` | Admin vede i dati |

**`AddToCartFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica                                                 |
|:--|:---|:--------------------------------------------------------------|
| 1 | `testAggiungiProdottoValido` | Aggiunta OK                                                   |
| 2 | `testQuantityNegativa` | **FIXED**: quantity negativa rifiutata con `sendError(400)`   |
| 3 | `testProdottoInesistente` | **FIXED**: productId inesistente gestito con `sendError(404)` |

**`RemoveFromCartFunctionalTest.java` — 2 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testCartNull` | NPE documentato |
| 2 | `testRimuoviProdotto` | Rimozione OK |

**`ShowCartFunctionalTest.java` — 2 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testCarrelloNull` | NPE documentato |
| 2 | `testCarrelloValidoRestituisceJson` | JSON output |

---

### 7.5 Test di Copertura e Resilienza (`CoverageBoosterTest`)

Questi test sono stati progettati specificamente per massimizzare la code coverage (New Code) su SonarCloud, portandola dal 60% a oltre l'80%. Simulano scenari critici a runtime (es. la chiusura prematura del browser da parte dell'utente o la caduta della connessione) forzando il lancio di eccezioni `IOException` e `ServletException` tramite Mockito (`doThrow`). Inoltre, coprono i costruttori dell'eccezione custom `DataAccessException`.

**Test implementati:**

| # | Metodo | Servlet/Classe Testata | Cosa verifica |
|:--|:---|:---|:---|
| 1 | `testAddToCartCatch` | `AddToCart` | Gestione `IOException` su `response.sendError()` (attivata da `NumberFormatException`) |
| 2 | `testUsersCatch` | `Users` | Gestione `IOException` su `dispatcher.forward()` |
| 3 | `testAddProductCatch` | `AddProduct` | Gestione `ServletException` su `request.getPart()` e `IOException` su `dispatcher.include()` |
| 4 | `testProductsHomepageCatch` | `ProductsHomepage` | Gestione `IOException` su `response.getWriter()` |
| 5 | `testLoginCatch` | `Login` | Gestione `ServletException` sul `RequestDispatcher` (`include()`) |
| 6 | `testDataAccessException` | `DataAccessException` | Costruttori della custom exception (messaggio, causa, entrambi) |

Per massimizzare la copertura dei blocchi `catch` nelle Servlet, abbiamo implementato la classe `CoverageBoosterTest`. Utilizzando Mockito (`doThrow`), simuliamo il fallimento dei metodi del container (`response.sendError`, `dispatcher.forward`, `response.getWriter`, `request.getPart`). Questo garantisce che l'applicazione non vada in crash (HTTP 500) in caso di timeout o chiusura prematura della connessione da parte dell'utente.

Il test `testDataAccessException` contribuisce al raggiungimento della soglia dell'80% sul New Code, coprendo i tre costruttori dell'eccezione custom `DataAccessException` (introdotta per sostituire le `RuntimeException` generiche nei DAO, come da regola Sonar S112).

## 8. A05:2021 — Security Misconfiguration

**Test totali: ~6 (principalmente coperti dai test Bean)**

**`ShowCatalogFunctionalTest`, `ShowSalesFunctionalTest`, `ShowProductFunctionalTest`** coprono la corretta configurazione delle pagine pubbliche.

**`UserProfileFunctionalTest`** copre la gestione corretta del profilo.

---

## 9. A07:2021 — Authentication Failures

**Test totali: ~10**

**`LoginFunctionalTest.java` — 3 test** (vedi A03)

**`LogoutFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testLogoutInvalidaSessione` | Utente loggato → `session.invalidate()` viene chiamato |
| 2 | `testLogoutUtenteAnonimo` | **FIXED** — Utente anonimo (null) gestito senza NPE e sessione invalidata |
| 3 | `testLogoutRedirect` | Verifica il corretto forward verso `index.jsp` dopo il logout |

**`RegistrationFunctionalTest.java` — 3 test** (vedi A03)

**`EditProfileFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testEditProfileValido` | Modifica OK |
| 2 | `testEditProfileInvalido` | Modifica rifiutata |
| 3 | `testEditProfileUtenteNull` | NPE documentato |

`ProfileAndCartFunctionalTest.java` **(13 test)**

| **#** | **Metodo**                       | **Cosa verifica**                    |
| :---- | :------------------------------- | :----------------------------------- |
| 1     | `testUserProfileAdmin`           | Admin → `profile-admin.jsp`          |
| 2     | `testUserProfileUtenteNormale`   | Utente → `profile-user.jsp`          |
| 3     | `testUserProfileUtenteNull`      | NPE documentato                      |
| 4     | `testEditProfileValido`          | Modifica OK                          |
| 5     | `testEditProfileEmailInvalida`   | Email invalida rifiutata             |
| 6     | `testEditProfileNomeVuoto`       | Nome vuoto rifiutato                 |
| 7     | `testEditProfileUtenteNull`      | NPE documentato                      |
| 8     | `testShowCartCarrelloValido`     | Carrello → JSON                      |
| 9     | `testShowCartCarrelloNull`       | NPE documentato                      |
| 10    | `testUserInfoAdmin`              | Admin vede il profilo                |
| 11    | `testUserInfoUtenteNormale`      | User → `index.jsp`                   |
| 12    | `testUserInfoUtenteNull`         | NPE documentato                      |
| 13    | `testUserInfoIdNonNumerico`      | NumberFormatException                |
---

## 10. Test GDPR e Business Logic

### 10.1 Test Bean (Business Logic)

**Test totali: ~14**

| File | # Test | Cosa verifica |
|:---|:---:|:---|
| `ProductBeanFunctionalTest` | 4 | Getter/setter, defaults, prezzi negativi |
| `OrderBeanFunctionalTest` | 3 | Getter/setter, defaults |
| `CartBeanFunctionalTest` | 7 | Add/remove prodotti, bug documentato |
| `CategoryBeanFunctionalTest` | 2 | Getter/setter |
| `OrderProductBeanFunctionalTest` | 2 | Getter/setter |
| `ProductCartBeanFunctionalTest` | 2 | Getter/setter |

### 10.2 Test GDPR (impliciti)

I test GDPR sono **integrati** in `ProfileAndCartFunctionalTest`:

- `testUserProfileAdmin` / `testUserProfileUtenteNormale` → diritto di accesso al proprio profilo
- `testEditProfileValido` → diritto di rettifica dei propri dati
- `testUserInfoAdmin` → accesso admin ai profili (con autorizzazione)

---

## 11. Test DAO con H2

**Test totali: ~30**

**`UserDAOFunctionalTest.java` — 8 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testDoSave` | Insert utente |
| 2 | `testDoRetrieveById` | Retrieve per ID |
| 3 | `testDoRetrieveByIdInesistente` | ID inesistente → null |
| 4 | `testDoRetrieveByEmailAndPassword` | Retrieve per credenziali |
| 5 | `testPasswordErrata` | Password errata → null |
| 6 | `testSqlInjectionLogin` | SQLi bloccata da PreparedStatement |
| 7 | `testIsAlreadyRegistered` | Verifica email esistente |
| 8 | `testDoRetrieveAll` | Retrieve tutti |

**`ProductDAOFunctionalTest.java` — 7 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testDoSave` | Insert prodotto |
| 2 | `testDoRetrieveById` | Retrieve per ID |
| 3 | `testDoRetrieveByIdInesistente` | ID inesistente → null |
| 4 | `testDoRetrieveAll` | Retrieve tutti |
| 5 | `testDoRetrieveSales` | Solo prodotti in sconto |
| 6 | `testDoRetrieveByFilter` | Filtro prezzo |
| 7 | `testIsAlreadyRegistered` | Verifica duplicati |

**`CategoryDAOFunctionalTest.java` — 3 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testDoSave` | Insert categoria |
| 2 | `testDoRetrieveAllOrdinato` | Ordinamento alfabetico |
| 3 | `testDoRetrieveAllVuoto` | DB vuoto |

**`OrderDAOFunctionalTest.java` — 4 test**

**`OrderProductDAOFunctionalTest.java` — 2 test**

| # | Metodo | Cosa verifica |
|:--|:---|:---|
| 1 | `testDoSave` | Insert order-product |
| 2 | `testDoRetrieveById` | Retrieve per order ID |

**`CartDAOFunctionalTest.java` — 4 test**

**`PaymentDAOFunctionalTest.java` — 2 test**

| # | Metodo | Cosa verifica                           |
|:--|:---|:----------------------------------------|
| 1 | `testDoSave` | Salvataggio pagamento                   |
| 2 | `testNumeroCartaInChiaro` | **Finding PCI-DSS**: numero in chiaro |

---

## 12. Riepilogo

### 12.1 Metriche

| Metrica |        Valore        |
|:---|:--------------------:|
| **Test funzionali totali** |       **179**        |
| **Classi di test** | **42 (+2 supporto)** |
| **Success rate** |       **100%**       |
| **Durata media** |     ~3-5 secondi     |
| **Contributo Coverage** |         80,0% New Code        |


### 12.2 Copertura per Area OWASP

| Area | Test funzionali |
|:---|:---:|
| A01 — Broken Access Control | ~45 |
| A02 — Cryptographic Failures | ~14 |
| A03 — Injection | ~11 |
| A04 — Insecure Design | ~20 |
| A05 — Security Misconfiguration | ~6 |
| A07 — Authentication Failures | ~10 |
| GDPR / Business Logic / DAO | ~75 |

### 12.3 Finding documentati

I test funzionali hanno **scoperto a runtime** i seguenti finding. Alcuni sono stati **risolti** durante l'ultima iterazione.

| Finding | Test | Stato                     |
|:---|:---|:--------------------------|
| Privilege escalation (`SetStateUser`) | `SetStateUserFunctionalTest` | Documentato               |
| NPE su login anonimo | `LoginFunctionalTest` | Documentato               |
| Quantità negative accettate | `AddToCartFunctionalTest` | **FIXED**                 |
| Prodotto inesistente causa NPE | `AddToCartFunctionalTest` | **FIXED**                 |
| Numero carta in chiaro (PCI-DSS) | `PaymentDAOFunctionalTest` | Documentato               |
| SHA-1 per password | `UserBeanFunctionalTest` | **FIXED**                 |
| NPE su carrello null | `ShowCartFunctionalTest`, `RemoveFromCartFunctionalTest` | Documentato               |
| Loop infinito homepage | `ProductsHomepageFunctionalTest` | **FIXED**                 |
| CVV getter esposto | `PaymentBeanFunctionalTest` | Documentato               |
| Bug `removeProduct` | `CartBeanFunctionalTest` | **FIXED**                 |
| NPE su `cartBean` in Logout | `LogoutFunctionalTest` | **FIXED**                 |
| Serializzazione sessione (Tomcat) | `UserBean`, `CartBean` |  **FIXED** (Serializable) |

## 13. Dettaglio dei finding documentati

La seguente sezione documenta in dettaglio i finding emersi **a runtime** dai test funzionali, con:

* **Vulnerabilità**: descrizione del problema
* **Test**: file e metodo che ha rilevato il finding
* **Scenario**: comportamento osservato
* **Patch**: soluzione applicata o raccomandata

---

### 13.1 Privilege escalation in `SetStateUser`

- **File:** `src/main/java/Controller/SetStateUser.java`
- **Test:** `SetStateUserFunctionalTest`
- **CWE:** CWE-269 (Improper Privilege Management)
- **Severità:** Critica

#### Vulnerabilità

Il servlet `SetStateUser` permette a un amministratore di modificare lo stato (`Stato`) di **qualsiasi utente** senza verificare se l'utente target è a sua volta un amministratore. Un admin malevolo può disabilitare **tutti gli altri admin**, incluso il creatore del sistema, assumendo il controllo totale.

#### Test

```java
@Test
@DisplayName("SECURITY: SetStateUser permette a un admin di disabilitare un altro admin")
void testAdminDisabilitaAdmin() throws Exception {
    UserBean adminTarget = support.createAdminUser();
    adminTarget.setId(2);
    adminTarget.setState("true");

    when(support.session.getAttribute("user")).thenReturn(support.createAdminUser());
    when(support.request.getParameter("id")).thenReturn("2");
    when(support.request.getParameter("active")).thenReturn("true");

    SetStateUser servlet = new SetStateUser();
    support.invokeDoGet(servlet, support.request, support.response);

    // Il servlet esegue l'operazione senza controllare se il target è admin
    verify(support.request).getRequestDispatcher("/users-servlet");
}
```

#### Scenario

| Scenario                        |     Comportamento attuale     |
| :------------------------------ |:-----------------------------:|
| Admin disabilita utente normale |          OK (atteso)          |
| Admin disabilita un altro admin |        **Consentito**         |
| Admin disabilita se stesso      | **Consentito** (self-lockout) |

#### Patch raccomandata

```text
UserBean targetUser = service.doRetrieveById(id);

// Blocco privilege escalation:
if (targetUser.isAdmin().equalsIgnoreCase("true")) {
    response.sendError(403, "Non puoi disabilitare un altro amministratore");
    return;
}

// Blocco self-lockout:
if (userAdmin.getId() == targetUser.getId()) {
    response.sendError(403, "Non puoi disabilitare te stesso");
    return;
}
```

---

### 13.2 NPE su Login anonimo

- **File:** `src/main/java/Controller/Login.java`
- **Test:** `LoginFunctionalTest`
- **CWE:** CWE-476 (NULL Pointer Dereference)
- **Severità:** Critica

#### Vulnerabilità

Il servlet `Login.doPost` esegue `user.isAdmin()` dopo aver recuperato l'utente dalla sessione, **senza verificare che `user != null`**. In caso di sessione scaduta o accesso anonimo, si verifica `NullPointerException` → **HTTP 500**.

#### Test

```java
@Test
@DisplayName("SECURITY: Login con sessione scaduta causa NPE")
void testLoginSessioneScaduta() {
    when(support.session.getAttribute("user")).thenReturn(null);
    when(support.request.getParameter("email")).thenReturn("test@test.com");
    when(support.request.getParameter("password")).thenReturn("password");

    Login servlet = new Login();
    assertThrows(Exception.class, () ->
                    support.invokeDoPost(servlet, support.request, support.response),
            "NPE atteso: user null senza check");
}
```

#### Scenario

| Scenario                                     | Comportamento attuale |
| :------------------------------------------- |:---------------------:|
| Login con credenziali valide                 |          OK           |
| Login con credenziali invalide               |   302 → `login.jsp`   |
| **Login con sessione scaduta + utente null** |     **500 (NPE)**     |

#### Patch raccomandata

```text
UserBean user = service.doRetrieveByEmailAndPassword(email, password);

if (user != null && user.isActive().equalsIgnoreCase("true")) {
    // ... login OK
} else {
    // Messaggio generico
}
```

### 13.4  FIXED — NPE su prodotto inesistente in `AddToCart`

- **File:** `src/main/java/Controller/AddToCart.java`
- **Test:** `AddToCartFunctionalTest.testProdottoInesistente`
- **CWE:** CWE-476 (NULL Pointer Dereference)
- **Stato:**  RISOLTO

#### Fix applicato

```text
ProductBean productBean = service.doRetrieveById(productId);

if (productBean == null) {
    response.sendError(404); // NOSONAR
    return;
}
```

#### Scenario

| Scenario                       | Comportamento attuale      | 
| :---------------------------   | :------------------------: | 
| `productId esistente`          | OK                         |
| `productId = 999 inesistente`  | Rifiutato (sendError 400)  | 

---

### 13.5  FIXED — Quantità negative in `AddToCart`

- **File:** `src/main/java/Controller/AddToCart.java`
- **Test:** `AddToCartFunctionalTest.testQuantityNegativa`
- **CWE:** CWE-20 (Improper Input Validation)
- **Severità:** Critica
- **Stato:** RISOLTO

#### Vulnerabilità (storica)

Il servlet `AddToCart` accettava quantità negative nel parametro `quantity`. Un attaccante poteva inviare `quantity=-100` e manipolare il carrello.

#### Fix applicato

```text
boolean validQuantity = quantity > 0;
if (!validQuantity) {
        response.sendError(400); // NOSONAR
    return;
            }
```
#### Test aggiornato

```java
@Test
@DisplayName("FIXED: AddToCart con quantity negativa rifiutata (sendError 400)")
void testQuantityNegativa() throws Exception {
    when(support.request.getParameter("productId")).thenReturn("1");
    when(support.request.getParameter("quantity")).thenReturn("-5");

    AddToCart servlet = new AddToCart();
    support.invokeDoGet(servlet, support.request, support.response);

    verify(support.response).sendError(400);
    verify(support.session, never()).setAttribute(eq("cart"), any());
}
```

#### Scenario

| Scenario                       | Comportamento attuale      | 
| :---------------------------   | :------------------------: | 
| `quantity = 2`                 | OK                         |
| `quantity = 0`                 | Rifiutato (sendError 400)  | 
| `quantity = -5`                | Rifiutato (sendError 400)  |   

---

### 13.6 Numero carta in chiaro nel database

- **File:** `src/main/java/Model/PaymentDAO.java`
- **Test:** `PaymentDAOFunctionalTest`
- **CWE:** CWE-312 (Cleartext Storage of Sensitive Information)
- **Severità:** Critica (violazione PCI-DSS)
- **Riferimento:** PCI-DSS v4.0 — Req. 3.4

#### Vulnerabilità

Il DAO salva il numero della carta in **chiaro** nel database. Se un attaccante compromette il DB (via SQL injection o accesso diretto), ottiene **numeri di carta validi** utilizzabili per frodi.

#### Test

```java
@Test
@DisplayName("FINDING PCI-DSS: numero carta in chiaro nel DB")
void testNumeroCartaInChiaro() throws Exception {
    PaymentBean payment = new PaymentBean();
    payment.setOrder(1);
    payment.setCardNumber("1234567890123456");
    payment.setCVV("123");
    payment.setDeadline("2030-12-31");
    payment.setHolder("Mario Rossi");

    dao.doSave(payment);

    // Verifica diretta in H2
    try (Connection con = DriverManager.getConnection("jdbc:h2:mem:testdb", "sa", "");
         Statement st = con.createStatement();
         ResultSet rs = st.executeQuery("SELECT Numero_Carta FROM Pagamento WHERE Ordine=1")) {
        rs.next();
        assertThat(rs.getString(1))
            .as("FINDING PCI-DSS: numero carta in chiaro")
            .isEqualTo("1234567890123456");
    }
}
```

#### Scenario

| Scenario                     | Comportamento attuale | PCI-DSS |
| :--------------------------- | :-------------------: | :-----: |
| Admin accede al DB           | Vede numeri in chiaro |    X    |
| Attaccante compromette il DB | Ottiene numeri validi |    X    |
| Query del DB                 | `SELECT Numero_Carta` |    X    |

#### Patch raccomandata

**Tokenizzare** il numero carta tramite un payment gateway (Stripe, PayPal):

```text
// Prima:
ps.setString(3, payment.getCardNumber());

// Dopo:
ps.setString(3, stripeClient.tokenize(payment.getCardNumber())); // "tok_abc123"
```

Se la tokenizzazione non è praticabile, **cifrare con AES-256**:

```text
String encrypted = AesUtil.encrypt(payment.getCardNumber(), secretKey);
ps.setString(3, encrypted);
```

---

### 13.7 FIXED — SHA-1 per password (migrato a BCrypt)

- **File:** `src/main/java/Model/UserBean.java`
- **Test:** `UserBeanFunctionalTest`
- **CWE:** CWE-916 (Use of Password Hash With Insufficient Computational Effort)
- **Severità:** Alta
- **Stato:** RISOLTO

#### Vulnerabilità (storica)
Il metodo `setPassword` usava **SHA-1**, un algoritmo veloce, senza salt, vulnerabile a rainbow tables e brute-force.

#### Fix applicato
Migrazione all'algoritmo **BCrypt** con cost factor 12. L'hash è ora di 60 caratteri e include un salt casuale.

```java
public void setPassword(String password) {
    this.password = BCrypt.hashpw(password, BCrypt.gensalt(12));
}

public boolean checkPassword(String plainPassword) {
    return BCrypt.checkpw(plainPassword, this.password);
}
```

---

### 13.8 NPE su Carrello Null

- **File:** `src/main/java/Controller/ShowCart.java`, `RemoveFromCart.java`, `ProfileAndCart.java`
- **Test:** `ShowCartFunctionalTest`, `RemoveFromCartFunctionalTest`, `ProfileAndCartFunctionalTest`
- **CWE:** CWE-476 (NULL Pointer Dereference)
- **Severità:** Alta

#### Vulnerabilità

Questi servlet accedono a `cartBean.getCartList()` **senza verificare che `cartBean != null`**. Se un utente accede a `/show-cart-servlet` **prima di aggiungere prodotti** al carrello, la sessione non ha l'attributo `"cart"` e si verifica NPE.

#### Test

```java
@Test
@DisplayName("SECURITY: ShowCart con carrello null causa NPE")
void testCarrelloNull() {
    when(support.session.getAttribute("cart")).thenReturn(null);

    ShowCart servlet = new ShowCart();
    assertThrows(Exception.class, () ->
                    support.invokeDoGet(servlet, support.request, support.response),
            "NPE atteso: cartBean null senza check");
}
```

#### Scenario

| Scenario                                                | Comportamento attuale |
| :------------------------------------------------------ |:---------------------:|
| Utente aggiunge prodotto e poi vede carrello            |          OK           |
| **Utente accede a `/show-cart-servlet` senza prodotti** |     **500 (NPE)**     |
| Utente fa logout e poi vede carrello                    |       500 (NPE)       |

#### Patch raccomandata

```text
CartBean cartBean = (CartBean) session.getAttribute("cart");

if (cartBean == null) {
    cartBean = new CartBean();  // Carrello vuoto
    session.setAttribute("cart", cartBean);
}

ArrayList<ProductCartBean> cartList = cartBean.getCartList();
// ... codice sicuro
```

---

### 13.9  FIXED — Loop Infinito in `ProductsHomepage`

- **File:** `src/main/java/Controller/ProductsHomepage.java`
- **Test:** `ProductViewTest.testDocumentInfiniteLoopInProductsHomepage`, `ProductsHomepageFunctionalTest`
- **CWE:** CWE-835 (Loop with Unreachable Exit Condition)
- **Severità:** Critica (Denial of Service)
- **Stato:**  RISOLTO

#### Vulnerabilità (storica)

Il servlet usava un ciclo `while (listProduct.size() != 12)` che **non terminava mai** se il database conteneva **meno di 12 prodotti**. Il thread della servlet si bloccava, esaurendo il pool di thread di Tomcat. Con DB vuoto, `rand.nextInt(0)` lanciava `IllegalArgumentException`.

#### Fix applicato

```text
private static final Random RANDOM = new Random();
private static final int HOMEPAGE_SIZE = 12;

// ...

ArrayList<ProductBean> allProducts = service.doRetrieveAll();

List<ProductBean> listProduct;
if (allProducts.isEmpty()) {
listProduct = Collections.emptyList();
} else {
        Collections.shuffle(allProducts, RANDOM);
int target = Math.min(HOMEPAGE_SIZE, allProducts.size());
listProduct = allProducts.subList(0, target);
}
```
#### Test aggiornato

```java
@Test
@DisplayName("FIXED: ProductsHomepage non ha più loop infinito")
void testDocumentInfiniteLoopInProductsHomepage() throws Exception {
    String source = readSource("src/main/java/Controller/ProductsHomepage.java");

    boolean isFixed =
            !source.contains("while (listProduct.size() != 12)") &&
            source.contains("Math.min");

    assertThat(isFixed).isTrue();
}
```

#### Scenario

| Scenario                           |   Comportamento attuale    |
| :--------------------------------- |:--------------------------:|
| DB con 50 prodotti                 |        OK (12 casuali)     |
| DB con 12 prodotti                 |        OK (12)             |
| DB con 8 prodotti                  |        OK (8 casuali)      |
| DB vuoto                           |        OK (lista vuota)    |

---

### 13.10 CVV getter esposto

- **File:** `src/main/java/Model/PaymentBean.java`
- **Test:** `PaymentBeanFunctionalTest`
- **CWE:** CWE-200 (Exposure of Sensitive Information)
- **Severità:** Alta

#### Vulnerabilità

`PaymentBean` espone un **getter pubblico** per il CVV:

```java
public String getCVV() {
    return CVV;
}
```

Se il bean viene **loggato**, **serializzato in JSON**, o **incluso in una JSP**, il CVV può trapelare nei log o nelle risposte HTTP. **PCI-DSS vieta** di memorizzare o esporre il CVV dopo l'autorizzazione.

#### Test

```java
@Test
@DisplayName("FINDING: getter CVV pubblico")
void testCvvGetterExposed() {
    payment.setCVV("123");
    assertThat(payment.getCVV())
        .as("FINDING: getCVV() pubblico può far trapelare il CVV nei log")
        .isEqualTo("123");
}
```

#### Scenario

| Scenario                           |   Comportamento attuale    |
| :--------------------------------- |:--------------------------:|
| Bean serializzato in JSON          | CVV incluso nella risposta |
| Log di debug                       |    CVV visibile nei log    |
| JSP `c:out value="${payment.CVV}"` |    CVV esposto all'HTML    |

#### Patch raccomandata

**Rimuovere il getter CVV** (o marcarlo per esclusione dalla serializzazione):

```java
// Opzione 1: rimuovere il getter
// Non esporre mai il CVV dopo setCVV()

// Opzione 2: usare @JsonIgnore (se si usa Jackson)
@JsonIgnore
public String getCVV() {
    return CVV;
}

// Opzione 3: logging safe
@Override
public String toString() {
    return "PaymentBean{" +
            "order=" + order +
            ", cardNumber='****" + (cardNumber != null ? cardNumber.substring(cardNumber.length()-4) : "") + '\'' +
            // CVV mai loggato
            ", holder='" + holder + '\'' +
            '}';
}
```
---
### 13.11 FIXED — Oggetti non serializzabili in sessione

- **File:** `UserBean.java`, `CartBean.java`, `ProductCartBean.java`
- **CWE:** CWE-501 (Trust Boundary Violation)
- **Severità:** Media
- **Stato:** RISOLTO

#### Vulnerabilità (storica)
Tomcat, per gestire la persistenza delle sessioni o il clustering, potrebbe tentare di serializzare gli oggetti salvati in sessione (`UserBean` e `CartBean`). Poiché non implementavano `java.io.Serializable`, si sarebbe verificata una `NotSerializableException` a runtime, causando un errore 500 all'utente.

#### Fix applicato
Aggiunta dell'interfaccia `Serializable` e del `serialVersionUID` alle classi `UserBean`, `CartBean` e `ProductCartBean` (essendo quest'ultimo contenuto nella lista del carrello).

---

### 13.9 Riepilogo finding dei test funzionali

| #  | Finding                                     |   CWE   | Severità | Test                                                                                     |    Stato    |
| :- | :------------------------------------------ | :-----: |:--------:|:-----------------------------------------------------------------------------------------|:-----------:|
| 1  | Privilege Escalation `SetStateUser`         | CWE-269 | Critica  | `SetStateUserFunctionalTest`                                                             | Documentato |
| 2  | NPE su Login anonimo                        | CWE-476 | Critica  | `LoginFunctionalTest`                                                                    | Documentato |
| 3  | Quantità negative `AddToCart`               |  CWE-20 | Critica  | `AddToCartFunctionalTest`                                                                |  **FIXED**  |
| 4  | NPE prodotto inesistente `AddToCart`        | CWE-476 | Critica  | `AddToCartFunctionalTest`                                                                |  **FIXED**  |
| 5  | Numero carta in chiaro (PCI-DSS)            | CWE-312 | Critica  | `PaymentDAOFunctionalTest`                                                               | Documentato |
| 6  | SHA-1 per password                          | CWE-916 |   Alta   | `UserBeanFunctionalTest`                                                                 |  **FIXED**  |
| 7  | NPE su carrello null                        | CWE-476 |   Alta   | `ShowCartFunctionalTest`, `RemoveFromCartFunctionalTest`, `ProfileAndCartFunctionalTest` | Documentato |
| 8  | Loop infinito `ProductsHomepage`            | CWE-835 | Critica  | `ProductsHomepageFunctionalTest`, `ProductViewTest`                                      |  **FIXED**  |
| 9  | CVV getter esposto                          | CWE-200 |   Alta   | `PaymentBeanFunctionalTest`                                                              | Documentato |
| 10 | Bug `removeProduct`                         | CWE-20  |   Media  | `CartBeanFunctionalTest`, `BusinessLogicTest`                                            |  **FIXED**  |
| 11 | Boundary bug filtro prezzi                  | CWE-20  |   Media  | `BusinessLogicTest`, `ProductCatalogTest`                                                |  **FIXED**  |
| 12 | NPE su `user` (AddProduct/EditProduct/Users)| CWE-476 |   Alta   | `AddProductFunctionalTest`, `EditProductFunctionalTest`, `UsersFunctionalTest`           |  **FIXED**  |
| 13 | Upload non validato (Unrestricted Upload)   | CWE-434 | Critica  | `AddProductFunctionalTest`, `EditProductFunctionalTest`                                  |  **FIXED**  |
| 14 | NPE su `userAdmin` in SetStateUser | CWE-476 | Alta | `SetStateUserFunctionalTest`, `AdminUserManagementTest` | **FIXED** |
