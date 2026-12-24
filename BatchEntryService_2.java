package com.marvellous.MarvellousFullStackPortal.service;

import com.marvellous.MarvellousFullStackPortal.Entity.BatchEntry;
import com.marvellous.MarvellousFullStackPortal.Repository.BatchEntryRepository;
import com.marvellous.MarvellousFullStackPortal.exception.BatchConflictException;
import com.marvellous.MarvellousFullStackPortal.exception.BatchNotFoundException;
import com.marvellous.MarvellousFullStackPortal.exception.InvalidBatchException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BatchEntryService
{
    private static final List<String> MODES = List.of("Online", "Offline", "Hybrid");
    private static final List<String> STATUSES = List.of("Upcoming", "Ongoing", "Completed");

    @Autowired
    private BatchEntryRepository batchEntryRepository;

    // ---------------------------------------------------------------- Read

    public List<BatchEntry> getAll()
    {
        return batchEntryRepository.findAll();
    }

    // Search + filter + sort, all optional
    public List<BatchEntry> search(String q, String mode, String status, String sort, String dir)
    {
        String query = q == null ? "" : q.trim().toLowerCase();

        List<BatchEntry> result = batchEntryRepository.findAll().stream()
                .filter(b -> query.isEmpty()
                        || contains(b.getName(), query)
                        || contains(b.getTrainer(), query)
                        || contains(b.getDescription(), query))
                .filter(b -> isBlank(mode) || mode.equalsIgnoreCase(b.getMode()))
                .filter(b -> isBlank(status) || status.equalsIgnoreCase(b.getStatus()))
                .collect(Collectors.toCollection(ArrayList::new));

        Comparator<BatchEntry> cmp;
        String key = sort == null ? "created" : sort.toLowerCase();
        switch (key)
        {
            case "name":
                cmp = Comparator.comparing(BatchEntry::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
                break;
            case "fees":
                cmp = Comparator.comparingInt(BatchEntry::getFees);
                break;
            case "start":
                cmp = Comparator.comparing(BatchEntry::getStartDate, Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            case "occupancy":
                cmp = Comparator.comparingDouble(this::occupancy);
                break;
            default:
                cmp = Comparator.comparing(BatchEntry::getCreatedAt, Comparator.nullsFirst(Comparator.naturalOrder()));
        }
        if ("desc".equalsIgnoreCase(dir))
        {
            cmp = cmp.reversed();
        }
        result.sort(cmp);
        return result;
    }

    public Optional<BatchEntry> findById(String id)
    {
        return batchEntryRepository.findById(id);
    }

    public BatchEntry getOrThrow(String id)
    {
        return batchEntryRepository.findById(id).orElseThrow(() -> new BatchNotFoundException(id));
    }

    // ---------------------------------------------------------------- Create / Update

    public BatchEntry create(BatchEntry input)
    {
        BatchEntry clean = validateAndNormalize(input);
        String now = Instant.now().toString();
        clean.setId(null);
        clean.setCreatedAt(now);
        clean.setUpdatedAt(now);
        return batchEntryRepository.save(clean);
    }

    public BatchEntry update(String id, BatchEntry input)
    {
        BatchEntry old = getOrThrow(id);
        BatchEntry clean = validateAndNormalize(input);

        old.setName(clean.getName());
        old.setFees(clean.getFees());
        old.setTrainer(clean.getTrainer());
        old.setMode(clean.getMode());
        old.setStatus(clean.getStatus());
        old.setStartDate(clean.getStartDate());
        old.setDurationWeeks(clean.getDurationWeeks());
        old.setSeats(clean.getSeats());
        old.setEnrolled(clean.getEnrolled());
        old.setDescription(clean.getDescription());
        old.setUpdatedAt(Instant.now().toString());
        return batchEntryRepository.save(old);
    }

    // Kept for compatibility with the original code
    public void saveEntry(BatchEntry batchEntry)
    {
        batchEntryRepository.save(batchEntry);
    }

    // ---------------------------------------------------------------- Enrollment

    public BatchEntry enroll(String id)
    {
        BatchEntry b = getOrThrow(id);
        if ("Completed".equals(b.getStatus()))
        {
            throw new BatchConflictException("Batch '" + b.getName() + "' is already completed");
        }
        if (b.getSeats() > 0 && b.getEnrolled() >= b.getSeats())
        {
            throw new BatchConflictException("Batch '" + b.getName() + "' is full (" + b.getSeats() + " seats)");
        }
        b.setEnrolled(b.getEnrolled() + 1);
        b.setUpdatedAt(Instant.now().toString());
        return batchEntryRepository.save(b);
    }

    public BatchEntry unenroll(String id)
    {
        BatchEntry b = getOrThrow(id);
        if (b.getEnrolled() <= 0)
        {
            throw new BatchConflictException("No students enrolled in '" + b.getName() + "'");
        }
        b.setEnrolled(b.getEnrolled() - 1);
        b.setUpdatedAt(Instant.now().toString());
        return batchEntryRepository.save(b);
    }

    // ---------------------------------------------------------------- Delete

    public void deleteById(String id)
    {
        if (!batchEntryRepository.existsById(id))
        {
            throw new BatchNotFoundException(id);
        }
        batchEntryRepository.deleteById(id);
    }

    // ---------------------------------------------------------------- Dashboard stats

    public Map<String, Object> stats()
    {
        List<BatchEntry> all = batchEntryRepository.findAll();

        int totalSeats = all.stream().mapToInt(BatchEntry::getSeats).sum();
        int totalEnrolled = all.stream().mapToInt(BatchEntry::getEnrolled).sum();
        long revenue = all.stream().mapToLong(b -> (long) b.getFees() * b.getEnrolled()).sum();
        double avgFees = all.stream().mapToInt(BatchEntry::getFees).average().orElse(0);

        Map<String, Long> byMode = new LinkedHashMap<>();
        MODES.forEach(m -> byMode.put(m, all.stream().filter(b -> m.equals(b.getMode())).count()));

        Map<String, Long> byStatus = new LinkedHashMap<>();
        STATUSES.forEach(s -> byStatus.put(s, all.stream().filter(b -> s.equals(b.getStatus())).count()));

        Optional<BatchEntry> nextUp = all.stream()
                .filter(b -> "Upcoming".equals(b.getStatus()) && b.getStartDate() != null)
                .min(Comparator.comparing(BatchEntry::getStartDate));

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("totalBatches", all.size());
        map.put("totalSeats", totalSeats);
        map.put("totalEnrolled", totalEnrolled);
        map.put("occupancyPercent", totalSeats == 0 ? 0 : Math.round(totalEnrolled * 1000.0 / totalSeats) / 10.0);
        map.put("revenue", revenue);
        map.put("averageFees", Math.round(avgFees));
        map.put("byMode", byMode);
        map.put("byStatus", byStatus);
        map.put("nextBatch", nextUp.map(b -> Map.of("id", b.getId(), "name", b.getName(), "startDate", b.getStartDate())).orElse(null));
        return map;
    }

    // ---------------------------------------------------------------- CSV export

    public String toCsv()
    {
        StringBuilder sb = new StringBuilder("Id,Name,Trainer,Mode,Status,StartDate,DurationWeeks,Fees,Seats,Enrolled,Description\n");
        for (BatchEntry b : search(null, null, null, "start", "asc"))
        {
            sb.append(csv(b.getId())).append(',')
              .append(csv(b.getName())).append(',')
              .append(csv(b.getTrainer())).append(',')
              .append(csv(b.getMode())).append(',')
              .append(csv(b.getStatus())).append(',')
              .append(csv(b.getStartDate())).append(',')
              .append(b.getDurationWeeks()).append(',')
              .append(b.getFees()).append(',')
              .append(b.getSeats()).append(',')
              .append(b.getEnrolled()).append(',')
              .append(csv(b.getDescription())).append('\n');
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------- Demo data

    public int seedDemoData()
    {
        if (batchEntryRepository.count() > 0)
        {
            return 0;
        }
        LocalDate today = LocalDate.now();
        List<BatchEntry> demo = List.of(
            demo("Python Automation & Data Science", 12500, "Marvellous Faculty", "Hybrid", "Ongoing", today.minusWeeks(6), 24, 60, 52, "Python from basics to Pandas, NumPy, ML and automation projects."),
            demo("PPA - Pre Placement Activity", 9500, "Marvellous Faculty", "Online", "Ongoing", today.minusWeeks(3), 16, 80, 71, "Aptitude, C/C++/Java logic and interview preparation."),
            demo("Logic Building with C & C++", 7000, "Marvellous Faculty", "Offline", "Upcoming", today.plusDays(9), 12, 50, 18, "Pointers, data structures and problem solving from first principles."),
            demo("Java Full Stack with Spring Boot", 15000, "Marvellous Faculty", "Hybrid", "Upcoming", today.plusDays(24), 20, 45, 12, "Core Java, Spring Boot, REST APIs, MongoDB and a capstone portal."),
            demo("Angular & Web Development", 8500, "Marvellous Faculty", "Online", "Completed", today.minusWeeks(20), 10, 40, 38, "HTML, CSS, JavaScript and Angular with deployable projects."),
            demo("Linux System Programming", 11000, "Marvellous Faculty", "Offline", "Upcoming", today.plusDays(45), 14, 30, 4, "Processes, threads, IPC and device drivers on Linux.")
        );
        batchEntryRepository.saveAll(demo);
        return demo.size();
    }

    // ---------------------------------------------------------------- Helpers

    private BatchEntry demo(String name, int fees, String trainer, String mode, String status,
                            LocalDate start, int weeks, int seats, int enrolled, String desc)
    {
        BatchEntry b = new BatchEntry();
        b.setName(name);
        b.setFees(fees);
        b.setTrainer(trainer);
        b.setMode(mode);
        b.setStatus(status);
        b.setStartDate(start.toString());
        b.setDurationWeeks(weeks);
        b.setSeats(seats);
        b.setEnrolled(enrolled);
        b.setDescription(desc);
        String now = Instant.now().toString();
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        return b;
    }

    private BatchEntry validateAndNormalize(BatchEntry in)
    {
        if (in == null)
        {
            throw new InvalidBatchException("Batch details are required");
        }
        String name = trim(in.getName());
        if (name.isEmpty())
        {
            throw new InvalidBatchException("Batch name is required");
        }
        if (name.length() > 80)
        {
            throw new InvalidBatchException("Batch name must be at most 80 characters");
        }
        if (in.getFees() < 0)
        {
            throw new InvalidBatchException("Fees cannot be negative");
        }
        if (in.getSeats() < 0 || in.getEnrolled() < 0 || in.getDurationWeeks() < 0)
        {
            throw new InvalidBatchException("Seats, enrolled and duration cannot be negative");
        }
        if (in.getSeats() > 0 && in.getEnrolled() > in.getSeats())
        {
            throw new InvalidBatchException("Enrolled students (" + in.getEnrolled() + ") exceed seats (" + in.getSeats() + ")");
        }

        String mode = isBlank(in.getMode()) ? "Online" : matchOption(in.getMode(), MODES, "mode");
        String status = isBlank(in.getStatus()) ? "Upcoming" : matchOption(in.getStatus(), STATUSES, "status");

        String start = trim(in.getStartDate());
        if (!start.isEmpty())
        {
            try
            {
                LocalDate.parse(start);
            }
            catch (DateTimeParseException e)
            {
                throw new InvalidBatchException("Start date must be in yyyy-MM-dd format");
            }
        }

        BatchEntry out = new BatchEntry();
        out.setName(name);
        out.setFees(in.getFees());
        out.setTrainer(trim(in.getTrainer()));
        out.setMode(mode);
        out.setStatus(status);
        out.setStartDate(start.isEmpty() ? null : start);
        out.setDurationWeeks(in.getDurationWeeks());
        out.setSeats(in.getSeats());
        out.setEnrolled(in.getEnrolled());
        out.setDescription(trim(in.getDescription()));
        return out;
    }

    private String matchOption(String value, List<String> options, String field)
    {
        return options.stream()
                .filter(o -> o.equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new InvalidBatchException("Invalid " + field + " '" + value + "'. Use one of " + options));
    }

    private double occupancy(BatchEntry b)
    {
        return b.getSeats() == 0 ? 0 : (double) b.getEnrolled() / b.getSeats();
    }

    private static boolean contains(String field, String query)
    {
        return field != null && field.toLowerCase().contains(query);
    }

    private static boolean isBlank(String s)
    {
        return s == null || s.trim().isEmpty();
    }

    private static String trim(String s)
    {
        return s == null ? "" : s.trim();
    }

    private static String csv(String s)
    {
        if (s == null)
        {
            return "";
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
