package com.example.library.graphql;

import java.util.stream.Collectors;

import com.example.library.services.NotFoundException;
import graphql.GraphQLError;
import jakarta.validation.ConstraintViolationException;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.web.bind.annotation.ControllerAdvice;

/** Transforme les erreurs attendues en messages clairs. Les autres restent des erreurs internes sans détail. */
@ControllerAdvice
public class GraphQlErrors {

	@GraphQlExceptionHandler
	public GraphQLError notFound(NotFoundException exception) {
		return error(ErrorType.NOT_FOUND, exception.getMessage());
	}

	@GraphQlExceptionHandler
	public GraphQLError brokenRule(IllegalArgumentException exception) {
		return error(ErrorType.BAD_REQUEST, exception.getMessage());
	}

	@GraphQlExceptionHandler
	public GraphQLError invalidInput(ConstraintViolationException exception) {
		String message = exception.getConstraintViolations().stream()
				.map(violation -> {
					String path = violation.getPropertyPath().toString();
					return path.substring(path.lastIndexOf('.') + 1) + " : " + violation.getMessage();
				})
				.sorted()
				.collect(Collectors.joining(", "));
		return error(ErrorType.BAD_REQUEST, message);
	}

	private static GraphQLError error(ErrorType type, String message) {
		return GraphQLError.newError().errorType(type).message(message).build();
	}

}
