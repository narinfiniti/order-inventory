package com.example.shared.usecase;

/** Generic marker interface for use-cases. */
public interface UseCase<I, O> {
  O execute(I input) throws Exception;
}
