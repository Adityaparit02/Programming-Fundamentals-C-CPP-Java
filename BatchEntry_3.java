package com.marvellous.MarvellousFullStackPortal.Entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "BatchDetails")
@Getter
@Setter
@NoArgsConstructor
public class BatchEntry
{
    // String id is stored as a Mongo ObjectId but travels as a plain hex string in JSON
    @Id
    private String id;

    private String name;
    private int fees;

    private String trainer;
    private String mode;          // Online | Offline | Hybrid
    private String status;        // Upcoming | Ongoing | Completed
    private String startDate;     // yyyy-MM-dd
    private int durationWeeks;
    private int seats;
    private int enrolled;
    private String description;

    private String createdAt;     // ISO-8601 timestamps
    private String updatedAt;
}
