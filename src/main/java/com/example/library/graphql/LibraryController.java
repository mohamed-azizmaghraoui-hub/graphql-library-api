package com.example.library.graphql;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.example.library.entities.Author;
import com.example.library.entities.Book;
import com.example.library.entities.Client;
import com.example.library.repositories.AuthorRepository;
import com.example.library.repositories.BookRepository;
import com.example.library.repositories.ClientRepository;
import com.example.library.repositories.ClientRepository.Loan;
import com.example.library.services.LibraryService;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * Points d'entrée GraphQL. Les relations utilisent @BatchMapping : elles sont chargées en une seule
 * requête SQL pour toute la liste, et non une requête par élément (problème « N+1 »).
 */
@Controller
public class LibraryController {

	private final AuthorRepository authors;
	private final BookRepository books;
	private final ClientRepository clients;
	private final LibraryService library;

	public LibraryController(AuthorRepository authors, BookRepository books, ClientRepository clients,
			LibraryService library) {
		this.authors = authors;
		this.books = books;
		this.clients = clients;
		this.library = library;
	}

	// --- Requêtes ---

	@QueryMapping
	public List<Book> books(@Argument String genre) {
		return genre == null ? books.findAll() : books.findByGenreIgnoreCase(genre);
	}

	@QueryMapping
	public List<Author> authors() {
		return authors.findAll();
	}

	@QueryMapping
	public List<Client> clients() {
		return clients.findAll();
	}

	@QueryMapping
	public Optional<Book> bookById(@Argument Long id) {
		return books.findById(id);
	}

	@QueryMapping
	public Optional<Author> authorById(@Argument Long id) {
		return authors.findById(id);
	}

	@QueryMapping
	public Optional<Client> clientById(@Argument Long id) {
		return clients.findById(id);
	}

	// --- Relations ---

	@BatchMapping(typeName = "Book", field = "author")
	public Map<Book, Author> author(List<Book> source) {
		List<Long> ids = source.stream().map(book -> book.getAuthor().getId()).distinct().toList();
		Map<Long, Author> byId = authors.findAllById(ids).stream()
				.collect(Collectors.toMap(Author::getId, Function.identity()));
		return source.stream()
				.collect(Collectors.toMap(Function.identity(), book -> byId.get(book.getAuthor().getId())));
	}

	@BatchMapping(typeName = "Author", field = "books")
	public Map<Author, List<Book>> booksOfAuthors(List<Author> source) {
		Map<Long, List<Book>> byAuthor = books.findByAuthorIn(source).stream()
				.collect(Collectors.groupingBy(book -> book.getAuthor().getId()));
		return withEmptyLists(source, Author::getId, byAuthor);
	}

	@BatchMapping(typeName = "Client", field = "borrowedBooks")
	public Map<Client, List<Book>> borrowedBooks(List<Client> source) {
		Map<Long, List<Book>> byClient = clients.findLoansOfClients(source).stream()
				.collect(Collectors.groupingBy(loan -> loan.client().getId(),
						Collectors.mapping(Loan::book, Collectors.toList())));
		return withEmptyLists(source, Client::getId, byClient);
	}

	@BatchMapping(typeName = "Book", field = "borrowedBy")
	public Map<Book, List<Client>> borrowedBy(List<Book> source) {
		Map<Long, List<Client>> byBook = clients.findLoansOfBooks(source).stream()
				.collect(Collectors.groupingBy(loan -> loan.book().getId(),
						Collectors.mapping(Loan::client, Collectors.toList())));
		return withEmptyLists(source, Book::getId, byBook);
	}

	private static <K, V> Map<K, List<V>> withEmptyLists(List<K> source, Function<K, Long> id,
			Map<Long, List<V>> values) {
		return source.stream()
				.collect(Collectors.toMap(Function.identity(), key -> values.getOrDefault(id.apply(key), List.of())));
	}

	// --- Modifications ---

	@MutationMapping
	public Author addAuthor(@Argument @NotBlank String name) {
		return library.addAuthor(name);
	}

	@MutationMapping
	public Book addBook(@Argument @NotBlank String title, @Argument @NotBlank String genre, @Argument Long authorId) {
		return library.addBook(title, genre, authorId);
	}

	@MutationMapping
	public Client addClient(@Argument @NotBlank String name, @Argument @NotBlank @Email String email) {
		return library.addClient(name, email);
	}

	@MutationMapping
	public Client borrowBook(@Argument Long clientId, @Argument Long bookId) {
		return library.borrowBook(clientId, bookId);
	}

	@MutationMapping
	public Client returnBook(@Argument Long clientId, @Argument Long bookId) {
		return library.returnBook(clientId, bookId);
	}

}
