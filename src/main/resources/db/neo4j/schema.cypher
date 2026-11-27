// Execute no Neo4j Browser ou via cypher-shell.
CREATE CONSTRAINT estudante_id_unico IF NOT EXISTS
FOR (e:Estudante) REQUIRE e.id IS UNIQUE;
