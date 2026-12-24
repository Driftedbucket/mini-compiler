package com.minicompiler.compiler.semantic;

/** What is known about one variable. {@code assignedLine} is 0 if nothing is ever stored in it. */
public record Symbol(String name, int declaredLine, int assignedLine, int reads) { }
