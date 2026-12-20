package com.marvellous.MarvellousFullStackPortal.controller;

import com.marvellous.MarvellousFullStackPortal.Entity.BatchEntry;
import com.marvellous.MarvellousFullStackPortal.service.BatchEntryService;
import com.marvellous.MarvellousFullStackPortal.service.StudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/batches")
public class BatchEntryController
{
    @Autowired
    private BatchEntryService batchEntryService;

    @Autowired
    private StudentService studentService;

    // R -> GET (with optional search / filter / sort)
    // http://localhost:8081/batches?q=java&mode=Online&status=Upcoming&sort=fees&dir=desc
    @GetMapping
    public ResponseEntity<List<BatchEntry>> getAll(@RequestParam(required = false) String q,
                                                   @RequestParam(required = false) String mode,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String sort,
                                                   @RequestParam(required = false) String dir)
    {
        return new ResponseEntity<>(batchEntryService.search(q, mode, status, sort, dir), HttpStatus.OK);
    }

    // R -> GET
    // http://localhost:8081/batches/id/{id}
    @GetMapping("/id/{myid}")
    public ResponseEntity<BatchEntry> getBatchEntryById(@PathVariable String myid)
    {
        return new ResponseEntity<>(batchEntryService.getOrThrow(myid), HttpStatus.OK);
    }

    // C -> POST
    @PostMapping
    public ResponseEntity<BatchEntry> createEntry(@RequestBody BatchEntry myentry)
    {
        return new ResponseEntity<>(batchEntryService.create(myentry), HttpStatus.CREATED);
    }

    // U -> PUT
    @PutMapping("/id/{myid}")
    public ResponseEntity<BatchEntry> updateEntryById(@PathVariable String myid, @RequestBody BatchEntry myentry)
    {
        return new ResponseEntity<>(batchEntryService.update(myid, myentry), HttpStatus.OK);
    }

    // D -> DELETE
    @DeleteMapping("/id/{myid}")
    public ResponseEntity<Void> deleteEntryById(@PathVariable String myid)
    {
        batchEntryService.deleteById(myid);
        studentService.detachBatch(myid);   // no student keeps pointing at a deleted batch
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    // Enrol one student (409 if the batch is full or completed)
    @PatchMapping("/id/{myid}/enroll")
    public ResponseEntity<BatchEntry> enroll(@PathVariable String myid)
    {
        return new ResponseEntity<>(batchEntryService.enroll(myid), HttpStatus.OK);
    }

    // Remove one enrolment
    @PatchMapping("/id/{myid}/unenroll")
    public ResponseEntity<BatchEntry> unenroll(@PathVariable String myid)
    {
        return new ResponseEntity<>(batchEntryService.unenroll(myid), HttpStatus.OK);
    }

    // Dashboard numbers
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats()
    {
        Map<String, Object> stats = new java.util.LinkedHashMap<>(batchEntryService.stats());
        stats.put("totalStudents", studentService.count());
        return new ResponseEntity<>(stats, HttpStatus.OK);
    }

    // Download all batches as a CSV file (opens in Excel)
    @GetMapping("/export")
    public ResponseEntity<String> export()
    {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"marvellous-batches.csv\"")
                .contentType(new MediaType("text", "csv"))
                .body(batchEntryService.toCsv());
    }

    // Load demo batches (only when the collection is empty)
    @PostMapping("/seed")
    public ResponseEntity<Map<String, Object>> seed()
    {
        int added = batchEntryService.seedDemoData();
        int students = studentService.seedDemoStudents();
        return new ResponseEntity<>(Map.of("added", added, "students", students),
                added + students > 0 ? HttpStatus.CREATED : HttpStatus.OK);
    }
}
