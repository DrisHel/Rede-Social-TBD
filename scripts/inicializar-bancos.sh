#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
echo "Criando restrição no Neo4j..."
docker exec -i rede-academica-neo4j cypher-shell -u neo4j -p senha_academica < "$ROOT/src/main/resources/db/neo4j/schema.cypher"
echo "Criando keyspace e tabela no Cassandra..."
docker exec -i rede-academica-cassandra cqlsh 127.0.0.1 9042 < "$ROOT/src/main/resources/db/cassandra/schema.cql"
echo "Estruturas criadas."
