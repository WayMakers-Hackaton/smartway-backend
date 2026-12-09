# SmartWay · Back-end

API em Java 21 e Spring Boot para consultar percursos cadastrados e registrar as condições de cada trecho. Os dados de demonstração ficam no banco H2 em memória. Ao reiniciar a aplicação, o banco volta ao conjunto inicial.

## Abrir no Eclipse

1. Extraia o ZIP.
2. No Eclipse, abra **File → Import → Maven → Existing Maven Projects**.
3. Selecione a pasta `smartway-backend`, que contém o `pom.xml`, e clique em **Finish**.
4. Aguarde o download das dependências. Execute `SmartWayApplication.java` com **Run As → Java Application**.
5. Abra http://localhost:8080/api/destinos. O resultado esperado é `["Praça Central"]`.

Com Maven instalado, você também pode executar `mvn spring-boot:run` na pasta do projeto. Para rodar os testes, use `mvn test` ou **Run As → JUnit Test** no Eclipse.

## API para o front-end

| Método e caminho | Resultado |
|---|---|
| `GET /api/destinos` | Lista de nomes de destinos |
| `GET /api/rotas?origem=Terminal&destino=Praça Central&evitar=DEGRAU,SEM_RAMPA` | Rotas cadastradas entre origem e destino, com os trechos na ordem do percurso |
| `GET /api/trechos?evitar=DEGRAU` | Trechos avaliados para colorir o mapa |
| `GET /api/trechos/2/observacoes` | Histórico do trecho 2, com a observação mais recente primeiro |
| `POST /api/trechos/2/observacoes` | Registra uma observação e retorna HTTP 201 |

No Thunder Client, use a URL `http://localhost:8080/api/trechos/2/observacoes`, o método **POST** e o corpo **JSON** abaixo.

```json
{
  "piso": "REGULAR",
  "temDegrau": false,
  "temRampa": true,
  "bloqueado": false,
  "descricao": "Rampa livre e piso em boas condições"
}
```

O piso aceita `REGULAR`, `IRREGULAR` ou `SEM_CALCADA`. Os três campos booleanos são obrigatórios. A descrição é opcional e aceita até 280 caracteres após remover os espaços das pontas. A data é definida pelo servidor e enviada no fuso de Brasília. Entradas inválidas retornam HTTP 400 com `erro` e `campo`. Um ID de trecho inexistente retorna HTTP 404. Um par de origem e destino sem rota retorna `[]`.

### Formato das respostas

- **Trecho** — `id`, `nome`, `coordenadas`, `comprimentoM`, `status`, `motivos`, `ultimaObservacao`. As coordenadas são uma lista de pares `[longitude, latitude]`. A última observação pode ser `null`.
- **Rota** — `id`, `nome`, `origem`, `destino`, `trechos`, `resumo`. O resumo tem `totalMetros` e `porStatus`, com as quatro chaves de status e suas contagens.
- **Observação** — `id`, `trechoId`, `observadoEm` em ISO 8601, `piso`, `temDegrau`, `temRampa`, `bloqueado`, `descricao`.

O filtro `evitar` aceita `DEGRAU`, `BLOQUEIO`, `SEM_RAMPA` e `PISO_IRREGULAR` separados por vírgula. Vazio significa que nenhum obstáculo foi selecionado. O status é `SEM_INFORMACAO` sem registros, `DESATUALIZADO` a partir do 61º dia, `BARREIRA` se a observação atual viola o filtro ou `ACESSIVEL` nos demais casos. `motivos` lista somente os obstáculos selecionados que causaram a barreira.

Para a demonstração, consulte as rotas com `evitar=DEGRAU,SEM_RAMPA`. A escadaria aparece como barreira. Envie o POST de exemplo para o trecho 2 e consulte novamente. A escadaria passa a acessível para esse filtro, e o registro anterior continua no histórico.

### Ajustes com o front-end

Os nomes e as coordenadas iniciais são ilustrativos. A equipe pode substituí-los em `src/main/resources/data.sql` depois de escolher a área da demonstração. A API aceita chamadas do Angular em `http://localhost:4200` por padrão. Para outra origem, configure `smartway.frontend-origin` no `application.properties` ou defina a variável `SMARTWAY_FRONTEND_ORIGIN`. O prazo de validade dos registros é configurável em `smartway.status.dias-desatualizado`.

Os endpoints e as regras seguem o documento SmartWay - Documentação. Os formatos completos de resposta acima são a proposta de integração para confirmar com o Gui.
