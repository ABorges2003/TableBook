package com.aborges.tablebook.table.service;

import com.aborges.tablebook.common.error.ConflictException;

public class DuplicateTableNumberException extends ConflictException {

	public DuplicateTableNumberException(int number) {
		super("Table number %d already exists in this restaurant".formatted(number));
	}

}
