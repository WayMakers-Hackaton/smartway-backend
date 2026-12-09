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

O H2 é iniciado junto com a API. Ao reiniciar a aplicação, o banco volta aos dados de exemplo. Para trocar os nomes ou as coordenadas dos percursos da demonstração, edite `src/main/resources/data.sql`.

Testei as chamadas localmente com o Eclipse e o Thunder Client. O projeto também inclui testes automatizados. Para rodar, use `mvn test` ou **Run As → JUnit Test** no Eclipse.