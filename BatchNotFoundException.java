package com.marvellous.MarvellousFullStackPortal.exception;

public class BatchNotFoundException extends RuntimeException
{
    public BatchNotFoundException(String id)
    {
        super("No batch found with id " + id);
    }
}
