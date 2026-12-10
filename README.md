# SmartWay — Back-end

O **SmartWay** é um projeto integrador que busca ajudar pessoas com mobilidade reduzida a comparar percursos antes de sair de casa, considerando condições que precisam evitar, como degraus, bloqueios, ausência de rampa e piso irregular.

Nesta versão, a API disponibiliza destinos e percursos previamente cadastrados, apresenta o status de acessibilidade de cada trecho e permite registrar novas observações sem apagar o histórico anterior.

## 1. Tecnologias utilizadas

- **Java 21**
- **Spring Boot 4.0.10** com Jackson 3
- **Spring Web:** criação dos endpoints REST.
- **Spring JDBC:** acesso ao banco de dados.
- **PostgreSQL:** banco de dados utilizado na execução normal da aplicação.
- **H2:** banco em memória utilizado nos testes automatizados.
- **Spring Boot Actuator:** endpoint de saúde e prontidão da aplicação.
- **Springdoc OpenAPI / Swagger:** documentação interativa da API.
- **JUnit Jupiter, Spring Boot Test e MockMvc:** testes automatizados.

## 2. Estrutura do projeto

```text
smartway-backend/
├── src/
│   ├── main/
│   │   ├── java/br/com/smartway/
│   │   │   ├── Acessibilidade.java
│   │   │   ├── SmartWayApplication.java
│   │   │   ├── SmartWayController.java
│   │   │   └── SmartWayRepository.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── schema.sql
│   │       └── data.sql
│   └── test/
│       ├── java/br/com/smartway/
│       │   ├── AcessibilidadeTest.java
│       │   └── SmartWayApiTest.java
│       └── resources/
│           └── application.properties
├── pom.xml
├── .gitignore
└── README.md
```

## 3. Pré-requisitos

Para executar a aplicação normalmente, é necessário:

- JDK 21 ou versão compatível mais recente;
- PostgreSQL instalado e em execução, ou acesso a um servidor PostgreSQL disponibilizado pela equipe;
- um banco de dados chamado `smartway`;
- Maven instalado ou suporte ao Maven pela IDE utilizada.

O PostgreSQL é utilizado pela aplicação em execução normal. O H2 é utilizado separadamente nos testes automatizados.

## 4. Configuração do PostgreSQL

Antes de iniciar a aplicação, crie o banco de dados no PostgreSQL:

```sql
CREATE DATABASE smartway;
```

A conexão é configurada em `src/main/resources/application.properties`:

```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/smartway}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD:postgres}
spring.datasource.driver-class-name=org.postgresql.Driver
```

As variáveis de ambiente disponíveis são:

| Variável | Valor padrão |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/smartway` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |

Os valores padrão são destinados ao desenvolvimento local. Utilize as credenciais fornecidas pela equipe ou pelo responsável pela infraestrutura. Não publique senhas reais no GitHub.

### Inicialização das tabelas e dos dados

A aplicação executa os scripts SQL durante a inicialização:

- `schema.sql`: cria as tabelas `trecho`, `rota`, `rota_trecho` e `observacao`, além do índice utilizado na consulta do histórico;
- `data.sql`: insere os dados iniciais utilizados na demonstração.

Os comandos de criação utilizam `IF NOT EXISTS`, e os registros de demonstração verificam se já existem antes de inserir. Isso evita recriar as tabelas ou duplicar os registros iniciais em reinicializações normais.

Como o banco principal é PostgreSQL, os registros cadastrados durante a utilização da API permanecem armazenados depois que a aplicação é encerrada. Os scripts de inicialização não substituem uma ferramenta de migração de banco para alterações futuras na estrutura das tabelas.

## 5. Como executar a aplicação

### Pelo IntelliJ IDEA

1. Abra o projeto pela pasta que contém o `pom.xml`.
2. Aguarde o IntelliJ sincronizar as dependências Maven.
3. Confirme que o PostgreSQL está disponível e que as credenciais estão configuradas.
4. Abra `src/main/java/br/com/smartway/SmartWayApplication.java`.
5. Execute a classe pelo botão **Run**.

### Pelo Eclipse

1. Acesse **File → Import → Maven → Existing Maven Projects**.
2. Selecione a pasta do projeto e finalize a importação.
3. Aguarde a atualização das dependências.
4. Abra `SmartWayApplication.java`.
5. Selecione **Run As → Java Application**.

### Pelo terminal

Com o Maven instalado e configurado:

```bash
mvn spring-boot:run
```

Se a inicialização for concluída, a API ficará disponível em `http://localhost:8080`.

**Atenção:** se o PostgreSQL não estiver disponível no endereço configurado, a aplicação poderá falhar durante a inicialização, pois os scripts `schema.sql` e `data.sql` são executados nesse momento.

## 6. Documentação Swagger

O projeto utiliza Springdoc OpenAPI para disponibilizar a documentação interativa da API.

Com a aplicação em execução, acesse:

- **Swagger UI:** <http://localhost:8080/swagger-ui/index.html>
- **OpenAPI em JSON:** <http://localhost:8080/v3/api-docs>

Pelo Swagger, é possível consultar os endpoints, preencher parâmetros, enviar corpos JSON e verificar as respostas HTTP.

## 7. Endpoints da API

A URL base é:

```text
http://localhost:8080/api
```

| Método | Endpoint | Descrição |
|---|---|---|
| GET | `/api/destinos` | Lista os destinos disponíveis. |
| GET | `/api/rotas?origem=Terminal&destino=Pra%C3%A7a%20Central&evitar=DEGRAU,SEM_RAMPA` | Consulta os percursos cadastrados entre uma origem e um destino, com os trechos ordenados e o resumo da rota. |
| GET | `/api/trechos?evitar=DEGRAU,SEM_RAMPA` | Lista os trechos com coordenadas, status, motivos e observação mais recente. |
| GET | `/api/trechos/{id}/observacoes` | Consulta o histórico de observações do trecho, da mais recente para a mais antiga. |
| POST | `/api/trechos/{id}/observacoes` | Registra uma nova observação no trecho. |

Os parâmetros `origem` e `destino` de `/api/rotas` são obrigatórios. O parâmetro `evitar` é opcional.

### 7.1. Preferências de acessibilidade

O parâmetro `evitar` aceita os seguintes valores:

| Valor | Significado |
|---|---|
| `DEGRAU` | Evitar trechos com degraus. |
| `BLOQUEIO` | Evitar trechos bloqueados. |
| `SEM_RAMPA` | Evitar trechos sem rampa. |
| `PISO_IRREGULAR` | Evitar trechos com piso irregular ou sem calçada. |

Para combinar preferências, separe os valores por vírgula. O filtro pode ficar vazio quando a pessoa ainda não tiver escolhido o que deseja evitar.

Exemplo:

```text
GET /api/trechos?evitar=DEGRAU,BLOQUEIO,SEM_RAMPA
```

### 7.2. Status dos trechos

Cada trecho apresenta coordenadas no formato `[longitude, latitude]`, além de `status`, `motivos` e `ultimaObservacao`.

Os status possíveis são:

| Status | Significado |
|---|---|
| `ACESSIVEL` | A observação atual não apresenta condições que violem as preferências informadas. |
| `BARREIRA` | A observação apresenta pelo menos uma condição que a pessoa deseja evitar. O campo `motivos` informa quais. |
| `DESATUALIZADO` | A observação mais recente tem mais de 60 dias. |
| `SEM_INFORMACAO` | O trecho ainda não possui observações. |

A ordem de avaliação é: sem observação, desatualizado, barreira e, por último, acessível. Uma observação com exatamente 60 dias ainda é considerada válida; com 61 dias, fica desatualizada.

Cada rota também apresenta um `resumo`, com `totalMetros` e `porStatus`, que informa a quantidade de trechos em cada categoria.

### 7.3. Registrar uma observação

Exemplo de requisição:

```http
POST /api/trechos/2/observacoes
Content-Type: application/json
```

Corpo JSON:

```json
{
  "piso": "REGULAR",
  "temDegrau": false,
  "temRampa": true,
  "bloqueado": false,
  "descricao": "Rampa livre e piso em boas condições"
}
```

Quando o cadastro é realizado com sucesso, a API retorna `201 Created`. A data da observação é gerada pelo servidor; ela não deve ser enviada pelo aplicativo.

Campos aceitos:

| Campo | Obrigatório | Valores |
|---|---|---|
| `piso` | Sim | `REGULAR`, `IRREGULAR` ou `SEM_CALCADA` |
| `temDegrau` | Sim | `true` ou `false` |
| `temRampa` | Sim | `true` ou `false` |
| `bloqueado` | Sim | `true` ou `false` |
| `descricao` | Não | Texto de até 280 caracteres |

As observações anteriores são preservadas no histórico. A nova observação passa a ser a primeira quando consultado o histórico do trecho.

## 8. Tratamento de erros

A API utiliza os seguintes códigos HTTP:

| Código | Significado |
|---|---|
| `200 OK` | Consulta realizada com sucesso. |
| `201 Created` | Observação cadastrada. |
| `400 Bad Request` | Corpo JSON, campo ou parâmetro inválido. |
| `404 Not Found` | Trecho não encontrado. |

As respostas de validação incluem informações sobre o erro e, quando aplicável, o campo que apresentou problema.

## 9. Health check e readiness

O projeto utiliza **Spring Boot Actuator** para disponibilizar verificações de saúde da aplicação.

Com a aplicação em execução, o endpoint de readiness é:

```http
GET http://localhost:8080/actuator/health/readiness
```

O grupo de readiness considera o estado de prontidão do Spring Boot e o indicador de saúde do banco de dados (`db`). O comportamento esperado é:

| Situação | Resposta esperada |
|---|---|
| Aplicação pronta e banco disponível | `200 OK`, com status `UP` |
| Banco indisponível depois que a aplicação iniciou | `503 Service Unavailable`, com status `DOWN` |

A resposta não expõe detalhes internos da conexão. Esse endpoint pode ser utilizado por ferramentas de infraestrutura, como Docker Compose ou Amazon ECS, para verificar se a aplicação está pronta para receber requisições.

**Importante:** se o PostgreSQL estiver indisponível desde o início, a aplicação poderá falhar antes de disponibilizar o endpoint, pois a inicialização dos scripts SQL depende do banco. O readiness não substitui a disponibilidade do banco durante a inicialização.

## 10. Testes automatizados

Os testes automatizados utilizam JUnit Jupiter, Spring Boot Test e MockMvc. Eles são executados com H2 em memória, sem exigir uma conexão com PostgreSQL.

O arquivo `src/test/resources/application.properties` configura o H2 e as propriedades do Actuator para o ambiente de testes. Os scripts `schema.sql` e `data.sql` são utilizados para preparar os dados de teste.

### Testes existentes

**`AcessibilidadeTest.java`** verifica as regras de classificação dos trechos, incluindo a ausência de observação e a validade da observação.

**`SmartWayApiTest.java`** verifica:

- consulta de destinos e rotas;
- classificação dos trechos conforme as preferências;
- cadastro de observações e preservação do histórico;
- rejeição de dados e parâmetros inválidos;
- resposta do endpoint `/actuator/health/readiness` quando o banco de teste está disponível.

Para executar os testes pelo Maven:

```bash
mvn test
```

No IntelliJ IDEA, também é possível executar **Maven → Lifecycle → test**. No Eclipse, os testes podem ser executados por **Run As → JUnit Test**.

Na execução de testes realizada durante o desenvolvimento desta versão, foram aprovados 5 testes, sem falhas ou erros. Essa execução utilizou H2; a validação da integração real com PostgreSQL deve ser feita em um ambiente com o servidor PostgreSQL disponível.

## 11. Integração com o front-end

A URL base da API é `http://localhost:8080/api`.

A origem autorizada para chamadas de navegador é configurada pela propriedade:

```properties
smartway.frontend-origin=http://localhost:4200
```

Se o front-end utilizar Flutter Web em outro endereço ou porta, ajuste essa propriedade no `application.properties`. Aplicativos Flutter nativos para Android e iOS não estão sujeitos à política CORS do navegador.

Para um emulador ou dispositivo físico, utilize o endereço de rede adequado para alcançar o computador que executa o backend; o `localhost` do dispositivo não aponta automaticamente para o computador host.

## 12. Observações desta versão

- O PostgreSQL é o banco principal da aplicação.
- O H2 é utilizado nos testes automatizados.
- `schema.sql` e `data.sql` são executados durante a inicialização do backend.
- O cadastro de observações utiliza a chave `id` gerada pelo banco e é executado em transação.
- O histórico de observações é preservado.
- As rotas e os trechos são previamente cadastrados; esta versão não calcula rotas automaticamente.
- Esta versão não possui autenticação de usuários.

---

**SmartWay — Back-end**  
Projeto integrador desenvolvido com Java e Spring Boot.
