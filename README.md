# SmartWay · Back-end

O SmartWay é o nosso projeto para o hackathon. A ideia é ajudar pessoas com mobilidade reduzida a comparar caminhos antes de sair de casa, levando em conta o que precisam evitar, como degraus, bloqueios, falta de rampa ou piso irregular.

Nesta primeira versão, deixei dois percursos de exemplo para a gente testar o mapa. A API também permite registrar como estava um trecho e consultar as observações anteriores.

## Como rodar no Eclipse

1. Tenha o Java 21 configurado no Eclipse.
2. Vá em **File → Import → Maven → Existing Maven Projects**.
3. Selecione a pasta do projeto, onde está o `pom.xml`, e clique em **Finish**.
4. Em `src/main/java`, abra `br.com.smartway → SmartWayApplication.java` e selecione **Run As → Java Application**.
5. Quando aparecer `Started SmartWayApplication` no Console, abra <http://localhost:8080/api/destinos>. Se aparecer `["Praça Central"]`, a API subiu e carregou os dados de exemplo.

Se você usa o terminal com Maven instalado, também pode rodar com `mvn spring-boot:run`.

## Como rodar com Docker

O Dockerfile compila e executa os testes com Maven e Java 21. A imagem final usa somente
o JRE 21, executa como usuário sem root e inclui `curl` e o bundle de certificados
do RDS em `/app/rds-ca.pem`. As imagens base estão fixadas por digest; atualize os
digests periodicamente para receber atualizações. O bundle vem do
[endereço oficial da AWS](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/UsingWithRDS.SSL.html)
durante o build; reconstrua com `--no-cache` quando precisar atualizá-lo.

```bash
docker build --platform linux/amd64 -t smartway-backend:local .
```

O cache Maven é mantido pelo BuildKit entre builds. O `.dockerignore` limita o contexto
ao `pom.xml` e ao código em `src`, deixando fora `.git`, `.env` e artefatos locais.
Java e Maven não precisam estar instalados na máquina.

Para usar o PostgreSQL e as configurações do repositório de infraestrutura, entre
na pasta `smartway-infra-config`, copie `.env.example` para `.env`, preencha
`DB_PASSWORD` e execute:

```bash
docker compose --profile backend up --build -d --wait
```

O Compose fornece `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e
`SPRING_DATASOURCE_PASSWORD`. Para executar a imagem em outra rede Docker, forneça
essas mesmas variáveis apontando para um PostgreSQL acessível; `localhost` dentro
do container aponta para o próprio container. Credenciais são fornecidas apenas
na execução.

A aplicação escuta na porta 8080. A imagem aceita filesystem somente leitura desde
que `/tmp` seja gravável, como já configurado no Compose. O heap Java usa até 70%
do limite de memória do container; `JAVA_TOOL_OPTIONS` pode ser sobrescrito na
execução para ajustar a JVM.

O health check consulta `GET /actuator/health/readiness`. **Enquanto o backend não
fornecer esse endpoint, o container não ficará saudável e o `--wait` do Compose
falhará**, mesmo que a API já responda. A correção do POST de observações com
PostgreSQL também é uma pendência da aplicação e não é resolvida pelo Dockerfile.

Para cloud, ainda é necessário separar o seed de demonstração da inicialização,
entregar o comando real de migração e atender ao contrato de integração da
infraestrutura. A presença do bundle RDS não substitui configurar a URL JDBC
com `sslmode=verify-full` e `sslrootcert=/app/rds-ca.pem`. O Dockerfile não publica
imagem nem habilita o serviço na AWS.

## Como o front pode chamar a API

Com o back-end rodando, a URL base é `http://localhost:8080/api`. A API já aceita chamadas do front rodando em `http://localhost:4200`. Se o front usar outro endereço ou porta, ajuste `smartway.frontend-origin` no `application.properties` ou defina `SMARTWAY_FRONTEND_ORIGIN`.

| Método | Caminho | O que retorna ou faz |
| --- | --- | --- |
| GET | `/api/destinos` | Lista os nomes dos destinos disponíveis. |
| GET | `/api/rotas?origem=Terminal&destino=Pra%C3%A7a%20Central&evitar=DEGRAU,SEM_RAMPA` | Lista os percursos cadastrados entre a origem e o destino, com os trechos na ordem e um resumo da rota. |
| GET | `/api/trechos?evitar=DEGRAU,SEM_RAMPA` | Lista os trechos com as coordenadas, o status e a observação mais recente de cada um. |
| GET | `/api/trechos/2/observacoes` | Mostra o histórico do trecho 2, começando pelo registro mais recente. |
| POST | `/api/trechos/2/observacoes` | Grava uma nova observação no trecho 2. |

O filtro `evitar` aceita `DEGRAU`, `BLOQUEIO`, `SEM_RAMPA` e `PISO_IRREGULAR`. Para combinar opções, separe os valores com vírgulas. Pode deixar o filtro vazio quando a pessoa ainda não tiver escolhido o que quer evitar.

Para desenhar o mapa, cada trecho traz `coordenadas` no formato `[longitude, latitude]`, além de `status`, `motivos` e `ultimaObservacao`. Os status possíveis são:

- `ACESSIVEL` quando a observação atual atende ao filtro escolhido.
- `BARREIRA` quando a observação atual tem algum obstáculo que a pessoa quer evitar. O campo `motivos` indica quais.
- `DESATUALIZADO` quando a observação mais recente tem mais de 60 dias.
- `SEM_INFORMACAO` quando ainda não existe observação para o trecho.

Cada rota também traz `resumo`, com `totalMetros` e `porStatus`, que indica quantos trechos ficaram em cada status.

## Testando o registro pelo Thunder Client

Primeiro, faça um GET em:

```text
http://localhost:8080/api/trechos?evitar=DEGRAU,SEM_RAMPA
```

Com os dados iniciais, o trecho de ID `2`, chamado **Escadaria da Rua Sete**, aparece como `BARREIRA`. Agora faça um POST em:

```text
http://localhost:8080/api/trechos/2/observacoes
```

Em **Body → JSON**, envie:

```json
{
  "piso": "REGULAR",
  "temDegrau": false,
  "temRampa": true,
  "bloqueado": false,
  "descricao": "Rampa livre e piso em boas condições"
}
```

Se der certo, a API responde com `201 Created`. Repita o GET dos trechos e confira se o trecho 2 agora aparece como `ACESSIVEL` para esse filtro. Para ver os dois registros, consulte `GET /api/trechos/2/observacoes`.

### Campos do formulário

- `piso` é obrigatório e aceita `REGULAR`, `IRREGULAR` ou `SEM_CALCADA`.
- `temDegrau`, `temRampa` e `bloqueado` são obrigatórios e recebem `true` ou `false`.
- `descricao` é opcional e aceita até 280 caracteres.
- A data do registro é preenchida pela API.

Para testar a validação, troque `"temRampa": true` por `"temRampa": null` e envie novamente. A API deve responder `400 Bad Request` com `"campo": "temRampa"`. Se o trecho não existir, a resposta é `404 Not Found`.

## Dados da demonstração e testes

A API usa PostgreSQL; o H2 é utilizado somente nos testes automatizados. Na configuração
atual, `schema.sql` e `data.sql` são executados na inicialização, usando verificações
de existência para os dados de exemplo. Reiniciar a API não apaga o banco PostgreSQL.
Para trocar os nomes ou as coordenadas dos percursos da demonstração, edite
`src/main/resources/data.sql`.

Testei as chamadas localmente com o Eclipse e o Thunder Client. O projeto também inclui testes automatizados. Para rodar, use `mvn test` ou **Run As → JUnit Test** no Eclipse.
