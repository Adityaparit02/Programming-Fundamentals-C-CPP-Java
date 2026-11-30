package com.marvellous.MarvellousPortal.Controller;

import com.marvellous.MarvellousPortal.Entity.BatchEntry;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;

// http://localhost:8080/batches
@RestController
@RequestMapping("/batches")
public class BatchEntryController
{
    private HashMap <Long , BatchEntry> BatchEntries = new HashMap <Long , BatchEntry>();

    @GetMapping
    public ArrayList<BatchEntry> getAll()
    {
        return new ArrayList<>(BatchEntries.values());
    }

    @PostMapping
    public String createEntry(@RequestBody BatchEntry myentry)
    {
        BatchEntries.put(myentry.getId() , myentry);
        return "Batch Information gets Successfully Inserted";
    }

    // http://localhost:8080/batches/id/3
    @DeleteMapping("/id/{myid}")
    public void deleteByID(@PathVariable Long myid)
    {
        BatchEntries.remove(myid);
    }

    @PutMapping("/id/{myid}")
    public void updateEntry(@PathVariable Long myid , @RequestBody BatchEntry myentry)
    {
        myentry.setId(myid);
        BatchEntries.put(myid,myentry);
    }
}
