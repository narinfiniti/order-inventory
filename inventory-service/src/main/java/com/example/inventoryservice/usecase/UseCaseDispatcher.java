package com.example.inventoryservice.usecase;

import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import com.example.shared.usecase.UseCase;

@Component
public class UseCaseDispatcher {

  private final ApplicationContext ctx;

  public UseCaseDispatcher(ApplicationContext ctx) {
    this.ctx = ctx;
  }

  public <I, O> O dispatch(Class<? extends UseCase<I, O>> useCaseClass, I input) {
    UseCase<I, O> usecase = (UseCase<I, O>) ctx.getBean(useCaseClass);
    try {
      return usecase.execute(input);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}
