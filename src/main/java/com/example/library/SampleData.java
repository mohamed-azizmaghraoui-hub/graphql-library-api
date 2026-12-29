package com.example.library;

import com.example.library.entities.Author;
import com.example.library.entities.Book;
import com.example.library.entities.Client;
import com.example.library.services.LibraryService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Quelques données pour essayer l'API dès le démarrage. */
@Configuration
@Profile("!test")
class SampleData {

	@Bean
	CommandLineRunner loadSampleData(LibraryService library) {
		return args -> {
			Author messadi = library.addAuthor("Mahmoud Messadi");
			Author hugo = library.addAuthor("Victor Hugo");
			Book barrage = library.addBook("Le Barrage", "Théâtre", messadi.getId());
			library.addBook("Les Misérables", "Roman", hugo.getId());
			library.addBook("Notre-Dame de Paris", "Roman", hugo.getId());
			Client amira = library.addClient("Amira", "amira@example.com");
			library.borrowBook(amira.getId(), barrage.getId());
		};
	}

}
