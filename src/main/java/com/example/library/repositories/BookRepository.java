package com.example.library.repositories;

import java.util.Collection;
import java.util.List;

import com.example.library.entities.Author;
import com.example.library.entities.Book;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookRepository extends JpaRepository<Book, Long> {

	List<Book> findByGenreIgnoreCase(String genre);

	List<Book> findByAuthorIn(Collection<Author> authors);

}
