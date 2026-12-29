package com.example.library;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.library.entities.Author;
import com.example.library.entities.Book;
import com.example.library.entities.Client;
import com.example.library.services.LibraryService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.jdbc.JdbcTestUtils;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureGraphQlTester
@ActiveProfiles("test")
class LibraryGraphQlTests {

	@Autowired
	GraphQlTester graphQl;

	@Autowired
	LibraryService library;

	@Autowired
	EntityManagerFactory entityManagerFactory;

	@Autowired
	JdbcTemplate jdbc;

	Author hugo;
	Book miserables;
	Client amira;

	@BeforeEach
	void resetData() {
		JdbcTestUtils.deleteFromTables(jdbc, "client_books", "client", "book", "author");
		hugo = library.addAuthor("Victor Hugo");
		Author messadi = library.addAuthor("Mahmoud Messadi");
		miserables = library.addBook("Les Misérables", "Roman", hugo.getId());
		library.addBook("Notre-Dame de Paris", "Roman", hugo.getId());
		library.addBook("Le Barrage", "Théâtre", messadi.getId());
		amira = library.addClient("Amira", "amira@example.com");
	}

	@Test
	void listsBooksWithTheirAuthorAndFiltersByGenre() {
		graphQl.document("{ books { title author { name } borrowedBy { name } } }").execute()
				.path("books[*].author.name").entityList(String.class)
				.containsExactly("Victor Hugo", "Victor Hugo", "Mahmoud Messadi");
		graphQl.document("{ books(genre: \"roman\") { title } }").execute()
				.path("books[*].title").entityList(String.class)
				.containsExactly("Les Misérables", "Notre-Dame de Paris");
	}

	@Test
	void loadsRelationsWithoutOneQueryPerItem() {
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.clear();
		graphQl.document("{ books { title author { name books { title } } borrowedBy { name } } }").executeAndVerify();
		// livres, auteurs, emprunteurs, livres des auteurs
		assertThat(statistics.getPrepareStatementCount()).isEqualTo(4);
	}

	@Test
	void findsByIdOrReturnsNull() {
		graphQl.document("query($id: ID!) { bookById(id: $id) { title } authorById(id: 9999) { name } }")
				.variable("id", miserables.getId()).execute()
				.path("bookById.title").entity(String.class).isEqualTo("Les Misérables")
				.path("authorById").valueIsNull();
	}

	@Test
	void borrowsThenReturnsABook() {
		loan("borrowBook", miserables.getId())
				.path("borrowBook.borrowedBooks[*].title").entityList(String.class).containsExactly("Les Misérables");
		graphQl.document("{ clients { borrowedBooks { title } } }").execute()
				.path("clients[0].borrowedBooks").entityList(Object.class).hasSize(1);
		loan("returnBook", miserables.getId())
				.path("returnBook.borrowedBooks").entityList(Object.class).hasSize(0);
	}

	@Test
	void refusesInvalidLoans() {
		loan("borrowBook", miserables.getId()).errors().verify();
		expectError(loan("borrowBook", miserables.getId()), ErrorType.BAD_REQUEST, "déjà emprunté");
		expectError(loan("borrowBook", 9999L), ErrorType.NOT_FOUND, "Livre introuvable");
		library.returnBook(amira.getId(), miserables.getId());
		expectError(loan("returnBook", miserables.getId()), ErrorType.BAD_REQUEST, "n'a pas emprunté");
	}

	@Test
	void addsAnAuthorAndABook() {
		graphQl.document("mutation { addAuthor(name: \" Camus \") { name books { title } } }").execute()
				.path("addAuthor.name").entity(String.class).isEqualTo("Camus");
		graphQl.document("mutation($id: ID!) { addBook(title: \"Hernani\", genre: \"Théâtre\", authorId: $id) { author { name } } }")
				.variable("id", hugo.getId()).execute()
				.path("addBook.author.name").entity(String.class).isEqualTo("Victor Hugo");
	}

	@Test
	void refusesInvalidInput() {
		expectError(graphQl.document("mutation { addAuthor(name: \" \") { id } }").execute(),
				ErrorType.BAD_REQUEST, "name");
		expectError(graphQl.document("mutation { addClient(name: \"Ali\", email: \"faux\") { id } }").execute(),
				ErrorType.BAD_REQUEST, "email");
		expectError(graphQl.document("mutation { addClient(name: \"Ali\", email: \"AMIRA@example.com\") { id } }").execute(),
				ErrorType.BAD_REQUEST, "déjà cet e-mail");
	}

	private GraphQlTester.Response loan(String mutation, Long bookId) {
		return graphQl.document("mutation($client: ID!, $book: ID!) { %s(clientId: $client, bookId: $book) { borrowedBooks { title } } }"
				.formatted(mutation))
				.variable("client", amira.getId()).variable("book", bookId).execute();
	}

	private static void expectError(GraphQlTester.Response response, ErrorType type, String message) {
		response.errors().satisfy(errors -> {
			assertThat(errors).hasSize(1);
			assertThat(errors.get(0).getErrorType()).isEqualTo(type);
			assertThat(errors.get(0).getMessage()).contains(message);
		});
	}

}
