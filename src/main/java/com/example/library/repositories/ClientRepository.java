package com.example.library.repositories;

import java.util.Collection;
import java.util.List;

import com.example.library.entities.Book;
import com.example.library.entities.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ClientRepository extends JpaRepository<Client, Long> {

	/** Un emprunt : un client et un des livres qu'il a empruntés. */
	record Loan(Client client, Book book) {
	}

	boolean existsByEmailIgnoreCase(String email);

	@Query("select new com.example.library.repositories.ClientRepository$Loan(c, b) "
			+ "from Client c join c.borrowedBooks b where c in :clients order by b.id")
	List<Loan> findLoansOfClients(Collection<Client> clients);

	@Query("select new com.example.library.repositories.ClientRepository$Loan(c, b) "
			+ "from Client c join c.borrowedBooks b where b in :books order by c.id")
	List<Loan> findLoansOfBooks(Collection<Book> books);

}
