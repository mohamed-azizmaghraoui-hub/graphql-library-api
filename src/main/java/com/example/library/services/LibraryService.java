package com.example.library.services;

import com.example.library.entities.Author;
import com.example.library.entities.Book;
import com.example.library.entities.Client;
import com.example.library.repositories.AuthorRepository;
import com.example.library.repositories.BookRepository;
import com.example.library.repositories.ClientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Règles de gestion des modifications. Une règle non respectée lève IllegalArgumentException. */
@Service
@Transactional
public class LibraryService {

	private final AuthorRepository authors;
	private final BookRepository books;
	private final ClientRepository clients;

	public LibraryService(AuthorRepository authors, BookRepository books, ClientRepository clients) {
		this.authors = authors;
		this.books = books;
		this.clients = clients;
	}

	public Author addAuthor(String name) {
		return authors.save(new Author(name.strip()));
	}

	public Book addBook(String title, String genre, Long authorId) {
		Author author = authors.findById(authorId).orElseThrow(() -> new NotFoundException("Auteur", authorId));
		return books.save(new Book(title.strip(), genre.strip(), author));
	}

	public Client addClient(String name, String email) {
		if (clients.existsByEmailIgnoreCase(email)) {
			throw new IllegalArgumentException("Un client utilise déjà cet e-mail");
		}
		return clients.save(new Client(name.strip(), email));
	}

	public Client borrowBook(Long clientId, Long bookId) {
		Client client = client(clientId);
		if (!client.getBorrowedBooks().add(book(bookId))) {
			throw new IllegalArgumentException("Ce client a déjà emprunté ce livre");
		}
		return client;
	}

	public Client returnBook(Long clientId, Long bookId) {
		Client client = client(clientId);
		if (!client.getBorrowedBooks().remove(book(bookId))) {
			throw new IllegalArgumentException("Ce client n'a pas emprunté ce livre");
		}
		return client;
	}

	private Client client(Long id) {
		return clients.findById(id).orElseThrow(() -> new NotFoundException("Client", id));
	}

	private Book book(Long id) {
		return books.findById(id).orElseThrow(() -> new NotFoundException("Livre", id));
	}

}
