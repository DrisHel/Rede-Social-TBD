# Rede Social Acadêmica — Java Vanilla, Neo4j e Apache Cassandra

Aplicação de console desenvolvida em Java 17, sem Spring Boot ou frameworks de aplicação. O Neo4j armazena estudantes e amizades; o Cassandra armazena as publicações. A camada de serviço integra os dois bancos nas consultas que precisam combinar essas informações.

## 1. Requisitos

- Java JDK 17 ou superior (`java -version` e `javac -version`).
- Apache Maven 3.8 ou superior (`mvn -version`).
- Docker Desktop com Docker Compose (recomendado para iniciar os bancos localmente).
- Aproximadamente 3 GB de memória disponível para os containers, especialmente durante a inicialização do Cassandra.

## 2. Estrutura do projeto

```text
rede-social-academica/
├── docker-compose.yml
├── pom.xml
├── .env.example
├── README.md
├── scripts/
│   ├── inicializar-bancos.sh
│   └── inicializar-bancos.ps1
└── src/main/
    ├── java/br/edu/redeacademica/
    │   ├── Main.java
    │   ├── config/DatabaseConfig.java
    │   ├── dao/Neo4jDAO.java
    │   ├── dao/CassandraDAO.java
    │   ├── model/Estudante.java
    │   ├── model/Publicacao.java
    │   ├── service/RedeSocialService.java
    │   └── util/Formatador.java
    └── resources/db/
        ├── neo4j/schema.cypher
        └── cassandra/schema.cql
```

## 3. Iniciar os bancos com Docker

Na pasta raiz do projeto, execute:

```bash
docker compose up -d
```

Confira os containers:

```bash
docker compose ps
```

O Neo4j pode demorar alguns segundos; o Cassandra costuma demorar mais na primeira inicialização. Aguarde até que os dois estejam em execução e o Cassandra aceite conexões na porta `9042`.

### Acessar o Neo4j

Abra `http://localhost:7474` no navegador e entre com:

- Usuário: `neo4j`
- Senha de desenvolvimento: `senha_academica`

No Neo4j Browser, abra `src/main/resources/db/neo4j/schema.cypher`, copie e execute o comando para criar a restrição de unicidade do identificador do estudante. Também é possível executar:

```bash
docker exec -i rede-academica-neo4j cypher-shell -u neo4j -p senha_academica < src/main/resources/db/neo4j/schema.cypher
```

### Preparar o Cassandra

Execute o script CQL para criar o keyspace e a tabela:

**Linux/macOS/Git Bash:**

```bash
docker exec -i rede-academica-cassandra cqlsh 127.0.0.1 9042 < src/main/resources/db/cassandra/schema.cql
```

**PowerShell:**

```powershell
Get-Content -Raw .\src\main\resources\db\cassandra\schema.cql | docker exec -i rede-academica-cassandra cqlsh 127.0.0.1 9042
```

Os scripts também estão disponíveis na pasta `scripts` como referência para automatizar essa etapa.

## 4. Configuração da aplicação

Por padrão, a aplicação conecta nos serviços iniciados pelo `docker-compose.yml`:

| Configuração | Valor padrão |
|---|---|
| Neo4j URI | `bolt://localhost:7687` |
| Neo4j usuário | `neo4j` |
| Neo4j senha | `senha_academica` |
| Cassandra host | `127.0.0.1` |
| Cassandra porta | `9042` |
| Cassandra datacenter | `datacenter1` |
| Cassandra keyspace | `rede_social` |

A classe `DatabaseConfig` lê variáveis de ambiente e usa os valores acima como padrão. Para outro ambiente, configure `NEO4J_URI`, `NEO4J_USER`, `NEO4J_PASSWORD`, `CASSANDRA_HOST`, `CASSANDRA_PORT`, `CASSANDRA_DATACENTER` e `CASSANDRA_KEYSPACE` antes de executar. O arquivo `.env.example` documenta os nomes; ele não é carregado automaticamente pelo Java.

Exemplo no PowerShell:

```powershell
$env:NEO4J_URI="bolt://localhost:7687"
$env:NEO4J_USER="neo4j"
$env:NEO4J_PASSWORD="senha_academica"
$env:CASSANDRA_HOST="127.0.0.1"
$env:CASSANDRA_PORT="9042"
$env:CASSANDRA_DATACENTER="datacenter1"
$env:CASSANDRA_KEYSPACE="rede_social"
```

As credenciais do Docker são apenas para desenvolvimento local. Altere-as em ambientes reais e não versione senhas pessoais.

## 5. Compilar e executar

Na raiz do projeto:

```bash
mvn clean package
```

Executar diretamente pelo Maven:

```bash
mvn exec:java
```

Ou executar o JAR gerado:

```bash
java -jar target/rede-social-academica-1.0.0.jar
```

Executar os testes unitários, sem precisar iniciar os bancos:

```bash
mvn test
```

O Maven baixa os drivers oficiais do Neo4j e Cassandra e suas dependências na primeira compilação. O projeto não inclui os diretórios `target` ou caches na entrega.

## 6. Como testar as seis funcionalidades

Cadastre os estudantes pela opção 1. Para iniciar uma rede vazia, basta cadastrar o primeiro estudante; ele poderá estabelecer amizades depois que houver outros estudantes cadastrados.

Depois, use as opções 1 e 2 do menu para cadastrar estudantes e estabelecer amizades:

1. **Cadastrar estudante:** cadastre `100`, `Ana Souza`, `Sistemas de Informação`; depois cadastre `200`, `Bruno Lima`, `Ciência da Computação`, e `300`, `Carla Alves`, `Ciência da Computação`.
2. **Estabelecer amizade:** informe os identificadores `100` e `200`. Repita com `100` e `300`.
3. **Publicar mensagem:** publique uma mensagem com autor `200` e outra com autor `300`. Também teste um identificador inexistente: a aplicação deve recusar a publicação.
4. **Consultar amigos:** informe `100`. Bruno e Carla devem aparecer como amigos de Ana, ainda que cada relacionamento tenha sido armazenado em uma única direção.
5. **Visualizar publicações dos amigos:** informe `100`. As mensagens de Bruno e Carla devem aparecer juntas, da mais recente para a mais antiga, com nome do autor e data/hora.
6. **Relatório de atividade:** informe `200`. O relatório deve mostrar Bruno, sua quantidade de amigos, quantidade de publicações e a publicação mais recente.

A opção 2 exige que os dois identificadores informados correspondam a estudantes já cadastrados. O cadastro não cria amizades automaticamente.

## 7. Decisões de implementação e modelagem

### Neo4j

- Nós com rótulo `Estudante` e propriedades `id`, `nome` e `curso`.
- Relacionamentos `AMIGO_DE` gravados em uma única direção canônica, determinada pela ordem dos identificadores. Isso evita duplicar A→B e B→A.
- As consultas de amigos usam `-[:AMIGO_DE]-`, sem impor direção, e portanto a amizade é tratada como mútua.
- Restrição de unicidade para `Estudante.id` e comandos Cypher parametrizados.

### Cassandra

A tabela `publicacoes` usa `PRIMARY KEY ((estudante_id), data_hora, publicacao_id)`. `estudante_id` é a chave de partição e `data_hora`/`publicacao_id` são colunas de clustering. A ordem `data_hora DESC` permite ler as mensagens de um autor das mais recentes para as mais antigas sem varredura de toda a tabela nem ordenação arbitrária.

A consulta de quantidade usa `COUNT(*)` restrito à partição do estudante. É uma solução direta e adequada ao escopo didático e a volumes pequenos; em sistemas de produção com grande volume, contadores/modelagem específica seriam necessários para evitar o custo de contar muitas linhas.

### Integração

Na opção 5, a aplicação busca a lista de amigos no Neo4j e consulta a partição de publicações de cada amigo no Cassandra. Só então combina e ordena os resultados em memória para exibição. As publicações continuam persistidas e recuperadas do Cassandra; não existe cópia local substituindo o banco.

Na opção 6, nome e quantidade de amigos vêm do Neo4j, enquanto quantidade e publicação mais recente vêm do Cassandra.

## 8. Encerrar os bancos

```bash
docker compose down
```

Para apagar também os dados persistidos nos volumes (operação irreversível):

```bash
docker compose down -v
```

## 9. Observações

- Os identificadores são tratados como texto, permitindo matrículas com letras ou zeros à esquerda.
- A data/hora é persistida como `timestamp` no Cassandra e exibida no fuso horário local da máquina que executa a aplicação.
- Sessões Neo4j e a sessão Cassandra são fechadas ao encerrar a aplicação.
- Em caso de erro de conexão, verifique primeiro os containers, portas, credenciais e a criação do keyspace/tabela.
