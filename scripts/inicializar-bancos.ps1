$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Write-Host "Criando restrição no Neo4j..."
Get-Content -Raw (Join-Path $root "src/main/resources/db/neo4j/schema.cypher") | docker exec -i rede-academica-neo4j cypher-shell -u neo4j -p senha_academica
Write-Host "Criando keyspace e tabela no Cassandra..."
Get-Content -Raw (Join-Path $root "src/main/resources/db/cassandra/schema.cql") | docker exec -i rede-academica-cassandra cqlsh 127.0.0.1 9042
Write-Host "Estruturas criadas."
