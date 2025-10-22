package com.example.crudlibrary.exception;

public class RefreshTokenExpired extends RuntimeException{
    public RefreshTokenExpired(String message){
        super(message);
    }
}
