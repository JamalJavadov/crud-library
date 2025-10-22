package com.example.crudlibrary.exception;

public class RefreshTokenNotFound extends RuntimeException{
    public RefreshTokenNotFound(String message){
        super(message);
    }
}
