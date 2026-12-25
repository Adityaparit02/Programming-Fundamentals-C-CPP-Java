package com.marvellous.MarvellousFullStackPortal.service;

import com.marvellous.MarvellousFullStackPortal.Entity.BatchEntry;
import com.marvellous.MarvellousFullStackPortal.Repository.BatchEntryRepository;
import com.marvellous.MarvellousFullStackPortal.exception.BatchConflictException;
import com.marvellous.MarvellousFullStackPortal.exception.BatchNotFoundException;
import com.marvellous.MarvellousFullStackPortal.exception.InvalidBatchException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BatchEntryServiceTest
{
    @Mock
    private BatchEntryRepository repository;

    @InjectMocks
    private BatchEntryService service;

    private BatchEntry batch(String id, String name, int fees, String mode, String status, int seats, int enrolled)
    {
        BatchEntry b = new BatchEntry();
        b.setId(id);
        b.setName(name);
        b.setFees(fees);
        b.setMode(mode);
        b.setStatus(status);
        b.setSeats(seats);
        b.setEnrolled(enrolled);
        return b;
    }

    @Test
    void createNormalisesAndStampsBatch()
    {
        when(repository.save(any(BatchEntry.class))).thenAnswer(i -> i.getArgument(0));
        BatchEntry in = batch(null, "  Java Full Stack  ", 15000, "online", null, 40, 0);

        BatchEntry saved = service.create(in);

        assertEquals("Java Full Stack", saved.getName());
        assertEquals("Online", saved.getMode());
        assertEquals("Upcoming", saved.getStatus());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void createRejectsBlankName()
    {
        assertThrows(InvalidBatchException.class, () -> service.create(batch(null, " ", 100, null, null, 0, 0)));
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsMoreEnrolledThanSeats()
    {
        assertThrows(InvalidBatchException.class, () -> service.create(batch(null, "PPA", 100, null, null, 10, 11)));
    }

    @Test
    void createRejectsBadDateAndMode()
    {
        BatchEntry badDate = batch(null, "PPA", 100, null, null, 0, 0);
        badDate.setStartDate("10/12/2026");
        assertThrows(InvalidBatchException.class, () -> service.create(badDate));
        assertThrows(InvalidBatchException.class, () -> service.create(batch(null, "PPA", 100, "Postal", null, 0, 0)));
    }

    @Test
    void enrollTakesASeat()
    {
        when(repository.findById("b1")).thenReturn(Optional.of(batch("b1", "PPA", 100, "Online", "Ongoing", 2, 1)));
        when(repository.save(any(BatchEntry.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(2, service.enroll("b1").getEnrolled());
    }

    @Test
    void enrollFailsWhenBatchIsFullOrCompleted()
    {
        when(repository.findById("full")).thenReturn(Optional.of(batch("full", "PPA", 100, "Online", "Ongoing", 2, 2)));
        when(repository.findById("done")).thenReturn(Optional.of(batch("done", "LB", 100, "Online", "Completed", 10, 1)));

        assertThrows(BatchConflictException.class, () -> service.enroll("full"));
        assertThrows(BatchConflictException.class, () -> service.enroll("done"));
    }

    @Test
    void deleteMissingBatchThrowsNotFound()
    {
        when(repository.existsById("nope")).thenReturn(false);
        assertThrows(BatchNotFoundException.class, () -> service.deleteById("nope"));
    }

    @Test
    void searchFiltersAndSorts()
    {
        when(repository.findAll()).thenReturn(List.of(
                batch("1", "Python", 12000, "Hybrid", "Ongoing", 10, 5),
                batch("2", "Java", 15000, "Online", "Upcoming", 10, 1),
                batch("3", "Angular", 8000, "Online", "Completed", 10, 10)));

        List<BatchEntry> online = service.search(null, "Online", null, "fees", "desc");
        assertEquals(List.of("Java", "Angular"), online.stream().map(BatchEntry::getName).toList());

        List<BatchEntry> byText = service.search("pyth", null, null, null, null);
        assertEquals(1, byText.size());
    }

    @Test
    void statsAddsUpRevenueAndOccupancy()
    {
        when(repository.findAll()).thenReturn(List.of(
                batch("1", "Python", 1000, "Hybrid", "Ongoing", 10, 5),
                batch("2", "Java", 2000, "Online", "Upcoming", 10, 5)));

        Map<String, Object> s = service.stats();

        assertEquals(2, s.get("totalBatches"));
        assertEquals(15000L, s.get("revenue"));
        assertEquals(50.0, s.get("occupancyPercent"));
    }

    @Test
    void csvEscapesQuotes()
    {
        BatchEntry b = batch("1", "The \"Best\" Batch", 1000, "Online", "Upcoming", 0, 0);
        when(repository.findAll()).thenReturn(List.of(b));

        assertTrue(service.toCsv().contains("\"The \"\"Best\"\" Batch\""));
    }
}
