package com.marvellous.MarvellousFullStackPortal.Repository;

import com.marvellous.MarvellousFullStackPortal.Entity.BatchEntry;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BatchEntryRepository extends MongoRepository<BatchEntry, String>
{
    boolean existsByNameIgnoreCase(String name);
}
