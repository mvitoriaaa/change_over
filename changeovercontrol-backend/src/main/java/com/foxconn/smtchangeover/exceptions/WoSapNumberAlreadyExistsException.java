package com.foxconn.smtchangeover.exceptions;

public class WoSapNumberAlreadyExistsException extends ResourceAlreadyExistsException {
  public WoSapNumberAlreadyExistsException(String message) {
    super(message);
  }
}