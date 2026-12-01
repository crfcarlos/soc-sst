# SST Operacional — Saúde e Segurança no Trabalho

Aplicação full stack para gestão de **Saúde e Segurança no Trabalho (SST)**, com controle de colaboradores, validação de **ASO (Atestado de Saúde Ocupacional)**, catálogo de **EPIs (Equipamentos de Proteção Individual / NR-6)** e registro de entregas com rastreabilidade legal.

A entrega de **EPIs** não é apenas um registro cadastral — envolve conformidade legal e segurança ocupacional. Se o colaborador estiver com o ASO vencido ou inativo, a entrega deve ser bloqueada na regra de negócio e auditada.

---

## Arquitetura e Stack Tecnológica

O projeto está dividido em dois módulos independentes (`backend/` e `frontend/`):

### Backend (`backend/`)
- **Java 21** *(compatível com Java 17)* + **Maven (`war`)**
- **Jakarta EE 10** (JAX-RS / RESTEasy, CDI / Weld, JPA / Hibernate, JTA, Bean Validation, Jakarta Security)
- **MicroProfile JWT 2.1** (SmallRye JWT — assinatura e validação RS256) e **MicroProfile Config 3.1**
- **WildFly 34.0.0.Final** com provisionamento automático via `wildfly-maven-plugin` + Galleon (`jaxrs-server`, `jpa`, `mysql-driver`, `microprofile-jwt`, `management`)
- **MySQL 8** via DataSource JNDI `java:jboss/datasources/SstMySqlDS`
- **Redis** (Jedis) para cache *cache-aside* de aptidão/status do ASO com TTL (tempo de vida) curto e degradação graciosa
- **AWS SDK v2 (SNS / SQS)** para publicação assíncrona de eventos de entrega de EPI com fallback seguro para modo local
- **Arquitetura Hexagonal / Clean Architecture + SOLID** (`domain` e `application` 100% livres de dependências de framework)
- **Testes unitários:** JUnit 5 + Mockito (`51` testes isolados)

### Frontend (`frontend/`)
- **React 18** + **Vite 6** + **HTML5 / CSS3** puro responsivo
- Autenticação local e fluxo **OAuth2 / OIDC** com armazenamento de JWT em memória/`sessionStorage` e envio automático de `Authorization: Bearer <token>`
- Barra superior corporativa + **Menu lateral esquerdo (Sidebar)** com 4 módulos:
  1. **Gestão de Colaboradores** (CRUD MySQL com inativação lógica e reativação restritas a `SST_ADMIN`)
  2. **Catálogo de EPIs** (CRUD MySQL com inativação/reativação restritas a `SST_ADMIN`)
  3. **Consulta por Matrícula e Aptidão** (consulta com cache Redis e badge visual `ASO VALIDO` / `ASO VENCIDO`)
  4. **Registrar Entrega de EPI** (bloqueio automático `HTTP 422` para ASO vencido, colaborador inativo ou EPI inativo + histórico)
- **Testes unitários:** Node Test Runner (`10` testes)

---

## Estrutura do Repositório

```text
SOC/
├── .gitignore
├── README.md
├── backend/
│   ├── pom.xml
│   ├── config/wildfly/
│   │   ├── configure-mysql-datasource.cli   # Executado automaticamente no WildFly provisionado
│   │   └── setup-external-wildfly.cli       # Script CLI para WildFly externo ($WILDFLY_HOME)
│   └── src/
│       ├── main/
│       │   ├── java/br/com/soc/sst/
│       │   │   ├── domain/                  # Entidades puras (Colaborador, Epi, EntregaEpi, StatusAso), eventos e exceções
│       │   │   ├── application/             # Portas (in/out) e serviços de aplicação puros
│       │   │   └── infrastructure/          # Config CDI/JAX-RS, REST/CORS/Security, JPA MySQL, Redis, AWS SNS/SQS
│       │   ├── resources/
│       │   │   ├── db/                      # schema.sql e data.sql (MySQL 8)
│       │   │   └── META-INF/                # persistence.xml, microprofile-config.properties, chaves JWT dev
│       │   └── webapp/WEB-INF/beans.xml     # CDI 4.0 (bean-discovery-mode="annotated", sem web.xml legado)
│       └── test/                            # Testes unitários JUnit 5 + Mockito
└── frontend/
    ├── package.json
    ├── vite.config.js                       # Proxy /api -> http://localhost:8080/sst-api
    ├── .env.example
    ├── src/
    │   ├── components/                      # LoginPage, DashboardPage, Sidebar e módulos SST
    │   ├── context/AuthContext.jsx
    │   ├── services/api.js
    │   ├── styles/app.css
    │   └── utils/formatters.js
    └── tests/frontend.test.mjs
```

---

## Pré-requisitos

- **Java 17 ou 21** (OpenJDK)
- **Apache Maven 3.9+**
- **Node.js 18+** (testado com Node 22) e **npm**
- **MySQL 8**
- **Redis** *(opcional — em caso de indisponibilidade a aplicação opera normalmente consultando o MySQL)*

---

## Configuração do Banco de Dados (MySQL)

1. Crie o banco `sst_db` e o usuário `sst_user`:
   ```sql
   CREATE DATABASE IF NOT EXISTS sst_db
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;

   CREATE USER IF NOT EXISTS 'sst_user'@'localhost' IDENTIFIED BY 'sst_password';
   GRANT ALL PRIVILEGES ON sst_db.* TO 'sst_user'@'localhost';
   FLUSH PRIVILEGES;
   ```

2. Execute os scripts de estrutura e carga inicial:
   ```bash
   mysql -u sst_user -psst_password sst_db < backend/src/main/resources/db/schema.sql
   mysql -u sst_user -psst_password sst_db < backend/src/main/resources/db/data.sql
   ```

> Ao usar `mvn clean wildfly:dev` ou `mvn clean wildfly:run`, o driver JDBC MySQL e o DataSource `java:jboss/datasources/SstMySqlDS` são provisionados automaticamente pelo `wildfly-maven-plugin`.

---

## Como Executar Localmente

### 1. Backend (WildFly 34)
```bash
cd backend
mvn clean wildfly:dev
```
- API disponível em: `http://localhost:8080/sst-api/api`

### 2. Frontend (React + Vite)
Em um segundo terminal:
```bash
cd frontend
npm install
npm run dev
```
- Interface disponível em: `http://localhost:5173`

---

## Credenciais de Teste (Ambiente Local)

| Método | Usuário / Código | Senha | Perfis (`roles`) |
| --- | --- | --- | --- |
| Login Local | `admin.sst` | `sst@2026` | `SST_ADMIN`, `SST_USER` |
| Login Local | `tecnico.sst` | `tecnico@2026` | `SST_USER` |
| OAuth2 / OIDC | `code: oauth2-code-admin` | — | `SST_ADMIN`, `SST_USER` |
| OAuth2 / OIDC | `code: oauth2-code-tecnico` | — | `SST_USER` |

---

## Endpoints da API (`/sst-api/api`)

### Autenticação (`@PermitAll`)
| Método | Rota | Descrição |
| --- | --- | --- |
| `POST` | `/auth/login` | Autenticação local com usuário/senha (retorna JWT RS256) |
| `POST` | `/auth/oauth2/callback` | Troca/validação de código ou `idToken` OAuth2/OIDC |

### Colaboradores (Protegido por JWT)
| Método | Rota | Perfis | Descrição |
| --- | --- | --- | --- |
| `GET` | `/colaboradores` | `SST_USER`, `SST_ADMIN` | Lista colaboradores (`?apenasAtivos=true\|false`) |
| `GET` | `/colaboradores/{matricula}` | `SST_USER`, `SST_ADMIN` | Consulta por matrícula com cache Redis (`?exigirApto=true` lança `422` se inapto) |
| `POST` | `/colaboradores` | `SST_USER`, `SST_ADMIN` | Cadastra novo colaborador (`201`, `409` se matrícula duplicada) |
| `PUT` | `/colaboradores/{matricula}` | `SST_USER`, `SST_ADMIN` | Atualiza dados e renova validade do ASO (invalida cache Redis) |
| `DELETE` | `/colaboradores/{matricula}` | **`SST_ADMIN`** | Inativação lógica (`ativo = false`), preservando histórico SST |
| `PATCH` | `/colaboradores/{matricula}/reativar` | **`SST_ADMIN`** | Reativa colaborador inativo (`ativo = true`) |

### Catálogo e Entregas de EPI (Protegido por JWT)
| Método | Rota | Perfis | Descrição |
| --- | --- | --- | --- |
| `GET` | `/epis` | `SST_USER`, `SST_ADMIN` | Lista EPIs (`?apenasAtivos=true\|false`) |
| `GET` | `/epis/{id}` | `SST_USER`, `SST_ADMIN` | Consulta EPI por UUID |
| `POST` | `/epis` | `SST_USER`, `SST_ADMIN` | Cadastra novo EPI (`201`, `409` se código duplicado) |
| `PUT` | `/epis/{id}` | `SST_USER`, `SST_ADMIN` | Atualiza descrição e CA |
| `DELETE` | `/epis/{id}` | **`SST_ADMIN`** | Inativação lógica do EPI (`ativo = false`, conformidade NR-6) |
| `PATCH` | `/epis/{id}/reativar` | **`SST_ADMIN`** | Reativa EPI inativo (`ativo = true`) |
| `POST` | `/epis/entregas` | `SST_USER`, `SST_ADMIN` | Registra entrega após validar ASO/status (`201`, `422` se ASO vencido ou inativo) e publica evento |
| `GET` | `/epis/entregas/{matricula}` | `SST_USER`, `SST_ADMIN` | Lista histórico de entregas de EPI do colaborador |

---

## Variáveis de Ambiente (Backend / WildFly)

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `SST_DB_URL` | `jdbc:mysql://localhost:3306/sst_db?...` | URL JDBC do MySQL para `SstMySqlDS` |
| `SST_DB_USER` / `SST_DB_PASSWORD` | `sst_user` / `sst_password` | Credenciais do banco MySQL |
| `SST_REDIS_ENABLED` | `true` | Habilita/desabilita cache Redis |
| `SST_REDIS_HOST` / `SST_REDIS_PORT` | `localhost` / `6379` | Endereço do Redis |
| `SST_REDIS_TTL_SECONDS` | `120` | TTL do cache de aptidão |
| `SST_AWS_MESSAGING_MODE` | `LOCAL` | Modo de publicação de eventos: `LOCAL`, `SNS` ou `SQS` |
| `SST_AWS_REGION` | `sa-east-1` | Região AWS |
| `SST_AWS_SNS_TOPIC_ARN` / `SST_AWS_SQS_QUEUE_URL` | *(opcional)* | Destino SNS/SQS |
| `SST_AWS_ENDPOINT_OVERRIDE` | *(opcional)* | Endpoint customizado (ex.: LocalStack `http://localhost:4566`) |
| `SST_CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | Origens permitidas para CORS |

---

## Executando Testes e Build

### Backend
```bash
cd backend
mvn test             # Executa os 51 testes unitários (JUnit 5 + Mockito)
mvn clean package    # Gera backend/target/sst-api.war
```

### Frontend
```bash
cd frontend
npm test             # Executa os 10 testes unitários
npm run build        # Gera o build de produção em frontend/dist/
```

---

## Deploy em WildFly Externo (`$WILDFLY_HOME`)

1. Registre o módulo JDBC MySQL e o DataSource `SstMySqlDS`:
   ```bash
   $WILDFLY_HOME/bin/jboss-cli.sh --connect \
     -Dmysql.jar=$HOME/.m2/repository/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar \
     --file=backend/config/wildfly/setup-external-wildfly.cli
   ```
2. Gere o `.war` e faça o deploy:
   ```bash
   cd backend
   mvn clean package
   cp target/sst-api.war $WILDFLY_HOME/standalone/deployments/
   ```
