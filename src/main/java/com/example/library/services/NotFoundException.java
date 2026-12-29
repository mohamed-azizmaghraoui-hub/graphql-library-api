package com.example.library.services;

public class NotFoundException extends RuntimeException {

	public NotFoundException(String type, Long id) {
		super("%s introuvable : %d".formatted(type, id));
	}

}
