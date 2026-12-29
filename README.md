# API GraphQL de bibliothèque

API GraphQL de gestion de bibliothèque (auteurs, livres, clients, emprunts) avec Spring Boot 3, Spring for GraphQL, Spring Data JPA et H2.

## Points techniques

- Relations chargées par lots avec `@BatchMapping`, pour éviter le problème « N+1 » (vérifié par un test qui compte les requêtes SQL)
- Entrées validées avec Bean Validation
- Erreurs GraphQL typées : `NOT_FOUND`, `BAD_REQUEST`
- Règles de gestion séparées de la couche GraphQL
- Tests d'intégration avec `GraphQlTester`

## Lancer le projet

Java 17 ou plus récent. Maven n'a pas besoin d'être installé.

```bash
./mvnw spring-boot:run       # Windows : mvnw.cmd spring-boot:run
```

- Interface de test : http://localhost:8080/graphiql
- Point d'accès : `POST http://localhost:8080/graphql`

La base est en mémoire et contient quelques exemples à chaque démarrage.

## Exemples

```graphql
query {
  books(genre: "Roman") {
    title
    author { name }
    borrowedBy { name }
  }
}

mutation {
  borrowBook(clientId: 1, bookId: 2) {
    name
    borrowedBooks { title }
  }
}
```

Le schéma complet est dans [`schema.graphqls`](src/main/resources/graphql/schema.graphqls).

## Tests

```bash
./mvnw test
```
