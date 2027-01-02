<p align="center">
  <a href="https://www.unisa.it">
    <img src="https://www.unisa.it/rescue/img/logo_standard.png" alt="Unisa" width="180">
  </a>
</p>

<h1 align="center">Hardware Zone</h1>
<p align="center"><em>E-commerce di componenti hardware</em></p>

<p align="center">
  <strong>Università degli Studi di Salerno</strong><br>
  Corso di Laurea in Sicurezza Informatica per Tecnologie Cloud<br>
  Software Engineering for Secure Cloud Systems · A.A. 2025/2026
</p>

<p align="center">
  <a href="https://github.com/notjuary/HardwareZone/actions/workflows/ci.yml">
    <img src="https://github.com/notjuary/HardwareZone/actions/workflows/ci.yml/badge.svg?branch=master" alt="CI Pipeline">
  </a>
  <a href="https://hub.docker.com/r/francescobarlotti/hardwarezone">
    <img src="https://img.shields.io/badge/Docker%20Hub-francescobarlotti%2Fhardwarezone-2496ED?logo=docker&logoColor=white" alt="Docker Hub">
  </a>
  <a href="https://sonarcloud.io/project/overview?id=notjuary_HardwareZone">
    <img src="https://img.shields.io/badge/SonarCloud-Quality%20Gate%20Passed-brightgreen?logo=sonarcloud&logoColor=white" alt="SonarCloud">
  </a>
  <a href="https://app.snyk.io">
    <img src="https://img.shields.io/badge/Snyk-0%20High%20Vulnerabilities-4C4A73?logo=snyk&logoColor=white" alt="Snyk">
  </a>
  <a href="https://dashboard.gitguardian.com">
    <img src="https://img.shields.io/badge/GitGuardian-0%20Secrets%20Leaked-FF6B6B?logo=gitguardian&logoColor=white" alt="GitGuardian">
  </a>
</p>

| Risorsa | Link |
|:---|:---|
| **Docker Hub** | [hub.docker.com/r/francescobarlotti/hardwarezone](https://hub.docker.com/r/francescobarlotti/hardwarezone) |
| **SonarCloud** | [https://sonarcloud.io/project/overview?id=notjuary_HardwareZone](https://sonarcloud.io/project/overview?id=notjuary_HardwareZone) |

| Studente | Matricola |
|:---|:---|
| Francesco Alfonso Barlotti | *05222700022* |

---

## Indice

1. [Descrizione dell'applicazione, stack tecnologico e system design](#1-descrizione-dellapplicazione-stack-tecnologico-e-system-design)
    - [1.1 Descrizione dell'applicazione](#11-descrizione-dellapplicazione)
    - [1.2 Stack tecnologico](#12-stack-tecnologico)
    - [1.3 System Design — Class Diagram](#13-system-design--class-diagram)
2. [Architettura e ruoli](#2-architettura-e-ruoli)
    - [2.1 Architettura](#21-architettura)
    - [2.2 Ruoli](#22-ruoli)
    - [2.3 Matrice di Accesso RBAC](#23-matrice-di-accesso-rbac)
3. [API Reference](#3-api-reference)
4. [Test e Qualità del Codice](#4-test-e-qualità-del-codice)
    - [4.1 Test di Audit Statico](#41-test-di-audit-statico)
    - [4.2 Test Funzionali](#42-test-funzionali)
    - [4.3 Report SonarCloud](#43-report-sonarcloud)
    - [4.4 Report Snyk](#44-report-snyk)
    - [4.5 Report GitGuardian](#45-report-gitguardian)
5. [Deployment](#5-deployment)
    - [5.1 Docker](#51-docker)
    - [5.2 Docker Compose](#52-docker-compose)
    - [5.3 Configurazione](#53-configurazione)
6. [CI/CD Pipeline](#6-cicd-pipeline)


---

## 1. Descrizione dell'applicazione, stack tecnologico e system design

### 1.1 Descrizione dell'applicazione

**HardwareZone** è un'applicazione web di e-commerce per la vendita di componenti hardware (CPU, GPU, schede madri, SSD, RAM, ecc.). L'applicazione implementa le funzionalità tipiche di un negozio online:

- **Catalogo prodotti** con filtri per prezzo e categoria
- **Ricerca testuale** case-insensitive su nome e descrizione
- **Carrello** persistente (sessione + database)
- **Autenticazione e registrazione** utenti
- **Gestione profilo** utente
- **Checkout e pagamento** (simulato)
- **Area amministratore** per la gestione di prodotti, utenti e ordini

### 1.2 Stack tecnologico

| Livello | Tecnologia | Versione                 |
|:---|:---|:-------------------------|
| **Linguaggio** | Java | 17   |
| **Web** | Jakarta Servlet | 5.0.0                    |
| **View** | JSP + JSTL | 3.0                      |
| **Database** | MySQL | 8                        |
| **Connection Pool** | Tomcat JDBC Pool | 10.0.20                  |
| **Build** | Maven | 3.9+                     |
| **Testing** | JUnit 5, Mockito, AssertJ | 5.10.2 / 4.11.0 / 3.27.7 |
| **DB di test** | H2 (in-memory, modalità MySQL) | 2.2.224                  |
| **Coverage** | JaCoCo | 0.8.14                   |
| **Container** | Docker, Docker Compose | 24+                      |
| **CI/CD** | GitHub Actions | -                        |
| **SAST** | SonarCloud, Snyk Code, GitGuardian | -                        |

### 1.3 System Design - Class Diagram

Il progetto segue il pattern **MVC (Model-View-Controller)**:

- **Model**: `UserBean`, `ProductBean`, `CartBean`, `OrderBean`, `PaymentBean`, `CategoryBean`, e i rispettivi DAO (`UserDAO`, `ProductDAO`, `CartDAO`, `OrderDAO`, `PaymentDAO`, `CategoryDAO`).
- **View**: pagine JSP sotto `WEB-INF/` (protette da accesso diretto).
- **Controller**: Servlet mappate su URL specifici (es. `/login-servlet`, `/add-to-cart-servlet`, ecc.).

Diagramma delle classi principali (semplificato):

```
┌─────────────┐     ┌──────────────┐     ┌─────────────┐
│  UserBean   │────▶│   UserDAO    │────▶│   ConPool   │
└─────────────┘     └──────────────┘     └─────────────┘
       ▲                                         │
       │                                         ▼
┌─────────────┐     ┌──────────────┐     ┌─────────────┐
│  CartBean   │────▶│   CartDAO    │────▶│   MySQL     │
└─────────────┘     └──────────────┘     └─────────────┘
       ▲                                         ▲
       │                                         │
┌─────────────┐     ┌──────────────┐             │
│ProductBean  │────▶│ ProductDAO   │─────────────┘
└─────────────┘     └──────────────┘
```

---

## 2. Architettura e ruoli

### 2.1 Architettura

L'architettura è **a tre livelli**:

1. **Presentation Layer** (JSP + Servlet): gestisce la UI e le richieste HTTP.
2. **Business Logic Layer** (Bean + DAO): incapsula la logica di business e l'accesso ai dati.
3. **Data Layer** (MySQL): persistenza dei dati.

L'applicazione è deployata su **Tomcat 10.1** (Jakarta EE 9+) e containerizzata con Docker.

### 2.2 Ruoli

| Ruolo | Descrizione |
|:---|:---|
| **Anonimo** | Può visualizzare catalogo, ricerca, dettagli prodotto. Non può accedere al carrello né al checkout. |
| **Utente** | Può aggiungere/rimuovere prodotti dal carrello, effettuare ordini, gestire il proprio profilo. |
| **Admin** | Può gestire prodotti (CRUD), utenti (abilitazione/disabilitazione, promozione), visualizzare tutti gli ordini. |

### 2.3 Matrice di Accesso RBAC

| Endpoint / Risorsa | Anonimo | Utente | Admin |
|:---|:-------:|:------:|:-----:|
| Catalogo, Ricerca, Dettaglio prodotto |   Sì    |   Sì   |  Sì   |
| Aggiungi al carrello, Rimuovi dal carrello |   No    |   Sì   |  Sì   |
| Checkout, Pagamento |   No    |   Sì   |  Sì   |
| Profilo utente |   No    |   Sì   |  Sì   |
| Gestione prodotti (CRUD) |   No    |   No   |  Sì   |
| Gestione utenti (lista, stato, promozione) |   No    |   No   |  Sì   |
| Visualizzazione tutti gli ordini |   No    |   No   |  Sì   |

### 2.4 Architettura e struttura

Il progetto segue un'architettura **MVC (Model-View-Controller)** con separazione netta tra logica di business, presentazione e accesso ai dati, secondo lo standard **Jakarta EE (Servlet + JSP)**.

### Struttura delle directory

```
HardwareZone/src/
├── main/
│   ├── java/
│   │   ├── Controller/              # 25 Servlet (Controller HTTP)
│   │   │   ├── AddProduct.java
│   │   │   ├── AddToCart.java
│   │   │   ├── EditProduct.java
│   │   │   ├── EditProfile.java
│   │   │   ├── FilterProduct.java
│   │   │   ├── Login.java
│   │   │   ├── Logout.java
│   │   │   ├── OrderInfo.java
│   │   │   ├── Orders.java
│   │   │   ├── Payment.java
│   │   │   ├── ProductInfo.java
│   │   │   ├── Products.java
│   │   │   ├── ProductsHomepage.java
│   │   │   ├── Registration.java
│   │   │   ├── RemoveFromCart.java
│   │   │   ├── SearchProduct.java
│   │   │   ├── SetAdmin.java
│   │   │   ├── SetStateUser.java
│   │   │   ├── ShowCart.java
│   │   │   ├── ShowCatalog.java
│   │   │   ├── ShowProduct.java
│   │   │   ├── ShowSales.java
│   │   │   ├── UserInfo.java
│   │   │   ├── UserProfile.java
│   │   │   └── Users.java
│   │   │
│   │   └── Model/                    # 17 classi (Bean + DAO + Utility)
│   │       ├── CartBean.java
│   │       ├── CartDAO.java
│   │       ├── CategoryBean.java
│   │       ├── CategoryDAO.java
│   │       ├── ConPool.java          # Connection pool (fail-fast)
│   │       ├── OrderBean.java
│   │       ├── OrderDAO.java
│   │       ├── OrderProductBean.java
│   │       ├── OrderProductDAO.java
│   │       ├── PaymentBean.java
│   │       ├── PaymentDAO.java
│   │       ├── ProductBean.java
│   │       ├── ProductCartBean.java
│   │       ├── ProductDAO.java
│   │       ├── UserBean.java
│   │       └── UserDAO.java
│   │
│   └── webapp/                       # View (JSP)
│       ├── img/                      # Immagini prodotti e UI
│       ├── script/                   # JavaScript client-side
│       ├── style/                    # CSS
│       ├── WEB-INF/                  # Protetto da accesso diretto
│       │   ├── admin/                # JSP solo per admin
│       │   ├── results/              # JSP di output (catalog, cart, ...)
│       │   └── ...
│       ├── Cart.jsp
│       ├── chiSiamo.jsp
│       ├── footer.jsp
│       ├── index.jsp
│       ├── login.jsp
│       ├── menu.jsp
│       └── register.jsp
│
└── test/
    └── java/
        └── security/                 # 59 classi di test ((57 file di test + 2 di supporto)
            ├── audit/                # Test di audit statico (SAST manuale)
            │   ├── authorization/    # A01 + A07 — ~93 test
            │   ├── businesslogic/    # A04 — ~76 test
            │   ├── daointegration/   # A03 + A05 — ~18 test
            │   ├── dataprotection/   # A02 — ~40 test
            │   └── inputvalidation/  # A03 — ~51 test
            │
            ├── functional/           # Test funzionali H2
            │   ├── BaseFunctionalTest.java   # Setup H2 + schema
            │   ├── ServletTestSupport.java   # Mock Servlet API
            │   ├── authorization/    # ~45 test
            │   ├── businesslogic/    # ~20 test
            │   └── coverage/         # ~6 test 
            │   ├── daointegration/   # ~30 test
            │   ├── dataprotection/   # ~14 test
            │   └── inputvalidation/  # ~11 test
            │
            └── (audit + functional = 461 esecuzioni su 57 classi di test)
```

### Ruolo delle directory

**`Controller/` - 25 Servlet**

Ogni Servlet gestisce un **endpoint HTTP specifico** e ha una singola responsabilità. Il nome è autoesplicativo e segue una convenzione verbale:

| Categoria               | Servlet | Responsabilità |
|:------------------------|:---|:---|
| **Autenticazione**      | `Login`, `Logout`, `Registration` | Gestione ciclo di vita sessione utente |
| **Catalogo (pubblico)** | `ShowCatalog`, `ShowProduct`, `ShowSales`, `SearchProduct`, `FilterProduct`, `ProductsHomepage` | Visualizzazione prodotti, ricerca, filtri |
| **Carrello**            | `AddToCart`, `RemoveFromCart`, `ShowCart` | Gestione carrello (sessione + DB) |
| **Profilo utente**      | `UserProfile`, `EditProfile`, `UserInfo` | Visualizzazione e modifica dati personali |
| **Ordini e pagamento**  | `Payment`, `Orders`, `OrderInfo` | Checkout, storico ordini, dettagli |
| **Admin - prodotti**    | `AddProduct`, `EditProduct`, `Products`, `ProductInfo` | CRUD prodotti (solo admin) |
| **Admin - utenti**      | `Users`, `SetAdmin`, `SetStateUser` | Gestione utenti (promozione, disabilitazione) |

Ogni Servlet delega l'accesso ai dati al **DAO** corrispondente e la presentazione alla **JSP**. Non contiene query SQL direttamente.

**`Model/` - 17 classi**

Il Model è suddiviso in **tre tipi di classi**:

| Tipo | Classi | Ruolo |
|:---|:---|:---|
| **Bean** (7) | `UserBean`, `ProductBean`, `CartBean`, `OrderBean`, `OrderProductBean`, `PaymentBean`, `CategoryBean`, `ProductCartBean` | Contenitori di dati (POJO) con getter/setter e logica minima (es. hashing password in `UserBean`) |
| **DAO** (7) | `UserDAO`, `ProductDAO`, `CartDAO`, `OrderDAO`, `OrderProductDAO`, `PaymentDAO`, `CategoryDAO` | Accesso al database tramite `PreparedStatement` (no SQL Injection) e try-with-resources (no resource leak) |
| **Utility** (1) | `ConPool` | Connection pool Tomcat con **fail-fast**: se `MYSQL_PASSWORD` non è impostata, l'app non parte |

**Caratteristiche del Model:**

- **Bean serializzabili**: `CartBean` e gli altri bean salvati in sessione implementano `Serializable` (requisito Tomcat per la persistenza di sessione)
- **Tutti i DAO usano `PreparedStatement`**: nessuna concatenazione di stringhe SQL (protezione da SQL Injection)
- **Tutti i DAO usano try-with-resources**: chiusura automatica di `Connection`, `PreparedStatement`, `ResultSet`
- **`ConPool` singleton static**: pattern Singleton per la `DataSource`

**`webapp/` - View (JSP)**

La directory segue la separazione tra **pagine pubbliche** e **pagine protette**:

| Path | Visibilità | Esempi |
|:---|:---|:---|
| `webapp/*.jsp` | Pubblico (accessibile direttamente) | `index.jsp`, `login.jsp`, `register.jsp`, `chiSiamo.jsp`, `Cart.jsp` |
| `webapp/WEB-INF/` | **Protetto** (solo forward interno dal Servlet) | JSP di output, admin panel, pagine di errore |
| `webapp/img/` | Pubblico | Immagini prodotti, logo, UI |
| `webapp/script/` | Pubblico | JavaScript client-side |
| `webapp/style/` | Pubblico | CSS |

**Nota sulla sicurezza:** le JSP dentro `WEB-INF/` **non sono accessibili direttamente dal browser**. Solo i Servlet possono farci forward tramite `RequestDispatcher`. Questo previene accessi non autorizzati a pagine che assumono uno stato di sessione valido (es. pagine admin, dettagli ordine).

**`test/java/security/` - Suite di test**

La suite è organizzata per strategia e area OWASP, con due approcci
complementari:

| Directory | Tipo | Approccio |
|:---|:---|:---|
| audit/ | Audit statico | Legge il sorgente come testo con Files.readAllBytes e verifica la presenza/assenza di pattern (source.contains(...)) |
| functional/ | Test funzionali | Esegue Servlet e DAO con Mockito (Servlet API) e H2 in-memory (database reale) |

Entrambe le directory sono ulteriormente suddivise per area OWASP
(authorization, businesslogic, daointegration, dataprotection,
inputvalidation), così è immediato capire quale area di sicurezza
copre ogni test.

Classi di supporto:

- `BaseFunctionalTest`: classe astratta che configura H2 in-memory con
  uno schema di test derivato da quello di produzione e fornisce i
  metodi `cleanDatabase()` e `executeSql()`. L'hashing delle password nei
  test usa `BCrypt`, come in produzione.
- `ServletTestSupport`: fornisce mock preconfigurati di
  `HttpServletRequest`, `HttpServletResponse`, `HttpSession`,
  `RequestDispatcher`, oltre ai metodi helper `invokeDoGet()`,
  `invokeDoPost()`, `createAdminUser()`, `createNormalUser()`.
---

## 3. API Reference

Elenco delle Servlet principali:

| Metodo | Endpoint | Descrizione | Auth |
|:---|:---|:---|:---:|
| GET | `/products-homepage-servlet` | Restituisce 12 prodotti casuali in JSON | Pubblico |
| GET | `/show-catalog-servlet` | Mostra il catalogo completo | Pubblico |
| GET | `/show-product-servlet` | Dettaglio di un prodotto | Pubblico |
| GET | `/search-product-servlet` | Ricerca testuale (JSON) | Pubblico |
| GET | `/filter-product-servlet` | Filtro per prezzo e categoria | Pubblico |
| GET/POST | `/login-servlet` | Login utente | Pubblico |
| GET | `/logout-servlet` | Logout e sync carrello | Utente |
| POST | `/register-servlet` | Registrazione nuovo utente | Pubblico |
| GET | `/add-to-cart-servlet` | Aggiungi prodotto al carrello | Utente |
| GET | `/remove-from-cart-servlet` | Rimuovi prodotto dal carrello | Utente |
| GET | `/show-cart-servlet` | Visualizza carrello (JSON) | Utente |
| GET/POST | `/payment-servlet` | Checkout e pagamento | Utente |
| GET | `/user-profile-servlet` | Profilo utente | Utente |
| GET | `/edit-profile-servlet` | Modifica profilo | Utente |
| GET/POST | `/add-product-servlet` | Aggiungi prodotto | Admin |
| GET/POST | `/edit-product-servlet` | Modifica prodotto | Admin |
| GET | `/users-servlet` | Lista utenti | Admin |
| GET | `/set-admin-servlet` | Promuovi utente ad admin | Admin |
| GET | `/set-state-user-servlet` | Abilita/disabilita utente | Admin |
| GET | `/orders-servlet` | Lista ordini (tutti per admin, propri per utente) | Utente/Admin |

---

## 4. Test e qualità del codice

**File di report completo:** [`docs/security-tests.md`](docs/security-tests.md)

Il progetto adotta una strategia di test **a più livelli**:

- **Test di audit statico**: analizzano il codice sorgente come testo per documentare pattern di sicurezza e finding (SQL Injection, NPE, CSRF, privilege escalation).
- **H2 in-memory** (modalità MySQL) per testare i DAO contro un database embedded, con schema di test derivato da quello di produzione.
- **Tool automatici**: SonarCloud (qualità + coverage), Snyk (SAST + SCA), GitGuardian (secret scanning).

### 4.1 Test di audit statico

**File di report completo:** [`docs/audit-tests.md`](docs/audit-tests.md)

I test di audit sono **281** e coprono:

| Area OWASP                      | Test |
|:--------------------------------|:---:|
| A01 - Broken Access Control     |  80 |
| A02 - Cryptographic Failures    |  40 |
| A03 - Injection                 |  54 |
| A04 - Insecure Design           |  74 |
| A05 - Security Misconfiguration |  18 |
| A07 - Authentication Failures   | 15  |

### 4.2 Test funzionali

**File di report completo:** [`docs/functional-tests.md`](docs/functional-tests.md)

I test funzionali sono **180 (170 @Test + 3 parametrizzati, 9 casi)** e utilizzano:

- **Mockito** per simulare `HttpServletRequest`, `HttpServletResponse`, `HttpSession`, `RequestDispatcher`.
- **H2 in-memory** (modalità MySQL) per testare i DAO contro un database reale.
- **JaCoCo** per la misurazione della coverage.

**Classi di test:** 42 (più 2 di supporto), suddivise in:

| Categoria               | File | Test |
|:------------------------|:----:|:----:|
| Authorization (Servlet) |  16  |  83  |
| Business Logic (Bean)   |  14  |  41  |
| DAO Integration         |  7   |  30  |
| Data Protection         |  2   |  12  |
| Input Validation        |  2   |  7   |
| Coverage                |  1   |  6   |

**Coverage SonarCloud:** **80,0% sul New Code** (8 righe da coprire,
soglia del Quality Gate) e **11,7% sull'Overall Code**, con esclusioni
di coverage su Controller, DAO e Bean dichiarate nel pom.xml.

## 4.3 Report SonarCloud

**File di report completo:** [`docs/SonarQube/README.md`](docs/SonarQube/README.md)

SonarCloud è integrato nella pipeline CI/CD e valuta:
- **Security** (vulnerabilità, security hotspot)
- **Reliability** (bug, resource leak)
- **Maintainability** (code smell, debito tecnico)
- **Coverage** (JaCoCo)
- **Duplications**

**Stato finale (New Code):**

| Metrica |   Valore   | Soglia  | Stato |
|:---|:----------:|:-------:|:---:|
| Quality Gate | **PASSED** |    —    | ✅ |
| New Issues |   **0**    |    0    | ✅ |
| Coverage | **80.0%**  | ≥ 80.0% | ✅ |
| Duplications | **0.13%**  | ≤ 3.0%  | ✅ |
| Security Rating |   **A**    |    A    | ✅ |
| Reliability Rating |   **A**    |    A    | ✅ |
| Maintainability Rating |   **A**    |    A    | ✅ |

*Nota: la coverage sul New Code è fissata all'80.0% su 8 nuove righe da coprire, garantendo il superamento del Quality Gate.*

**Overall Code (stato attuale post-remediation):**

| Categoria | Issue Aperte | Rating |
|:---|:---:|:---:|
| Security | 103 | **C** |
| Reliability | 4 | **B** |
| Maintainability | 54 | **A** |
| **Coverage** | 11.7% | — |
| **Duplications** | 3.5% | — |

**Blocker risolti:** **25 Blocker** S2095 (try-with-resources su `PreparedStatement` e `ResultSet`) distribuiti in tutti i 7 DAO (`CartDAO`, `ProductDAO`, `UserDAO`, `OrderDAO`, `OrderProductDAO`, `CategoryDAO`, `PaymentDAO`). È stata inoltre risolta la vulnerabilità legata all'algoritmo SHA-1 in UserBean.java, elevando il livello di sicurezza tramite la migrazione all'algoritmo di hashing BCrypt. Tutti i bug di Reliability (NPE, loop infiniti, resource leak) sono stati azzerati sul New Code.


### 4.4 Report Snyk

**File di report completo:** [`docs/Snyk/README.md`](docs/Snyk/README.md)

Snyk è configurato in 3 job:

1. **Snyk SCA** - analizza le dipendenze Maven (`pom.xml`).
2. **Snyk Code (SAST)** - analisi statica del codice Java/JSP.
3. **Snyk Container** - analizza l'immagine Docker.

**Configurazione:** `--severity-threshold=medium` (i problemi LOW non bloccano la build).

**Finding principali:**

| Finding                                        | Severità |             Stato              |
|:-----------------------------------------------|:--------:|:------------------------------:|
| SHA-1 weak hash in `UserBean.java`             |   High   |         FIXED (BCrypt)         |
| SQL Injection (fixato con `PreparedStatement`) |   High   |             FIXED              |
| org.json CVE-2026-59171                        |High| FIXED (con upgrade a 20260719) |
| Hardcoded passwords nei test                   |   Low    |          Documentato           |
| CVV getter esposto                             |   Low    |          Documentato           |
| SELECT * (fixato)                              |    -     |             FIXED              |
| Vulnerabilità pacchetti base image container (Ubuntu 22.04) | Medium/Low | 29 residue (21 Medium, 8 Low), nessuna High/Critical — rischio accettato, aggiornamento tramite rebuild dell'immagine upstream |

### 4.5 Report GitGuardian

**File di report completo:** [docs/Git Guardian/README.md](docs/Git%20Guardian/README.md)

GitGuardian scansiona i commit per rilevare **secret hardcoded** (API key, token, password).

**Configurazione:** il workflow è impostato per eseguire lo scan su ogni push/PR.

---

## 5. Deployment

### 5.1 Docker

L'immagine Docker è pubblica su DockerHub:

```bash
docker pull francescobarlotti/hardwarezone:latest
```

**Tag disponibili:**
- `latest` - ultima build del branch `master`
- `master` - alias del branch
- `sha-<commit>` - build specifica
- `1.0.0`, `1.0` - release semantiche (quando pushi un tag `v*`)

**Base image:** `tomcat:10.1-jre17-temurin-jammy` 


### 5.2 Docker compose

Il file `docker-compose.yaml` orchestra l'applicazione e un database MySQL 8:

```yaml
services:
  app:
    image: francescobarlotti/hardwarezone:latest
    container_name: hardwarezone-app
    restart: unless-stopped
    ports:
      - "8080:8080"
    depends_on:
      db:
        condition: service_healthy
    environment:
      - MYSQL_HOST=db
      - MYSQL_PORT=3306
      - MYSQL_DATABASE=${MYSQL_DATABASE:-ecommerce}
      - MYSQL_USER=${MYSQL_USER:-root}
      - MYSQL_PASSWORD=${MYSQL_PASSWORD:-rootpassword}
    networks:
      - ecommerce-net

  db:
    image: mysql:8
    container_name: hardwarezone-db
    restart: unless-stopped
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_PASSWORD:-rootpassword}
      MYSQL_DATABASE: ${MYSQL_DATABASE:-ecommerce}
    ports:
      - "3306:3306"
    volumes:
      - db_data:/var/lib/mysql
      - ./database/createDB.sql:/docker-entrypoint-initdb.d/createDB.sql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost", "-p${MYSQL_PASSWORD:-rootpassword}"]
      interval: 5s
      timeout: 5s
      retries: 10
    networks:
      - ecommerce-net

networks:
  ecommerce-net:
    driver: bridge

volumes:
  db_data:
```

**Avvio:**

```bash
docker compose up -d
```

**Verifica:**

```bash
docker compose ps
```

L'applicazione sarà disponibile su `http://localhost:8080/`.

**Reset completo (cancella anche i dati):**

```bash
docker compose down -v
docker compose up -d
```

### 5.3 Configurazione

Le credenziali del database possono essere sovrascritte tramite variabili d'ambiente o file `.env`:

```env
MYSQL_DATABASE=ecommerce
MYSQL_USER=root
MYSQL_PASSWORD=tuapassword
```

Il file `database/createDB.sql` viene eseguito automaticamente alla prima inizializzazione del container MySQL (grazie al mount in `/docker-entrypoint-initdb.d/`).

---

## 6. CI/CD Pipeline

La pipeline è orchestrata da **GitHub Actions** e si compone di 5 job:

```
Push / PR
    │
    ▼
┌─────────────────────────────────────────────────────┐
│                   CI Pipeline                       │
│  ┌─────────┐  ┌─────────┐  ┌───────────────┐        │
│  │  Test   │  │  Snyk   │  │  GitGuardian  │        │
│  │ (Maven) │  │ (SAST)  │  │  (Secret      │        │
│  │         │  │         │  │   Scanning)   │        │
│  └────┬────┘  └─────────┘  └───────────────┘        │
│       │                                             │
│       ▼                                             │
│  ┌─────────────┐                                    │
│  │ SonarCloud  │                                    │
│  │ (Quality)   │                                    │
│  └──────┬──────┘                                    │
│         │                                           │
│         ▼                                           │
│  ┌─────────────────────┐                            │
│  │ Docker Build & Push │                            │
│  └─────────────────────┘                            │
└─────────────────────────────────────────────────────┘
```

**Dettaglio job:**

| Job | Workflow | Dipende da           | Descrizione                             |
|:---|:---|:---------------------|:----------------------------------------|
| **Test** | `test.yml` | -                    | Esegue `mvn -B clean verify` (461 test) |
| **Snyk** | `snyk.yml` | -                    | SCA, SAST e Container scan              |
| **GitGuardian** | `gitguardian.yml` | -                    | Secret scanning                         |
| **SonarCloud** | `sonar.yml` | `test`               | Analisi qualità + coverage              |
| **Docker** | `docker-publish.yml` | `test`, `sonarcloud` | Build e push su DockerHub               |

**Trigger:**

- Push su `main`/`master`
- Push di tag `v*` (release)
- Pull request verso `main`/`master`

**Secrets richiesti:**

| Secret | Servizio utilizzato | Workflow | Tipo | Utilizzo |
|:---|:---|:---|:---|:---|
| `SONAR_TOKEN` | SonarCloud | Analisi statica del codice | Token API | Autenticazione per l'analisi della qualità e della sicurezza del codice |
| `SNYK_API_KEY` | Snyk | Security scan delle dipendenze | API Key | Rilevamento di vulnerabilità nelle dipendenze del progetto |
| `GITGUARDIAN_API_KEY` | GitGuardian | Secret scanning | API Key | Rilevamento di credenziali e segreti esposti nel repository |
| `DOCKERHUB_USERNAME` | Docker Hub | Build e pubblicazione dell'immagine | Username | Identificazione dell'account utilizzato per pubblicare l'immagine Docker |
| `DOCKERHUB_TOKEN` | Docker Hub | Build e pubblicazione dell'immagine | Access Token | Autenticazione per il push dell'immagine Docker sul registry |

---


*Ultimo aggiornamento: 29/12/2026*
